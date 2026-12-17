package com.orangecat.broadcaster.test;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.UnknownHostException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Twitch integration for Orange Cat Broadcaster. No external libraries.
 *
 * Auth: OAuth 2.0 device-code flow (public client, no secret). The user is
 * shown a short code + verification URL, approves in a browser, and this
 * client polls until Twitch issues tokens. Access/refresh tokens are stored
 * AES-GCM encrypted with an Android KeyStore key in the "broadcaster"
 * SharedPreferences; login/userId/display name are stored plain. The stream
 * key is fetched on demand only, is never persisted, logged or shown.
 *
 * Chat: TLS IRC to irc.chat.twitch.tv:6697. Incoming PRIVMSGs (with the
 * twitch.tv/tags capability for colour/display-name) are pushed into
 * {@link ChatStore} under platform "Twitch".
 *
 * All network work runs off the main thread; every callback is delivered on
 * the main thread. Use {@link #get(Context)} so the main UI and the floating
 * bubble share one connection.
 */
public final class TwitchClient {

    public static final String CLIENT_ID = "ry44n9iz2sqepf9n540cqoc0brix2p";
    // 0.16 adds channel:manage:broadcast (edit title/category/tags),
    // moderator:read:followers (EventSub channel.follow v2) and
    // channel:read:subscriptions (EventSub channel.subscribe). Tokens
    // issued before 0.16 lack these: Helix/EventSub then return
    // 401/403 and the UI asks Cat to re-login to grant them.
    public static final String SCOPES =
            "chat:read chat:edit channel:read:stream_key user:read:email"
            + " channel:manage:broadcast moderator:read:followers"
            + " channel:read:subscriptions";
    public static final String RELOGIN_MSG =
            "Twitch permission missing — please re-login to Twitch "
            + "(Connection > Twitch, or the Re-login button) and Authorize "
            + "the new permissions (edit broadcast, followers, subscriptions).";
    public static final String PLATFORM = "Twitch";

    private static final String PREFS = "broadcaster";
    private static final String KEY_ACCESS = "twitch_access_token_enc";
    private static final String KEY_REFRESH = "twitch_refresh_token_enc";
    private static final String KEY_LOGIN = "twitch_login";
    private static final String KEY_USER_ID = "twitch_user_id";
    private static final String KEY_DISPLAY = "twitch_display_name";
    private static final String KEYSTORE_ALIAS = "broadcaster_twitch_tokens";

    private static final String DEVICE_URL = "https://id.twitch.tv/oauth2/device";
    private static final String TOKEN_URL = "https://id.twitch.tv/oauth2/token";
    private static final String HELIX = "https://api.twitch.tv/helix";
    private static final String IRC_HOST = "irc.chat.twitch.tv";
    private static final int IRC_PORT = 6697;

    // ------------------------------------------------------------------ API

    public interface AuthCallback {
        /** Show userCode and send the user to verificationUri (main thread). */
        void onDeviceCode(String userCode, String verificationUri, String verificationUriComplete);
        void onAuthSuccess(String login, String userId);
        void onAuthError(String message);
    }

    public interface StreamKeyCallback {
        /** Hand the key straight to the RTMP layer; never display or log it. */
        void onStreamKey(String streamKey);
        void onError(String message);
    }

    public interface Listener {
        void onConnectionChanged(boolean connected);
        void onError(String message);
    }

    private static final java.util.Map<String,TwitchClient> INSTANCES=new java.util.HashMap<>();
    public static synchronized TwitchClient get(Context context) {
        return get(context,"twitch-main");
    }
    public static synchronized TwitchClient get(Context context,String accountId) {
        TwitchClient t=INSTANCES.get(accountId);
        if(t==null){ t=new TwitchClient(context,accountId); INSTANCES.put(accountId,t); }
        return t;
    }
    public final String accountId;
    // Per-account pref keys; twitch-main keeps legacy 0.08 keys (migration).
    private String k(String base){
        return "twitch-main".equals(accountId)?base:base+"_"+accountId;
    }

    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object tokenLock = new Object();
    private final Object writeLock = new Object();
    private final List<Listener> listeners = new ArrayList<>();

    private String accessToken;   // guarded by tokenLock, memory only
    private String refreshToken;  // guarded by tokenLock, memory only

    private volatile int authGeneration = 0;
    private volatile Thread authThread;
    private volatile Thread chatThread;
    private volatile SSLSocket chatSocket;
    private volatile BufferedWriter chatWriter;
    private volatile boolean connected = false;
    private volatile boolean manualDisconnect = false;
    // EventSub websocket (follow/sub highlights) + highlight dedupe
    // (EventSub and IRC USERNOTICE can both report the same sub).
    private volatile Thread eventSubThread;
    private volatile SSLSocket eventSubSocket;
    private volatile long eventSubScopeMissingAt = 0;
    private final java.util.Map<String,Long> highlightSeen =
            new java.util.HashMap<>();

    public TwitchClient(Context context) { this(context,"twitch-main"); }
    public TwitchClient(Context context,String accountId) {
        this.accountId=accountId;
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        synchronized (tokenLock) {
            accessToken = decrypt(prefs.getString(k(KEY_ACCESS), null));
            refreshToken = decrypt(prefs.getString(k(KEY_REFRESH), null));
            if (accessToken == null && prefs.contains(k(KEY_ACCESS))) {
                // Key lost/invalidated: stored tokens are unusable, drop them.
                clearStoredAuthLocked();
            }
        }
    }

    public boolean isLoggedIn() {
        synchronized (tokenLock) {
            return accessToken != null && getLogin() != null;
        }
    }

    /** Twitch login (lowercase username), or null when logged out. */
    public String getLogin() {
        return prefs.getString(k(KEY_LOGIN), null);
    }

    public String getUserId() {
        return prefs.getString(k(KEY_USER_ID), null);
    }

    public String getDisplayName() {
        String d = prefs.getString(k(KEY_DISPLAY), null);
        return d != null ? d : getLogin();
    }

    public void addListener(Listener listener) {
        if (listener == null) return;
        synchronized (listeners) {
            if (!listeners.contains(listener)) listeners.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        synchronized (listeners) {
            listeners.remove(listener);
        }
    }

    // ------------------------------------------------------------- Device OAuth

    /**
     * Start device-code login. onDeviceCode fires first (show the code/URL,
     * e.g. open verificationUriComplete in the browser), then exactly one of
     * onAuthSuccess / onAuthError, unless cancelled via cancelDeviceLogin()
     * or logout(), in which case no further callbacks fire.
     */
    public void startDeviceLogin(final AuthCallback callback) {
        final int gen = ++authGeneration;
        Thread t = new Thread(() -> runDeviceLogin(gen, callback), "twitch-auth");
        t.setDaemon(true);
        authThread = t;
        t.start();
    }

    public void cancelDeviceLogin() {
        authGeneration++;
        Thread t = authThread;
        if (t != null) t.interrupt();
    }

    private void runDeviceLogin(int gen, AuthCallback callback) {
        try {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("client_id", CLIENT_ID);
            form.put("scopes", SCOPES);
            HttpResult r = null;
            // Transient DNS/network failures (0.07: "Unable to resolve
            // host id.twitch.tv" after Authorize) must not kill login:
            // retry with backoff. INTERNET permission was already present.
            for (int attempt = 0; ; attempt++) {
                try { r = httpPostForm(DEVICE_URL, form); break; }
                catch (IOException e) {
                    if (attempt >= 5 || gen != authGeneration) throw e;
                    Thread.sleep(Math.min(30000L, 2000L << attempt));
                }
            }
            JSONObject json = parseJson(r.body);
            if (r.status != 200 || json == null) {
                authError(gen, callback, "Twitch login could not start (" + r.status + ").");
                return;
            }
            String deviceCode = json.optString("device_code", "");
            String userCode = json.optString("user_code", "");
            String verificationUri = json.optString("verification_uri",
                    "https://www.twitch.tv/activate");
            String verificationComplete = json.optString("verification_uri_complete",
                    verificationUri);
            int intervalSec = Math.max(1, json.optInt("interval", 5));
            long deadline = System.currentTimeMillis()
                    + Math.max(60, json.optInt("expires_in", 1800)) * 1000L;
            if (deviceCode.isEmpty() || userCode.isEmpty()) {
                authError(gen, callback, "Twitch login could not start (bad response).");
                return;
            }
            if (gen == authGeneration) {
                main.post(() -> {
                    if (gen == authGeneration) {
                        callback.onDeviceCode(userCode, verificationUri, verificationComplete);
                    }
                });
            }

            int netFailures = 0;
            while (gen == authGeneration && System.currentTimeMillis() < deadline) {
                Thread.sleep(intervalSec * 1000L);
                if (gen != authGeneration) return;

                Map<String, String> poll = new LinkedHashMap<>();
                poll.put("client_id", CLIENT_ID);
                poll.put("device_code", deviceCode);
                poll.put("grant_type", "urn:ietf:params:oauth:grant-type:device_code");
                HttpResult pr;
                try {
                    pr = httpPostForm(TOKEN_URL, poll);
                } catch (IOException e) {
                    // DNS blip / network switch / VPN: keep polling until
                    // the code expires instead of failing the whole login
                    // (user may already have pressed Authorize).
                    netFailures++;
                    Thread.sleep(Math.min(30000L, 2000L << Math.min(4, netFailures)));
                    continue;
                }
                if (pr.status >= 500) { // Twitch-side transient: retry
                    netFailures++;
                    Thread.sleep(Math.min(30000L, 2000L << Math.min(4, netFailures)));
                    continue;
                }
                netFailures = 0;
                JSONObject pj = parseJson(pr.body);

                if (pr.status == 200 && pj != null && !pj.optString("access_token").isEmpty()) {
                    storeTokens(pj.optString("access_token"), pj.optString("refresh_token", null));
                    for (int attempt = 0; ; attempt++) {
                        try { fetchAndStoreUser(); break; }
                        catch (IOException e) {
                            if (attempt >= 6 || gen != authGeneration) throw e;
                            Thread.sleep(Math.min(30000L, 2000L << attempt));
                        }
                    }
                    if (gen == authGeneration) {
                        final String login = getLogin(), userId = getUserId();
                        main.post(() -> {
                            if (gen == authGeneration) callback.onAuthSuccess(login, userId);
                        });
                    }
                    return;
                }

                String err = pj == null ? "" : pj.optString("message", "");
                if ("authorization_pending".equals(err)) {
                    continue;
                } else if ("slow_down".equals(err)) {
                    intervalSec += 5;
                } else if ("expired_token".equals(err)) {
                    authError(gen, callback, "Login code expired. Please try again.");
                    return;
                } else if ("access_denied".equals(err)) {
                    authError(gen, callback, "Login was denied on Twitch.");
                    return;
                } else {
                    authError(gen, callback, "Twitch login failed"
                            + (err.isEmpty() ? " (" + pr.status + ")." : ": " + err));
                    return;
                }
            }
            if (gen == authGeneration) {
                authError(gen, callback, "Login code expired. Please try again.");
            }
        } catch (InterruptedException e) {
            // Cancelled; stay silent.
        } catch (Exception e) {
            authError(gen, callback, "Twitch login failed: " + safeMessage(e));
        }
    }

    private void authError(int gen, AuthCallback callback, String message) {
        if (gen != authGeneration) return;
        main.post(() -> {
            if (gen == authGeneration) callback.onAuthError(message);
        });
    }

    /** Disconnect chat, cancel any pending login, and erase stored auth. */
    public void logout() {
        cancelDeviceLogin();
        disconnectChat();
        synchronized (tokenLock) {
            accessToken = null;
            refreshToken = null;
            clearStoredAuthLocked();
        }
    }

    private void clearStoredAuthLocked() {
        prefs.edit()
                .remove(k(KEY_ACCESS)).remove(k(KEY_REFRESH))
                .remove(k(KEY_LOGIN)).remove(k(KEY_USER_ID)).remove(k(KEY_DISPLAY))
                .apply();
    }

    // ---------------------------------------------------------------- Helix

    /**
     * Fetch the channel stream key (for RTMP). Refreshes the access token
     * once on a 401. The key is delivered only to this callback.
     */
    public void fetchStreamKey(final StreamKeyCallback callback) {
        Thread t = new Thread(() -> {
            try {
                String userId = getUserId();
                if (!isLoggedIn() || userId == null) {
                    main.post(() -> callback.onError("Not logged in to Twitch."));
                    return;
                }
                JSONObject json = helixGet("/streams/key?broadcaster_id="
                        + URLEncoder.encode(userId, "UTF-8"));
                JSONArray data = json.optJSONArray("data");
                String key = (data != null && data.length() > 0)
                        ? data.optJSONObject(0) == null ? ""
                          : data.optJSONObject(0).optString("stream_key", "")
                        : "";
                if (key.isEmpty()) {
                    main.post(() -> callback.onError("Twitch returned no stream key."));
                } else {
                    main.post(() -> callback.onStreamKey(key));
                }
            } catch (Exception e) {
                main.post(() -> callback.onError(
                        "Could not fetch Twitch stream key: " + safeMessage(e)));
            }
        }, "twitch-streamkey");
        t.setDaemon(true);
        t.start();
    }

    /** GET a Helix path; on 401 refresh the token once and retry. Blocking. */
    private JSONObject helixGet(String path) throws IOException {
        HttpResult r = null;
        for (int attempt = 0; ; attempt++) {
            try { r = helixGetOnce(path); break; }
            catch (IOException e) {
                if (attempt >= 3) throw e;
                try { Thread.sleep(2000L << attempt); }
                catch (InterruptedException ie) { Thread.currentThread().interrupt(); throw e; }
            }
        }
        if (r.status == 401 && refreshAccessToken()) {
            r = helixGetOnce(path);
        }
        JSONObject json = parseJson(r.body);
        if (r.status != 200 || json == null) {
            throw new IOException("Twitch API error " + r.status);
        }
        return json;
    }

    private HttpResult helixGetOnce(String path) throws IOException {
        String token;
        synchronized (tokenLock) {
            token = accessToken;
        }
        if (token == null) throw new IOException("not logged in");
        HttpURLConnection c = open(HELIX + path);
        c.setRequestMethod("GET");
        c.setRequestProperty("Authorization", "Bearer " + token);
        c.setRequestProperty("Client-Id", CLIENT_ID);
        return readResult(c);
    }

    // ------------------------------------------------- Channel settings
    public static class ChannelInfo {
        public String title = "", gameId = "", gameName = "";
        public final ArrayList<String> tags = new ArrayList<>();
    }
    public static class Category {
        public String id = "", name = "";
    }
    public interface ChannelCallback { void ok(ChannelInfo info); void err(String m); }
    public interface CategoriesCallback { void ok(List<Category> cats); void err(String m); }
    public interface SimpleCallback { void ok(String m); void err(String m); }

    public void fetchChannelInfo(final ChannelCallback cb) {
        Thread t = new Thread(() -> {
            try {
                String userId = getUserId();
                if (!isLoggedIn() || userId == null) throw new IOException("Not logged in to Twitch.");
                JSONObject json = helixRequest("GET",
                        "/channels?broadcaster_id=" + URLEncoder.encode(userId, "UTF-8"), null);
                JSONArray data = json.optJSONArray("data");
                JSONObject d = (data != null && data.length() > 0) ? data.optJSONObject(0) : null;
                if (d == null) throw new IOException("Twitch returned no channel info.");
                ChannelInfo info = new ChannelInfo();
                info.title = d.optString("title", "");
                info.gameId = d.optString("game_id", "");
                info.gameName = d.optString("game_name", "");
                JSONArray tags = d.optJSONArray("tags");
                if (tags != null) for (int i = 0; i < tags.length(); i++) {
                    String tag = tags.optString(i, "");
                    if (!tag.isEmpty()) info.tags.add(tag);
                }
                main.post(() -> cb.ok(info));
            } catch (Exception e) {
                main.post(() -> cb.err(safeMessage(e)));
            }
        }, "twitch-channel");
        t.setDaemon(true); t.start();
    }

    public void searchCategories(final String query, final CategoriesCallback cb) {
        Thread t = new Thread(() -> {
            try {
                if (!isLoggedIn()) throw new IOException("Not logged in to Twitch.");
                JSONObject json = helixRequest("GET", "/search/categories?first=20&query="
                        + URLEncoder.encode(query == null ? "" : query.trim(), "UTF-8"), null);
                ArrayList<Category> out = new ArrayList<>();
                JSONArray data = json.optJSONArray("data");
                if (data != null) for (int i = 0; i < data.length(); i++) {
                    JSONObject d = data.optJSONObject(i); if (d == null) continue;
                    Category c = new Category();
                    c.id = d.optString("id", ""); c.name = d.optString("name", "");
                    if (!c.id.isEmpty() && !c.name.isEmpty()) out.add(c);
                }
                main.post(() -> cb.ok(out));
            } catch (Exception e) {
                main.post(() -> cb.err(safeMessage(e)));
            }
        }, "twitch-categories");
        t.setDaemon(true); t.start();
    }

    /** PATCH helix/channels: title / game_id / tags (max 10). */
    public void updateChannel(final String title, final String gameId,
                              final List<String> tags, final SimpleCallback cb) {
        Thread t = new Thread(() -> {
            try {
                String userId = getUserId();
                if (!isLoggedIn() || userId == null) throw new IOException("Not logged in to Twitch.");
                JSONObject body = new JSONObject();
                if (title != null) body.put("title", title.trim());
                if (gameId != null && !gameId.trim().isEmpty())
                    body.put("game_id", gameId.trim());
                if (tags != null) {
                    JSONArray arr = new JSONArray();
                    for (String tag : tags) {
                        String clean = tag == null ? "" : tag.trim();
                        if (!clean.isEmpty() && arr.length() < 10) arr.put(clean);
                    }
                    body.put("tags", arr);
                }
                helixRequest("PATCH", "/channels?broadcaster_id="
                        + URLEncoder.encode(userId, "UTF-8"), body);
                main.post(() -> cb.ok("Twitch stream info updated"));
            } catch (Exception e) {
                main.post(() -> cb.err(safeMessage(e)));
            }
        }, "twitch-update-channel");
        t.setDaemon(true); t.start();
    }

    /** Helix request with JSON body; refresh once on 401; clear re-login
     *  message on 401/403 (pre-0.16 token lacks the new scopes). Blocking. */
    private JSONObject helixRequest(String method, String path, JSONObject body)
            throws IOException {
        HttpResult r = helixRequestOnce(method, path, body);
        if (r.status == 401 && refreshAccessToken())
            r = helixRequestOnce(method, path, body);
        if (r.status == 401 || r.status == 403)
            throw new IOException(RELOGIN_MSG + " (Twitch API " + r.status + ")");
        JSONObject json = parseJson(r.body);
        if (r.status < 200 || r.status >= 300)
            throw new IOException("Twitch API error " + r.status
                    + (json != null && !json.optString("message").isEmpty()
                        ? ": " + json.optString("message") : ""));
        return json != null ? json : new JSONObject();
    }
    private HttpResult helixRequestOnce(String method, String path, JSONObject body)
            throws IOException {
        String token;
        synchronized (tokenLock) { token = accessToken; }
        if (token == null) throw new IOException("not logged in");
        HttpURLConnection c = open(HELIX + path);
        c.setRequestMethod(method);
        c.setRequestProperty("Authorization", "Bearer " + token);
        c.setRequestProperty("Client-Id", CLIENT_ID);
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream os = c.getOutputStream()) { os.write(bytes); }
        }
        return readResult(c);
    }

    private void fetchAndStoreUser() throws IOException {
        JSONObject json = helixGet("/users");
        JSONArray data = json.optJSONArray("data");
        JSONObject user = (data != null && data.length() > 0) ? data.optJSONObject(0) : null;
        if (user == null || user.optString("login").isEmpty()) {
            throw new IOException("Twitch returned no user profile");
        }
        prefs.edit()
                .putString(k(KEY_LOGIN), user.optString("login"))
                .putString(k(KEY_USER_ID), user.optString("id"))
                .putString(k(KEY_DISPLAY), user.optString("display_name", user.optString("login")))
                .apply();
    }

    /**
     * Exchange the refresh token for a new access token. Blocking; call only
     * off the main thread. A rejected refresh token (400/401) logs us out.
     */
    private boolean refreshAccessToken() {
        String refresh;
        synchronized (tokenLock) {
            refresh = refreshToken;
        }
        if (refresh == null) return false;
        try {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("client_id", CLIENT_ID);
            form.put("grant_type", "refresh_token");
            form.put("refresh_token", refresh);
            HttpResult r = httpPostForm(TOKEN_URL, form);
            JSONObject json = parseJson(r.body);
            if (r.status == 200 && json != null
                    && !json.optString("access_token").isEmpty()) {
                storeTokens(json.optString("access_token"),
                        json.optString("refresh_token", null));
                return true;
            }
            if (r.status == 400 || r.status == 401) {
                synchronized (tokenLock) {
                    accessToken = null;
                    refreshToken = null;
                    clearStoredAuthLocked();
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ Chat

    public boolean isConnected() {
        return connected;
    }

    /**
     * Connect to the logged-in user's own channel chat. No-op if already
     * connected/connecting. On an unexpected drop (or an auth failure that a
     * token refresh fixes) it reconnects exactly once.
     */
    public synchronized void connectChat() {
        if (chatThread != null && chatThread.isAlive()) {
            if (!manualDisconnect) { startEventSub(); return; }
            // Previous connection is winding down after disconnectChat();
            // wait briefly for it so this connect is not swallowed.
            try { chatThread.join(3000); } catch (InterruptedException ignored) {}
            if (chatThread != null && chatThread.isAlive()) return;
        }
        if (!isLoggedIn()) {
            notifyError("Not logged in to Twitch.");
            return;
        }
        manualDisconnect = false;
        Thread t = new Thread(this::runChat, "twitch-chat");
        t.setDaemon(true);
        chatThread = t;
        t.start();
        startEventSub(); // follow/sub highlights, always like Twitch chat
    }

    public synchronized void disconnectChat() {
        manualDisconnect = true;
        stopEventSub();
        closeChatSocket();
        Thread t = chatThread;
        if (t != null) t.interrupt(); // also cuts short a reconnect sleep
        // The read loop exits and reports the state change.
    }

    /**
     * Send a chat message to the user's own channel. Returns false when not
     * connected. Twitch does not echo our own messages back over IRC, so a
     * successful send is also added to ChatStore locally.
     */
    public boolean sendMessage(String text) {
        if (text == null) return false;
        final String clean = text.replace('\r', ' ').replace('\n', ' ').trim();
        if (clean.isEmpty() || !connected) return false;
        final String login = getLogin();
        if (login == null) return false;
        // Socket write MUST be off the UI thread: the bubble Send button
        // calls this from the main thread, and a direct writeLine there
        // throws NetworkOnMainThreadException (a RuntimeException, not
        // IOException) and crashed the app on reply (0.11).
        Thread t = new Thread(() -> {
            try {
                writeLine("PRIVMSG #" + login + " :" + clean);
                ChatStore.add(PLATFORM, getDisplayName(), clean,
                        ChatStore.DEFAULT_COLOR);
            } catch (Throwable e) {
                android.util.Log.e("OCBTwitch", "chat send failed", e);
            }
        }, "twitch-send");
        t.setDaemon(true);
        t.start();
        return true;
    }

    private void runChat() {
        for (int attempt = 0; attempt < 2 && !manualDisconnect; attempt++) {
            boolean authFailed = false;
            try {
                String token, login = getLogin();
                synchronized (tokenLock) {
                    token = accessToken;
                }
                if (token == null || login == null) {
                    notifyError("Not logged in to Twitch.");
                    return;
                }
                SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault()
                        .createSocket(IRC_HOST, IRC_PORT);
                socket.setSoTimeout(0); // Twitch PINGs keep it alive; we PONG.
                chatSocket = socket;
                chatWriter = new BufferedWriter(new OutputStreamWriter(
                        socket.getOutputStream(), StandardCharsets.UTF_8));
                BufferedReader reader = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.UTF_8));

                writeLine("CAP REQ :twitch.tv/tags twitch.tv/commands");
                writeLine("PASS oauth:" + token);
                writeLine("NICK " + login);
                writeLine("JOIN #" + login);
                connected = true;
                notifyConnection(true);

                String line;
                while (!manualDisconnect && (line = reader.readLine()) != null) {
                    if (line.startsWith("PING")) {
                        String arg = line.length() > 5 ? line.substring(5).trim() : ":tmi.twitch.tv";
                        writeLine("PONG " + arg);
                    } else if (line.contains(" PRIVMSG ")) {
                        ChatStore.Message m = parsePrivmsg(line);
                        if (m != null) ChatStore.add(m);
                    } else if (line.contains(" USERNOTICE ")) {
                        // sub/resub/subgift highlights (fallback when
                        // EventSub scopes are missing; deduped vs EventSub).
                        handleUsernotice(line);
                    } else if (line.contains("NOTICE")
                            && (line.contains("Login authentication failed")
                                || line.contains("Improperly formatted auth"))) {
                        authFailed = true;
                        break;
                    }
                }
            } catch (Exception e) {
                if (!manualDisconnect && attempt == 1) {
                    notifyError("Twitch chat disconnected: " + safeMessage(e));
                }
            } finally {
                boolean was = connected;
                connected = false;
                closeChatSocket();
                if (was) notifyConnection(false);
            }

            if (manualDisconnect || attempt == 1) break;
            // One reconnect: refresh first if Twitch rejected the token.
            if (authFailed && !refreshAccessToken()) {
                notifyError("Twitch login expired. Please log in again.");
                break;
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                break;
            }
        }
        if (chatThread == Thread.currentThread()) chatThread = null;
    }

    private void writeLine(String line) throws IOException {
        synchronized (writeLock) {
            BufferedWriter w = chatWriter;
            if (w == null) throw new IOException("chat not connected");
            w.write(line);
            w.write("\r\n");
            w.flush();
        }
    }

    private void closeChatSocket() {
        SSLSocket s = chatSocket;
        chatSocket = null;
        chatWriter = null;
        if (s != null) {
            try { s.close(); } catch (IOException ignored) {}
        }
    }

    /**
     * Parse one IRC line into a ChatStore message, or null if it is not a
     * PRIVMSG. Handles the optional "@tags" prefix (color, display-name).
     * Package-private for testability.
     */
    static ChatStore.Message parsePrivmsg(String line) {
        String rest = line;
        Map<String, String> tags = new LinkedHashMap<>();
        if (rest.startsWith("@")) {
            int sp = rest.indexOf(' ');
            if (sp < 0) return null;
            for (String pair : rest.substring(1, sp).split(";")) {
                int eq = pair.indexOf('=');
                if (eq > 0) tags.put(pair.substring(0, eq), unescapeTag(pair.substring(eq + 1)));
            }
            rest = rest.substring(sp + 1);
        }
        // :nick!nick@nick.tmi.twitch.tv PRIVMSG #channel :text
        if (!rest.startsWith(":")) return null;
        int sp1 = rest.indexOf(' ');
        if (sp1 < 0) return null;
        String prefix = rest.substring(1, sp1);
        String nick = prefix;
        int bang = prefix.indexOf('!');
        if (bang > 0) nick = prefix.substring(0, bang);

        String after = rest.substring(sp1 + 1);
        if (!after.startsWith("PRIVMSG ")) return null;
        int colon = after.indexOf(" :");
        if (colon < 0) return null;
        String text = after.substring(colon + 2);

        String user = tags.get("display-name");
        if (user == null || user.isEmpty()) user = nick;
        String color = tags.get("color");
        if (color == null || color.isEmpty()) color = ChatStore.DEFAULT_COLOR;
        return new ChatStore.Message(PLATFORM, user, text, color, System.currentTimeMillis());
    }

    /** IRCv3 tag escaping: \s space, \: semicolon, \\ backslash, \r, \n. */
    private static String unescapeTag(String v) {
        StringBuilder out = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '\\' && i + 1 < v.length()) {
                char n = v.charAt(++i);
                switch (n) {
                    case 's': out.append(' '); break;
                    case ':': out.append(';'); break;
                    case 'r': out.append('\r'); break;
                    case 'n': out.append('\n'); break;
                    default: out.append(n); break;
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private void notifyConnection(final boolean nowConnected) {
        final List<Listener> targets;
        synchronized (listeners) {
            targets = new ArrayList<>(listeners);
        }
        main.post(() -> {
            for (Listener l : targets) {
                try { l.onConnectionChanged(nowConnected); } catch (Throwable ignored) {}
            }
        });
    }

    private void notifyError(final String message) {
        final List<Listener> targets;
        synchronized (listeners) {
            targets = new ArrayList<>(listeners);
        }
        main.post(() -> {
            for (Listener l : targets) {
                try { l.onError(message); } catch (Throwable ignored) {}
            }
        });
    }


    // ------------------------------------------- Follow/sub highlights
    // EventSub websocket (wss://eventsub.wss.twitch.tv/ws):
    // channel.follow v2 (moderator:read:followers) and
    // channel.subscribe (channel:read:subscriptions). Minimal RFC6455
    // client over SSLSocket (no libraries). If the token predates the
    // 0.16 scopes, subscription creation returns 403: log it, stop
    // retrying for a while, and rely on IRC USERNOTICE for subs
    // (follows then need a re-login). Highlights are deduped so the
    // same sub reported by both paths shows once.
    synchronized void startEventSub() {
        if (eventSubThread != null && eventSubThread.isAlive()) return;
        if (!isLoggedIn() || getUserId() == null) return;
        if (System.currentTimeMillis() - eventSubScopeMissingAt < 30 * 60_000L
                && eventSubScopeMissingAt > 0) return;
        Thread t = new Thread(this::runEventSub, "twitch-eventsub");
        t.setDaemon(true);
        eventSubThread = t;
        t.start();
    }
    void stopEventSub() {
        SSLSocket sock = eventSubSocket;
        eventSubSocket = null;
        if (sock != null) try { sock.close(); } catch (Exception ignored) {}
        Thread t = eventSubThread;
        if (t != null) t.interrupt();
    }
    boolean highlightOnce(String... keys) {
        long now = System.currentTimeMillis();
        synchronized (highlightSeen) {
            for (String k : keys) {
                Long at = highlightSeen.get(k);
                if (at != null && now - at < 60_000L) return false;
            }
            for (String k : keys) highlightSeen.put(k, now);
            if (highlightSeen.size() > 200)
                highlightSeen.entrySet().removeIf(e -> now - e.getValue() > 60_000L);
            return true;
        }
    }
    private void runEventSub() {
        String reconnectUrl = null;
        long backoff = 5000;
        while (!manualDisconnect) {
            boolean isReconnect = reconnectUrl != null;
            String url = isReconnect ? reconnectUrl
                    : "wss://eventsub.wss.twitch.tv/ws";
            reconnectUrl = null;
            try {
                java.net.URI uri = new java.net.URI(url);
                String host = uri.getHost();
                int port = uri.getPort() > 0 ? uri.getPort() : 443;
                String path = uri.getRawPath() == null || uri.getRawPath().isEmpty()
                        ? "/ws" : uri.getRawPath()
                        + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault()
                        .createSocket(host, port);
                socket.setSoTimeout(15000);
                eventSubSocket = socket;
                java.io.BufferedInputStream in =
                        new java.io.BufferedInputStream(socket.getInputStream());
                OutputStream out = socket.getOutputStream();
                byte[] keyBytes = new byte[16];
                new SecureRandom().nextBytes(keyBytes);
                String wsKey = Base64.encodeToString(keyBytes, Base64.NO_WRAP);
                String handshake = "GET " + path + " HTTP/1.1\r\n"
                        + "Host: " + host + "\r\n"
                        + "Upgrade: websocket\r\nConnection: Upgrade\r\n"
                        + "Sec-WebSocket-Key: " + wsKey + "\r\n"
                        + "Sec-WebSocket-Version: 13\r\n\r\n";
                out.write(handshake.getBytes(StandardCharsets.UTF_8));
                out.flush();
                String headers = readHttpHeaders(in);
                if (!headers.contains(" 101")) throw new IOException(
                        "EventSub websocket upgrade failed");
                long lastMsgAt = System.currentTimeMillis();
                long keepaliveMs = 30000;
                StringBuilder frag = null;
                while (!manualDisconnect) {
                    Object[] frame;
                    try {
                        frame = readWsFrame(in);
                    } catch (java.net.SocketTimeoutException te) {
                        if (System.currentTimeMillis() - lastMsgAt > keepaliveMs + 20000)
                            throw new IOException("EventSub keepalive timeout");
                        continue;
                    }
                    if (frame == null) break; // closed
                    lastMsgAt = System.currentTimeMillis();
                    int opcode = (Integer) frame[0];
                    byte[] payload = (byte[]) frame[1];
                    boolean fin = (Boolean) frame[2];
                    if (opcode == 9) { sendWsFrame(out, 10, payload); continue; }
                    if (opcode == 8) break;
                    if (opcode == 1 || opcode == 0) {
                        if (frag == null) frag = new StringBuilder();
                        frag.append(new String(payload, StandardCharsets.UTF_8));
                        if (!fin) continue;
                        String text = frag.toString(); frag = null;
                        JSONObject msg = parseJson(text);
                        if (msg == null) continue;
                        JSONObject meta = msg.optJSONObject("metadata");
                        JSONObject pay = msg.optJSONObject("payload");
                        String type = meta != null ? meta.optString("message_type") : "";
                        if ("session_welcome".equals(type)) {
                            backoff = 5000;
                            JSONObject session = pay != null
                                    ? pay.optJSONObject("session") : null;
                            if (session != null) {
                                keepaliveMs = Math.max(5000,
                                        session.optLong("keepalive_timeout_seconds", 30) * 1000);
                                // On session_reconnect the subscriptions
                                // carry over; only create on a fresh socket.
                                if (!isReconnect && !createEventSubSubscriptions(
                                        session.optString("id"))) {
                                    // Missing scopes: stop; IRC fallback.
                                    eventSubScopeMissingAt = System.currentTimeMillis();
                                    android.util.Log.w("OCBTwitch",
                                            "EventSub scopes missing, re-login needed; "
                                            + "IRC USERNOTICE fallback for subs");
                                    try { socket.close(); } catch (Exception ignored) {}
                                    if (eventSubThread == Thread.currentThread())
                                        eventSubThread = null;
                                    return;
                                }
                            }
                        } else if ("session_reconnect".equals(type)) {
                            JSONObject session = pay != null
                                    ? pay.optJSONObject("session") : null;
                            reconnectUrl = session != null
                                    ? session.optString("reconnect_url", null) : null;
                            break;
                        } else if ("notification".equals(type)) {
                            handleEventSubNotification(pay);
                        } else if ("revocation".equals(type)) {
                            android.util.Log.w("OCBTwitch", "EventSub subscription revoked");
                        }
                        // session_keepalive: lastMsgAt already updated
                    }
                }
            } catch (Exception e) {
                if (!manualDisconnect)
                    android.util.Log.w("OCBTwitch", "EventSub disconnected: "
                            + safeMessage(e));
            } finally {
                SSLSocket sock = eventSubSocket;
                eventSubSocket = null;
                if (sock != null) try { sock.close(); } catch (Exception ignored) {}
            }
            if (manualDisconnect) break;
            if (reconnectUrl == null) {
                try { Thread.sleep(backoff); } catch (InterruptedException e) { break; }
                backoff = Math.min(30000, backoff * 2);
            }
        }
        if (eventSubThread == Thread.currentThread()) eventSubThread = null;
    }
    /** Returns false only when scopes are missing (403 on both subs). */
    private boolean createEventSubSubscriptions(String sessionId) {
        String userId = getUserId();
        if (sessionId == null || sessionId.isEmpty() || userId == null) return true;
        int scopeErrors = 0, created = 0;
        String[][] subs = {
            {"channel.follow", "2"},
            {"channel.subscribe", "1"},
        };
        for (String[] sub : subs) {
            try {
                JSONObject condition = new JSONObject();
                condition.put("broadcaster_user_id", userId);
                if ("channel.follow".equals(sub[0]))
                    condition.put("moderator_user_id", userId);
                JSONObject transport = new JSONObject();
                transport.put("method", "websocket");
                transport.put("session_id", sessionId);
                JSONObject body = new JSONObject();
                body.put("type", sub[0]);
                body.put("version", sub[1]);
                body.put("condition", condition);
                body.put("transport", transport);
                helixRequest("POST", "/eventsub/subscriptions", body);
                created++;
            } catch (Exception e) {
                String m = safeMessage(e);
                if (m.contains("403") || m.contains(RELOGIN_MSG)) scopeErrors++;
                else if (m.contains("409")) created++; // already subscribed
                else android.util.Log.w("OCBTwitch",
                        "EventSub subscribe " + sub[0] + " failed: " + m);
            }
        }
        return created > 0 || scopeErrors == 0;
    }
    private void handleEventSubNotification(JSONObject pay) {
        try {
            if (pay == null) return;
            JSONObject sub = pay.optJSONObject("subscription");
            JSONObject event = pay.optJSONObject("event");
            if (sub == null || event == null) return;
            String type = sub.optString("type");
            String user = event.optString("user_name",
                    event.optString("user_login", "Someone"));
            String login = event.optString("user_login", user).toLowerCase();
            if ("channel.follow".equals(type)) {
                if (highlightOnce("follow:" + login))
                    ChatStore.addHighlighted(PLATFORM, user,
                            "followed the channel! 💜", "#9146FF", "follow");
            } else if ("channel.subscribe".equals(type)) {
                String tier = event.optString("tier", "1000");
                String tierName = "2000".equals(tier) ? "Tier 2"
                        : "3000".equals(tier) ? "Tier 3" : "Tier 1";
                boolean gift = event.optBoolean("is_gift", false);
                if (gift) {
                    if (highlightOnce("gift-recipient:" + login, "sub:" + login))
                        ChatStore.addHighlighted(PLATFORM, user,
                                "was gifted a " + tierName + " sub! 🎁",
                                "#9146FF", "sub");
                } else if (highlightOnce("sub:" + login)) {
                    ChatStore.addHighlighted(PLATFORM, user,
                            "subscribed (" + tierName + ")! ⭐",
                            "#9146FF", "sub");
                }
            }
        } catch (Exception e) {
            android.util.Log.w("OCBTwitch", "EventSub notification parse failed", e);
        }
    }
    private static String readHttpHeaders(java.io.BufferedInputStream in)
            throws IOException {
        StringBuilder sb = new StringBuilder();
        int matched = 0;
        byte[] end = {'\r', '\n', '\r', '\n'};
        int b;
        while ((b = in.read()) != -1) {
            sb.append((char) b);
            if (b == end[matched]) { if (++matched == 4) break; }
            else matched = b == '\r' ? 1 : 0;
            if (sb.length() > 16384) break;
        }
        return sb.toString();
    }
    /** One websocket frame: {opcode, payload, fin} or null on EOF. */
    private static Object[] readWsFrame(java.io.BufferedInputStream in)
            throws IOException {
        int b0 = in.read();
        if (b0 < 0) return null;
        int b1 = in.read();
        if (b1 < 0) return null;
        boolean fin = (b0 & 0x80) != 0;
        int opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        long len = b1 & 0x7F;
        if (len == 126) len = (readByte(in) << 8) | readByte(in);
        else if (len == 127) {
            len = 0;
            for (int i = 0; i < 8; i++) len = (len << 8) | readByte(in);
        }
        if (len > 1_000_000) throw new IOException("EventSub frame too large");
        byte[] mask = new byte[4];
        if (masked) readExact(in, mask);
        byte[] payload = new byte[(int) len];
        readExact(in, payload);
        if (masked) for (int i = 0; i < payload.length; i++)
            payload[i] = (byte) (payload[i] ^ mask[i % 4]);
        return new Object[]{opcode, payload, fin};
    }
    private static int readByte(java.io.BufferedInputStream in) throws IOException {
        int b = in.read();
        if (b < 0) throw new IOException("EventSub EOF");
        return b;
    }
    private static void readExact(java.io.BufferedInputStream in, byte[] buf)
            throws IOException {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) throw new IOException("EventSub EOF");
            off += n;
        }
    }
    private static void sendWsFrame(OutputStream out, int opcode, byte[] payload)
            throws IOException {
        byte[] mask = new byte[4];
        new SecureRandom().nextBytes(mask);
        java.io.ByteArrayOutputStream frame = new java.io.ByteArrayOutputStream();
        frame.write(0x80 | opcode);
        if (payload.length < 126) {
            frame.write(0x80 | payload.length);
        } else if (payload.length < 65536) {
            frame.write(0x80 | 126);
            frame.write((payload.length >> 8) & 0xFF);
            frame.write(payload.length & 0xFF);
        } else {
            frame.write(0x80 | 127);
            for (int i = 7; i >= 0; i--)
                frame.write((int) ((payload.length >> (8 * i)) & 0xFF));
        }
        frame.write(mask);
        for (int i = 0; i < payload.length; i++)
            frame.write(payload[i] ^ mask[i % 4]);
        synchronized (out) {
            out.write(frame.toByteArray());
            out.flush();
        }
    }
    /** IRC USERNOTICE sub/resub/subgift -> highlighted chat (deduped). */
    private void handleUsernotice(String line) {
        try {
            Map<String, String> tags = new LinkedHashMap<>();
            String rest = line;
            if (rest.startsWith("@")) {
                int sp = rest.indexOf(' ');
                if (sp < 0) return;
                for (String pair : rest.substring(1, sp).split(";")) {
                    int eq = pair.indexOf('=');
                    if (eq > 0) tags.put(pair.substring(0, eq),
                            unescapeTag(pair.substring(eq + 1)));
                }
                rest = rest.substring(sp + 1);
            }
            String msgId = tags.getOrDefault("msg-id", "");
            String user = tags.getOrDefault("display-name", "Someone");
            String login = tags.getOrDefault("login", user).toLowerCase();
            String userMsg = "";
            int colon = rest.indexOf(" :");
            if (colon >= 0) userMsg = rest.substring(colon + 2).trim();
            String text = null, kind = "sub";
            String[] keys = null;
            switch (msgId) {
                case "sub": {
                    String months = tags.getOrDefault("msg-param-cumulative-months", "");
                    text = "subscribed!" + (months.isEmpty() || "1".equals(months)
                            ? "" : " (" + months + " months)") + " ⭐";
                    keys = new String[]{"sub:" + login};
                    break;
                }
                case "resub": {
                    String months = tags.getOrDefault("msg-param-cumulative-months", "");
                    text = "resubscribed" + (months.isEmpty() ? ""
                            : " for " + months + " months") + "! ⭐"
                            + (userMsg.isEmpty() ? "" : " " + userMsg);
                    keys = new String[]{"resub:" + login + ":" + months};
                    break;
                }
                case "subgift": {
                    String recipient = tags.getOrDefault(
                            "msg-param-recipient-display-name", "someone");
                    String recipientLogin = tags.getOrDefault(
                            "msg-param-recipient-user-name", recipient).toLowerCase();
                    text = "gifted a sub to " + recipient + "! 🎁";
                    kind = "gift";
                    keys = new String[]{"gift-recipient:" + recipientLogin,
                            "gift:" + login + ":" + recipientLogin};
                    break;
                }
                case "submysterygift": {
                    String count = tags.getOrDefault("msg-param-mass-gift-count", "");
                    text = "gifted " + (count.isEmpty() ? "some" : count)
                            + " subs to the community! 🎁";
                    kind = "gift";
                    keys = new String[]{"mysterygift:" + login + ":" + count};
                    break;
                }
                default:
                    return;
            }
            if (text != null && highlightOnce(keys))
                ChatStore.addHighlighted(PLATFORM, user, text, "#9146FF", kind);
        } catch (Exception e) {
            android.util.Log.w("OCBTwitch", "USERNOTICE parse failed", e);
        }
    }

    // ------------------------------------------------------- Token encryption

    private void storeTokens(String newAccess, String newRefresh) {
        synchronized (tokenLock) {
            accessToken = newAccess;
            if (newRefresh != null && !newRefresh.isEmpty()) refreshToken = newRefresh;
            SharedPreferences.Editor e = prefs.edit();
            e.putString(k(KEY_ACCESS), encrypt(accessToken));
            if (refreshToken != null) e.putString(k(KEY_REFRESH), encrypt(refreshToken));
            e.apply();
        }
    }

    private SecretKey tokenKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEYSTORE_ALIAS)) {
            return (SecretKey) ks.getKey(KEYSTORE_ALIAS, null);
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }

    /** AES-GCM encrypt; stored form is Base64(12-byte IV || ciphertext). */
    private String encrypt(String plain) {
        if (plain == null) return null;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, tokenKey());
            byte[] iv = cipher.getIV();
            byte[] ct = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] packed = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(ct, 0, packed, iv.length, ct.length);
            return Base64.encodeToString(packed, Base64.NO_WRAP);
        } catch (Exception e) {
            return null; // Never fall back to storing a token in plain text.
        }
    }

    private String decrypt(String stored) {
        if (stored == null) return null;
        try {
            byte[] packed = Base64.decode(stored, Base64.NO_WRAP);
            if (packed.length <= 12) return null;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, tokenKey(),
                    new GCMParameterSpec(128, packed, 0, 12));
            byte[] plain = cipher.doFinal(packed, 12, packed.length - 12);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------- HTTP

    private static final class HttpResult {
        final int status;
        final String body;
        HttpResult(int status, String body) {
            this.status = status;
            this.body = body == null ? "" : body;
        }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "OrangeCatBroadcaster");
        c.setRequestProperty("Accept", "application/json");
        return c;
    }

    private static HttpResult httpPostForm(String url, Map<String, String> form)
            throws IOException {
        StringBuilder body = new StringBuilder();
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (body.length() > 0) body.append('&');
            body.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                    .append('=')
                    .append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        HttpURLConnection c = open(url);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        c.setFixedLengthStreamingMode(bytes.length);
        try {
            try (OutputStream os = c.getOutputStream()) {
                os.write(bytes);
            }
            return readResult(c);
        } catch (IOException e) {
            c.disconnect();
            throw e;
        }
    }

    private static HttpResult readResult(HttpURLConnection c) throws IOException {
        int status = c.getResponseCode();
        InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
        String body = "";
        if (in != null) {
            try (InputStream stream = in) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = stream.read(buf)) != -1) out.write(buf, 0, n);
                body = out.toString("UTF-8");
            }
        }
        c.disconnect();
        return new HttpResult(status, body);
    }

    private static JSONObject parseJson(String body) {
        try {
            return body == null || body.isEmpty() ? null : new JSONObject(body);
        } catch (Exception e) {
            return null;
        }
    }

    /** Exception text for UI/errors; never contains tokens or the stream key. */
    private static String safeMessage(Exception e) {
        if (e instanceof UnknownHostException) {
            return "could not reach Twitch (DNS lookup for id.twitch.tv failed). "
                    + "Check Wi-Fi/data, VPN or Private DNS, then try sign-in again.";
        }
        String m = e.getMessage();
        return m == null || m.isEmpty() ? e.getClass().getSimpleName() : m;
    }
}
