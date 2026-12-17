package com.orangecat.broadcaster.test;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.*;

// YouTube Data API v3: OAuth2 PKCE public client (no secret in APK).
// Google Cloud project orange-cat-broadcaster, Android OAuth client
// (package + SHA-1) with custom URI scheme enabled; Client ID baked in
// as default below, overridable in Connection > YouTube setup dialog.
// Auth platform External/Testing; test users caturteer.toku@gmail.com
// and caturteer@gmail.com.
// Scope: youtube (live broadcasts/streams + live chat read/send).
// Multiple channels: 1 channel = 1 account entry. Same Google login may be
// added repeatedly; prompt=select_account consent lets Cat pick the Google
// account / brand channel at sign-in each time (the OAuth token is bound to
// the channel chosen there). channels?mine=true normally returns only that
// one channel; managedByMe is content-partner-only (tried best-effort).
// If several are returned, Cat picks in-app and channelId/title are stored.
public class YouTubeClient {
    public static final String SCOPE="https://www.googleapis.com/auth/youtube";
    // Redirect MUST be the reversed client ID scheme for a Google
    // Android OAuth client: client 7298...-mm9p....apps.googleusercontent.com
    // -> com.googleusercontent.apps.7298...-mm9p...:/oauth2redirect
    // (single slash, path only, no host). 0.10 used
    // com.orangecat.broadcaster.test:/oauth2redirect with a manifest
    // host="oauth2redirect" filter, which never matches a path-only
    // URI, so consent landed on google.com and nothing was added.
    public static String redirectUri(String clientId){
        String id=clientId==null?"":clientId.trim();
        String suffix=".apps.googleusercontent.com";
        if(id.endsWith(suffix))
            return "com.googleusercontent.apps."
                +id.substring(0,id.length()-suffix.length())+":/oauth2redirect";
        return "com.orangecat.broadcaster.test:/oauth2redirect";
    }
    public static final String DEFAULT_CLIENT_ID="7298734871-mm9p7rhj0bc5j801oa3d5o3en8vuo3o6.apps.googleusercontent.com";
    public static final String SHA1="4A:8A:DF:8D:98:D0:6E:3D:07:F1:9F:4C:B0:68:8E:66:1E:BA:69:FF";
    static final String API="https://www.googleapis.com/youtube/v3";
    static final Map<String,YouTubeClient> INSTANCES=new HashMap<>();
    public static synchronized YouTubeClient get(Context c,String accountId){
        YouTubeClient y=INSTANCES.get(accountId);
        if(y==null){ y=new YouTubeClient(c,accountId); INSTANCES.put(accountId,y); }
        return y;
    }
    final Context ctx; final SharedPreferences prefs; final String accountId;
    final Handler main=new Handler(Looper.getMainLooper());
    volatile boolean polling; volatile int pollGen;
    volatile String liveChatId, broadcastId;
    // Chat message ids already shown (poll rediscovery must not repeat
    // messages/highlights). Bounded.
    final java.util.LinkedHashSet<String> seenChatIds=new java.util.LinkedHashSet<>();
    String accessToken, refreshToken; long tokenExpiry;
    YouTubeClient(Context c,String id){
        ctx=c.getApplicationContext(); accountId=id;
        prefs=ctx.getSharedPreferences("broadcaster",Context.MODE_PRIVATE);
        accessToken=decrypt(prefs.getString(key("access"),null));
        refreshToken=decrypt(prefs.getString(key("refresh"),null));
        tokenExpiry=prefs.getLong(key("expiry"),0);
    }
    String key(String k){ return "yt_"+accountId+"_"+k; }
    public String clientId(){ String o=prefs.getString("yt_client_id","").trim();
        return o.isEmpty()?DEFAULT_CLIENT_ID:o; }
    public boolean isLoggedIn(){ return refreshToken!=null||accessToken!=null; }
    public boolean isReadOnly(){
        JSONObject a=Accounts.byId(ctx,accountId);
        return a!=null&&a.optBoolean("readOnly",false);
    }
    public interface Callback{ void ok(String msg); void err(String msg); }

    // ---- OAuth PKCE ----
    public Intent authIntent() throws Exception{
        String cid=clientId().trim();
        if(cid.isEmpty()) throw new Exception("no client ID");
        byte[] rnd=new byte[48]; new SecureRandom().nextBytes(rnd);
        String verifier=Base64.encodeToString(rnd,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
        byte[] digest=MessageDigest.getInstance("SHA-256")
            .digest(verifier.getBytes(StandardCharsets.US_ASCII));
        String challenge=Base64.encodeToString(digest,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
        String state=String.valueOf(System.nanoTime());
        String redirect=redirectUri(cid);
        prefs.edit().putString(key("verifier"),verifier)
            .putString(key("state"),state)
            .putString(key("redirect"),redirect)
            .putString("yt_pending_account",accountId).apply();
        String url="https://accounts.google.com/o/oauth2/v2/auth"
            +"?client_id="+enc(cid)+"&redirect_uri="+enc(redirect)
            +"&response_type=code&scope="+enc(SCOPE)
            +"&code_challenge="+enc(challenge)+"&code_challenge_method=S256"
            +"&access_type=offline&prompt="+enc("select_account consent")+"&state="+enc(state);
        return new Intent(Intent.ACTION_VIEW,Uri.parse(url));
    }
    public interface ChannelPicker{ void pick(String channelId,String title); }
    public interface AuthCallback{
        void ok(String msg);
        void choose(java.util.List<String[]> channels,ChannelPicker picker);
        void err(String msg);
    }
    public void handleRedirect(Uri uri,AuthCallback cb){
        new Thread(()->{
            try{
                String wantState=prefs.getString(key("state"),null);
                String gotState=uri.getQueryParameter("state");
                if(wantState!=null&&gotState!=null&&!wantState.equals(gotState))
                    throw new Exception("sign-in state mismatch, try again");
                String code=uri.getQueryParameter("code");
                String err=uri.getQueryParameter("error");
                if(err!=null) throw new Exception(err);
                if(code==null) throw new Exception("no code returned");
                Map<String,String> f=new LinkedHashMap<>();
                f.put("client_id",clientId().trim());
                f.put("code",code);
                f.put("code_verifier",prefs.getString(key("verifier"),""));
                String stored=prefs.getString(key("redirect"),null);
                f.put("redirect_uri",stored!=null?stored:redirectUri(clientId()));
                f.put("grant_type","authorization_code");
                storeTokens(postForm("https://oauth2.googleapis.com/token",f));
                // Channels for this login: mine, plus managed (partner-only,
                // best-effort). Dedupe by channelId.
                LinkedHashMap<String,String> chans=new LinkedHashMap<>();
                for(int attempt=0;attempt<4&&chans.isEmpty();attempt++){
                    try{ collectChannels("/channels?part=snippet&mine=true&maxResults=50",chans); }
                    catch(Exception e){ if(attempt==3) throw e; }
                    if(chans.isEmpty()) Thread.sleep(1200);
                }
                try{ collectChannels("/channels?part=snippet&managedByMe=true&maxResults=50",chans); }
                catch(Exception ignored){ /* not a content partner: expected */ }
                if(chans.isEmpty()) chans.put("","YouTube channel");
                java.util.List<String[]> list=new ArrayList<>();
                for(Map.Entry<String,String> e:chans.entrySet())
                    list.add(new String[]{e.getKey(),e.getValue()});
                if(list.size()==1){
                    String msg=saveChannel(list.get(0)[0],list.get(0)[1]);
                    main.post(()->cb.ok(msg));
                }else{
                    main.post(()->cb.choose(list,(channelId,title)->{
                        if(channelId==null){ // cancelled pick: drop half-added entry
                            logout(); Accounts.remove(ctx,accountId);
                            cb.ok("YouTube add cancelled");
                            return;
                        }
                        new Thread(()->{
                            String msg=saveChannel(channelId,title);
                            main.post(()->cb.ok(msg));
                        },"yt-pick").start();
                    }));
                }
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-auth").start();
    }
    void collectChannels(String path,LinkedHashMap<String,String> out) throws Exception{
        JSONArray items=apiGet(path).optJSONArray("items");
        if(items==null) return;
        for(int i=0;i<items.length();i++){
            JSONObject it=items.optJSONObject(i); if(it==null) continue;
            String id=it.optString("id");
            JSONObject sn=it.optJSONObject("snippet");
            String title=sn!=null?sn.optString("title","YouTube"):"YouTube";
            if(!id.isEmpty()&&!out.containsKey(id)) out.put(id,title);
        }
    }
    // Store chosen channel on this account entry. 1 channel = 1 entry:
    // if another entry already has this channelId, drop this duplicate.
    String saveChannel(String channelId,String title){
      synchronized(Accounts.class){
        try{
            if(channelId!=null&&!channelId.isEmpty()){
                for(JSONObject o:Accounts.list(ctx,"YouTube")){
                    if(!accountId.equals(o.optString("id"))
                        &&channelId.equals(o.optString("channelId"))){
                        logout(); Accounts.remove(ctx,accountId);
                        return title+" already added";
                    }
                }
            }
            JSONObject a=Accounts.byId(ctx,accountId);
            if(a==null){ a=new JSONObject(); a.put("id",accountId); a.put("platform","YouTube"); }
            a.put("name",title); a.put("login",title);
            a.put("channelId",channelId==null?"":channelId);
            a.put("readOnly",false);
            if(!a.has("outputOn")) a.put("outputOn",true);
            if(!a.has("chatOn")) a.put("chatOn",true);
            Accounts.upsert(ctx,a);
            liveChatId=null; broadcastId=null;
            connectChat();
            return title;
        }catch(Exception e){ return title; }
      }
    }
    // Auto-load: fetch this entry's channel title/id (fixes entries saved
    // as plain "YouTube" with no channel) and dedupe same channel.
    public void refreshChannel(Callback cb){
        if(isReadOnly()||!isLoggedIn()){ if(cb!=null) main.post(()->cb.ok("")); return; }
        new Thread(()->{
            try{
                LinkedHashMap<String,String> chans=new LinkedHashMap<>();
                collectChannels("/channels?part=snippet&mine=true&maxResults=50",chans);
                if(chans.isEmpty()) throw new Exception("no channel returned");
                Map.Entry<String,String> e=chans.entrySet().iterator().next();
                String msg=saveChannel(e.getKey(),e.getValue());
                if(cb!=null) main.post(()->cb.ok(msg));
            }catch(Exception e){ if(cb!=null) main.post(()->cb.err(msg(e))); }
        },"yt-refresh").start();
    }
    public boolean needsChannelRefresh(){
        JSONObject a=Accounts.byId(ctx,accountId);
        return a!=null&&!a.optBoolean("readOnly")&&isLoggedIn()
            &&(a.optString("channelId").isEmpty()
               ||a.optString("name").equals("YouTube")
               ||a.optString("name").equals("YouTube channel"));
    }
    public String chosenChannelId(){
        JSONObject a=Accounts.byId(ctx,accountId);
        return a!=null?a.optString("channelId",""):"";
    }
    // Prefer items belonging to the chosen channel; if a chosen channel is
    // set and none match, return null rather than using the wrong channel.
    JSONObject pickForChannel(JSONArray items){
        if(items==null||items.length()==0) return null;
        String want=chosenChannelId();
        if(want==null||want.isEmpty()) return items.optJSONObject(0);
        boolean anyChannelField=false;
        for(int i=0;i<items.length();i++){
            JSONObject it=items.optJSONObject(i); if(it==null) continue;
            JSONObject sn=it.optJSONObject("snippet");
            String cid=sn!=null?sn.optString("channelId",""):"";
            if(!cid.isEmpty()) anyChannelField=true;
            if(want.equals(cid)) return it;
        }
        return anyChannelField?null:items.optJSONObject(0);
    }
    void storeTokens(JSONObject tok){
        accessToken=tok.optString("access_token",accessToken);
        String r=tok.optString("refresh_token","");
        if(!r.isEmpty()) refreshToken=r;
        tokenExpiry=System.currentTimeMillis()+tok.optLong("expires_in",3600)*1000;
        prefs.edit().putString(key("access"),encrypt(accessToken))
            .putString(key("refresh"),encrypt(refreshToken))
            .putLong(key("expiry"),tokenExpiry).apply();
    }
    String token() throws Exception{
        if(accessToken!=null&&System.currentTimeMillis()<tokenExpiry-60000) return accessToken;
        if(refreshToken==null) throw new Exception("not signed in to YouTube");
        Map<String,String> f=new LinkedHashMap<>();
        f.put("client_id",clientId().trim());
        f.put("refresh_token",refreshToken);
        f.put("grant_type","refresh_token");
        storeTokens(postForm("https://oauth2.googleapis.com/token",f));
        return accessToken;
    }
    public void logout(){
        disconnectChat(); accessToken=null; refreshToken=null;
        prefs.edit().remove(key("access")).remove(key("refresh")).remove(key("expiry")).apply();
    }

    // ---- Live chat ----
    // YouTube chat capture/send ONLY while streaming (Cat 2026-12-16).
    // Twitch chat is always-on; YouTube stays listed but inactive
    // otherwise (also saves API quota when not live).
    public void connectChat(){
        if(!Engine.streaming) return;
        if(polling) return;
        if(isReadOnly()){
            // Read-only: needs API key + liveChatId saved on account.
            JSONObject a=Accounts.byId(ctx,accountId);
            if(a!=null) liveChatId=a.optString("liveChatId",null);
            if(liveChatId==null||liveChatId.isEmpty()) return;
        }else if(!isLoggedIn()) return;
        polling=true;
        final int gen=++pollGen;
        new Thread(()->pollLoop(gen),"yt-chat-"+accountId).start();
    }
    public void disconnectChat(){
        polling=false; pollGen++;
        liveChatId=null; broadcastId=null;
    }
    public boolean isChatActive(){ return polling&&Engine.streaming; }
    void pollLoop(int gen){
        String pageToken=null; long interval=5000;
        while(polling&&gen==pollGen&&Engine.streaming){
            try{
                if(liveChatId==null||liveChatId.isEmpty()){
                    findLiveChat();
                    if(liveChatId==null){ sleep(30000); continue; }
                }
                String path="/liveChat/messages?liveChatId="+enc(liveChatId)
                    +"&part=id,snippet,authorDetails&maxResults=200"
                    +(pageToken!=null?"&pageToken="+enc(pageToken):"");
                JSONObject r=isReadOnly()?apiGetKey(path):apiGet(path);
                pageToken=r.optString("nextPageToken",pageToken);
                interval=Math.max(2000,r.optLong("pollingIntervalMillis",5000));
                JSONArray items=r.optJSONArray("items");
                if(items!=null) for(int i=0;i<items.length();i++){
                    JSONObject it=items.optJSONObject(i); if(it==null) continue;
                    String msgId=it.optString("id","");
                    synchronized(seenChatIds){
                        if(!msgId.isEmpty()){
                            if(seenChatIds.contains(msgId)) continue;
                            seenChatIds.add(msgId);
                            while(seenChatIds.size()>1000){
                                java.util.Iterator<String> itr=seenChatIds.iterator();
                                itr.next(); itr.remove();
                            }
                        }
                    }
                    JSONObject sn=it.optJSONObject("snippet");
                    JSONObject au=it.optJSONObject("authorDetails");
                    if(sn==null) continue;
                    String user=au!=null?au.optString("displayName","YouTube"):"YouTube";
                    String type=sn.optString("type","textMessageEvent");
                    // Highlighted member/superchat events (0.16). NOTE:
                    // the YouTube API has NO plain new-subscriber event,
                    // so ordinary subscribes cannot be highlighted.
                    String hlText=null, hlKind="";
                    JSONObject d;
                    switch(type){
                        case "newSponsorEvent":
                            d=sn.optJSONObject("newSponsorDetails");
                            hlText=(d!=null&&d.optBoolean("isUpgrade")
                                ?"upgraded their membership":"became a member")
                                +(d!=null&&!d.optString("memberLevelName").isEmpty()
                                    ?" ("+d.optString("memberLevelName")+")":"")+" ⭐";
                            hlKind="member"; break;
                        case "memberMilestoneChatEvent":
                            d=sn.optJSONObject("memberMilestoneChatDetails");
                            hlText="member milestone"
                                +(d!=null&&d.optInt("memberMonth",0)>0
                                    ?" — "+d.optInt("memberMonth")+" months":"")
                                +(d!=null&&!d.optString("memberLevelName").isEmpty()
                                    ?" ("+d.optString("memberLevelName")+")":"")+" ⭐"
                                +(d!=null&&!d.optString("userComment").isEmpty()
                                    ?" "+d.optString("userComment"):"");
                            hlKind="member"; break;
                        case "membershipGiftingEvent":
                            d=sn.optJSONObject("membershipGiftingDetails");
                            hlText="gifted "
                                +(d!=null?d.optInt("giftMembershipsCount",1):1)
                                +" membership(s)"
                                +(d!=null&&!d.optString("giftMembershipsLevelName").isEmpty()
                                    ?" ("+d.optString("giftMembershipsLevelName")+")":"")+" 🎁";
                            hlKind="gift"; break;
                        case "superChatEvent":
                            d=sn.optJSONObject("superChatDetails");
                            hlText="Super Chat "
                                +(d!=null?d.optString("amountDisplayString",""):"")
                                +(d!=null&&!d.optString("userComment").isEmpty()
                                    ?": "+d.optString("userComment"):"")+" 💰";
                            hlKind="superchat"; break;
                        case "superStickerEvent":
                            d=sn.optJSONObject("superStickerDetails");
                            hlText="Super Sticker "
                                +(d!=null?d.optString("amountDisplayString",""):"")+" 💰";
                            hlKind="superchat"; break;
                        default: break;
                    }
                    if(hlText!=null){
                        ChatStore.addHighlighted("YouTube",user,hlText,"#FF6666",hlKind);
                        continue;
                    }
                    String text=sn.optString("displayMessage","");
                    if(text.isEmpty()) continue;
                    ChatStore.add("YouTube",user,text,"#FF6666");
                }
                sleep(interval);
            }catch(Exception e){
                // Chat ended / not live: rediscover later.
                liveChatId=null; pageToken=null; sleep(30000);
            }
        }
        if(gen==pollGen) polling=false;
    }
    void findLiveChat() throws Exception{
        JSONObject r=apiGet("/liveBroadcasts?part=id,snippet,status&broadcastStatus=active&broadcastType=all");
        JSONArray items=r.optJSONArray("items");
        JSONObject b=pickForChannel(items);
        if(b!=null){
            broadcastId=b.optString("id");
            JSONObject sn=b.optJSONObject("snippet");
            if(sn!=null) liveChatId=sn.optString("liveChatId",null);
        }
    }
    public void sendMessage(String text,Callback cb){
        if(!Engine.streaming){
            // Skipped silently by callers when not streaming; never crash.
            if(cb!=null) main.post(()->cb.err("YouTube chat only when streaming"));
            return;
        }
        new Thread(()->{
            try{
                if(isReadOnly()) throw new Exception("read-only");
                if(liveChatId==null) findLiveChat();
                if(liveChatId==null) throw new Exception("no active YouTube live chat (go live first)");
                JSONObject body=new JSONObject();
                JSONObject sn=new JSONObject();
                sn.put("liveChatId",liveChatId); sn.put("type","textMessageEvent");
                JSONObject td=new JSONObject(); td.put("messageText",text);
                sn.put("textMessageDetails",td); body.put("snippet",sn);
                apiPost("/liveChat/messages?part=snippet",body);
                JSONObject a=Accounts.byId(ctx,accountId);
                ChatStore.add("YouTube",a!=null?a.optString("name","You"):"You",text,"#FF6666");
                if(cb!=null) main.post(()->cb.ok("sent"));
            }catch(Throwable e){
                android.util.Log.e("OCBYouTube","chat send failed",e);
                if(cb!=null) main.post(()->cb.err(
                    e instanceof Exception?msg((Exception)e):"YouTube send failed"));
            }
        },"yt-send").start();
    }

    // ---- Existing YouTube stream keys (liveStreams) ----
    // Titles/ingestion address only: the streamName (key) is never
    // exposed to the UI, stored, or logged; it is fetched fresh inside
    // prepareStream at stream time and used only in the RTMP URL.
    public static class YtStream{
        public String id="",title="",ingestionAddress="";
        public String resolution="",frameRate="",ingestionType="",status="";
    }
    public interface StreamsCallback{
        void ok(java.util.List<YtStream> streams); void err(String m);
    }
    public void fetchStreams(StreamsCallback cb){
        new Thread(()->{
            try{
                if(isReadOnly()||!isLoggedIn())
                    throw new Exception("YouTube not signed in");
                java.util.List<YtStream> out=listStreams();
                main.post(()->cb.ok(out));
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-streams").start();
    }
    // liveStreams.list mine=true: this channel's existing stream keys
    // (e.g. Base Stream / Default stream key / Vertical Stream).
    java.util.List<YtStream> listStreams() throws Exception{
        JSONObject r=apiGet("/liveStreams?part=id,snippet,cdn,status&mine=true&maxResults=50");
        JSONArray items=r.optJSONArray("items");
        java.util.List<YtStream> out=new ArrayList<>();
        if(items==null) return out;
        String want=chosenChannelId();
        boolean anyMatch=false;
        if(want!=null&&!want.isEmpty()){
            for(int i=0;i<items.length();i++){
                JSONObject it=items.optJSONObject(i); if(it==null) continue;
                JSONObject sn=it.optJSONObject("snippet");
                if(sn!=null&&want.equals(sn.optString("channelId",""))){ anyMatch=true; break; }
            }
        }
        for(int i=0;i<items.length();i++){
            JSONObject it=items.optJSONObject(i); if(it==null) continue;
            JSONObject sn=it.optJSONObject("snippet");
            if(anyMatch&&(sn==null||!want.equals(sn.optString("channelId","")))) continue;
            YtStream ys=new YtStream();
            ys.id=it.optString("id");
            if(ys.id.isEmpty()) continue;
            ys.title=sn!=null?sn.optString("title",""):"";
            if(ys.title.isEmpty()) ys.title="YouTube stream";
            JSONObject cdn=it.optJSONObject("cdn");
            if(cdn!=null){
                ys.resolution=cdn.optString("resolution","");
                ys.frameRate=cdn.optString("frameRate","");
                ys.ingestionType=cdn.optString("ingestionType","");
                JSONObject info=cdn.optJSONObject("ingestionInfo");
                if(info!=null) ys.ingestionAddress=info.optString("ingestionAddress","");
                // Deliberately NOT reading streamName here.
            }
            JSONObject st=it.optJSONObject("status");
            if(st!=null) ys.status=st.optString("streamStatus","");
            out.add(ys);
        }
        return out;
    }
    // Chosen existing stream for this channel, stored as
    // rtmpOutputId="yt:<liveStreamId>" ("" = automatic, "none" = chat
    // only, otherwise a Custom RTMP account id).
    public String chosenStreamId(){
        JSONObject a=Accounts.byId(ctx,accountId);
        String v=a!=null?a.optString("rtmpOutputId",""):"";
        return v.startsWith("yt:")?v.substring(3):"";
    }

    // ---- Broadcast setup from Stream Outputs (+) (0.16) ----
    public static class BroadcastInfo{
        public String id="",title="",description="",categoryId="";
        public String privacy="public",scheduledStartTime="",lifeCycleStatus="";
        public boolean madeForKids=false;
    }
    public static class PlaylistInfo{ public String id="",title=""; }
    public static class YtCategory{ public String id="",title=""; }
    public interface BroadcastsCallback{
        void ok(java.util.List<BroadcastInfo> list); void err(String m); }
    public interface PlaylistsCallback{
        void ok(java.util.List<PlaylistInfo> list); void err(String m); }
    public interface CategoriesCallback{
        void ok(java.util.List<YtCategory> list); void err(String m); }
    public static class BroadcastOptions{
        public String title="",description="",categoryId="",privacy="public";
        public boolean madeForKids=false;
        public long scheduledStartMs=0; // 0 = go now
        public byte[] thumbnailJpeg=null;
        public java.util.List<String> playlistIds=new ArrayList<>();
    }
    static String isoUtc(long ms){
        java.text.SimpleDateFormat f=new java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new Date(ms));
    }
    // Recent broadcasts to reuse settings from: mine + completed,
    // deduped, newest first. Category/privacy/madeForKids enriched via
    // videos.list (liveBroadcast snippet has no categoryId).
    public void fetchRecentBroadcasts(BroadcastsCallback cb){
        new Thread(()->{
            try{
                if(isReadOnly()||!isLoggedIn())
                    throw new Exception("YouTube not signed in");
                LinkedHashMap<String,BroadcastInfo> map=new LinkedHashMap<>();
                String wantCh=chosenChannelId();
                for(String path:new String[]{
                        "/liveBroadcasts?part=id,snippet,status,contentDetails&mine=true&maxResults=25",
                        "/liveBroadcasts?part=id,snippet,status,contentDetails&broadcastStatus=completed&broadcastType=all&maxResults=25"}){
                    try{
                        JSONArray items=apiGet(path).optJSONArray("items");
                        if(items==null) continue;
                        for(int i=0;i<items.length();i++){
                            JSONObject it=items.optJSONObject(i); if(it==null) continue;
                            String id=it.optString("id");
                            if(id.isEmpty()||map.containsKey(id)) continue;
                            JSONObject sn=it.optJSONObject("snippet");
                            String cid=sn!=null?sn.optString("channelId",""):"";
                            if(!wantCh.isEmpty()&&!cid.isEmpty()&&!wantCh.equals(cid))
                                continue;
                            BroadcastInfo b=new BroadcastInfo();
                            b.id=id;
                            if(sn!=null){
                                b.title=sn.optString("title","");
                                b.description=sn.optString("description","");
                                b.scheduledStartTime=sn.optString("scheduledStartTime","");
                                b.categoryId=sn.optString("categoryId","");
                            }
                            JSONObject st=it.optJSONObject("status");
                            if(st!=null){
                                b.privacy=st.optString("privacyStatus","public");
                                b.madeForKids=st.optBoolean("selfDeclaredMadeForKids",false);
                                b.lifeCycleStatus=st.optString("lifeCycleStatus","");
                            }
                            map.put(id,b);
                        }
                    }catch(Exception e){
                        if(map.isEmpty()&&path.contains("mine=true")) throw e;
                    }
                }
                // Enrich category etc. from the video resource.
                if(!map.isEmpty()){
                    try{
                        StringBuilder ids=new StringBuilder();
                        for(String id:map.keySet()){
                            if(ids.length()>0) ids.append(',');
                            ids.append(id);
                            if(ids.length()>800) break;
                        }
                        JSONArray vids=apiGet("/videos?part=snippet,status&id="
                            +enc(ids.toString())).optJSONArray("items");
                        if(vids!=null) for(int i=0;i<vids.length();i++){
                            JSONObject v=vids.optJSONObject(i); if(v==null) continue;
                            BroadcastInfo b=map.get(v.optString("id"));
                            if(b==null) continue;
                            JSONObject sn=v.optJSONObject("snippet");
                            if(sn!=null&&!sn.optString("categoryId").isEmpty())
                                b.categoryId=sn.optString("categoryId");
                            JSONObject st=v.optJSONObject("status");
                            if(st!=null){
                                if(!st.optString("privacyStatus").isEmpty())
                                    b.privacy=st.optString("privacyStatus");
                                if(st.has("selfDeclaredMadeForKids"))
                                    b.madeForKids=st.optBoolean("selfDeclaredMadeForKids");
                                else if(st.has("madeForKids"))
                                    b.madeForKids=st.optBoolean("madeForKids");
                            }
                        }
                    }catch(Exception ignored){ /* reuse still works without */ }
                }
                java.util.List<BroadcastInfo> out=new ArrayList<>(map.values());
                out.sort((a,b)->b.scheduledStartTime.compareTo(a.scheduledStartTime));
                main.post(()->cb.ok(out));
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-broadcasts").start();
    }
    public void fetchPlaylists(PlaylistsCallback cb){
        new Thread(()->{
            try{
                if(isReadOnly()||!isLoggedIn())
                    throw new Exception("YouTube not signed in");
                JSONArray items=apiGet(
                    "/playlists?part=id,snippet&mine=true&maxResults=50")
                    .optJSONArray("items");
                java.util.List<PlaylistInfo> out=new ArrayList<>();
                String wantCh=chosenChannelId();
                if(items!=null) for(int i=0;i<items.length();i++){
                    JSONObject it=items.optJSONObject(i); if(it==null) continue;
                    JSONObject sn=it.optJSONObject("snippet");
                    String cid=sn!=null?sn.optString("channelId",""):"";
                    if(!wantCh.isEmpty()&&!cid.isEmpty()&&!wantCh.equals(cid))
                        continue;
                    PlaylistInfo pl=new PlaylistInfo();
                    pl.id=it.optString("id");
                    pl.title=sn!=null?sn.optString("title","Playlist"):"Playlist";
                    if(!pl.id.isEmpty()) out.add(pl);
                }
                main.post(()->cb.ok(out));
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-playlists").start();
    }
    public void fetchCategories(CategoriesCallback cb){
        new Thread(()->{
            try{
                JSONArray items=apiGet(
                    "/videoCategories?part=id,snippet&regionCode=SG")
                    .optJSONArray("items");
                java.util.List<YtCategory> out=new ArrayList<>();
                if(items!=null) for(int i=0;i<items.length();i++){
                    JSONObject it=items.optJSONObject(i); if(it==null) continue;
                    JSONObject sn=it.optJSONObject("snippet");
                    if(sn!=null&&sn.has("assignable")&&!sn.optBoolean("assignable"))
                        continue;
                    YtCategory c=new YtCategory();
                    c.id=it.optString("id");
                    c.title=sn!=null?sn.optString("title",""):"";
                    if(!c.id.isEmpty()&&!c.title.isEmpty()) out.add(c);
                }
                if(out.isEmpty()) throw new Exception("no categories returned");
                main.post(()->cb.ok(out));
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-categories").start();
    }
    // Create (or schedule) a broadcast, bind the channel's chosen stream
    // key, set thumbnail/playlists/category, and store the broadcastId
    // so Stream Now (prepareStream) uses exactly this broadcast.
    public void createBroadcastAndBind(BroadcastOptions opt,Callback cb){
        new Thread(()->{
            java.util.List<String> warnings=new ArrayList<>();
            try{
                if(isReadOnly()||!isLoggedIn())
                    throw new Exception("YouTube not signed in");
                if(opt.title==null||opt.title.trim().isEmpty())
                    throw new Exception("title is empty");
                long when=opt.scheduledStartMs>0
                    ?opt.scheduledStartMs:System.currentTimeMillis();
                JSONObject body=new JSONObject();
                JSONObject sn=new JSONObject();
                sn.put("title",opt.title.trim());
                sn.put("description",opt.description==null?"":opt.description);
                sn.put("scheduledStartTime",isoUtc(when));
                if(opt.categoryId!=null&&!opt.categoryId.isEmpty())
                    sn.put("categoryId",opt.categoryId);
                JSONObject st=new JSONObject();
                st.put("privacyStatus",opt.privacy==null||opt.privacy.isEmpty()
                    ?"public":opt.privacy);
                st.put("selfDeclaredMadeForKids",opt.madeForKids);
                JSONObject cd=new JSONObject();
                cd.put("enableAutoStart",true);
                cd.put("enableAutoStop",true);
                JSONObject mon=new JSONObject();
                mon.put("enableMonitorStream",false);
                cd.put("monitorStream",mon);
                body.put("snippet",sn); body.put("status",st);
                body.put("contentDetails",cd);
                JSONObject b=apiPost(
                    "/liveBroadcasts?part=snippet,status,contentDetails",body);
                String newBroadcastId=b.optString("id");
                if(newBroadcastId.isEmpty())
                    throw new Exception("YouTube returned no broadcast id");
                broadcastId=newBroadcastId;
                JSONObject bsn=b.optJSONObject("snippet");
                if(bsn!=null) liveChatId=bsn.optString("liveChatId",liveChatId);
                // Store first: even if a later step warns, Stream Now
                // still uses this broadcast.
                Accounts.setField(ctx,accountId,"pendingBroadcastId",newBroadcastId);
                Accounts.setField(ctx,accountId,"pendingBroadcastTitle",
                    opt.title.trim());
                // Category/privacy/made-for-kids reliably via videos.update.
                try{
                    JSONObject vb=new JSONObject();
                    vb.put("id",newBroadcastId);
                    JSONObject vsn=new JSONObject();
                    vsn.put("title",opt.title.trim());
                    vsn.put("description",opt.description==null?"":opt.description);
                    if(opt.categoryId!=null&&!opt.categoryId.isEmpty())
                        vsn.put("categoryId",opt.categoryId);
                    JSONObject vst=new JSONObject();
                    vst.put("privacyStatus",opt.privacy==null||opt.privacy.isEmpty()
                        ?"public":opt.privacy);
                    vst.put("selfDeclaredMadeForKids",opt.madeForKids);
                    vb.put("snippet",vsn); vb.put("status",vst);
                    apiPut("/videos?part=snippet,status",vb);
                }catch(Exception e){
                    warnings.add("category/privacy update: "+msg(e));
                }
                // Bind the stream key chosen in channel settings.
                JSONObject acct=Accounts.byId(ctx,accountId);
                String rtmpId=acct!=null?acct.optString("rtmpOutputId",""):"";
                if("none".equals(rtmpId)){
                    warnings.add("not bound: this channel's RTMP output is None (chat only)");
                }else if(!rtmpId.isEmpty()&&!rtmpId.startsWith("yt:")){
                    warnings.add("not bound: this channel outputs via a Custom RTMP profile");
                }else{
                    String streamId=chosenStreamId();
                    if(streamId.isEmpty()){
                        java.util.List<YtStream> streams=listStreams();
                        if(!streams.isEmpty()) streamId=streams.get(0).id;
                    }
                    if(streamId.isEmpty()){
                        JSONObject sb=new JSONObject();
                        JSONObject ssn=new JSONObject();
                        ssn.put("title",opt.title.trim());
                        JSONObject scdn=new JSONObject();
                        scdn.put("ingestionType","rtmp");
                        scdn.put("resolution","1080p");
                        scdn.put("frameRate","30fps");
                        sb.put("snippet",ssn); sb.put("cdn",scdn);
                        JSONObject created=apiPost(
                            "/liveStreams?part=snippet,cdn,contentDetails",sb);
                        streamId=created.optString("id");
                    }
                    if(streamId==null||streamId.isEmpty()){
                        warnings.add("no YouTube stream key found to bind");
                    }else{
                        try{
                            apiPost("/liveBroadcasts/bind?id="+enc(newBroadcastId)
                                +"&streamId="+enc(streamId)
                                +"&part=id,contentDetails",new JSONObject());
                        }catch(Exception e){
                            String m=msg(e);
                            if(m==null||!m.toLowerCase(Locale.US).contains("already"))
                                warnings.add("bind stream key: "+m);
                        }
                    }
                }
                if(opt.thumbnailJpeg!=null&&opt.thumbnailJpeg.length>0){
                    try{ apiUploadThumbnail(newBroadcastId,opt.thumbnailJpeg); }
                    catch(Exception e){ warnings.add("thumbnail: "+msg(e)); }
                }
                if(opt.playlistIds!=null) for(String playlistId:opt.playlistIds){
                    try{
                        JSONObject pb=new JSONObject();
                        JSONObject psn=new JSONObject();
                        psn.put("playlistId",playlistId);
                        JSONObject res=new JSONObject();
                        res.put("kind","youtube#video");
                        res.put("videoId",newBroadcastId);
                        psn.put("resourceId",res);
                        pb.put("snippet",psn);
                        apiPost("/playlistItems?part=snippet",pb);
                    }catch(Exception e){
                        warnings.add("playlist add: "+msg(e));
                    }
                }
                String result=(opt.scheduledStartMs>0
                        ?"YouTube broadcast scheduled: ":"YouTube broadcast ready: ")
                    +opt.title.trim()
                    +(warnings.isEmpty()?"":"\nWarnings: "
                        +String.join("; ",warnings));
                main.post(()->cb.ok(result));
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-create-broadcast").start();
    }

    // ---- Stream output: create/reuse broadcast+stream, return RTMP URL ----
    public interface StreamCallback{ void ok(String rtmpUrl); void err(String m); }
    public void prepareStream(String title,StreamCallback cb){
        new Thread(()->{
            try{
                if(isReadOnly()||!isLoggedIn()) throw new Exception("YouTube not signed in");
                // Existing stream keys for this channel. If Cat chose one
                // in channel settings (rtmpOutputId="yt:<id>"), use exactly
                // that key; if it no longer exists, fail clearly instead of
                // silently streaming to a different key.
                JSONObject streams=apiGet("/liveStreams?part=id,snippet,cdn,status&mine=true&maxResults=50");
                JSONArray sitems=streams.optJSONArray("items");
                String streamId=null, ingest=null, streamName=null;
                String wantStream=chosenStreamId();
                JSONObject sPicked=null;
                if(!wantStream.isEmpty()){
                    if(sitems!=null) for(int i=0;i<sitems.length();i++){
                        JSONObject it=sitems.optJSONObject(i);
                        if(it!=null&&wantStream.equals(it.optString("id"))){ sPicked=it; break; }
                    }
                    if(sPicked==null) throw new Exception(
                        "chosen YouTube stream key no longer exists — pick another in Connection > YouTube > channel Settings");
                }else{
                    sPicked=pickForChannel(sitems);
                }
                if(sPicked!=null){
                    JSONObject s=sPicked;
                    streamId=s.optString("id");
                    JSONObject cdn=s.optJSONObject("cdn");
                    JSONObject info=cdn!=null?cdn.optJSONObject("ingestionInfo"):null;
                    if(info!=null){ ingest=info.optString("ingestionAddress");
                                    streamName=info.optString("streamName"); }
                }
                if(streamId==null){
                    JSONObject body=new JSONObject();
                    JSONObject sn=new JSONObject(); sn.put("title",title);
                    JSONObject cdn=new JSONObject();
                    cdn.put("ingestionType","rtmp"); cdn.put("resolution","1080p");
                    cdn.put("frameRate","30fps");
                    body.put("snippet",sn); body.put("cdn",cdn);
                    JSONObject s=apiPost("/liveStreams?part=snippet,cdn,contentDetails",body);
                    streamId=s.optString("id");
                    JSONObject info=s.optJSONObject("cdn").optJSONObject("ingestionInfo");
                    ingest=info.optString("ingestionAddress");
                    streamName=info.optString("streamName");
                }
                // Broadcast for this channel, preferring one already bound
                // to the chosen stream; else upcoming/active, else create
                // one auto-start and bind it to the chosen stream below.
                JSONArray bitems=null;
                for(String bs:new String[]{"active","upcoming"}){
                    JSONObject bcs=apiGet("/liveBroadcasts?part=id,snippet,status,contentDetails&broadcastStatus="+bs+"&broadcastType=all");
                    JSONArray items=bcs.optJSONArray("items");
                    if(items!=null&&items.length()>0){
                        if(bitems==null) bitems=items;
                        // Keep searching only until a bound match is found.
                        boolean bound=false;
                        for(int i=0;i<items.length();i++){
                            JSONObject it=items.optJSONObject(i); if(it==null) continue;
                            JSONObject cd=it.optJSONObject("contentDetails");
                            if(cd!=null&&streamId.equals(cd.optString("boundStreamId",""))){ bound=true; break; }
                        }
                        if(bound){ bitems=items; break; }
                    }
                }
                JSONObject bPicked=null;
                // Broadcast created/scheduled from Stream Outputs (+):
                // Stream Now must use exactly that broadcast.
                JSONObject acctNow=Accounts.byId(ctx,accountId);
                String pendingId=acctNow!=null
                    ?acctNow.optString("pendingBroadcastId",""):"";
                if(!pendingId.isEmpty()){
                    try{
                        JSONObject pr=apiGet("/liveBroadcasts?part=id,snippet,status,contentDetails&id="
                            +enc(pendingId));
                        JSONArray pitems=pr.optJSONArray("items");
                        JSONObject pb=(pitems!=null&&pitems.length()>0)
                            ?pitems.optJSONObject(0):null;
                        String life=pb!=null&&pb.optJSONObject("status")!=null
                            ?pb.optJSONObject("status").optString("lifeCycleStatus",""):"";
                        if(pb!=null&&!"complete".equals(life)&&!"revoked".equals(life))
                            bPicked=pb;
                        else Accounts.setField(ctx,accountId,"pendingBroadcastId",null);
                    }catch(Exception pendingErr){
                        android.util.Log.w("OCBYouTube",
                            "pending broadcast lookup failed",pendingErr);
                    }
                }
                if(bitems!=null&&bPicked==null){
                    String wantCh=chosenChannelId();
                    for(int i=0;i<bitems.length()&&bPicked==null;i++){
                        JSONObject it=bitems.optJSONObject(i); if(it==null) continue;
                        JSONObject sn=it.optJSONObject("snippet");
                        String cid=sn!=null?sn.optString("channelId",""):"";
                        if(!wantCh.isEmpty()&&!cid.isEmpty()&&!wantCh.equals(cid)) continue;
                        JSONObject cd=it.optJSONObject("contentDetails");
                        if(cd!=null&&streamId.equals(cd.optString("boundStreamId",""))) bPicked=it;
                    }
                    if(bPicked==null) bPicked=pickForChannel(bitems);
                }
                if(bPicked!=null){
                    broadcastId=bPicked.optString("id");
                    // Consumed: next stream must not reuse this broadcast.
                    Accounts.setField(ctx,accountId,"pendingBroadcastId",null);
                    Accounts.setField(ctx,accountId,"pendingBroadcastTitle",null);
                    JSONObject sn=bPicked.optJSONObject("snippet");
                    if(sn!=null) liveChatId=sn.optString("liveChatId",liveChatId);
                }else{
                    JSONObject body=new JSONObject();
                    JSONObject sn=new JSONObject();
                    sn.put("title",title);
                    sn.put("scheduledStartTime",
                        new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US)
                            .format(new Date()));
                    JSONObject st=new JSONObject(); st.put("privacyStatus","public");
                    st.put("selfDeclaredMadeForKids",false);
                    JSONObject cd=new JSONObject();
                    cd.put("enableAutoStart",true); cd.put("enableAutoStop",true);
                    JSONObject mon=new JSONObject(); mon.put("enableMonitorStream",false);
                    cd.put("monitorStream",mon);
                    body.put("snippet",sn); body.put("status",st); body.put("contentDetails",cd);
                    JSONObject b=apiPost("/liveBroadcasts?part=snippet,status,contentDetails",body);
                    broadcastId=b.optString("id");
                    JSONObject bsn=b.optJSONObject("snippet");
                    if(bsn!=null) liveChatId=bsn.optString("liveChatId",liveChatId);
                }
                try{ apiPost("/liveBroadcasts/bind?id="+enc(broadcastId)
                    +"&streamId="+enc(streamId)+"&part=id,contentDetails",new JSONObject());
                }catch(Exception bindErr){
                    // Already bound to this stream is fine; bound to a
                    // different (e.g. live) stream is not — surface it
                    // without any key material.
                    String m=msg(bindErr);
                    if(m!=null&&m.toLowerCase(Locale.US).contains("already"))
                        { /* ok */ }
                    else if(!wantStream.isEmpty())
                        throw new Exception("could not bind broadcast to the chosen YouTube stream key: "+m);
                }
                if(ingest==null||ingest.isEmpty()||streamName==null||streamName.isEmpty())
                    throw new Exception("YouTube returned no ingestion address for this stream key");
                connectChat();
                final String url=ingest+"/"+streamName;
                main.post(()->cb.ok(url));
            }catch(Exception e){ main.post(()->cb.err(msg(e))); }
        },"yt-stream").start();
    }

    // ---- HTTP ----
    JSONObject apiGet(String path) throws Exception{
        HttpURLConnection c=open(API+path);
        c.setRequestProperty("Authorization","Bearer "+token());
        return read(c);
    }
    JSONObject apiGetKey(String path) throws Exception{
        String k=prefs.getString("yt_api_key","");
        if(k.isEmpty()) throw new Exception("no YouTube API key for read-only chat");
        return read(open(API+path+"&key="+enc(k)));
    }
    JSONObject apiPost(String path,JSONObject body) throws Exception{
        HttpURLConnection c=open(API+path);
        c.setRequestMethod("POST"); c.setDoOutput(true);
        c.setRequestProperty("Authorization","Bearer "+token());
        c.setRequestProperty("Content-Type","application/json");
        byte[] b=body.toString().getBytes(StandardCharsets.UTF_8);
        try(OutputStream o=c.getOutputStream()){ o.write(b); }
        return read(c);
    }
    JSONObject apiPut(String path,JSONObject body) throws Exception{
        HttpURLConnection c=open(API+path);
        c.setRequestMethod("PUT"); c.setDoOutput(true);
        c.setRequestProperty("Authorization","Bearer "+token());
        c.setRequestProperty("Content-Type","application/json");
        byte[] b=body.toString().getBytes(StandardCharsets.UTF_8);
        try(OutputStream o=c.getOutputStream()){ o.write(b); }
        return read(c);
    }
    // thumbnails.set with uploadType=media (videoId = broadcastId).
    JSONObject apiUploadThumbnail(String videoId,byte[] jpeg) throws Exception{
        HttpURLConnection c=open("https://www.googleapis.com/upload/youtube/v3"
            +"/thumbnails/set?videoId="+enc(videoId)+"&uploadType=media");
        c.setRequestMethod("POST"); c.setDoOutput(true);
        c.setRequestProperty("Authorization","Bearer "+token());
        c.setRequestProperty("Content-Type","image/jpeg");
        c.setFixedLengthStreamingMode(jpeg.length);
        try(OutputStream o=c.getOutputStream()){ o.write(jpeg); }
        return read(c);
    }
    JSONObject postForm(String url,Map<String,String> f) throws Exception{
        StringBuilder sb=new StringBuilder();
        for(Map.Entry<String,String> e:f.entrySet()){
            if(sb.length()>0) sb.append('&');
            sb.append(enc(e.getKey())).append('=').append(enc(e.getValue()));
        }
        HttpURLConnection c=open(url);
        c.setRequestMethod("POST"); c.setDoOutput(true);
        c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
        byte[] b=sb.toString().getBytes(StandardCharsets.UTF_8);
        try(OutputStream o=c.getOutputStream()){ o.write(b); }
        return read(c);
    }
    HttpURLConnection open(String url) throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(20000);
        c.setRequestProperty("Accept","application/json");
        return c;
    }
    JSONObject read(HttpURLConnection c) throws Exception{
        int status=c.getResponseCode();
        InputStream in=status>=400?c.getErrorStream():c.getInputStream();
        String body="";
        if(in!=null){ ByteArrayOutputStream o=new ByteArrayOutputStream();
            byte[] buf=new byte[4096]; int n;
            while((n=in.read(buf))!=-1) o.write(buf,0,n);
            body=o.toString("UTF-8"); in.close(); }
        c.disconnect();
        JSONObject j=body.isEmpty()?new JSONObject():new JSONObject(body);
        if(status>=400){
            JSONObject err=j.optJSONObject("error");
            throw new Exception("YouTube API "+status+": "
                +(err!=null?err.optString("message",body):body));
        }
        return j;
    }
    static String enc(String s) throws Exception{ return URLEncoder.encode(s,"UTF-8"); }
    static String msg(Exception e){
        if(e instanceof UnknownHostException) return "could not reach Google (DNS). Check connection/VPN/Private DNS.";
        String m=e.getMessage(); return m==null?e.getClass().getSimpleName():m;
    }
    static void sleep(long ms){ try{ Thread.sleep(ms); }catch(Exception e){} }
    // AES-GCM KeyStore, same alias family as Twitch tokens.
    SecretKey tokenKey() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
        String alias="broadcaster_twitch_tokens";
        if(ks.containsAlias(alias)) return (SecretKey)ks.getKey(alias,null);
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(alias,
            KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return g.generateKey();
    }
    String encrypt(String plain){
        if(plain==null) return null;
        try{
            Cipher ci=Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(Cipher.ENCRYPT_MODE,tokenKey());
            byte[] iv=ci.getIV(), ct=ci.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] p=new byte[iv.length+ct.length];
            System.arraycopy(iv,0,p,0,iv.length);
            System.arraycopy(ct,0,p,iv.length,ct.length);
            return Base64.encodeToString(p,Base64.NO_WRAP);
        }catch(Exception e){ return null; }
    }
    String decrypt(String stored){
        if(stored==null) return null;
        try{
            byte[] p=Base64.decode(stored,Base64.NO_WRAP);
            Cipher ci=Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(Cipher.DECRYPT_MODE,tokenKey(),new GCMParameterSpec(128,p,0,12));
            return new String(ci.doFinal(p,12,p.length-12),StandardCharsets.UTF_8);
        }catch(Exception e){ return null; }
    }
}
