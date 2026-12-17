package com.orangecat.broadcaster.test;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

/**
 * Process-wide, merged chat history shared by every platform client
 * (Twitch, YouTube, ...) and every UI surface (main screen, floating bubble).
 *
 * Thread-safe: add()/clear() may be called from network threads.
 * Listeners are always notified on the main thread. UIs that prefer polling
 * can compare {@link #version()} against the last value they rendered.
 */
public final class ChatStore {

    /** Oldest messages are dropped beyond this many entries. */
    public static final int MAX_MESSAGES = 500;

    public static final String DEFAULT_COLOR = "#FFFFFF";

    /** One immutable chat message. */
    public static final class Message {
        public final String platform; // e.g. "Twitch", "YouTube"
        public final String user;     // display name
        public final String text;
        public final String colorHex; // "#RRGGBB", never null
        public final long time;       // System.currentTimeMillis() when received
        // 0.16: follow/sub/member/superchat events are highlighted in
        // the bubble chat and the scene Chat Box.
        public final boolean highlight;
        public final String highlightKind; // follow|sub|member|superchat|gift|""

        public Message(String platform, String user, String text, String colorHex, long time) {
            this(platform, user, text, colorHex, time, false, "");
        }
        public Message(String platform, String user, String text, String colorHex, long time,
                       boolean highlight, String highlightKind) {
            this.platform = platform == null ? "" : platform;
            this.user = user == null ? "" : user;
            this.text = text == null ? "" : text;
            this.colorHex = (colorHex == null || colorHex.isEmpty()) ? DEFAULT_COLOR : colorHex;
            this.time = time;
            this.highlight = highlight;
            this.highlightKind = highlightKind == null ? "" : highlightKind;
        }
    }

    public interface Listener {
        /** Called on the main thread after any add()/clear(). */
        void onChatChanged(long version);
    }

    private static final Object LOCK = new Object();
    private static final ArrayList<Message> MESSAGES = new ArrayList<>();
    private static final ArrayList<Listener> LISTENERS = new ArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static long version = 0;

    private ChatStore() {}

    /** Append a message stamped with the current time. Returns the stored message. */
    public static Message add(String platform, String user, String text, String colorHex) {
        Message m = new Message(platform, user, text, colorHex, System.currentTimeMillis());
        add(m);
        return m;
    }

    /** Append a highlighted event (follow/sub/member/superchat). */
    public static Message addHighlighted(String platform, String user, String text,
                                         String colorHex, String kind) {
        Message m = new Message(platform, user, text, colorHex,
                System.currentTimeMillis(), true, kind);
        add(m);
        return m;
    }

    /** Append a pre-built message (e.g. with an explicit timestamp). */
    public static void add(Message message) {
        if (message == null) return;
        final long v;
        final List<Listener> targets;
        synchronized (LOCK) {
            MESSAGES.add(message);
            while (MESSAGES.size() > MAX_MESSAGES) MESSAGES.remove(0);
            v = ++version;
            targets = new ArrayList<>(LISTENERS);
        }
        notifyListeners(targets, v);
    }

    /** Copy of the current messages, oldest first. Safe to iterate anywhere. */
    public static List<Message> snapshot() {
        synchronized (LOCK) {
            return new ArrayList<>(MESSAGES);
        }
    }

    public static int size() {
        synchronized (LOCK) {
            return MESSAGES.size();
        }
    }

    public static void clear() {
        final long v;
        final List<Listener> targets;
        synchronized (LOCK) {
            if (MESSAGES.isEmpty()) return;
            MESSAGES.clear();
            v = ++version;
            targets = new ArrayList<>(LISTENERS);
        }
        notifyListeners(targets, v);
    }

    /** Monotonic counter, bumped on every add()/clear(). */
    public static long version() {
        synchronized (LOCK) {
            return version;
        }
    }

    public static void addListener(Listener listener) {
        if (listener == null) return;
        synchronized (LOCK) {
            if (!LISTENERS.contains(listener)) LISTENERS.add(listener);
        }
    }

    public static void removeListener(Listener listener) {
        synchronized (LOCK) {
            LISTENERS.remove(listener);
        }
    }

    private static void notifyListeners(final List<Listener> targets, final long v) {
        if (targets.isEmpty()) return;
        MAIN.post(() -> {
            for (Listener l : targets) {
                try {
                    l.onChatChanged(v);
                } catch (Throwable ignored) {
                    // A broken UI listener must not break chat ingestion.
                }
            }
        });
    }
}
