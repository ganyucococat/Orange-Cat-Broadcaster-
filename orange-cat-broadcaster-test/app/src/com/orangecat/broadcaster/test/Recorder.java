package com.orangecat.broadcaster.test;
import android.content.Context;
import android.graphics.Canvas;
import android.media.*;
import android.media.projection.MediaProjection;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;

// Internal compositor recorder: scene drawn into H.264 encoder surface,
// audio mixed on an independent sample clock and encoded AAC, muxed MP4.
//
// 0.05 audio rework (Cat 0.04 test: mic AND media audio both missing in
// Active + Background). Root causes in 0.04:
//  - The mixer was driven by mic.read(): music was only mixed inside
//    `if (micRead > 0)`, so a dead/silenced mic killed media audio too and
//    no audio samples were queued at all.
//  - The PNG-mouth AudioRecord was stop()/release()d without joining its
//    reader thread, then the recorder immediately created a second
//    AudioRecord; Android commonly leaves the new one uninitialised or
//    silenced while the old one is still tearing down. State was never
//    checked, and read errors were silently swallowed in a busy loop.
//  - Only music layers were mixed; video-layer audio was never decoded,
//    and device/internal audio (game/app sound in Background) was not
//    captured at all.
// Fixes: sample-clock mixer that always queues AAC frames, verified mic
// creation with source/rate fallbacks and error recovery, music + video
// layer audio decoded into the mix, AudioPlaybackCapture internal audio
// when a MediaProjection is available (Background), sample-count audio
// timestamps, encoded samples buffered until the muxer starts (no
// lock-held waiting), and live level/error stats for the UI.
public class Recorder {
    private static final String TAG = "OCBRecorder";
    static final int SR = 44100, FRAME = 1024;

    public interface FrameDrawer { void draw(Canvas c,int w,int h); }
    public interface LevelListener { void onLevel(double rms,short[] pcm,int n); }
    public interface EncodedSink {
        void onFormat(boolean video,MediaFormat format);
        void onSample(boolean video,byte[] data,long ptsUs,boolean keyframe);
    }

    // One scene media layer whose audio track is decoded into the mix
    // (music and video layers). startPosMs syncs roughly to the layer
    // player's current position when recording starts.
    public static class MediaSpec {
        public Uri uri; public boolean loop,mute; public float volume=.8f;
        public long startPosMs; public String label="";
        // 0.27: a video layer with no audio track (e.g. a montage,
        // which is silent by design) is not an error and must not
        // mask a real music decode failure behind one shared warning.
        public boolean isVideo=false;
        public MediaSpec(Uri u,boolean l,boolean m,float v,long pos,String label){
            uri=u; loop=l; mute=m; volume=v; startPosMs=pos; this.label=label;
        }
    }
    // Back-compat name.
    public static class MusicSpec extends MediaSpec {
        public MusicSpec(Uri u,boolean l,boolean m,float v){ super(u,l,m,v,0,"music"); }
    }

    private final int width,height;
    private final FrameDrawer drawer; private final LevelListener level;
    private final Context ctx;
    private volatile MediaProjection projection; // nullable; Background only
    private volatile int projectionGen=0;
    private final java.util.concurrent.atomic.AtomicBoolean stopped=
        new java.util.concurrent.atomic.AtomicBoolean(false);
    private MediaCodec videoCodec,audioCodec; private MediaMuxer muxer;
    private Surface inputSurface;
    private volatile boolean running;
    private Thread videoThread,audioThread,micThread,captureThread,webCaptureThread;
    private EncodedSink sink; private boolean webAudio;
    // 0.28Test double-audio fix (Cat): when a Screen Capture layer is
    // live in the current scene, the screen-capture audio is the ONLY
    // non-mic source (it already contains everything playing on the
    // device, scene music/video included) and the decoded scene
    // music/video + web capture are turned OFF in the mix. When the
    // scene has no screen-capture layer (or capture is not live:
    // Active mode, target change in flight, projection stopped),
    // only the scene assets audio is recorded and internal capture
    // does not run at all.
    private volatile boolean screenCaptureAudio;
    private volatile int captureGen=0;
    private MediaFormat videoFormat,audioFormat;
    private volatile boolean muxerWantVideoKey=true;
    private int videoTrack=-1,audioTrack=-1; private boolean muxerStarted;
    // 0.25: per-track muxer timestamp base, reset when a recording file
    // starts, so a file started after the encoder has been running
    // (stream first, record later) still begins near pts 0 on BOTH
    // tracks instead of carrying a large offset some players treat as
    // a missing/silent audio track. RTMP sink keeps global pts.
    private long muxBaseVideo=-1,muxBaseAudio=-1,lastMuxVideo=-1,lastMuxAudio=-1;
    private final Object muxerLock=new Object();
    private long startNs,firstVideoPts=-1,firstAudioPts=-1,lastVideoPts=-1,lastAudioPts=-1;
    private final List<MediaDecoder> decoders =
        Collections.synchronizedList(new ArrayList<>());
    private final ShortRing micRing = new ShortRing(SR*2);          // mono
    private final ShortRing captureRing = new ShortRing(SR*2*2);    // stereo
    private volatile AudioRecord micRecord, captureRecord, webCaptureRecord;
    // 0.26: Android built-in noise suppression effect on the mic
    // (toggle in bubble Settings); profile subtraction is separate,
    // in the mixer (NoiseSuppressor).
    private volatile android.media.audiofx.NoiseSuppressor nsEffect;
    private final NoiseSuppressor noiseSuppressor=new NoiseSuppressor();
    public void setNoiseSuppressionEnabled(boolean on){
        android.media.audiofx.NoiseSuppressor e=nsEffect;
        if(e!=null) try{ e.setEnabled(on); }catch(Throwable ignored){}
    }
    private void attachNoiseEffect(AudioRecord rec){
        releaseNoiseEffect();
        if(rec==null) return;
        try{
            if(android.media.audiofx.NoiseSuppressor.isAvailable()){
                nsEffect=android.media.audiofx.NoiseSuppressor.create(
                    rec.getAudioSessionId());
                if(nsEffect!=null) nsEffect.setEnabled(NoiseSuppressor.enabled);
            }
        }catch(Throwable e){ Log.w(TAG,"noise suppressor effect failed",e); }
    }
    private void releaseNoiseEffect(){
        android.media.audiofx.NoiseSuppressor e=nsEffect; nsEffect=null;
        if(e!=null) try{ e.release(); }catch(Throwable ignored){}
    }
    private final ShortRing webRing = new ShortRing(SR*2*2);
    private volatile int micRate=SR;
    private volatile int currentMicDeviceId=-1; private long lastMicCheck;
    // Mic watchdog (0.16): Cat's mic died mid-stream (PNGtuber mouth
    // dead too) and only a scene change revived it. Track the last good
    // read; a watchdog thread recreates the AudioRecord (preferred
    // device) on read errors, sustained exact-zero frames, or a read
    // stalled >2s while recording/streaming.
    private volatile long lastMicReadAt, lastMicRestartAt;
    private volatile boolean micRestartRequested;
    public volatile int micWatchdogRestarts;
    private Thread micWatchdogThread;
    // USB mic hot-plug (0.16 update): Cat had to plug out/in to
    // reconnect. AudioDeviceCallback re-acquires automatically when a
    // USB/preferred mic is added (even if it returns with the same id)
    // and falls back to the device mic on removal, while keeping
    // watching for the USB mic to return. No unplug/replug or scene
    // change needed.
    private AudioDeviceCallback micDeviceCallback;
    private volatile long recorderStartedAt;

    // Live stats for UI / diagnostics.
    public volatile double micRms, mediaRms, captureRms;
    public volatile double micPeak, mediaPeak, capturePeak;
    public volatile String micError, captureError, mediaError;
    public volatile long audioFramesQueued, micSamplesRead, captureSamplesRead;

    public Recorder(Context c,int w,int h,FrameDrawer d,LevelListener l,
                    List<MediaSpec> specs,MediaProjection proj){
        ctx=c.getApplicationContext(); width=w%2==0?w:w-1; height=h%2==0?h:h-1;
        drawer=d; level=l; projection=proj;
        if(specs!=null) for(MediaSpec s:specs) decoders.add(new MediaDecoder(ctx,s));
    }

    public void setSink(EncodedSink sk){ sink=sk;
        if(sk!=null){ if(videoFormat!=null)sk.onFormat(true,videoFormat);
                       if(audioFormat!=null)sk.onFormat(false,audioFormat); } }
    public void setWebAudio(boolean w){ webAudio=w; }
    public boolean isScreenCaptureAudio(){ return screenCaptureAudio&&projection!=null; }
    // Audio routing changed (scene switch / target change / capture
    // start-stop): restart the playback-capture threads with the new
    // config and clear stale ring audio so the old source cannot
    // bleed into the new one as an echo/double.
    public synchronized void setAudioRouting(boolean screenLive,boolean web){
        if(screenCaptureAudio==screenLive&&webAudio==web) return;
        screenCaptureAudio=screenLive; webAudio=web;
        restartCaptureThreads();
    }
    private void restartCaptureThreads(){
        captureGen++;
        AudioRecord cr=captureRecord; if(cr!=null) stopOnly(cr);
        AudioRecord wr=webCaptureRecord; if(wr!=null) stopOnly(wr);
        captureRing.clear(); webRing.clear();
        if(!running||projection==null) return;
        final int gen=captureGen;
        if(screenCaptureAudio){
            captureThread=new Thread(()->captureLoop(gen),"ocb-capture");
            captureThread.start();
        }else if(webAudio){
            webCaptureThread=new Thread(()->webCaptureLoop(gen),"ocb-webcapture");
            webCaptureThread.start();
        }
    }
    private int videoBitrate=0; // 0 = high default
    public void setVideoBitrate(int bps){ videoBitrate=bps; }
    // Record target changed: old projection is stopped, so playback-
    // capture AudioRecords bound to it are dead. Restart capture threads
    // on the new projection (generation check ends old loops).
    public synchronized void updateProjection(MediaProjection proj){
        if(projection==proj) return;
        projection=proj; projectionGen++;
        // Target changed / capture stopped: capture threads bound to
        // the old projection are dead. Restart per current routing;
        // with proj==null the mixer falls back to scene assets only.
        restartCaptureThreads();
    }
    public boolean isRunning(){ return running; }
    public synchronized void startRecordingFile(ParcelFileDescriptor pfd) throws Exception {
        synchronized(muxerLock){
            if(muxer!=null) return;
            muxer=new MediaMuxer(pfd.getFileDescriptor(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            videoTrack=-1; audioTrack=-1; muxerStarted=false; muxerWantVideoKey=true;
            muxBaseVideo=-1; muxBaseAudio=-1; lastMuxVideo=-1; lastMuxAudio=-1;
            pending.clear(); pendingBytes=0;
            if(videoFormat!=null) videoTrack=muxer.addTrack(videoFormat);
            if(audioFormat!=null) audioTrack=muxer.addTrack(audioFormat);
            if(videoTrack>=0&&audioTrack>=0){ muxer.start(); muxerStarted=true; }
        }
    }
    public synchronized void stopRecordingFile(){
        synchronized(muxerLock){
            try{ if(muxer!=null){ if(muxerStarted)muxer.stop(); muxer.release(); } }
            catch(Throwable e){ Log.e(TAG,"muxer stop failed",e); }
            muxer=null; muxerStarted=false; videoTrack=-1; audioTrack=-1;
            pending.clear(); pendingBytes=0;
        }
    }
    public void start(ParcelFileDescriptor pfd) throws Exception {
        MediaFormat vf=MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,width,height);
        vf.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        vf.setInteger(MediaFormat.KEY_BIT_RATE,videoBitrate>0?videoBitrate:(int)Math.min(16_000_000L,(long)width*height*6));
        vf.setInteger(MediaFormat.KEY_FRAME_RATE,30);
        // 0.27 lag fix: keyframe every 1s caused periodic encode
        // spikes; 2s is the streaming standard. Realtime priority +
        // operating rate tell the encoder to keep up, not save power.
        vf.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,2);
        try{ vf.setInteger(MediaFormat.KEY_OPERATING_RATE,30); }catch(Exception ignored){}
        try{ vf.setInteger(MediaFormat.KEY_PRIORITY,0); }catch(Exception ignored){}
        videoCodec=MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        videoCodec.configure(vf,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
        inputSurface=videoCodec.createInputSurface(); videoCodec.start();
        MediaFormat af=MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC,SR,2);
        af.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        af.setInteger(MediaFormat.KEY_BIT_RATE,192_000);
        af.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,32768);
        audioCodec=MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        audioCodec.configure(af,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE); audioCodec.start();
        if(pfd!=null) muxer=new MediaMuxer(pfd.getFileDescriptor(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        stopped.set(false); running=true; startNs=System.nanoTime();
        synchronized(decoders){ for(MediaDecoder md:decoders) md.start(); }
        recorderStartedAt=System.currentTimeMillis();
        registerMicDeviceCallback();
        lastMicReadAt=System.currentTimeMillis();
        micThread=new Thread(this::micLoop,"ocb-mic"); micThread.start();
        micWatchdogThread=new Thread(this::micWatchdog,"ocb-mic-watchdog");
        micWatchdogThread.start();
        if(projection!=null&&(screenCaptureAudio||webAudio)){
            final int gen=captureGen;
            if(screenCaptureAudio){
                captureThread=new Thread(()->captureLoop(gen),"ocb-capture");
                captureThread.start();
            }else if(webAudio){
                webCaptureThread=new Thread(()->webCaptureLoop(gen),"ocb-webcapture");
                webCaptureThread.start();
            }
        }
        videoThread=new Thread(this::videoLoop,"ocb-video");
        audioThread=new Thread(this::audioLoop,"ocb-audio");
        videoThread.start(); audioThread.start();
    }

    // Replace media-layer audio sources (scene switched mid-record).
    public void updateMediaSpecs(List<MediaSpec> specs){
        // Same audio file in new scene: keep decoder running (no cut/reset),
        // only volume/mute/loop adjust to new scene levels.
        ArrayList<MediaDecoder> old;
        synchronized(decoders){
            old=new ArrayList<>(decoders); decoders.clear();
            if(specs!=null) for(MediaSpec s:specs){
                MediaDecoder keep=null;
                for(MediaDecoder md:old)
                    // 0.25: never keep a dead decoder (errored/finished/
                    // stalled) just because the uri matches — that left
                    // scene music/video silent in the mix while the
                    // layer players played aloud.
                    if(md.alive&&md.spec.uri!=null&&md.spec.uri.equals(s.uri)){ keep=md; break; }
                if(keep!=null){
                    old.remove(keep);
                    keep.spec.mute=s.mute; keep.spec.volume=s.volume;
                    keep.spec.loop=s.loop; keep.spec.label=s.label; keep.spec.isVideo=s.isVideo;
                    decoders.add(keep);
                }else{
                    MediaDecoder md=new MediaDecoder(ctx,s);
                    decoders.add(md); if(running) md.start();
                }
            }
        }
        for(MediaDecoder md:old) md.stop();
    }
    // Audio panel: mute stops music, unmute restarts it from the beginning
    // (so a finished non-loop track plays again). Volume applies live.
    public void setMediaMuteVolume(String uriStr,boolean mute,float volume){
        synchronized(decoders){
            for(int i=0;i<decoders.size();i++){
                MediaDecoder md=decoders.get(i);
                if(md.spec.uri==null||!md.spec.uri.toString().equals(uriStr)) continue;
                boolean was=md.spec.mute;
                md.spec.volume=volume; md.spec.mute=mute;
                if(was&&!mute&&running){ // restart from start
                    md.stop();
                    MediaSpec ns=new MediaSpec(md.spec.uri,md.spec.loop,false,volume,0,md.spec.label);
                    MediaDecoder fresh=new MediaDecoder(ctx,ns);
                    decoders.set(i,fresh); fresh.start();
                }
            }
        }
    }

    public void setMediaLoop(String uriStr,boolean loop){
        synchronized(decoders){
            for(MediaDecoder md:decoders)
                if(md.spec.uri!=null&&md.spec.uri.toString().equals(uriStr))
                    md.spec.loop=loop;
        }
    }

    // ---------- mic ----------
    private AudioRecord createMic(){
        int[][] tries={
            {MediaRecorder.AudioSource.MIC,SR},
            {MediaRecorder.AudioSource.VOICE_RECOGNITION,SR},
            {MediaRecorder.AudioSource.CAMCORDER,SR},
            {MediaRecorder.AudioSource.MIC,48000},
            {MediaRecorder.AudioSource.MIC,16000},
        };
        for(int[] t:tries){
            AudioRecord rec=null;
            try{
                int min=AudioRecord.getMinBufferSize(t[1],
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
                if(min<=0) continue;
                rec=new AudioRecord(t[0],t[1],AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,Math.max(min,t[1]/2));
                if(rec.getState()!=AudioRecord.STATE_INITIALIZED){
                    Log.e(TAG,"mic uninitialised source="+t[0]+" rate="+t[1]);
                    rec.release(); continue;
                }
                try{
                    android.media.AudioDeviceInfo dev=MicDevices.desired(ctx);
                    if(dev!=null){ rec.setPreferredDevice(dev);
                        Engine.micDeviceLabel=MicDevices.label(dev);
                        currentMicDeviceId=dev.getId(); }
                }catch(Exception ignored){}
                rec.startRecording();
                if(rec.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING){
                    Log.e(TAG,"mic not recording source="+t[0]+" rate="+t[1]);
                    rec.release(); continue;
                }
                micRate=t[1]; // remember sample rate for resampling
                micError=null;
                attachNoiseEffect(rec);
                Log.i(TAG,"mic ok source="+t[0]+" rate="+t[1]);
                return rec;
            }catch(Exception e){
                Log.e(TAG,"mic create failed source="+t[0]+" rate="+t[1],e);
                if(rec!=null) try{rec.release();}catch(Exception ignored){}
            }
        }
        micError="Microphone could not be opened (permission or in use by another app)";
        return null;
    }
    static boolean isUsbMic(AudioDeviceInfo d){
        int t=d.getType();
        return t==AudioDeviceInfo.TYPE_USB_DEVICE
            ||t==AudioDeviceInfo.TYPE_USB_HEADSET;
    }
    void forceMicRestart(String reason){
        long now=System.currentTimeMillis();
        Log.w(TAG,"mic hot-plug: "+reason+", re-acquiring mic");
        micError="Microphone reconnecting…";
        micRestartRequested=true;
        lastMicRestartAt=now; micWatchdogRestarts++;
        AudioRecord rec=micRecord;
        if(rec!=null) stopOnly(rec); // unblocks read; micLoop recreates
        // If micRecord is null the micLoop retry picks the new device.
    }
    void registerMicDeviceCallback(){
        try{
            AudioManager am=(AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE);
            if(am==null||micDeviceCallback!=null) return;
            micDeviceCallback=new AudioDeviceCallback(){
                public void onAudioDevicesAdded(AudioDeviceInfo[] added){
                    if(!running) return;
                    // Ignore any initial-registration burst right at start.
                    if(System.currentTimeMillis()-recorderStartedAt<3000) return;
                    for(AudioDeviceInfo d:added){
                        boolean preferred=false;
                        try{
                            AudioDeviceInfo want=MicDevices.desired(ctx);
                            preferred=want!=null&&want.getId()==d.getId();
                        }catch(Exception ignored){}
                        if(isUsbMic(d)||preferred){
                            if(System.currentTimeMillis()-lastMicRestartAt<2000)
                                return; // debounce multi-device events
                            forceMicRestart("device added "+MicDevices.label(d));
                            return;
                        }
                    }
                }
                public void onAudioDevicesRemoved(AudioDeviceInfo[] removed){
                    if(!running) return;
                    for(AudioDeviceInfo d:removed){
                        if(isUsbMic(d)||d.getId()==currentMicDeviceId){
                            // Fall back (device mic) and keep watching
                            // for the USB mic to return via this callback.
                            forceMicRestart("device removed "+MicDevices.label(d)
                                +" — falling back, watching for USB return");
                            return;
                        }
                    }
                }
            };
            am.registerAudioDeviceCallback(micDeviceCallback,null);
        }catch(Throwable e){
            Log.e(TAG,"registerAudioDeviceCallback failed",e);
        }
    }
    void unregisterMicDeviceCallback(){
        try{
            AudioManager am=(AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE);
            if(am!=null&&micDeviceCallback!=null)
                am.unregisterAudioDeviceCallback(micDeviceCallback);
        }catch(Throwable ignored){}
        micDeviceCallback=null;
    }
    private void micWatchdog(){
        while(running){
            sleep(500);
            if(!running) break;
            long now=System.currentTimeMillis();
            AudioRecord rec=micRecord;
            if(rec!=null&&lastMicReadAt>0&&now-lastMicReadAt>2000
                    &&now-lastMicRestartAt>4000){
                // read() blocked/stalled >2s: stop it to unblock the mic
                // thread, which recreates on the preferred device.
                Log.w(TAG,"mic watchdog: read stalled "
                    +(now-lastMicReadAt)+"ms, recreating mic");
                micError="Microphone stalled, restarting…";
                micRestartRequested=true;
                lastMicRestartAt=now; micWatchdogRestarts++;
                stopOnly(rec);
            }
        }
    }
    private void micLoop(){
        short[] buf=new short[FRAME];
        int errors=0;
        long zeroSince=0;
        while(running){
            AudioRecord rec=micRecord;
            if(rec==null){
                rec=createMic(); micRecord=rec;
                if(rec==null){ sleep(700); continue; }
                errors=0; zeroSince=0;
                lastMicReadAt=System.currentTimeMillis();
                micRestartRequested=false;
            }
            // USB hot-plug / selection change mid-record: recreate on desired device
            long nowMs=System.currentTimeMillis();
            if(nowMs-lastMicCheck>1000){
                lastMicCheck=nowMs;
                try{
                    android.media.AudioDeviceInfo dev=MicDevices.desired(ctx);
                    if(dev!=null&&dev.getId()!=currentMicDeviceId){
                        Log.i(TAG,"mic device switch -> "+MicDevices.label(dev));
                        stopRelease(rec); if(micRecord==rec) micRecord=null; continue;
                    }
                }catch(Exception ignored){}
            }
            int n;
            try{ n=rec.read(buf,0,buf.length); }
            catch(Throwable e){ n=-1; }
            if(!running) break;
            if(micRestartRequested){
                // Watchdog stopped this record (stalled read): recreate
                // immediately on the preferred device.
                Log.w(TAG,"mic watchdog: recreating mic after stall");
                stopRelease(rec);
                if(micRecord==rec) micRecord=null;
                micRestartRequested=false; errors=0; zeroSince=0;
                sleep(200); continue;
            }
            if(n>0){
                errors=0; micSamplesRead+=n;
                lastMicReadAt=System.currentTimeMillis();
                // Sustained exact-zero frames = dead/silenced mic (a
                // quiet room still has a noise floor). Recreate, with a
                // cooldown so a legitimately silent device is not churned.
                boolean allZero=true;
                for(int i=0;i<n;i++) if(buf[i]!=0){ allZero=false; break; }
                long nowZ=System.currentTimeMillis();
                if(allZero){
                    if(zeroSince==0) zeroSince=nowZ;
                    else if(nowZ-zeroSince>2500&&nowZ-lastMicRestartAt>10000){
                        Log.w(TAG,"mic watchdog: zero frames for "
                            +(nowZ-zeroSince)+"ms, recreating mic");
                        micError="Microphone silent, restarting…";
                        lastMicRestartAt=nowZ; micWatchdogRestarts++;
                        stopRelease(rec);
                        if(micRecord==rec) micRecord=null;
                        zeroSince=0; sleep(300); continue;
                    }
                }else zeroSince=0;
                int rate=micRate;
                if(rate==SR){
                    // 0.26: raw mic feeds noise-profile capture
                    NoiseSuppressor.feedCapture(buf,n);
                    micRing.offer(buf,0,n);
                }else{
                    // linear resample to 44.1k
                    int out=(int)((long)n*SR/rate);
                    short[] rs=new short[Math.max(1,out)];
                    for(int i=0;i<out;i++){
                        double pos=(double)i*rate/SR;
                        int i0=Math.min(n-1,(int)pos), i1=Math.min(n-1,i0+1);
                        double f=pos-i0;
                        rs[i]=(short)(buf[i0]*(1-f)+buf[i1]*f);
                    }
                    NoiseSuppressor.feedCapture(rs,rs.length);
                    micRing.offer(rs,0,rs.length);
                }
            }else{
                if(++errors>25){
                    Log.e(TAG,"mic watchdog: read failing ("+n+"), recreating mic");
                    micError="Microphone read failing, retrying…";
                    lastMicRestartAt=System.currentTimeMillis();
                    micWatchdogRestarts++;
                    stopRelease(rec);
                    if(micRecord==rec) micRecord=null;
                    errors=0; zeroSince=0; sleep(300);
                }else sleep(10);
            }
        }
    }

    // ---------- internal / device audio (Background, projection) ----------
    // Screen-capture audio (0.28Test): only runs while a Screen
    // Capture layer is live, and is then the sole non-mic source, so
    // it must include our own app (scene music/video players) as
    // well as the captured app/screen. The decoded scene assets are
    // muted in the mixer in this mode — recording both was the
    // double/echo Cat reported.
    private void captureLoop(int gen){
        AudioRecord rec=null;
        MediaProjection proj=projection;
        if(proj==null) return;
        try{
            try{ ((AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE))
                .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL); }
            catch(Exception ignored){}
            AudioPlaybackCaptureConfiguration cfg=
                new AudioPlaybackCaptureConfiguration.Builder(proj)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .build();
            AudioFormat fmt=new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SR)
                .setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build();
            int min=AudioRecord.getMinBufferSize(SR,
                AudioFormat.CHANNEL_IN_STEREO,AudioFormat.ENCODING_PCM_16BIT);
            rec=new AudioRecord.Builder()
                .setAudioFormat(fmt)
                .setAudioPlaybackCaptureConfig(cfg)
                .setBufferSizeInBytes(Math.max(min,SR*2))
                .build();
            if(rec.getState()!=AudioRecord.STATE_INITIALIZED){
                captureError="Internal audio capture unavailable on this device";
                rec.release(); return;
            }
            captureRecord=rec;
            rec.startRecording();
            Log.i(TAG,"internal audio capture started");
            short[] buf=new short[FRAME*2];
            int errors=0;
            while(running&&gen==captureGen){
                int n;
                try{ n=rec.read(buf,0,buf.length); }catch(Throwable e){ n=-1; }
                if(!running||gen!=captureGen) break;
                if(n>0){ errors=0; captureSamplesRead+=n/2; captureRing.offer(buf,0,n); }
                else if(++errors>80){
                    captureError="Internal audio capture stopped (app may block capture)";
                    break;
                }else sleep(10);
            }
        }catch(Throwable e){
            Log.e(TAG,"internal audio capture failed",e);
            captureError="Internal audio capture failed: "+e.getMessage();
        }finally{
            stopRelease(rec);
            if(captureRecord==rec) captureRecord=null;
        }
    }

    // Own-app playback capture: WebView/web-layer audio attempt (0.06).
    // Separate from internal capture (which excludes our UID to avoid
    // double-counting music/video players already decoded into the mix).
    private void webCaptureLoop(int gen){
        AudioRecord rec=null;
        MediaProjection proj=projection;
        if(proj==null) return;
        try{
            try{ ((AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE))
                .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL); }
            catch(Exception ignored){}
            AudioPlaybackCaptureConfiguration cfg=
                new AudioPlaybackCaptureConfiguration.Builder(proj)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .addMatchingUid(android.os.Process.myUid())
                    .build();
            AudioFormat fmt=new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SR)
                .setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build();
            int min=AudioRecord.getMinBufferSize(SR,
                AudioFormat.CHANNEL_IN_STEREO,AudioFormat.ENCODING_PCM_16BIT);
            rec=new AudioRecord.Builder().setAudioFormat(fmt)
                .setAudioPlaybackCaptureConfig(cfg)
                .setBufferSizeInBytes(Math.max(min,SR*2)).build();
            if(rec.getState()!=AudioRecord.STATE_INITIALIZED){
                captureError="Web audio capture unavailable on this device";
                rec.release(); return;
            }
            webCaptureRecord=rec; rec.startRecording();
            Log.i(TAG,"web audio capture started");
            short[] buf=new short[FRAME*2]; int errors=0;
            while(running&&gen==captureGen){
                int n; try{ n=rec.read(buf,0,buf.length); }catch(Throwable e){ n=-1; }
                if(!running||gen!=captureGen) break;
                if(n>0){ errors=0; webRing.offer(buf,0,n); }
                else if(++errors>80) break; else sleep(10);
            }
        }catch(Throwable e){
            Log.e(TAG,"web audio capture failed",e);
            captureError="Web audio capture failed: "+e.getMessage();
        }finally{
            stopRelease(rec);
            if(webCaptureRecord==rec) webCaptureRecord=null;
        }
    }
    // ---------- video ----------
    private long ptsUs(){ return (System.nanoTime()-startNs)/1000; }
    private void videoLoop(){
        MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
        long interval=1_000_000_000L/30, next=System.nanoTime();
        while(running){
            long now=System.nanoTime();
            if(now>=next){
                Canvas c=null;
                try{ c=inputSurface.lockCanvas(null); if(c!=null) drawer.draw(c,width,height); }
                catch(Exception ignored){}
                finally{ if(c!=null) try{inputSurface.unlockCanvasAndPost(c);}catch(Exception ignored){} }
                // 0.27: stay on the 30fps cadence grid. The old
                // next=now+interval shifted phase after every slow
                // frame, giving irregular 32-47ms intervals (judder;
                // measured 24.6fps in Cat's uploaded recording).
                next+=interval;
                if(next<now) next+=interval*((now-next)/interval+1);
            }
            drain(videoCodec,info,true,2000);
        }
        try{videoCodec.signalEndOfInputStream();}catch(Exception ignored){}
        drainUntilEos(videoCodec,info,true);
    }

    // ---------- mixer (sample clock, independent of any one source) ----------
    private void audioLoop(){
        MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
        short[] micFrame=new short[FRAME];
        short[] capFrame=new short[FRAME*2]; short[] webFrame=new short[FRAME*2];
        long framesDone=0;
        long periodNs=(long)FRAME*1_000_000_000L/SR;
        long nextTick=System.nanoTime()+periodNs;
        while(running){
            Arrays.fill(micFrame,(short)0);
            Arrays.fill(capFrame,(short)0); Arrays.fill(webFrame,(short)0);
            micRing.poll(micFrame,FRAME);
            // 0.26: profile noise subtraction on the mic only (music /
            // video / capture untouched). No-op without a profile.
            noiseSuppressor.process(micFrame);
            // 0.28Test: capture-sole-source only while projection is
            // actually live; the moment it stops (target change,
            // scene without screen layer handled by routing) the
            // decoded scene assets come back on their own.
            boolean captureSole=screenCaptureAudio&&projection!=null;
            if(captureSole) captureRing.poll(capFrame,FRAME*2);
            else if(projection!=null&&webAudio) webRing.poll(webFrame,FRAME*2);
            reviveDeadDecoders();
            ArrayList<MediaDecoder> decs;
            synchronized(decoders){ decs=new ArrayList<>(decoders); }
            int[][] media=new int[decs.size()][];
            for(int d=0;d<decs.size();d++) media[d]=decs.get(d).nextFrames(FRAME);

            boolean muted=Engine.micMuted;
            double micSum=0,mediaSum=0,capSum=0;
            short[] stereo=new short[FRAME*2];
            float gain=Engine.micGain;
            for(int i=0;i<FRAME;i++){
                int micV=muted?0:(int)(micFrame[i]*gain);
                if(Math.abs(micV)>=32700) Engine.micClipUntil=System.currentTimeMillis()+600;
                int l=micV+capFrame[i*2]+webFrame[i*2], r=micV+capFrame[i*2+1]+webFrame[i*2+1];
                int ml=0,mr=0;
                for(int d=0;d<decs.size()&&!captureSole;d++){
                    MediaSpec s=decs.get(d).spec;
                    if(s.mute) continue;
                    ml+=(int)(media[d][i*2]*s.volume);
                    mr+=(int)(media[d][i*2+1]*s.volume);
                }
                l+=ml; r+=mr;
                if(Math.abs(ml)>=32700||Math.abs(mr)>=32700)
                    Engine.mediaClipUntil=System.currentTimeMillis()+600;
                micSum+=(double)micV*micV;
                mediaSum+=((double)ml*ml+(double)mr*mr)/2;
                capSum+=((double)capFrame[i*2]*capFrame[i*2]
                        +(double)capFrame[i*2+1]*capFrame[i*2+1])/2;
                stereo[i*2]=(short)clamp(l);
                stereo[i*2+1]=(short)clamp(r);
            }
            micRms=Math.sqrt(micSum/FRAME)/32768.0;
            mediaRms=Math.sqrt(mediaSum/FRAME)/32768.0;
            captureRms=Math.sqrt(capSum/FRAME)/32768.0;
            Engine.micLevel=micRms; Engine.mediaLevel=mediaRms; Engine.captureLevel=captureRms;
            if(micRms>micPeak)micPeak=micRms;
            if(mediaRms>mediaPeak)mediaPeak=mediaRms;
            if(captureRms>capturePeak)capturePeak=captureRms;
            // PNG mouth is driven from this mixer level every frame, so
            // it revives by itself as soon as the watchdog-restarted mic
            // delivers audio again (no scene change needed).
            if(level!=null) try{ level.onLevel(muted?0:micRms,micFrame,FRAME); }
                catch(Throwable ignored){}

            byte[] bytes=new byte[FRAME*4];
            ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                .asShortBuffer().put(stereo);
            long pts=framesDone*1_000_000L/SR;
            boolean queued=false;
            for(int attempt=0;attempt<3&&!queued&&running;attempt++){
              try{
                int idx=audioCodec.dequeueInputBuffer(10000);
                if(idx>=0){
                    ByteBuffer b=audioCodec.getInputBuffer(idx);
                    if(b!=null){
                        b.clear();
                        int put=Math.min(bytes.length,b.remaining());
                        b.put(bytes,0,put);
                        audioCodec.queueInputBuffer(idx,0,put,pts,0);
                        queued=true; audioFramesQueued+=FRAME;
                    }
                }else drain(audioCodec,info,false,0);
              }catch(Throwable e){ Log.e(TAG,"audio queue failed",e); break; }
            }
            if(!queued&&running) Log.w(TAG,"audio encoder input unavailable, frame dropped");
            framesDone+=FRAME;
            drain(audioCodec,info,false,0);
            long sleepNs=nextTick-System.nanoTime();
            if(sleepNs>0) sleep(sleepNs/1_000_000,(int)(sleepNs%1_000_000));
            nextTick+=periodNs;
            long now=System.nanoTime();
            if(nextTick<now-periodNs*4) nextTick=now+periodNs; // fell behind; resync
        }
        try{
            int idx=audioCodec.dequeueInputBuffer(10000);
            if(idx>=0) audioCodec.queueInputBuffer(idx,0,0,
                framesDone*1_000_000L/SR,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        }catch(Exception ignored){}
        drainUntilEos(audioCodec,info,false);
    }
    // 0.25 decoder watchdog: a music/video decoder that errored,
    // finished early (seek past end) or stalled must not leave the
    // scene audio out of the recording while it plays aloud. Restart
    // it (bounded retries, backoff); a non-loop track that finished
    // normally is left finished.
    // 0.27: mediaError is the first real per-decoder error, so a
    // silent montage can no longer hide a music decode failure.
    void refreshMediaError(){
        String err=null;
        synchronized(decoders){
            for(MediaDecoder md:decoders) if(md.error!=null){ err=md.error; break; }
        }
        mediaError=err;
    }
    private long lastReviveCheck;
    private void reviveDeadDecoders(){
        long now=System.currentTimeMillis();
        if(now-lastReviveCheck<1000) return;
        lastReviveCheck=now;
        synchronized(decoders){
            for(int i=0;i<decoders.size();i++){
                MediaDecoder md=decoders.get(i);
                if(md.alive&&md.retries>0&&md.framesDecoded>200
                        &&now-md.lastFrameAt<2000) md.retries=0;
                if(md.spec.mute) continue;
                boolean stalled=md.alive&&md.lastFrameAt>0
                    &&now-md.lastFrameAt>5000&&md.ring.size()==0;
                boolean dead=!md.alive&&!md.finishedNormally;
                if(!dead&&!stalled) continue;
                if(now-md.startedAt<3000) continue;
                // 0.27: no hard retry cap (5 failures used to leave
                // music dead for the whole recording); back off
                // 3s -> 30s instead. Retries reset after a decoder
                // delivers frames successfully for a while (below).
                long backoff=Math.min(30000,3000L<<Math.min(3,md.retries));
                if(now-md.lastReviveAt<backoff&&md.retries>0) continue;
                Log.w(TAG,"reviving media decoder "+md.spec.label
                    +(stalled?" (stalled)":" (dead)")
                    +" retry "+(md.retries+1));
                md.stop();
                long pos=md.retries==0
                    ? md.spec.startPosMs+(now-md.startedAt) : 0;
                MediaSpec ns=new MediaSpec(md.spec.uri,md.spec.loop,
                    md.spec.mute,md.spec.volume,pos,md.spec.label);
                ns.isVideo=md.spec.isVideo;
                MediaDecoder fresh=new MediaDecoder(ctx,ns);
                fresh.retries=md.retries+1;
                fresh.lastReviveAt=now;
                fresh.error=md.error;
                decoders.set(i,fresh);
                fresh.start();
            }
        }
    }
    private static int clamp(int v){ return Math.max(-32768,Math.min(32767,v)); }
    private static void sleep(long ms){ sleep(ms,0); }
    private static void sleep(long ms,int ns){
        try{ Thread.sleep(Math.max(0,ms),Math.max(0,ns)); }
        catch(InterruptedException ignored){}
    }

    // ---------- muxing ----------
    private static class Pending{
        boolean video; byte[] data; MediaCodec.BufferInfo info;
        Pending(boolean v,byte[] d,MediaCodec.BufferInfo i){
            video=v; data=d;
            info=new MediaCodec.BufferInfo();
            info.set(0,d.length,i.presentationTimeUs,i.flags);
        }
    }
    private final ArrayList<Pending> pending=new ArrayList<>();
    private long pendingBytes;

    private void normalise(MediaCodec.BufferInfo info,boolean video){
        if(video){
            if(firstVideoPts<0) firstVideoPts=info.presentationTimeUs;
            info.presentationTimeUs-=firstVideoPts;
            if(info.presentationTimeUs<=lastVideoPts) info.presentationTimeUs=lastVideoPts+1000;
            lastVideoPts=info.presentationTimeUs;
        }else{
            if(firstAudioPts<0) firstAudioPts=info.presentationTimeUs;
            info.presentationTimeUs-=firstAudioPts;
            if(info.presentationTimeUs<=lastAudioPts) info.presentationTimeUs=lastAudioPts+1000;
            lastAudioPts=info.presentationTimeUs;
        }
        if(info.presentationTimeUs<0) info.presentationTimeUs=0;
    }
    // File-local pts: first sample of each track in a recording file
    // becomes ~0 (video waits for a keyframe). Returns -1 to skip.
    private long muxPtsFor(boolean video,long pts,boolean key){
        if(video){
            if(muxBaseVideo<0){
                if(muxerWantVideoKey&&!key) return -1;
                muxerWantVideoKey=false; muxBaseVideo=pts; lastMuxVideo=-1;
            }
            long mp=Math.max(0,pts-muxBaseVideo);
            if(mp<=lastMuxVideo) mp=lastMuxVideo+1000;
            lastMuxVideo=mp; return mp;
        }else{
            if(muxBaseAudio<0){ muxBaseAudio=pts; lastMuxAudio=-1; }
            long mp=Math.max(0,pts-muxBaseAudio);
            if(mp<=lastMuxAudio) mp=lastMuxAudio+1000;
            lastMuxAudio=mp; return mp;
        }
    }
    // Returns true when EOS sample seen.
    private boolean drain(MediaCodec codec,MediaCodec.BufferInfo info,boolean video,long timeout){
        int idx;
        try{
        while((idx=codec.dequeueOutputBuffer(info,timeout))!=MediaCodec.INFO_TRY_AGAIN_LATER){
            if(idx==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                MediaFormat fmt=codec.getOutputFormat();
                if(video) videoFormat=fmt; else audioFormat=fmt;
                if(sink!=null) try{sink.onFormat(video,fmt);}catch(Exception e){}
                synchronized(muxerLock){
                    if(muxer!=null){
                    if(video&&videoTrack<0) videoTrack=muxer.addTrack(fmt);
                    else if(!video&&audioTrack<0) audioTrack=muxer.addTrack(fmt);
                    }
                    if(muxer!=null&&videoTrack>=0&&audioTrack>=0&&!muxerStarted){
                        muxer.start(); muxerStarted=true;
                        pending.sort(Comparator.comparingLong(p->p.info.presentationTimeUs));
                        for(Pending p:pending){
                            try{muxer.writeSampleData(p.video?videoTrack:audioTrack,
                                ByteBuffer.wrap(p.data),p.info);}catch(Exception e){
                                Log.e(TAG,"pending mux write failed",e);
                            }
                        }
                        pending.clear(); pendingBytes=0;
                    }
                }
            }else if(idx>=0){
                ByteBuffer buf=codec.getOutputBuffer(idx);
                boolean eos=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
                if(buf!=null&&info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
                    normalise(info,video);
                    buf.position(info.offset); buf.limit(info.offset+info.size);
                    boolean key=(info.flags&MediaCodec.BUFFER_FLAG_KEY_FRAME)!=0;
                    if(sink!=null){
                        byte[] copy=new byte[info.size];
                        ByteBuffer dup=buf.duplicate(); dup.get(copy);
                        try{sink.onSample(video,copy,info.presentationTimeUs,key);}
                        catch(Exception e){}
                    }
                    synchronized(muxerLock){
                        if(muxer!=null){
                            long muxPts=muxPtsFor(video,info.presentationTimeUs,key);
                            if(muxPts>=0){
                                MediaCodec.BufferInfo mi=new MediaCodec.BufferInfo();
                                mi.set(0,info.size,muxPts,info.flags);
                                if(muxerStarted){
                                    try{muxer.writeSampleData(
                                        video?videoTrack:audioTrack,buf,mi);}
                                    catch(Exception e){ Log.e(TAG,"mux write failed",e); }
                                }else if(pendingBytes<16_000_000L){
                                    byte[] copy=new byte[info.size];
                                    buf.get(copy);
                                    pending.add(new Pending(video,copy,mi));
                                    pendingBytes+=copy.length;
                                }
                            }
                        }
                    }
                }
                try{ codec.releaseOutputBuffer(idx,false); }catch(Throwable ignored){}
                if(eos) return true;
            }
        }
        }catch(Throwable e){ Log.e(TAG,"drain failed video="+video,e); return true; }
        return false;
    }
    private void drainUntilEos(MediaCodec codec,MediaCodec.BufferInfo info,boolean video){
        long deadline=System.currentTimeMillis()+5000;
        while(System.currentTimeMillis()<deadline){
            if(drain(codec,info,video,100000)) return;
        }
    }
    // AudioRecord.stop() on an uninitialised record throws
    // IllegalStateException (GitHub WiFiAudioStreaming #2): check state.
    static void stopRelease(AudioRecord rec){
        if(rec==null) return;
        try{ if(rec.getState()==AudioRecord.STATE_INITIALIZED
                &&rec.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)
            rec.stop(); }catch(Throwable ignored){}
        try{ rec.release(); }catch(Throwable ignored){}
    }
    static void stopOnly(AudioRecord rec){
        if(rec==null) return;
        try{ if(rec.getState()==AudioRecord.STATE_INITIALIZED
                &&rec.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)
            rec.stop(); }catch(Throwable ignored){}
    }
    public void stop(){
        if(!stopped.compareAndSet(false,true)) return; // idempotent
        running=false; projectionGen++; captureGen++;
        unregisterMicDeviceCallback();
        // Unblock reader threads first.
        AudioRecord m=micRecord; stopOnly(m);
        stopOnly(captureRecord); stopOnly(webCaptureRecord);
        synchronized(decoders){ for(MediaDecoder md:decoders) md.stop(); }
        join(videoThread); join(audioThread); join(micThread); join(captureThread); join(webCaptureThread);
        join(micWatchdogThread);
        releaseNoiseEffect();
        stopRelease(m); micRecord=null;
        stopRelease(captureRecord); captureRecord=null;
        stopRelease(webCaptureRecord); webCaptureRecord=null;
        try{if(videoCodec!=null){videoCodec.stop();videoCodec.release();}}catch(Throwable ignored){}
        try{if(audioCodec!=null){audioCodec.stop();audioCodec.release();}}catch(Throwable ignored){}
        try{if(inputSurface!=null)inputSurface.release();}catch(Throwable ignored){}
        stopRecordingFile(); if(sink!=null)try{sink.onSample(false,new byte[0],-1,false);}catch(Throwable ignored){}
        Log.i(TAG,"stopped micPeak="+micPeak+" mediaPeak="+mediaPeak
            +" capturePeak="+capturePeak+" micSamples="+micSamplesRead
            +" captureSamples="+captureSamplesRead+" audioFrames="+audioFramesQueued);
    }
    private static void join(Thread t){
        if(t!=null) try{t.join(6000);}catch(Exception ignored){}
    }

    // Bounded interleaved-short ring. offer() drops oldest when full
    // (live sources); putBlocking() applies backpressure (file decoders).
    static class ShortRing {
        private final short[] buf; private int head,size;
        ShortRing(int cap){ buf=new short[cap]; }
        synchronized void offer(short[] src,int off,int n){
            for(int i=0;i<n;i++){
                if(size==buf.length){ head=(head+1)%buf.length; size--; }
                buf[(head+size)%buf.length]=src[off+i]; size++;
            }
            notifyAll();
        }
        synchronized boolean putBlocking(short l,short r,java.util.function.BooleanSupplier run){
            while(size+2>buf.length){
                if(!run.getAsBoolean()) return false;
                try{ wait(50); }catch(InterruptedException e){ return false; }
            }
            buf[(head+size)%buf.length]=l; size++;
            buf[(head+size)%buf.length]=r; size++;
            return true;
        }
        synchronized int size(){ return size; }
        synchronized void clear(){ head=0; size=0; notifyAll(); }
        // Fill dst[0..n), zero-padding underrun. Returns samples taken.
        synchronized int poll(short[] dst,int n){
            int take=Math.min(n,size);
            for(int i=0;i<take;i++) dst[i]=buf[(head+i)%buf.length];
            head=(head+take)%buf.length; size-=take;
            notifyAll();
            return take;
        }
    }

    // Decodes a media file's audio track to 44.1k stereo PCM for mixing.
    class MediaDecoder {
        final Context ctx; final MediaSpec spec;
        final ShortRing ring=new ShortRing(SR*2*2);
        volatile boolean run; Thread thread;
        volatile boolean alive, finishedNormally;
        volatile long startedAt, lastFrameAt, framesDecoded;
        volatile String error; // 0.27 per-decoder, aggregated to mediaError
        int retries; long lastReviveAt;
        MediaDecoder(Context c,MediaSpec s){ctx=c;spec=s;}
        void start(){ run=true; alive=true; startedAt=System.currentTimeMillis();
            lastFrameAt=startedAt;
            thread=new Thread(this::loop,"ocb-media"); thread.start(); }
        void stop(){ run=false; alive=false;
            if(thread!=null) thread.interrupt(); }
        // FRAME stereo frames as interleaved ints, zero-padded on underrun.
        // Always drains (even when muted) so unmuting is not stale.
        int[] nextFrames(int frames){
            short[] tmp=new short[frames*2];
            ring.poll(tmp,frames*2);
            int[] out=new int[frames*2];
            for(int i=0;i<tmp.length;i++) out[i]=tmp[i];
            return out;
        }
        void loop(){
            boolean first=true;
            while(run){
                MediaExtractor ex=new MediaExtractor(); MediaCodec codec=null;
                ParcelFileDescriptor pfd=null;
                try{
                    // 0.25: open via file descriptor first (robust for
                    // SAF/content uris), then context uri, then path.
                    try{
                        pfd=ctx.getContentResolver()
                            .openFileDescriptor(spec.uri,"r");
                        if(pfd!=null) ex.setDataSource(pfd.getFileDescriptor());
                        else ex.setDataSource(ctx,spec.uri,null);
                    }catch(Exception e1){
                        try{ ex.setDataSource(ctx,spec.uri,null); }
                        catch(Exception e2){
                            String path=spec.uri.getPath();
                            if(path==null) throw e2;
                            ex.setDataSource(path);
                        }
                    }
                    int track=-1; MediaFormat fmt=null;
                    for(int i=0;i<ex.getTrackCount();i++){
                        MediaFormat f=ex.getTrackFormat(i);
                        String mime=f.getString(MediaFormat.KEY_MIME);
                        if(mime!=null&&mime.startsWith("audio/")){track=i;fmt=f;break;}
                    }
                    if(track<0){
                        // Silent video layer (montage) = expected, log
                        // only. A music layer with no audio is an error.
                        if(spec.isVideo) Log.i(TAG,"no audio track in video "+spec.label);
                        else error="No audio track in "+spec.label;
                        refreshMediaError();
                        alive=false; finishedNormally=true;
                        return;
                    }
                    ex.selectTrack(track);
                    if(first&&spec.startPosMs>0)
                        ex.seekTo(spec.startPosMs*1000L,MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                    first=false;
                    int[] rate={fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)};
                    int[] channels={fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                        ?fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT):2};
                    int[] pcmEnc={AudioFormat.ENCODING_PCM_16BIT};
                    try{ fmt.setInteger(MediaFormat.KEY_PCM_ENCODING,
                        AudioFormat.ENCODING_PCM_16BIT); }catch(Exception ignored){}
                    // 0.27: some decoders reject KEY_PCM_ENCODING or
                    // the extractor format as-is; fall back stepwise
                    // instead of dying (music silently missing).
                    try{
                        codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
                        codec.configure(fmt,null,null,0); codec.start();
                    }catch(Exception codecErr){
                        Log.w(TAG,"decoder configure failed, retrying plain "+spec.label,codecErr);
                        try{ if(codec!=null) codec.release(); }catch(Exception ignored){}
                        codec=null;
                        MediaFormat plain=new MediaFormat();
                        plain.setString(MediaFormat.KEY_MIME,fmt.getString(MediaFormat.KEY_MIME));
                        plain.setInteger(MediaFormat.KEY_SAMPLE_RATE,rate[0]);
                        plain.setInteger(MediaFormat.KEY_CHANNEL_COUNT,channels[0]);
                        if(fmt.containsKey("csd-0"))
                            plain.setByteBuffer("csd-0",fmt.getByteBuffer("csd-0"));
                        if(fmt.containsKey("csd-1"))
                            plain.setByteBuffer("csd-1",fmt.getByteBuffer("csd-1"));
                        String decName=null;
                        try{ decName=new MediaCodecList(MediaCodecList.REGULAR_CODECS)
                            .findDecoderForFormat(plain); }catch(Exception ignored){}
                        codec=decName!=null?MediaCodec.createByCodecName(decName)
                            :MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
                        codec.configure(plain,null,null,0); codec.start();
                    }
                    MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
                    boolean inputDone=false,outputDone=false;
                    double resamplePos=0;
                    ArrayList<int[]> pendingFrames=new ArrayList<>();
                    while(run&&!outputDone){
                        if(!inputDone){
                            int idx=codec.dequeueInputBuffer(10000);
                            if(idx>=0){
                                ByteBuffer b=codec.getInputBuffer(idx);
                                int size=b==null?-1:ex.readSampleData(b,0);
                                if(size<0){
                                    codec.queueInputBuffer(idx,0,0,0,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                    inputDone=true;
                                }else{
                                    codec.queueInputBuffer(idx,0,size,ex.getSampleTime(),0);
                                    ex.advance();
                                }
                            }
                        }
                        int out=codec.dequeueOutputBuffer(info,10000);
                        if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                            MediaFormat of=codec.getOutputFormat();
                            if(of.containsKey(MediaFormat.KEY_SAMPLE_RATE))
                                rate[0]=of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                            if(of.containsKey(MediaFormat.KEY_CHANNEL_COUNT))
                                channels[0]=of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                            if(of.containsKey(MediaFormat.KEY_PCM_ENCODING))
                                pcmEnc[0]=of.getInteger(MediaFormat.KEY_PCM_ENCODING);
                        }else if(out>=0){
                            ByteBuffer b=codec.getOutputBuffer(out);
                            if(b!=null&&info.size>0){
                                framesDecoded++; lastFrameAt=System.currentTimeMillis();
                                if(error!=null){ error=null; refreshMediaError(); }
                                b.position(info.offset); b.limit(info.offset+info.size);
                                int ch=Math.max(1,channels[0]);
                                if(pcmEnc[0]==AudioFormat.ENCODING_PCM_FLOAT){
                                    java.nio.FloatBuffer fb=b.order(
                                        java.nio.ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
                                    int frames=fb.remaining()/ch;
                                    for(int i=0;i<frames;i++){
                                        float l=fb.get(i*ch);
                                        float r=ch>1?fb.get(i*ch+1):l;
                                        pendingFrames.add(new int[]{
                                            clamp((int)(l*32767)),clamp((int)(r*32767))});
                                    }
                                }else{
                                    java.nio.ShortBuffer sb=b.order(
                                        java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                                    int frames=sb.remaining()/ch;
                                    for(int i=0;i<frames;i++){
                                        int l=sb.get(i*ch);
                                        int r=ch>1?sb.get(i*ch+1):l;
                                        pendingFrames.add(new int[]{l,r});
                                    }
                                }
                                // Linear-interpolation resample to 44.1k with
                                // backpressure (blocking ring put, no drops).
                                double step=(double)rate[0]/SR;
                                while(resamplePos+1<pendingFrames.size()){
                                    int i0=(int)resamplePos;
                                    double f=resamplePos-i0;
                                    int[] a=pendingFrames.get(i0), c=pendingFrames.get(i0+1);
                                    short l=(short)clamp((int)(a[0]*(1-f)+c[0]*f));
                                    short r=(short)clamp((int)(a[1]*(1-f)+c[1]*f));
                                    if(!ring.putBlocking(l,r,()->run)) break;
                                    resamplePos+=step;
                                }
                                int consumed=(int)resamplePos;
                                if(consumed>0){
                                    pendingFrames.subList(0,
                                        Math.min(consumed,pendingFrames.size())).clear();
                                    resamplePos-=consumed;
                                }
                            }
                            if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)
                                outputDone=true;
                            codec.releaseOutputBuffer(out,false);
                        }
                    }
                }catch(Exception e){
                    Log.e(TAG,"media decode failed "+spec.label,e);
                    if(run){ error="Could not decode audio from "+spec.label;
                        refreshMediaError(); }
                    alive=false;
                    return;
                }finally{
                    try{if(codec!=null){codec.stop();codec.release();}}catch(Exception ignored){}
                    try{ex.release();}catch(Exception ignored){}
                    try{if(pfd!=null)pfd.close();}catch(Exception ignored){}
                }
                if(!spec.loop){ alive=false; finishedNormally=true; return; }
            }
        }
    }
}
