package com.orangecat.broadcaster.test;

import android.media.MediaFormat;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import javax.net.ssl.SSLSocketFactory;

// Minimal RTMP publish client (Twitch / YouTube / custom RTMP or RTMPS),
// no external libraries. Simple (non-digest) handshake, AMF0 commands,
// fmt0 chunk headers, 4096-byte chunks.
//
// Usage:
//   RtmpClient c = new RtmpClient("rtmp://host[:port]/app/streamkey");
//   c.start();
//   c.onVideoFormat(videoFormat);   // csd-0/csd-1 SPS/PPS -> AVC seq header
//   c.onAudioFormat(audioFormat);   // csd-0 ASC          -> AAC seq header
//   c.onSample(true,  annexB, ptsUs, keyframe);
//   c.onSample(false, aacRawOrAdts, ptsUs, false);
//   ... poll c.connected / c.error ...
//   c.stop();
//
// Format/sample calls are non-blocking and may happen before the
// connection is up; packets queue (bounded) and drain once publishing.
// When backed up, non-key video frames are dropped first; sequence
// headers and keyframes evict queued non-key frames to make room.
// The URL / stream key are never logged and never put in `error`.
public class RtmpClient {
    private static final int CHUNK_SIZE = 4096;
    private static final int QUEUE_CAPACITY = 300;          // packets
    private static final long QUEUE_MAX_BYTES = 8L << 20;   // 8 MiB
    private static final int CSID_CONTROL = 2;
    private static final int CSID_COMMAND = 3;
    private static final int CSID_AUDIO = 4;
    private static final int CSID_VIDEO = 6;
    private static final int TYPE_SET_CHUNK = 1, TYPE_ABORT = 2, TYPE_ACK = 3,
            TYPE_USER_CONTROL = 4, TYPE_WINDOW_ACK = 5, TYPE_PEER_BW = 6,
            TYPE_AUDIO = 8, TYPE_VIDEO = 9, TYPE_AMF3 = 17, TYPE_AMF0 = 20;

    public volatile boolean connected;
    public volatile String error;

    // Parsed endpoint. The full URL is deliberately not retained.
    private final String host, app, key, tcUrl, parseError;
    private final int port;
    private final boolean tls;

    private volatile boolean running, stopped, hasRun;
    private volatile Socket socket;
    private volatile InputStream in;
    private volatile OutputStream out;
    private Thread thread, readerThread;
    private final Object writeLock = new Object();
    private final Object producerLock = new Object();
    private final Object stateLock = new Object();

    // Command state, guarded by stateLock (0 pending, 1 ok, -1 failed).
    private int connectState, createState, publishState;
    private volatile int streamId;
    private volatile int inChunkSize = 128;
    private volatile long windowAckSize, bytesReceived, lastAckSent;

    private static final class Packet {
        final int csid, type;
        final boolean useStreamId, droppable;
        final long tsMs;
        final byte[] payload;
        Packet(int csid, int type, boolean useStreamId, boolean droppable, long tsMs, byte[] payload) {
            this.csid = csid; this.type = type; this.useStreamId = useStreamId;
            this.droppable = droppable; this.tsMs = tsMs; this.payload = payload;
        }
    }
    private final ArrayBlockingQueue<Packet> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
    private final AtomicLong queuedBytes = new AtomicLong();

    // Producer state, guarded by producerLock.
    private byte[] sps, pps, asc, videoSeqPayload, audioSeqPayload;
    private boolean videoSeqQueued, audioSeqQueued;
    private long basePtsUs = -1, lastVideoTsMs, lastAudioTsMs;

    public RtmpClient(String urlWithKey) {
        String h = null, a = null, k = null, tc = null, err = null;
        int p = 1935; boolean t = false;
        try {
            String url = urlWithKey == null ? "" : urlWithKey.trim();
            int schemeEnd = url.indexOf("://");
            if (schemeEnd <= 0) throw new IllegalArgumentException();
            String scheme = url.substring(0, schemeEnd).toLowerCase();
            if (scheme.equals("rtmps")) { t = true; p = 443; }
            else if (!scheme.equals("rtmp")) throw new IllegalArgumentException();
            String rest = url.substring(schemeEnd + 3);
            int slash = rest.indexOf('/');
            if (slash <= 0) throw new IllegalArgumentException();
            String authority = rest.substring(0, slash);
            String path = rest.substring(slash + 1);
            int at = authority.lastIndexOf('@');
            if (at >= 0) authority = authority.substring(at + 1);
            if (authority.startsWith("[")) {                       // IPv6 literal
                int close = authority.indexOf(']');
                if (close < 0) throw new IllegalArgumentException();
                h = authority.substring(1, close);
                if (close + 1 < authority.length()) {
                    if (authority.charAt(close + 1) != ':') throw new IllegalArgumentException();
                    p = Integer.parseInt(authority.substring(close + 2));
                }
            } else {
                int colon = authority.lastIndexOf(':');
                if (colon >= 0) {
                    h = authority.substring(0, colon);
                    p = Integer.parseInt(authority.substring(colon + 1));
                } else h = authority;
            }
            int appEnd = path.indexOf('/');
            if (appEnd <= 0 || appEnd == path.length() - 1) throw new IllegalArgumentException();
            a = path.substring(0, appEnd);
            k = path.substring(appEnd + 1);                       // may contain '/' or '?token'
            if (h.isEmpty() || a.isEmpty() || k.isEmpty() || p <= 0 || p > 65535)
                throw new IllegalArgumentException();
            String hostForUrl = h.contains(":") ? "[" + h + "]" : h;
            tc = scheme + "://" + hostForUrl
                    + (p == (t ? 443 : 1935) ? "" : ":" + p) + "/" + a;
        } catch (Exception e) {
            err = "Invalid RTMP URL (expected rtmp://host[:port]/app/streamkey)";
            h = a = k = tc = null;
        }
        host = h; app = a; key = k; tcUrl = tc; parseError = err; port = p; tls = t;
    }

    public boolean isConnected() { return connected; }
    public String getError() { return error; }

    public synchronized void start() {
        if (running) return;
        if (parseError != null) { error = parseError; return; }
        error = null; connected = false; stopped = false; running = true;
        synchronized (stateLock) { connectState = createState = publishState = 0; }
        streamId = 0; inChunkSize = 128;
        windowAckSize = bytesReceived = lastAckSent = 0;
        if (hasRun) {  // restart: drop stale media, sequence headers re-sent after publish
            queue.clear(); queuedBytes.set(0);
            synchronized (producerLock) {
                basePtsUs = -1; lastVideoTsMs = lastAudioTsMs = 0;
                videoSeqQueued = audioSeqQueued = false;
            }
        }
        hasRun = true;
        thread = new Thread(this::run, "RtmpClient");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        stopped = true; running = false; connected = false;
        closeSocket();
        synchronized (stateLock) { stateLock.notifyAll(); }
        Thread t = thread; if (t != null) t.interrupt();
    }

    // ------------------------------------------------------------------
    // Producer API
    // ------------------------------------------------------------------

    public void onVideoFormat(MediaFormat format) {
        if (format == null) return;
        byte[] csd0 = csd(format, "csd-0"), csd1 = csd(format, "csd-1");
        synchronized (producerLock) {
            byte[] newSps = null, newPps = null;
            for (byte[] csd : new byte[][]{csd0, csd1}) {
                if (csd == null) continue;
                List<byte[]> nals = splitAnnexB(csd);
                if (nals.isEmpty()) {  // raw NAL without start code
                    int type = csd.length > 0 ? csd[0] & 0x1F : 0;
                    if (type == 7) newSps = csd;
                    else if (type == 8) newPps = csd;
                    continue;
                }
                for (byte[] nal : nals) {
                    int type = nal[0] & 0x1F;
                    if (type == 7) newSps = nal;
                    else if (type == 8) newPps = nal;
                }
            }
            if (newSps == null && csd0 != null && csd0.length > 0) newSps = stripStartCode(csd0);
            if (newPps == null && csd1 != null && csd1.length > 0) newPps = stripStartCode(csd1);
            if (newSps != null && newPps != null) sendVideoSeqLocked(newSps, newPps, lastVideoTsMs);
        }
    }

    public void onAudioFormat(MediaFormat format) {
        if (format == null) return;
        byte[] csd0 = csd(format, "csd-0");
        synchronized (producerLock) {
            byte[] newAsc = null;
            if (csd0 != null && csd0.length >= 2 && !isAdts(csd0)) newAsc = csd0;
            if (newAsc == null) {
                int rate = format.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                        ? format.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
                int channels = format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                        ? format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
                int profile = format.containsKey(MediaFormat.KEY_AAC_PROFILE)
                        ? format.getInteger(MediaFormat.KEY_AAC_PROFILE) : 2;
                newAsc = makeAsc(profile, sampleRateIndex(rate), channels);
            }
            sendAudioSeqLocked(newAsc, lastAudioTsMs);
        }
    }

    public void onSample(boolean video, byte[] data, long ptsUs, boolean keyframe) {
        if (data == null || data.length == 0) return;
        synchronized (producerLock) {
            if (basePtsUs < 0) basePtsUs = ptsUs;
            long tsMs = Math.max(0, (ptsUs - basePtsUs) / 1000);
            if (video) onVideoSampleLocked(data, tsMs, keyframe);
            else onAudioSampleLocked(data, tsMs);
        }
    }

    private void onVideoSampleLocked(byte[] data, long tsMs, boolean keyframe) {
        ByteArrayOutputStream avcc = new ByteArrayOutputStream(data.length + 16);
        byte[] foundSps = null, foundPps = null;
        boolean idr = false;
        List<byte[]> nals = splitAnnexB(data);
        if (!nals.isEmpty()) {
            for (byte[] nal : nals) {
                int type = nal[0] & 0x1F;
                if (type == 7) { foundSps = nal; continue; }
                if (type == 8) { foundPps = nal; continue; }
                if (type == 6 || type == 9 || type == 12) continue;  // SEI / AUD / filler
                if (type == 5) idr = true;
                writeU32(avcc, nal.length);
                avcc.write(nal, 0, nal.length);
            }
        } else if (looksLikeAvcc(data)) {
            avcc.write(data, 0, data.length);
            idr = keyframe;
        } else {  // single raw NAL
            int type = data[0] & 0x1F;
            if (type == 6 || type == 7 || type == 8 || type == 9 || type == 12) return;
            if (type == 5) idr = true;
            writeU32(avcc, data.length);
            avcc.write(data, 0, data.length);
        }
        if (avcc.size() == 0) return;
        if (foundSps != null && foundPps != null)
            sendVideoSeqLocked(foundSps, foundPps, Math.max(tsMs, lastVideoTsMs));
        if (videoSeqPayload == null) return;  // no SPS/PPS yet: undecodable, drop
        boolean key = keyframe || idr;
        long ts = Math.max(tsMs, lastVideoTsMs);
        lastVideoTsMs = ts;
        byte[] body = avcc.toByteArray();
        byte[] payload = new byte[5 + body.length];
        payload[0] = (byte) (key ? 0x17 : 0x27);  // key/inter frame + AVC
        payload[1] = 0x01;                        // AVC NALU
        // payload[2..4] composition time offset = 0 (encoder PTS == DTS)
        System.arraycopy(body, 0, payload, 5, body.length);
        enqueue(new Packet(CSID_VIDEO, TYPE_VIDEO, true, !key, ts, payload));
    }

    private void onAudioSampleLocked(byte[] data, long tsMs) {
        int offset = 0;
        while (offset < data.length) {
            int frameStart = offset, frameLen = data.length - offset;
            if (isAdts(data, offset)) {
                if (data.length - offset < 7) return;
                boolean protectionAbsent = (data[offset + 1] & 0x01) != 0;
                int headerLen = protectionAbsent ? 7 : 9;
                frameLen = ((data[offset + 3] & 0x03) << 11)
                        | ((data[offset + 4] & 0xFF) << 3) | ((data[offset + 5] >> 5) & 0x07);
                if (frameLen <= headerLen || offset + frameLen > data.length)
                    frameLen = data.length - offset;
                if (asc == null) {
                    int profile = ((data[offset + 2] >> 6) & 0x03) + 1;
                    int sfIndex = (data[offset + 2] >> 2) & 0x0F;
                    int channels = ((data[offset + 2] & 0x01) << 2) | ((data[offset + 3] >> 6) & 0x03);
                    sendAudioSeqLocked(makeAsc(profile, sfIndex, channels),
                            Math.max(tsMs, lastAudioTsMs));
                }
                frameStart = offset + headerLen;
                frameLen -= headerLen;
                offset += headerLen + frameLen;
            } else {
                offset = data.length;
            }
            if (frameLen <= 0) continue;
            if (audioSeqPayload == null) return;  // no ASC yet: drop
            long ts = Math.max(tsMs, lastAudioTsMs);
            lastAudioTsMs = ts;
            byte[] payload = new byte[2 + frameLen];
            payload[0] = (byte) 0xAF;  // AAC, 44.1kHz tag value, 16-bit, stereo
            payload[1] = 0x01;         // AAC raw
            System.arraycopy(data, frameStart, payload, 2, frameLen);
            enqueue(new Packet(CSID_AUDIO, TYPE_AUDIO, true, false, ts, payload));
        }
    }

    private void sendVideoSeqLocked(byte[] newSps, byte[] newPps, long tsMs) {
        if (Arrays.equals(sps, newSps) && Arrays.equals(pps, newPps) && videoSeqPayload != null
                && videoSeqQueued) return;
        sps = newSps; pps = newPps;
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(0x17); b.write(0x00); b.write(0); b.write(0); b.write(0);
        b.write(0x01);  // AVCDecoderConfigurationRecord
        b.write(newSps.length > 1 ? newSps[1] : 0x64);
        b.write(newSps.length > 2 ? newSps[2] : 0x00);
        b.write(newSps.length > 3 ? newSps[3] : 0x1F);
        b.write(0xFF);  // 4-byte NAL lengths
        b.write(0xE1);  // one SPS
        b.write((newSps.length >> 8) & 0xFF); b.write(newSps.length & 0xFF);
        b.write(newSps, 0, newSps.length);
        b.write(0x01);  // one PPS
        b.write((newPps.length >> 8) & 0xFF); b.write(newPps.length & 0xFF);
        b.write(newPps, 0, newPps.length);
        videoSeqPayload = b.toByteArray();
        videoSeqQueued = true;
        enqueue(new Packet(CSID_VIDEO, TYPE_VIDEO, true, false, tsMs, videoSeqPayload));
    }

    private void sendAudioSeqLocked(byte[] newAsc, long tsMs) {
        if (newAsc == null || newAsc.length < 2) return;
        if (Arrays.equals(asc, newAsc) && audioSeqPayload != null && audioSeqQueued) return;
        asc = newAsc;
        byte[] payload = new byte[2 + newAsc.length];
        payload[0] = (byte) 0xAF; payload[1] = 0x00;  // AAC sequence header
        System.arraycopy(newAsc, 0, payload, 2, newAsc.length);
        audioSeqPayload = payload;
        audioSeqQueued = true;
        enqueue(new Packet(CSID_AUDIO, TYPE_AUDIO, true, false, tsMs, payload));
    }

    /** Bounded queue: droppable (non-key video) packets are shed when backed
     *  up; essential packets evict droppable ones, and as a last resort the
     *  whole stale queue is cleared and sequence headers re-queued. */
    private void enqueue(Packet p) {
        if (queue.size() >= QUEUE_CAPACITY
                || queuedBytes.get() + p.payload.length > QUEUE_MAX_BYTES) {
            if (p.droppable) return;
            for (Packet q : queue) {  // evict oldest non-key video first
                if (queue.size() < QUEUE_CAPACITY
                        && queuedBytes.get() + p.payload.length <= QUEUE_MAX_BYTES) break;
                if (q.droppable && queue.remove(q)) queuedBytes.addAndGet(-q.payload.length);
            }
            if (queue.size() >= QUEUE_CAPACITY
                    || queuedBytes.get() + p.payload.length > QUEUE_MAX_BYTES) {
                queue.clear(); queuedBytes.set(0);
                synchronized (producerLock) {  // re-entrant when called from producer
                    if (videoSeqPayload != null && p.type == TYPE_VIDEO)
                        offer(new Packet(CSID_VIDEO, TYPE_VIDEO, true, false, p.tsMs, videoSeqPayload));
                    if (audioSeqPayload != null)
                        offer(new Packet(CSID_AUDIO, TYPE_AUDIO, true, false, p.tsMs, audioSeqPayload));
                }
            }
        }
        offer(p);
    }

    private void offer(Packet p) {
        if (queue.offer(p)) queuedBytes.addAndGet(p.payload.length);
    }

    // ------------------------------------------------------------------
    // Connection thread
    // ------------------------------------------------------------------

    private void run() {
        try {
            Socket s = new Socket();
            socket = s;
            s.setTcpNoDelay(true);
            s.setKeepAlive(true);
            try { s.setSendBufferSize(256 * 1024); } catch (Exception ignored) {}
            s.connect(new InetSocketAddress(host, port), 10_000);
            if (tls) {
                s = ((SSLSocketFactory) SSLSocketFactory.getDefault())
                        .createSocket(s, host, port, true);
                socket = s;
            }
            s.setSoTimeout(15_000);
            in = new BufferedInputStream(s.getInputStream(), 64 * 1024);
            out = new BufferedOutputStream(s.getOutputStream(), 64 * 1024);
            handshake();
            bytesReceived = 0; lastAckSent = 0;  // ack window counts post-handshake bytes
            s.setSoTimeout(0);
            readerThread = new Thread(this::readLoop, "RtmpClient-reader");
            readerThread.setDaemon(true);
            readerThread.start();

            writeMessage(CSID_CONTROL, TYPE_SET_CHUNK, 0, 0, u32(CHUNK_SIZE));
            sendConnect();
            awaitState(() -> connectState, 10_000, "RTMP connect rejected or timed out");
            sendCommand("releaseStream", 0, 0, null, key);
            sendCommand("FCPublish", 0, 0, null, key);
            sendCommand("createStream", 2, 0, (Object) null);
            awaitState(() -> createState, 10_000, "RTMP createStream failed or timed out");
            sendCommand("publish", 0, streamId, null, key, "live");
            // Wait briefly for NetStream.Publish.Start, but proceed on
            // timeout: TCP ordering means the server handles publish
            // before any media that follows. A publish failure still
            // arrives via onStatus and tears the connection down.
            long deadline = System.currentTimeMillis() + 3_000;
            synchronized (stateLock) {
                while (publishState == 0 && !stopped
                        && System.currentTimeMillis() < deadline)
                    stateLock.wait(Math.max(1, deadline - System.currentTimeMillis()));
                if (publishState < 0) throw new IOException("RTMP publish rejected");
            }
            if (stopped) return;
            // Restart case: sequence headers known from a previous run but
            // not queued in this one go out before any media.
            synchronized (producerLock) {
                if (videoSeqPayload != null && !videoSeqQueued) {
                    videoSeqQueued = true;
                    enqueue(new Packet(CSID_VIDEO, TYPE_VIDEO, true, false, 0, videoSeqPayload));
                }
                if (audioSeqPayload != null && !audioSeqQueued) {
                    audioSeqQueued = true;
                    enqueue(new Packet(CSID_AUDIO, TYPE_AUDIO, true, false, 0, audioSeqPayload));
                }
            }
            connected = true;
            while (!stopped) {
                Packet p = queue.poll(200, TimeUnit.MILLISECONDS);
                if (p == null) continue;
                queuedBytes.addAndGet(-p.payload.length);
                writeMessage(p.csid, p.type, p.tsMs, p.useStreamId ? streamId : 0, p.payload);
            }
        } catch (Exception e) {
            if (!stopped && error == null)
                error = sanitize(e instanceof EOFException
                        ? "Server closed the connection"
                        : e.getMessage() != null ? e.getMessage()
                        : "RTMP connection failed");
        } finally {
            connected = false; running = false;
            closeSocket();
            synchronized (stateLock) { stateLock.notifyAll(); }
        }
    }

    private interface StateGetter { int get(); }

    private void awaitState(StateGetter getter, long timeoutMs, String failMsg) throws IOException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        synchronized (stateLock) {
            while (getter.get() == 0 && !stopped) {
                long left = deadline - System.currentTimeMillis();
                if (left <= 0) break;
                try { stateLock.wait(left); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            }
        }
        if (stopped) throw new IOException("Stopped");
        if (getter.get() <= 0) throw new IOException(error != null ? error : failMsg);
    }

    private void fail(String msg) {
        if (stopped) return;
        if (error == null) error = sanitize(msg);
        connected = false;
        synchronized (stateLock) {
            if (connectState == 0) connectState = -1;
            if (createState == 0) createState = -1;
            if (publishState == 0) publishState = -1;
            stateLock.notifyAll();
        }
        closeSocket();  // unblocks writer / reader
    }

    private void closeSocket() {
        Socket s = socket; socket = null;
        if (s != null) try { s.close(); } catch (Exception ignored) {}
    }

    private String sanitize(String msg) {
        if (msg == null || msg.isEmpty()) return "RTMP connection failed";
        String m = msg;
        if (key != null && !key.isEmpty()) m = m.replace(key, "***");
        if (tcUrl != null) m = m.replace(tcUrl, "***");
        return m.length() > 200 ? m.substring(0, 200) : m;
    }

    private void handshake() throws IOException {
        byte[] c1 = new byte[1536];
        long now = System.currentTimeMillis() / 1000;
        c1[0] = (byte) (now >> 24); c1[1] = (byte) (now >> 16);
        c1[2] = (byte) (now >> 8);  c1[3] = (byte) now;
        byte[] random = new byte[1528];
        new SecureRandom().nextBytes(random);
        System.arraycopy(random, 0, c1, 8, random.length);
        synchronized (writeLock) {
            out.write(0x03);           // C0
            out.write(c1);             // C1
            out.flush();
        }
        byte[] s0s1 = readFully(1537);
        if (s0s1[0] != 0x03) throw new IOException("Server refused RTMP handshake");
        synchronized (writeLock) {
            out.write(s0s1, 1, 1536);  // C2 echoes S1
            out.flush();
        }
        readFully(1536);               // S2
    }

    // ------------------------------------------------------------------
    // Chunk writing (fmt0 header, fmt3 continuations)
    // ------------------------------------------------------------------

    private void writeMessage(int csid, int type, long tsMs, int msid, byte[] payload)
            throws IOException {
        synchronized (writeLock) {
            OutputStream o = out;
            if (o == null) throw new IOException("Not connected");
            boolean extTs = tsMs >= 0xFFFFFF;
            writeBasicHeader(o, 0, csid);
            writeU24(o, extTs ? 0xFFFFFF : (int) tsMs);
            writeU24(o, payload.length);
            o.write(type);
            o.write(msid & 0xFF); o.write((msid >> 8) & 0xFF);   // little-endian
            o.write((msid >> 16) & 0xFF); o.write((msid >> 24) & 0xFF);
            if (extTs) o.write(u32(tsMs));
            int offset = 0;
            while (true) {
                int n = Math.min(CHUNK_SIZE, payload.length - offset);
                o.write(payload, offset, n);
                offset += n;
                if (offset >= payload.length) break;
                writeBasicHeader(o, 3, csid);
                if (extTs) o.write(u32(tsMs));
            }
            o.flush();
        }
    }

    private static void writeBasicHeader(OutputStream o, int fmt, int csid) throws IOException {
        if (csid < 64) {
            o.write((fmt << 6) | csid);
        } else if (csid < 320) {
            o.write(fmt << 6); o.write(csid - 64);
        } else {
            o.write((fmt << 6) | 1);
            o.write((csid - 64) & 0xFF); o.write(((csid - 64) >> 8) & 0xFF);
        }
    }

    private static void writeU24(OutputStream o, int v) throws IOException {
        o.write((v >> 16) & 0xFF); o.write((v >> 8) & 0xFF); o.write(v & 0xFF);
    }

    private static byte[] u32(long v) {
        return new byte[]{(byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v};
    }

    private static void writeU32(ByteArrayOutputStream b, int v) {
        b.write((v >> 24) & 0xFF); b.write((v >> 16) & 0xFF);
        b.write((v >> 8) & 0xFF); b.write(v & 0xFF);
    }

    // ------------------------------------------------------------------
    // AMF0 commands
    // ------------------------------------------------------------------

    private void sendConnect() throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(b);
        amfString(d, "connect");
        amfNumber(d, 1);
        d.writeByte(0x03);  // object
        amfKey(d, "app");          amfString(d, app);
        amfKey(d, "flashVer");     amfString(d, "FMLE/3.0 (compatible; FMSc/1.0)");
        amfKey(d, "tcUrl");        amfString(d, tcUrl);
        amfKey(d, "fpad");         d.writeByte(0x01); d.writeByte(0);
        amfKey(d, "capabilities"); amfNumber(d, 239);
        amfKey(d, "audioCodecs");  amfNumber(d, 3575);
        amfKey(d, "videoCodecs");  amfNumber(d, 252);
        amfKey(d, "videoFunction"); amfNumber(d, 1);
        amfKey(d, "objectEncoding"); amfNumber(d, 0);
        d.writeByte(0); d.writeByte(0); d.writeByte(0x09);
        d.flush();
        writeMessage(CSID_COMMAND, TYPE_AMF0, 0, 0, b.toByteArray());
    }

    /** args: String, Number, Boolean or null, AMF0-encoded in order. */
    private void sendCommand(String name, double txn, int msid, Object... args) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(b);
        amfString(d, name);
        amfNumber(d, txn);
        for (Object arg : args) {
            if (arg == null) d.writeByte(0x05);
            else if (arg instanceof String) amfString(d, (String) arg);
            else if (arg instanceof Number) amfNumber(d, ((Number) arg).doubleValue());
            else if (arg instanceof Boolean) { d.writeByte(0x01); d.writeByte((Boolean) arg ? 1 : 0); }
        }
        d.flush();
        writeMessage(CSID_COMMAND, TYPE_AMF0, 0, msid, b.toByteArray());
    }

    private static void amfString(DataOutputStream d, String s) throws IOException {
        byte[] bytes = s.getBytes("UTF-8");
        d.writeByte(0x02); d.writeShort(bytes.length); d.write(bytes);
    }

    private static void amfKey(DataOutputStream d, String s) throws IOException {
        byte[] bytes = s.getBytes("UTF-8");
        d.writeShort(bytes.length); d.write(bytes);
    }

    private static void amfNumber(DataOutputStream d, double v) throws IOException {
        d.writeByte(0x00); d.writeDouble(v);
    }

    // ------------------------------------------------------------------
    // Incoming chunks
    // ------------------------------------------------------------------

    private static final class InChunk {
        long ts, delta;
        int len, type, msid;
        boolean extTs;
        final ByteArrayOutputStream buf = new ByteArrayOutputStream();
    }

    private void readLoop() {
        Map<Integer, InChunk> chunks = new HashMap<>();
        try {
            while (!stopped) {
                int basic = readByte();
                int fmt = basic >> 6, csid = basic & 0x3F;
                if (csid == 0) csid = 64 + readByte();
                else if (csid == 1) csid = 64 + readByte() + 256 * readByte();
                InChunk c = chunks.get(csid);
                if (c == null) { c = new InChunk(); chunks.put(csid, c); }
                switch (fmt) {
                    case 0: {
                        byte[] h = readFully(11);
                        c.ts = u24(h, 0); c.delta = 0;
                        c.len = u24(h, 3); c.type = h[6] & 0xFF;
                        c.msid = (h[7] & 0xFF) | ((h[8] & 0xFF) << 8)
                                | ((h[9] & 0xFF) << 16) | ((h[10] & 0xFF) << 24);
                        c.extTs = c.ts == 0xFFFFFF;
                        if (c.extTs) c.ts = u32(readFully(4), 0);
                        c.buf.reset();
                        break;
                    }
                    case 1: {
                        byte[] h = readFully(7);
                        c.delta = u24(h, 0); c.len = u24(h, 3); c.type = h[6] & 0xFF;
                        c.extTs = c.delta == 0xFFFFFF;
                        if (c.extTs) c.delta = u32(readFully(4), 0);
                        c.ts += c.delta; c.buf.reset();
                        break;
                    }
                    case 2: {
                        c.delta = u24(readFully(3), 0);
                        c.extTs = c.delta == 0xFFFFFF;
                        if (c.extTs) c.delta = u32(readFully(4), 0);
                        c.ts += c.delta; c.buf.reset();
                        break;
                    }
                    default: {  // fmt3: continuation, or new message reusing header
                        if (c.buf.size() == 0 && c.len > 0) {
                            c.ts += c.delta;
                            if (c.extTs) c.ts = u32(readFully(4), 0);
                        } else if (c.extTs) {
                            readFully(4);  // extended timestamp repeated per chunk
                        }
                        break;
                    }
                }
                int remaining = c.len - c.buf.size();
                if (remaining < 0) throw new IOException("Bad RTMP chunk");
                if (remaining > 0) {
                    byte[] data = readFully(Math.min(inChunkSize, remaining));
                    c.buf.write(data, 0, data.length);
                }
                if (c.buf.size() >= c.len) {
                    byte[] payload = c.buf.toByteArray();
                    c.buf.reset();
                    dispatch(c.type, payload);
                }
                maybeSendAck();
            }
        } catch (Exception e) {
            if (!stopped) fail(e instanceof EOFException
                    ? "Server closed the connection" : "RTMP read failed");
        }
    }

    private void dispatch(int type, byte[] payload) {
        try {
            switch (type) {
                case TYPE_SET_CHUNK:
                    if (payload.length >= 4) {
                        int size = (int) (u32(payload, 0) & 0x7FFFFFFF);
                        if (size > 0) inChunkSize = size;
                    }
                    break;
                case TYPE_WINDOW_ACK:
                    if (payload.length >= 4) windowAckSize = u32(payload, 0);
                    break;
                case TYPE_USER_CONTROL:
                    if (payload.length >= 6 && u16(payload, 0) == 6) {  // ping -> pong
                        byte[] pong = new byte[6];
                        pong[1] = 7;
                        System.arraycopy(payload, 2, pong, 2, 4);
                        writeMessage(CSID_CONTROL, TYPE_USER_CONTROL, 0, 0, pong);
                    }
                    break;
                case TYPE_AMF3:  // leading 0x00 then AMF0
                    if (payload.length > 1)
                        onCommand(amfParse(payload, 1));
                    break;
                case TYPE_AMF0:
                    onCommand(amfParse(payload, 0));
                    break;
                default:
                    break;  // ack / abort / peer bandwidth / media: ignore
            }
        } catch (Exception ignored) {
            // A malformed server message must not kill the stream.
        }
    }

    private void maybeSendAck() {
        long window = windowAckSize;
        if (window <= 0 || bytesReceived - lastAckSent < window) return;
        lastAckSent = bytesReceived;
        try { writeMessage(CSID_CONTROL, TYPE_ACK, 0, 0, u32(bytesReceived)); }
        catch (Exception ignored) {}
    }

    @SuppressWarnings("unchecked")
    private void onCommand(List<Object> values) {
        if (values.isEmpty() || !(values.get(0) instanceof String)) return;
        String name = (String) values.get(0);
        double txn = values.size() > 1 && values.get(1) instanceof Number
                ? ((Number) values.get(1)).doubleValue() : 0;
        if (name.equals("_result")) {
            synchronized (stateLock) {
                if (txn == 1) connectState = 1;
                else if (txn == 2) {
                    if (values.size() > 3 && values.get(3) instanceof Number)
                        streamId = (int) ((Number) values.get(3)).doubleValue();
                    createState = streamId > 0 ? 1 : -1;
                }
                stateLock.notifyAll();
            }
        } else if (name.equals("_error")) {
            fail("RTMP command rejected" + descriptionOf(values));
        } else if (name.equals("onStatus") && values.size() > 3
                && values.get(3) instanceof Map) {
            Map<String, Object> info = (Map<String, Object>) values.get(3);
            Object codeObj = info.get("code");
            String code = codeObj instanceof String ? (String) codeObj : "";
            if (code.equals("NetStream.Publish.Start")) {
                synchronized (stateLock) { publishState = 1; stateLock.notifyAll(); }
            } else if (code.equals("NetConnection.Connect.Success")) {
                synchronized (stateLock) {
                    if (connectState == 0) connectState = 1;
                    stateLock.notifyAll();
                }
            } else if (code.contains("Failed") || code.contains("Rejected")
                    || code.contains("BadName") || code.contains("Denied")
                    || code.contains("InvalidApp")) {
                fail("RTMP error: " + code + descriptionOf(values));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static String descriptionOf(List<Object> values) {
        for (Object v : values) {
            if (v instanceof Map) {
                Object d = ((Map<String, Object>) v).get("description");
                if (d instanceof String && !((String) d).isEmpty())
                    return " (" + d + ")";  // sanitized by fail()
            }
        }
        return "";
    }

    // Minimal AMF0 reader: number, boolean, string, object, null, ECMA
    // array, strict array, date, long string.
    private static List<Object> amfParse(byte[] data, int offset) {
        List<Object> values = new ArrayList<>();
        int[] pos = {offset};
        while (pos[0] < data.length) {
            Object v = amfRead(data, pos);
            if (v == AMF_END) break;
            values.add(v);
        }
        return values;
    }

    private static final Object AMF_END = new Object();

    private static Object amfRead(byte[] d, int[] pos) {
        if (pos[0] >= d.length) return AMF_END;
        int type = d[pos[0]++] & 0xFF;
        switch (type) {
            case 0x00: {  // number
                if (pos[0] + 8 > d.length) { pos[0] = d.length; return AMF_END; }
                long bits = 0;
                for (int i = 0; i < 8; i++) bits = (bits << 8) | (d[pos[0]++] & 0xFFL);
                return Double.longBitsToDouble(bits);
            }
            case 0x01:
                return pos[0] < d.length && d[pos[0]++] != 0;
            case 0x02: {
                int len = u16At(d, pos);
                return amfUtf8(d, pos, len);
            }
            case 0x03:
            case 0x08: {  // object / ECMA array (skip count for 0x08)
                if (type == 0x08) pos[0] += 4;
                Map<String, Object> map = new HashMap<>();
                while (pos[0] + 2 <= d.length) {
                    int len = u16At(d, pos);
                    if (len == 0) { pos[0]++; break; }  // 00 00 09 terminator
                    String k = amfUtf8(d, pos, len);
                    Object v = amfRead(d, pos);
                    if (v == AMF_END) break;
                    map.put(k, v);
                }
                return map;
            }
            case 0x05:
            case 0x06:
                return null;
            case 0x0A: {  // strict array
                long count = pos[0] + 4 <= d.length ? u32(d, pos[0]) : 0;
                pos[0] += 4;
                List<Object> list = new ArrayList<>();
                for (long i = 0; i < count && pos[0] < d.length; i++) {
                    Object v = amfRead(d, pos);
                    if (v == AMF_END) break;
                    list.add(v);
                }
                return list;
            }
            case 0x0B:  // date
                pos[0] += 10;
                return null;
            case 0x0C: {  // long string
                long len = pos[0] + 4 <= d.length ? u32(d, pos[0]) : 0;
                pos[0] += 4;
                return amfUtf8(d, pos, (int) Math.min(len, Integer.MAX_VALUE));
            }
            default:
                pos[0] = d.length;
                return AMF_END;
        }
    }

    private static int u16At(byte[] d, int[] pos) {
        if (pos[0] + 2 > d.length) { pos[0] = d.length; return 0; }
        int v = ((d[pos[0]] & 0xFF) << 8) | (d[pos[0] + 1] & 0xFF);
        pos[0] += 2;
        return v;
    }

    private static String amfUtf8(byte[] d, int[] pos, int len) {
        int n = Math.max(0, Math.min(len, d.length - pos[0]));
        String s;
        try { s = new String(d, pos[0], n, "UTF-8"); }
        catch (Exception e) { s = ""; }
        pos[0] += n;
        return s;
    }

    // ------------------------------------------------------------------
    // Byte helpers
    // ------------------------------------------------------------------

    private int readByte() throws IOException {
        int b = in.read();
        if (b < 0) throw new EOFException();
        bytesReceived++;
        return b;
    }

    private byte[] readFully(int n) throws IOException {
        byte[] buf = new byte[n];
        int got = 0;
        while (got < n) {
            int r = in.read(buf, got, n - got);
            if (r < 0) throw new EOFException();
            got += r;
        }
        bytesReceived += n;
        return buf;
    }

    private static int u16(byte[] d, int off) {
        return ((d[off] & 0xFF) << 8) | (d[off + 1] & 0xFF);
    }

    private static int u24(byte[] d, int off) {
        return ((d[off] & 0xFF) << 16) | ((d[off + 1] & 0xFF) << 8) | (d[off + 2] & 0xFF);
    }

    private static long u32(byte[] d, int off) {
        return ((d[off] & 0xFFL) << 24) | ((d[off + 1] & 0xFFL) << 16)
                | ((d[off + 2] & 0xFFL) << 8) | (d[off + 3] & 0xFFL);
    }

    private static byte[] csd(MediaFormat format, String name) {
        try {
            if (!format.containsKey(name)) return null;
            ByteBuffer buf = format.getByteBuffer(name);
            if (buf == null) return null;
            ByteBuffer dup = buf.duplicate();
            dup.rewind();
            byte[] bytes = new byte[dup.remaining()];
            dup.get(bytes);
            return bytes.length > 0 ? bytes : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Split Annex-B into NAL units (start codes removed, trailing
     *  zero_byte of a 4-byte start code trimmed). Empty if no start code. */
    private static List<byte[]> splitAnnexB(byte[] data) {
        List<byte[]> nals = new ArrayList<>();
        int i = 0, nalStart = -1;
        while (i + 2 < data.length) {
            if (data[i] == 0 && data[i + 1] == 0 && data[i + 2] == 1) {
                if (nalStart >= 0) addNal(nals, data, nalStart, i);
                i += 3;
                nalStart = i;
            } else if (i + 3 < data.length && data[i] == 0 && data[i + 1] == 0
                    && data[i + 2] == 0 && data[i + 3] == 1) {
                if (nalStart >= 0) addNal(nals, data, nalStart, i);
                i += 4;
                nalStart = i;
            } else {
                i++;
            }
        }
        if (nalStart >= 0 && nalStart < data.length) addNal(nals, data, nalStart, data.length);
        return nals;
    }

    private static void addNal(List<byte[]> nals, byte[] data, int start, int end) {
        while (end > start && data[end - 1] == 0) end--;  // trailing zero_byte(s)
        if (end > start) nals.add(Arrays.copyOfRange(data, start, end));
    }

    private static byte[] stripStartCode(byte[] data) {
        if (data.length >= 4 && data[0] == 0 && data[1] == 0 && data[2] == 0 && data[3] == 1)
            return Arrays.copyOfRange(data, 4, data.length);
        if (data.length >= 3 && data[0] == 0 && data[1] == 0 && data[2] == 1)
            return Arrays.copyOfRange(data, 3, data.length);
        return data;
    }

    private static boolean looksLikeAvcc(byte[] data) {
        int offset = 0, count = 0;
        while (offset + 4 <= data.length) {
            long len = u32(data, offset);
            if (len <= 0 || offset + 4 + len > data.length) return false;
            int type = data[offset + 4] & 0x1F;
            if (type == 0 || type > 12) return false;
            offset += 4 + (int) len;
            count++;
        }
        return count > 0 && offset == data.length;
    }

    private static boolean isAdts(byte[] data) { return isAdts(data, 0); }

    private static boolean isAdts(byte[] data, int offset) {
        return data.length - offset >= 2
                && (data[offset] & 0xFF) == 0xFF && (data[offset + 1] & 0xF0) == 0xF0;
    }

    private static int sampleRateIndex(int rate) {
        int[] rates = {96000, 88200, 64000, 48000, 44100, 32000,
                24000, 22050, 16000, 12000, 11025, 8000, 7350};
        for (int i = 0; i < rates.length; i++) if (rates[i] == rate) return i;
        int best = 4, bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < rates.length; i++) {
            int diff = Math.abs(rates[i] - rate);
            if (diff < bestDiff) { bestDiff = diff; best = i; }
        }
        return best;
    }

    private static byte[] makeAsc(int profile, int sfIndex, int channels) {
        int type = profile >= 1 && profile <= 4 ? profile : 2;  // default AAC-LC
        int sf = Math.max(0, Math.min(12, sfIndex));
        int ch = channels >= 1 && channels <= 7 ? channels : 2;
        return new byte[]{
                (byte) ((type << 3) | (sf >> 1)),
                (byte) (((sf & 1) << 7) | (ch << 3))};
    }
}
