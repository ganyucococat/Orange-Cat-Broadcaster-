package com.orangecat.broadcaster.test;
import android.graphics.Bitmap;
import android.media.projection.MediaProjection;
import java.util.*;
// Shared state between MainActivity, recorder and bubble service.
public class Engine {
    public static MainActivity activity;
    public static volatile boolean recording, streaming, backgroundMode, micMuted, hasProjection, bubbleServiceRunning;
    public static volatile Bitmap screenFrame;
    // Capture persistence (0.17, Cat: "streamed screen persistent,
    // loading is the last resort"). Opening the bubble / clicking out
    // of the captured app makes a single-app capture pause: frames
    // simply stop arriving (static screen) or turn near-black (app
    // lost focus). That is NOT a dead feed. 0.16 showed the Loading
    // spinner after 1.5s without a frame or instantly on black, so
    // every bubble tap flipped the stream to Loading. Now the last
    // good frame is frozen on stream, full opacity, and the spinner
    // only appears as a last resort:
    //   - no good frame ever, CAPTURE_NO_FRAME_MS after capture start
    //   - continuous near-black frames for CAPTURE_BLACK_MS
    //   - no frames at all for CAPTURE_NO_FEED_MS after the last good
    // Any good frame instantly returns to live and resets all timers.
    public static final long CAPTURE_NO_FRAME_MS=4000;
    public static final long CAPTURE_BLACK_MS=30000;
    public static final long CAPTURE_NO_FEED_MS=90000;
    public static volatile Bitmap screenLastGoodFrame;
    public static volatile long screenFrameAt, screenLastGoodAt;
    public static volatile long screenBlackSince, captureStartedAt;
    public static volatile boolean screenFrameNearBlack;
    public static void resetCaptureState(){
        screenFrame=null; screenLastGoodFrame=null;
        screenFrameAt=0; screenLastGoodAt=0;
        screenBlackSince=0; captureStartedAt=0;
        screenFrameNearBlack=false;
    }
    public static void onCaptureFrame(Bitmap frame,boolean black,long now){
        screenFrame=frame; screenFrameAt=now;
        screenFrameNearBlack=black;
        if(black){
            if(screenBlackSince==0) screenBlackSince=now;
        }else{
            screenBlackSince=0;
            screenLastGoodFrame=frame; screenLastGoodAt=now;
        }
    }
    // Best frame to show right now: live frame, or the frozen last
    // good frame while the captured app is paused/black.
    public static Bitmap captureDisplayFrame(){
        if(screenFrame!=null&&!screenFrameNearBlack) return screenFrame;
        return screenLastGoodFrame;
    }
    public static boolean captureLoading(){
        if(!hasProjection) return false;
        long now=System.currentTimeMillis();
        if(screenLastGoodFrame==null){
            // Never had a feed: brief grace for the first frame, then
            // Loading is honest (nothing to freeze).
            return captureStartedAt>0
                && now-captureStartedAt>CAPTURE_NO_FRAME_MS;
        }
        if(screenFrameNearBlack&&screenBlackSince>0
                && now-screenBlackSince>CAPTURE_BLACK_MS) return true;
        return screenLastGoodAt>0
            && now-screenLastGoodAt>CAPTURE_NO_FEED_MS
            && now-screenFrameAt>CAPTURE_NO_FEED_MS;
    }
    // Kept for compatibility; now means "show the Loading spinner".
    public static boolean captureStaleOrBlack(){ return captureLoading(); }
    public static volatile MediaProjection projection;
    public static volatile String captureError;
    public static final ArrayList<String> activeSceneNames = new ArrayList<>();
    public static volatile String currentSceneName = "";
    // Audio panel / mic (0.08)
    public static volatile float micGain = 1f;          // 0..2
    public static volatile String micSelection = "auto"; // auto | device id
    public static volatile String micDeviceLabel = "Auto";
    public static volatile double micLevel, mediaLevel, captureLevel;
    public static volatile long micClipUntil, mediaClipUntil;
    // Transition overlay state drawn over scene (record/stream + prep)
    public static volatile Bitmap transitionBmp; // null = black
    public static volatile float transitionAlpha = 0f; // 0..1
    public static volatile boolean transitioning = false;
}
