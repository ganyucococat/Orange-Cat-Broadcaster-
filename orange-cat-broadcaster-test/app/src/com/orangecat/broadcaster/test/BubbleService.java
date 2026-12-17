package com.orangecat.broadcaster.test;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.VirtualDisplay;
import android.media.AudioDeviceInfo;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

// Foreground service owning MediaProjection (0.06 crash fix) +
// Messenger-style chat-head bubble: Chat / Scenes / Audio / Hotkeys /
// Preview / Settings. (0.26: Hotkeys between Audio and Preview.)
public class BubbleService extends Service {
    public static final String ACTION_PROJECTION="ocb.PROJECTION";
    public static final String ACTION_SHOW_BUBBLE="ocb.SHOW_BUBBLE";
    public static final String ACTION_HIDE_BUBBLE="ocb.HIDE_BUBBLE";
    public static final String ACTION_STOP_CAPTURE="ocb.STOP_CAPTURE";
    // Mic foreground service only (no bubble head): keeps the mic +
    // meter + PNG mouth alive while other apps are foreground, incl.
    // Active-mode recording backgrounded by switching apps.
    public static final String ACTION_MIC_FGS="ocb.MIC_FGS";
    WindowManager wm; View bubble, panel, panelRoot, preview;
    WindowManager.LayoutParams bubbleLp, panelLp, previewLp;
    boolean locked=false; int currentTab=0;
    int noiseCountdownGen=0; // 0.26 noise-profile countdown ticker
    long lastChatVersion=-1; ChatStore.Listener chatListener; Runnable previewHide;
    VirtualDisplay virtualDisplay; ImageReader screenReader;
    Handler bgHandler; HandlerThread bgThread;
    final Handler ui=new Handler(Looper.getMainLooper());
    Bitmap previewBmp; Runnable chatPoll;
    int assertedFgsType=0; boolean foregroundAsserted=false;
    MediaProjection.Callback projectionCallback;
    int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density); }
    GradientDrawable roundBg(int c,float r){ GradientDrawable d=new GradientDrawable(); d.setColor(c); d.setCornerRadius(dp(r)); return d; }
    TextView tv(String s,float sz,int col,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(sz); t.setTextColor(col);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD); return t;
    }
    Button btn(String s,View.OnClickListener l){
        Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(15);
        b.setTextColor(Color.WHITE); b.setBackground(roundBg(Color.rgb(255,121,0),16));
        b.setPadding(dp(10),dp(8),dp(10),dp(8)); b.setOnClickListener(l); return b;
    }
    public IBinder onBind(Intent i){ return null; }
    public void onCreate(){ super.onCreate(); Engine.bubbleServiceRunning=true; }
    public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?null:intent.getAction();
        try{
            if(ACTION_PROJECTION.equals(action)){
                // Strict order: foreground (mediaProjection) FIRST, then
                // getMediaProjection, callback, createVirtualDisplay.
                // Research: mediaProjection type only after consent;
                // never re-assert microphone type from background.
                ensureForeground(true);
                int res=intent.getIntExtra("resultCode",0);
                Intent data=intent.getParcelableExtra("data");
                stopCaptureInternal(true);
                MediaProjectionManager mpm=(MediaProjectionManager)
                    getSystemService(MEDIA_PROJECTION_SERVICE);
                MediaProjection proj=mpm.getMediaProjection(res,data);
                if(proj==null) throw new IllegalStateException("getMediaProjection returned null");
                Engine.projection=proj; Engine.hasProjection=true; Engine.captureError=null;
                final MediaProjection mine=proj;
                projectionCallback=new MediaProjection.Callback(){
                    public void onStop(){
                        // Identity check: a stopped OLD projection (record
                        // target change) must not clear the NEW one.
                        if(Engine.projection!=mine) return;
                        Engine.resetCaptureState();
                        Engine.hasProjection=false;
                        Engine.projection=null;
                        // 0.28Test: capture died -> recorder must fall
                        // back to scene-assets audio immediately.
                        if(Engine.activity!=null)
                            Engine.activity.onProjectionStopped();
                        ui.post(()->{ try{ stopCaptureInternal(false); }
                            catch(Throwable ignored){} });
                    }
                };
                proj.registerCallback(projectionCallback,ui);
                try{ createCaptureDisplay(proj); }
                catch(Exception e){
                    // Don't leak a half-created session / single-use token.
                    stopCaptureInternal(true); throw e;
                }
                if(Engine.activity!=null) Engine.activity.onCaptureReady();
            }else if(ACTION_STOP_CAPTURE.equals(action)){
                // Stop path: do NOT call startForeground() again.
                // Re-asserting microphone/mediaProjection types while
                // backgrounded throws SecurityException (Android 14+
                // while-in-use rule; GitHub notify-kit #44).
                stopCaptureInternal(true);
                hideBubble();
                try{ stopForeground(STOP_FOREGROUND_REMOVE); }catch(Throwable ignored){}
                foregroundAsserted=false; assertedFgsType=0;
                stopSelf();
            }else if(ACTION_HIDE_BUBBLE.equals(action)){
                hideBubble(); updateNotification();
            }else if(ACTION_MIC_FGS.equals(action)){
                ensureForeground(Engine.hasProjection);
                updateNotification();
            }else{ // show bubble (recording/streaming background)
                ensureForeground(Engine.hasProjection);
                if(bubble==null) showBubble();
            }
        }catch(Throwable e){
            android.util.Log.e("OCBBubble","projection/service failed",e);
            Engine.captureError=String.valueOf(e.getMessage());
            if(ACTION_PROJECTION.equals(action)){
                Engine.hasProjection=false; Engine.projection=null;
                Engine.resetCaptureState();
            }
            final String msg=String.valueOf(e.getMessage());
            ui.post(()->{ try{ Toast.makeText(this,"Screen capture failed: "+msg,
                Toast.LENGTH_LONG).show(); }catch(Throwable ignored){} });
            try{ if(Engine.activity!=null) Engine.activity.onCaptureFailed(msg); }
            catch(Throwable ignored){}
            // If we never got foreground after startForegroundService(),
            // stop promptly instead of DidNotStartInTime crash.
            if(!foregroundAsserted){ try{ stopSelf(); }catch(Throwable ignored){} }
        }
        return START_STICKY;
    }
    Notification buildNotification(){
        String ch="ocb_record";
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)
            nm.createNotificationChannel(new NotificationChannel(ch,"Recording",NotificationManager.IMPORTANCE_LOW));
        Intent open=new Intent(this,MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,ch)
            .setContentTitle("Orange Cat Broadcaster Test")
            .setContentText((Engine.recording||Engine.streaming?"Recording/streaming":"Screen capture ready")
                +" \u2014 "+Engine.currentSceneName)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentIntent(pi).setOngoing(true).build();
    }
    void updateNotification(){
        if(!foregroundAsserted) return;
        try{ ((NotificationManager)getSystemService(NOTIFICATION_SERVICE))
            .notify(7,buildNotification()); }catch(Throwable ignored){}
    }
    // FGS types (0.16 background-mic fix): mediaProjection only after
    // consent, and microphone ALWAYS, asserted while the activity is
    // still visible (projection consent return / record-stream start,
    // before moveTaskToBack). Previously the projection path asserted
    // mediaProjection only and microphone was never added afterwards,
    // so Android silenced the mic (zero frames, dead meter/mouth) as
    // soon as another app came to the foreground. Re-asserting a
    // missing type later is attempted (succeeds when the app is
    // visible again); from background it throws SecurityException on
    // Android 14+ and we keep the existing foreground state.
    void ensureForeground(boolean projectionType){
        if(Build.VERSION.SDK_INT<29){
            if(!foregroundAsserted){ startForeground(7,buildNotification());
                foregroundAsserted=true; }
            else updateNotification();
            return;
        }
        int want=ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        if(projectionType) want|=ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
        if(foregroundAsserted&&(assertedFgsType&want)==want){ updateNotification(); return; }
        int type=assertedFgsType|want;
        if(type==0) type=ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        try{
            startForeground(7,buildNotification(),type);
            assertedFgsType=type; foregroundAsserted=true;
        }catch(Throwable e){
            android.util.Log.e("OCBBubble","startForeground type="+type+" failed",e);
            if(foregroundAsserted){ updateNotification(); return; }
            // Fall back to mediaProjection-only (e.g. mic permission not
            // granted), then microphone-only.
            int[] fallbacks={ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
                             ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE};
            for(int fb:fallbacks){
                if(!projectionType&&fb==ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
                    continue; // cannot assert mediaProjection without consent
                try{ startForeground(7,buildNotification(),fb);
                    assertedFgsType=fb; foregroundAsserted=true; return;
                }catch(Throwable ignored){}
            }
            throw new IllegalStateException("startForeground failed: "+e.getMessage());
        }
    }
    void createCaptureDisplay(MediaProjection proj){
        DisplayMetricsHolder dm=new DisplayMetricsHolder();
        android.util.DisplayMetrics m=getResources().getDisplayMetrics();
        int w=Math.min(1920,m.widthPixels), h=Math.min(1080,m.heightPixels);
        if(w%2==1)w--; if(h%2==1)h--;
        if(bgThread==null){ bgThread=new HandlerThread("ocb-capture-frames");
            bgThread.start(); bgHandler=new Handler(bgThread.getLooper()); }
        screenReader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);
        final long[] last={0};
        screenReader.setOnImageAvailableListener(reader->{
            long now=System.currentTimeMillis();
            Image img=null;
            try{
                img=reader.acquireLatestImage();
                if(img==null) return;
                if(now-last[0]<66) return; // ~15fps cap
                last[0]=now;
                Image.Plane plane=img.getPlanes()[0];
                int bw=plane.getRowStride()/plane.getPixelStride();
                Bitmap bmp=Bitmap.createBitmap(bw,img.getHeight(),Bitmap.Config.ARGB_8888);
                bmp.copyPixelsFromBuffer(plane.getBuffer());
                Bitmap frame=(bw==img.getWidth())?bmp:
                    Bitmap.createBitmap(bmp,0,0,img.getWidth(),img.getHeight());
                // Near-black sample (9x9 grid). Black/paused frames
                // (bubble opened, app lost focus) freeze the last
                // good frame on stream; see Engine.captureLoading()
                // for the last-resort spinner thresholds (0.17).
                Engine.onCaptureFrame(frame,isNearBlack(frame),now);
            }catch(Throwable e){ android.util.Log.e("OCBBubble","frame failed",e); }
            finally{ if(img!=null) img.close(); }
        },bgHandler);
        Engine.captureStartedAt=System.currentTimeMillis();
        virtualDisplay=proj.createVirtualDisplay("OrangeCatCapture",w,h,m.densityDpi,
            android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            screenReader.getSurface(),null,bgHandler);
        if(virtualDisplay==null) throw new IllegalStateException("createVirtualDisplay returned null");
    }
    static class DisplayMetricsHolder{}
    static boolean isNearBlack(Bitmap b){
        try{
            int w=b.getWidth(), h=b.getHeight();
            if(w<=0||h<=0) return true;
            long sum=0; int max=0, n=0;
            for(int gy=0;gy<9;gy++) for(int gx=0;gx<9;gx++){
                int px=b.getPixel(Math.min(w-1,(gx*2+1)*w/18),
                                  Math.min(h-1,(gy*2+1)*h/18));
                int lum=(Color.red(px)*3+Color.green(px)*6+Color.blue(px))/10;
                sum+=lum; if(lum>max)max=lum; n++;
            }
            return n>0 && sum/n<12 && max<40;
        }catch(Throwable e){ return false; }
    }
    // Teardown order (research): listener off -> VirtualDisplay release
    // -> ImageReader close -> unregister callback -> projection.stop().
    // Idempotent; clears Engine fields BEFORE stop() so the async onStop
    // identity check cannot clear a newer projection.
    synchronized void stopCaptureInternal(boolean stopProjection){
        ImageReader reader=screenReader; screenReader=null;
        if(reader!=null){ try{ reader.setOnImageAvailableListener(null,null); }
            catch(Throwable ignored){} }
        VirtualDisplay vd=virtualDisplay; virtualDisplay=null;
        if(vd!=null){ try{ vd.release(); }catch(Throwable ignored){} }
        if(reader!=null){ try{ reader.close(); }catch(Throwable ignored){} }
        if(stopProjection){
            MediaProjection proj=Engine.projection;
            Engine.projection=null; Engine.hasProjection=false;
            Engine.resetCaptureState();
            if(proj!=null){
                if(projectionCallback!=null){
                    try{ proj.unregisterCallback(projectionCallback); }
                    catch(Throwable ignored){}
                }
                try{ proj.stop(); }catch(Throwable ignored){}
            }
            projectionCallback=null;
        }
    }
    void hideBubble(){
        hidePanel(); hidePreview();
        if(chatListener!=null){ ChatStore.removeListener(chatListener); chatListener=null; }
        if(bubble!=null&&wm!=null){ try{wm.removeView(bubble);}catch(Exception ignored){} bubble=null; }
    }
    void showBubble(){
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        TextView head=tv("🐱",26,Color.WHITE,true);
        head.setGravity(Gravity.CENTER);
        head.setBackground(roundBg(Color.rgb(255,121,0),40));
        bubble=head;
        bubbleLp=new WindowManager.LayoutParams(dp(64),dp(64),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
        bubbleLp.gravity=Gravity.TOP|Gravity.START; bubbleLp.x=dp(16); bubbleLp.y=dp(160);
        final float[] down=new float[2]; final int[] start=new int[2];
        final boolean[] moved=new boolean[1], longFired=new boolean[1];
        final Runnable[] longPress=new Runnable[1];
        head.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    down[0]=e.getRawX(); down[1]=e.getRawY(); start[0]=bubbleLp.x; start[1]=bubbleLp.y;
                    moved[0]=false; longFired[0]=false;
                    longPress[0]=()->{ if(!moved[0]){ longFired[0]=true; toggleLock(); } };
                    ui.postDelayed(longPress[0],500);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx=(int)(e.getRawX()-down[0]), dy=(int)(e.getRawY()-down[1]);
                    if(Math.abs(dx)>dp(8)||Math.abs(dy)>dp(8)){
                        moved[0]=true;
                        if(longPress[0]!=null) ui.removeCallbacks(longPress[0]);
                    }
                    bubbleLp.x=start[0]+dx; bubbleLp.y=start[1]+dy;
                    try{wm.updateViewLayout(bubble,bubbleLp);}catch(Exception ignored){}
                    followBubble(); // panel + preview follow the head
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if(longPress[0]!=null) ui.removeCallbacks(longPress[0]);
                    if(e.getActionMasked()==MotionEvent.ACTION_UP&&!moved[0]&&!longFired[0])
                        togglePanel();
                    return true;
            }
            return true;
        });
        watchChatPreviews();
        try{ wm.addView(bubble,bubbleLp); }
        catch(Exception e){ Toast.makeText(this,"Bubble failed: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    void togglePanel(){ if(panel==null) showPanel(currentTab); else hidePanel(); }
    void hidePanel(){
        if(chatPoll!=null){ ui.removeCallbacks(chatPoll); chatPoll=null; }
        locked=false;
        if(panel!=null){ try{wm.removeView(panel);}catch(Exception ignored){} panel=null; }
        panelRoot=null;
    }
    // Panel/preview stay attached to the bubble head while it is dragged.
    void followBubble(){
        if(bubbleLp==null||wm==null) return;
        if(panel!=null&&panelLp!=null){
            int maxX=Math.max(0,getResources().getDisplayMetrics().widthPixels-panelLp.width);
            panelLp.x=Math.min(maxX,Math.max(0,bubbleLp.x-dp(40)));
            panelLp.y=bubbleLp.y+dp(72);
            int maxY=Math.max(0,getResources().getDisplayMetrics().heightPixels-panelLp.height);
            panelLp.y=Math.min(maxY,Math.max(0,panelLp.y));
            try{wm.updateViewLayout(panel,panelLp);}catch(Exception ignored){}
        }
        if(preview!=null&&previewLp!=null){
            int maxX=Math.max(0,getResources().getDisplayMetrics().widthPixels-previewLp.width);
            previewLp.x=Math.min(maxX,Math.max(0,bubbleLp.x+dp(72)));
            previewLp.y=bubbleLp.y+dp(8);
            try{wm.updateViewLayout(preview,previewLp);}catch(Exception ignored){}
        }
    }
    // Lock mode: press-hold head. Panel stays open at the locked-mode
    // opacity (Settings slider, default 50%, max 100%) and touch-through;
    // head stays solid. Press-hold again = normal. Unlocked is always
    // 100% — the slider only affects locked mode.
    void toggleLock(){
        if(panel==null){ showPanel(currentTab); }
        locked=!locked;
        applyLock();
        Toast.makeText(this,locked?"Bubble locked (hold head to unlock)":"Bubble unlocked",
            Toast.LENGTH_SHORT).show();
    }
    void applyLock(){
        if(panel==null||panelLp==null) return;
        panel.setAlpha(locked?lockedOpacityPercent()/100f:1f);
        if(locked) panelLp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else panelLp.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        try{wm.updateViewLayout(panel,panelLp);}catch(Exception ignored){}
    }
    // Messenger-style preview bubble for new chats while minimised.
    void watchChatPreviews(){
        if(chatListener!=null) return;
        lastChatVersion=ChatStore.version();
        chatListener=version->{
            if(version<=lastChatVersion) return;
            lastChatVersion=version;
            if(bubble==null||panel!=null) return; // only when minimised
            java.util.List<ChatStore.Message> msgs=ChatStore.snapshot();
            if(!msgs.isEmpty()) showPreview(msgs.get(msgs.size()-1));
        };
        ChatStore.addListener(chatListener);
    }
    void showPreview(ChatStore.Message m){
        hidePreview();
        if(wm==null) wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        String icon=m.platform.equals("YouTube")?"🔴 ":m.platform.equals("Twitch")?"🟣 ":"💬 ";
        TextView t=tv((m.highlight?"⭐ ":"")+icon+m.user+": "+m.text,14,
            m.highlight?Color.rgb(255,224,130):Color.WHITE,m.highlight);
        t.setBackground(roundBg(m.highlight?Color.rgb(150,74,0):Color.rgb(38,28,66),16));
        t.setPadding(dp(12),dp(8),dp(12),dp(8));
        t.setMaxLines(2); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setOnClickListener(v->{ hidePreview(); showPanel(0); });
        preview=t;
        previewLp=new WindowManager.LayoutParams(dp(280),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        previewLp.gravity=Gravity.TOP|Gravity.START;
        try{ wm.addView(preview,previewLp); followBubble(); }
        catch(Exception ignored){ preview=null; return; }
        previewHide=()->hidePreview();
        ui.postDelayed(previewHide,4500);
    }
    void hidePreview(){
        if(previewHide!=null){ ui.removeCallbacks(previewHide); previewHide=null; }
        if(preview!=null){ try{wm.removeView(preview);}catch(Exception ignored){} preview=null; }
    }
    LinearLayout col(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    // Whole-window resize (0.18, Cat: "+/- scales the whole window,
    // not just thinner in width"). The panel content is laid out once
    // at a base width, then the root view is scaled by the chosen
    // percent and the overlay window is sized to base*scale in BOTH
    // dimensions, so width, height, text, buttons and padding all
    // grow/shrink together proportionally.
    int panelBaseWidthDp(){
        int screenDp=(int)(getResources().getDisplayMetrics().widthPixels
            /getResources().getDisplayMetrics().density);
        return Math.max(300,Math.min(440,screenDp-16));
    }
    int clampPanelScale(int pct){
        int screenDp=(int)(getResources().getDisplayMetrics().widthPixels
            /getResources().getDisplayMetrics().density);
        int maxByScreen=(int)((screenDp-8)*100f/panelBaseWidthDp());
        int max=Math.max(60,Math.min(170,maxByScreen));
        return Math.max(60,Math.min(max,pct));
    }
    int panelScalePercent(){
        SharedPreferences prefs=getSharedPreferences("broadcaster",MODE_PRIVATE);
        int pct;
        if(prefs.contains("bubblePanelScalePercent"))
            pct=prefs.getInt("bubblePanelScalePercent",100);
        else // migrate the old width-only choice: 440dp was 100%
            pct=Math.round(prefs.getInt("bubblePanelWidthDp",440)*100f/440f);
        return clampPanelScale(pct);
    }
    float panelScale(){ return panelScalePercent()/100f; }
    void setPanelScalePercent(int pct){
        pct=clampPanelScale(pct);
        getSharedPreferences("broadcaster",MODE_PRIVATE).edit()
            .putInt("bubblePanelScalePercent",pct)
            .putInt("bubblePanelWidthDp",Math.round(440*pct/100f)).apply();
        applyPanelScale();
    }
    void applyPanelScale(){
        if(panelRoot==null) return;
        float sc=panelScale();
        panelRoot.setPivotX(0); panelRoot.setPivotY(0);
        panelRoot.setScaleX(sc); panelRoot.setScaleY(sc);
        fitPanelWindow();
    }
    // Size the overlay window to the scaled content. Re-measured so
    // content height changes (e.g. Send-to popup opening) resize the
    // window too instead of clipping.
    void fitPanelWindow(){
        if(panel==null||panelRoot==null||panelLp==null) return;
        int baseW=dp(panelBaseWidthDp());
        panelRoot.measure(
            View.MeasureSpec.makeMeasureSpec(baseW,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        int baseH=panelRoot.getMeasuredHeight();
        ViewGroup.LayoutParams lp=panelRoot.getLayoutParams();
        if(lp==null) lp=new FrameLayout.LayoutParams(baseW,baseH);
        else{ lp.width=baseW; lp.height=baseH; }
        panelRoot.setLayoutParams(lp);
        float sc=panelScale();
        panelLp.width=Math.round(baseW*sc);
        panelLp.height=Math.round(baseH*sc);
        clampPanelPos();
        try{ wm.updateViewLayout(panel,panelLp); }catch(Exception ignored){}
    }
    void clampPanelPos(){
        if(panelLp==null) return;
        int maxX=Math.max(0,getResources().getDisplayMetrics().widthPixels-panelLp.width);
        panelLp.x=Math.min(maxX,Math.max(0,panelLp.x));
        int maxY=Math.max(0,getResources().getDisplayMetrics().heightPixels-panelLp.height);
        panelLp.y=Math.min(maxY,Math.max(0,panelLp.y));
    }
    // Locked-mode opacity (0.18): default 50 (the old fixed value),
    // max 100, min 10 so the locked panel never goes fully invisible.
    int lockedOpacityPercent(){
        int v=getSharedPreferences("broadcaster",MODE_PRIVATE)
            .getInt("bubbleLockedOpacityPercent",50);
        return Math.max(10,Math.min(100,v));
    }
    void setLockedOpacityPercent(int v){
        v=Math.max(10,Math.min(100,v));
        getSharedPreferences("broadcaster",MODE_PRIVATE).edit()
            .putInt("bubbleLockedOpacityPercent",v).apply();
        if(locked) applyLock();
    }
    void showPanel(int tab){
        boolean wasLocked=locked;
        hidePanel(); locked=wasLocked; currentTab=tab; hidePreview();
        if(wm==null) wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        LinearLayout root=col();
        root.setBackground(roundBg(Color.rgb(23,16,46),20));
        root.setPadding(dp(14),dp(12),dp(14),dp(12));
        LinearLayout heads=new LinearLayout(this); heads.setOrientation(LinearLayout.HORIZONTAL);
        heads.setGravity(Gravity.CENTER);
        String[] labels={"💬 Chat","🎬 Scenes","🎚 Audio","⌨ Hotkeys","👁 Preview","⚙ Settings"};
        for(int i=0;i<6;i++){
            final int t=i;
            Button b=btn(labels[i],v->showPanel(t));
            b.setTextSize(11); b.setSingleLine(true);
            b.setPadding(dp(2),dp(8),dp(2),dp(8));
            if(i==tab) b.setBackground(roundBg(Color.rgb(214,101,0),16));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(52),1);
            p.setMargins(dp(3),0,dp(3),0); heads.addView(b,p);
        }
        root.addView(heads);
        LinearLayout body=col(); body.setPadding(0,dp(12),0,0);
        if(tab==0) chatBody(body);
        else if(tab==1){
            body.addView(tv("Scene selection",18,Color.rgb(255,121,0),true));
            ArrayList<String> names=new ArrayList<>(Engine.activeSceneNames);
            if(names.isEmpty()) body.addView(tv("No active scenes set.",15,Color.WHITE,false));
            for(String name:names){
                Button b=btn((name.equals(Engine.currentSceneName)?"● ":"○ ")+name,v->{
                    if(Engine.activity!=null) Engine.activity.switchStreamScene(name);
                    hidePanel();
                });
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));
                p.topMargin=dp(8); body.addView(b,p);
            }
        }else if(tab==2){
            audioBody(body);
        }else if(tab==3){
            hotkeysBody(body);
        }else if(tab==4){
            body.addView(tv("Preview — double-tap for screenshot",16,Color.rgb(255,121,0),true));
            ImageView iv=new ImageView(this);
            iv.setBackgroundColor(Color.rgb(90,90,96));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if(previewBmp!=null) iv.setImageBitmap(previewBmp);
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(220));
            ip.topMargin=dp(8); body.addView(iv,ip);
            TextView hint=tv(previewBmp==null?"Grey = no screenshot yet. Double-tap the screen."
                :"Double-tap again for a more current screenshot.",13,Color.WHITE,false);
            body.addView(hint);
            GestureDetector gd=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
                public boolean onDoubleTap(MotionEvent e){
                    if(Engine.activity!=null){
                        Bitmap b=Engine.activity.capturePreviewScreenshot();
                        if(b!=null){ previewBmp=b; iv.setImageBitmap(b);
                            hint.setText("Saved to DCIM/Orange Cat Broadcaster Test/Screenshots"); }
                    }
                    return true;
                }
            });
            iv.setOnTouchListener((v,e)->{ gd.onTouchEvent(e); return true; });
        }else{
            // Settings scrolls (0.26: noise section made it tall).
            ScrollView ssv=new ScrollView(this);
            LinearLayout sb=col(); ssv.addView(sb);
            int sScreenH=getResources().getDisplayMetrics().heightPixels;
            int sBodyH=Math.min(dp(540),Math.max(dp(260),sScreenH-dp(210)));
            body.addView(ssv,new LinearLayout.LayoutParams(-1,sBodyH));
            sb.addView(tv("Settings",18,Color.rgb(255,121,0),true));
            // ---- 0.26 noise suppression (Cat) ----
            // Toggle + amount bar + Get Noise Profile (10s capture,
            // countdown on screen, re-tap re-records). Profile is
            // memory-only: resets every time the app closes.
            final SharedPreferences nprefs=
                getSharedPreferences("broadcaster",MODE_PRIVATE);
            NoiseSuppressor.enabled=nprefs.getBoolean("noiseSuppressOn",
                NoiseSuppressor.enabled);
            NoiseSuppressor.amount=nprefs.getInt("noiseAmount",
                NoiseSuppressor.amount);
            CheckBox nsToggle=new CheckBox(this);
            nsToggle.setText("Noise suppression");
            nsToggle.setTextColor(Color.WHITE); nsToggle.setTextSize(16);
            nsToggle.setChecked(NoiseSuppressor.enabled);
            nsToggle.setOnCheckedChangeListener((v,on)->{
                NoiseSuppressor.enabled=on;
                nprefs.edit().putBoolean("noiseSuppressOn",on).apply();
                if(Engine.activity!=null&&Engine.activity.recorder!=null)
                    Engine.activity.recorder.setNoiseSuppressionEnabled(on);
            });
            LinearLayout.LayoutParams nsP=new LinearLayout.LayoutParams(-1,-2);
            nsP.topMargin=dp(10); sb.addView(nsToggle,nsP);
            final TextView amtLabel=tv(
                "Noise removal amount: "+NoiseSuppressor.amount+"%",
                15,Color.WHITE,false);
            LinearLayout.LayoutParams amtP=new LinearLayout.LayoutParams(-1,-2);
            amtP.topMargin=dp(8); sb.addView(amtLabel,amtP);
            SeekBar amtBar=new SeekBar(this);
            amtBar.setMax(100); amtBar.setProgress(NoiseSuppressor.amount);
            amtBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar bar,int v,boolean fromUser){
                    if(!fromUser) return;
                    NoiseSuppressor.amount=v;
                    amtLabel.setText("Noise removal amount: "+v+"%");
                    nprefs.edit().putInt("noiseAmount",v).apply();
                }
                public void onStartTrackingTouch(SeekBar bar){}
                public void onStopTrackingTouch(SeekBar bar){}
            });
            sb.addView(amtBar);
            final TextView countdown=tv("",28,Color.rgb(255,121,0),true);
            countdown.setGravity(Gravity.CENTER);
            sb.addView(countdown);
            final TextView nsStatus=tv(NoiseSuppressor.status,14,Color.LTGRAY,false);
            sb.addView(nsStatus);
            Button getProfile=btn(NoiseSuppressor.capturing
                ?"Recording noise profile…":"Get Noise Profile",v->{
                NoiseSuppressor.startCapture();
                if(panel!=null) showPanel(5); // restart countdown ticker
            });
            LinearLayout.LayoutParams gpP=new LinearLayout.LayoutParams(-1,dp(52));
            gpP.topMargin=dp(8); sb.addView(getProfile,gpP);
            if(NoiseSuppressor.capturing){
                final int gen=++noiseCountdownGen;
                Runnable tick=new Runnable(){
                    public void run(){
                        if(gen!=noiseCountdownGen||panel==null||currentTab!=5)
                            return;
                        NoiseSuppressor.finishIfDue();
                        if(NoiseSuppressor.capturing){
                            countdown.setText("Stay quiet — "
                                +NoiseSuppressor.captureSecondsLeft()+"s");
                            nsStatus.setText(NoiseSuppressor.status);
                            ui.postDelayed(this,200);
                        }else if(panel!=null){
                            showPanel(5); // show Ready / failure status
                        }
                    }
                };
                countdown.setText("Stay quiet — "
                    +NoiseSuppressor.captureSecondsLeft()+"s");
                ui.postDelayed(tick,200);
            }
            // Window size + / - : scales the WHOLE window (width,
            // height and content) proportionally, persisted, live.
            LinearLayout sizeRow=new LinearLayout(this);
            sizeRow.setOrientation(LinearLayout.HORIZONTAL);
            sizeRow.setGravity(Gravity.CENTER_VERTICAL);
            final TextView sizeLabel=tv("Window size: "+panelScalePercent()+"%",
                15,Color.WHITE,false);
            sizeRow.addView(sizeLabel,new LinearLayout.LayoutParams(0,dp(52),1));
            Button smaller=btn("\u2212",v->{
                setPanelScalePercent(panelScalePercent()-10);
                sizeLabel.setText("Window size: "+panelScalePercent()+"%");
            });
            smaller.setTextSize(22); smaller.setContentDescription("Smaller window");
            sizeRow.addView(smaller,new LinearLayout.LayoutParams(dp(64),dp(52)));
            Button bigger=btn("+",v->{
                setPanelScalePercent(panelScalePercent()+10);
                sizeLabel.setText("Window size: "+panelScalePercent()+"%");
            });
            bigger.setTextSize(22); bigger.setContentDescription("Bigger window");
            LinearLayout.LayoutParams bwp=new LinearLayout.LayoutParams(dp(64),dp(52));
            bwp.leftMargin=dp(8); sizeRow.addView(bigger,bwp);
            LinearLayout.LayoutParams srp2=new LinearLayout.LayoutParams(-1,-2);
            srp2.topMargin=dp(8); sb.addView(sizeRow,srp2);
            // Locked-mode opacity slider (locked only; unlocked stays
            // 100%). Dragging previews the alpha live, releasing
            // restores full opacity while unlocked.
            final TextView opLabel=tv("Locked opacity: "+lockedOpacityPercent()+"%",
                15,Color.WHITE,false);
            LinearLayout.LayoutParams olp=new LinearLayout.LayoutParams(-1,-2);
            olp.topMargin=dp(10); sb.addView(opLabel,olp);
            SeekBar opBar=new SeekBar(this);
            opBar.setMax(90); // 10..100
            opBar.setProgress(lockedOpacityPercent()-10);
            opBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar sb,int v,boolean fromUser){
                    if(!fromUser) return;
                    setLockedOpacityPercent(v+10);
                    opLabel.setText("Locked opacity: "+lockedOpacityPercent()+"%");
                    if(panel!=null&&!locked)
                        panel.setAlpha(lockedOpacityPercent()/100f); // preview
                }
                public void onStartTrackingTouch(SeekBar sb){}
                public void onStopTrackingTouch(SeekBar sb){
                    if(panel!=null) panel.setAlpha(locked?lockedOpacityPercent()/100f:1f);
                }
            });
            sb.addView(opBar);
            sb.addView(tv("Scene: "+Engine.currentSceneName
                +(Engine.recording?"\n● Recording":"")+(Engine.streaming?"\n● Streaming":"")
                +(Engine.micMuted?"\nMic muted":""),15,Color.WHITE,false));
            Button mute=btn(Engine.micMuted?"Unmute Mic":"Mute Mic",v->{
                Engine.micMuted=!Engine.micMuted; showPanel(5);
            });
            LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(52)); mp.topMargin=dp(10);
            sb.addView(mute,mp);
            Button target=btn("Record target",v->{
                hidePanel();
                try{ if(Engine.activity!=null) Engine.activity.requestRecordTarget(); }
                catch(Throwable e){ android.util.Log.e("OCBBubble","record target failed",e); }
            });
            LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,dp(52)); tp.topMargin=dp(8);
            sb.addView(target,tp);
            if(Engine.streaming){
                Button endS=btn("End Stream",v->{ hidePanel();
                    try{ if(Engine.activity!=null) Engine.activity.endStreamFromBubble(); }
                    catch(Throwable e){ android.util.Log.e("OCBBubble","end stream failed",e); } });
                endS.setBackground(roundBg(Color.rgb(200,40,40),16));
                LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(52)); sp.topMargin=dp(8);
                sb.addView(endS,sp);
            }
            if(!Engine.recording){
                // Start Recording from the bubble, incl. while streaming
                // (VOD-style: recording starts alongside the stream).
                Button startRec=btn("● Start Recording",v->{
                    try{ if(Engine.activity!=null)
                        Engine.activity.startRecordingFromBubble(); }
                    catch(Throwable e){ android.util.Log.e("OCBBubble","start recording failed",e); }
                    ui.postDelayed(()->{ if(panel!=null) showPanel(5); },700);
                });
                LinearLayout.LayoutParams srp=new LinearLayout.LayoutParams(-1,dp(56));
                srp.topMargin=dp(8); sb.addView(startRec,srp);
            }else{
                Button end=btn("End Recording",v->{
                    // While streaming this ends only the recording and
                    // stays in the bubble; recording-only ends the
                    // session and returns to the app (existing flow).
                    boolean wasStreaming=Engine.streaming;
                    if(!wasStreaming) hidePanel();
                    try{ if(Engine.activity!=null)
                        Engine.activity.endRecordingFromBubble(); }
                    catch(Throwable e){ android.util.Log.e("OCBBubble","end recording failed",e); }
                    if(wasStreaming)
                        ui.postDelayed(()->{ if(panel!=null) showPanel(5); },900);
                });
                end.setBackground(roundBg(Color.rgb(200,40,40),16));
                LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(56)); ep.topMargin=dp(8);
                sb.addView(end,ep);
            }
        }
        Button close=btn("Close",v->hidePanel());
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(48)); cp.topMargin=dp(12);
        body.addView(close,cp);
        root.addView(body);
        // Wrapper window + scaled content root (whole-window resize).
        FrameLayout wrap=new FrameLayout(this);
        wrap.addView(root,new FrameLayout.LayoutParams(dp(panelBaseWidthDp()),
            ViewGroup.LayoutParams.WRAP_CONTENT));
        panel=wrap; panelRoot=root;
        // Chat (EditText) and Audio (Spinner dropdown) need a focusable
        // panel; the other tabs stay not-focusable.
        int flags=WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            |WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            |((tab==0||tab==2)?0:WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        // Tap outside the bubble window auto-minimises (not in lock mode).
        wrap.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_OUTSIDE&&!locked) hidePanel();
            return false;
        });
        panelLp=new WindowManager.LayoutParams(dp(panelBaseWidthDp()),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags,PixelFormat.TRANSLUCENT);
        panelLp.gravity=Gravity.TOP|Gravity.START;
        panelLp.x=(bubbleLp==null?dp(16):bubbleLp.x)-dp(40);
        panelLp.y=(bubbleLp==null?dp(160):bubbleLp.y)+dp(72);
        panelLp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        applyPanelScale(); // sets scaled window width+height, clamps pos
        try{ wm.addView(panel,panelLp); applyLock(); }catch(Exception e){
            Toast.makeText(this,"Panel failed: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
        final View shownWrap=wrap;
        ui.post(()->{ if(panel==shownWrap) fitPanelWindow(); });
    }
    // OBS-style level bar: 24 blocks, green -> orange -> red, red PEAK
    // while clipping. Much more sensitive scale (0.16): -70dB = empty,
    // -10dB = full, so quiet voice/music moves the bar well instead of
    // hugging the left. Displayed level is smoothed by caller.
    static double levelFrac(double rms){
        if(rms<=0.00003) return 0;
        double db=20*Math.log10(rms);
        return Math.min(1.0,Math.max(0.0,(db+70)/60.0));
    }
    void setLevel(TextView t,double rms,long clipUntil){
        boolean clip=System.currentTimeMillis()<clipUntil;
        double frac=levelFrac(rms);
        int filled=(int)Math.round(frac*24);
        StringBuilder sb=new StringBuilder(30);
        for(int i=0;i<24;i++) sb.append(i<filled?'█':'░');
        if(clip) sb.append(" PEAK");
        t.setText(sb.toString());
        t.setTextColor(clip||frac>0.85?Color.rgb(255,60,60)
            :frac>0.55?Color.rgb(255,160,0):Color.rgb(60,220,90));
    }
    TextView levelView(){
        TextView t=tv("",15,Color.rgb(60,220,90),true);
        t.setTypeface(Typeface.MONOSPACE,Typeface.BOLD); return t;
    }
    String micMuteLabel(){ return Engine.micMuted?"🔇 Mic muted — tap to unmute"
                                                 :"🎤 Mic on — tap to mute"; }
    // 0.28Test (Cat): model hotkeys live in the model data
    // (hotkeys.txt), so every instance of the model in the scene
    // shares them. This tab lists them per PNG model in the current
    // scene and triggers them: tap = trigger (Timer mode: for the
    // layer's hotkey seconds; Click mode: tap again to release),
    // long-press = hold/release in Timer mode.
    void hotkeysBody(LinearLayout body){
        body.addView(tv("Hotkeys",18,Color.rgb(255,121,0),true));
        ScrollView sv=new ScrollView(this);
        LinearLayout col=col(); sv.addView(col);
        int screenH=getResources().getDisplayMetrics().heightPixels;
        int bodyH=Math.min(dp(460),Math.max(dp(220),screenH-dp(230)));
        LinearLayout.LayoutParams svp=new LinearLayout.LayoutParams(-1,bodyH);
        svp.topMargin=dp(8); body.addView(sv,svp);
        java.util.LinkedHashMap<String,MainActivity.Layer> models=
            new java.util.LinkedHashMap<>();
        if(Engine.activity!=null){
            try{
                for(MainActivity.Layer l:Engine.activity.layersSnapshot())
                    if("png".equals(l.type)&&l.model!=null
                            &&l.modelName!=null&&!l.modelName.isEmpty())
                        models.putIfAbsent(l.modelName,l);
            }catch(Throwable e){ android.util.Log.e("OCBBubble","hotkeys layers failed",e); }
        }
        if(models.isEmpty()){
            col.addView(tv("No PNGtuber model in the current scene.",15,Color.WHITE,false));
            return;
        }
        for(MainActivity.Layer layer:models.values()){
            final MainActivity.Layer src=layer;
            TextView head=tv("🐱 "+src.modelName,16,Color.WHITE,true);
            LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);
            hp.topMargin=dp(12); col.addView(head,hp);
            if(src.model.hotkeys.isEmpty()){
                col.addView(tv("No hotkeys on this model. Add them in Model Editor "
                    +"or the model's Properties > Hotkeys.",14,Color.LTGRAY,false));
                continue;
            }
            for(MainActivity.Hotkey hk:src.model.hotkeys){
                final MainActivity.Hotkey hotkey=hk;
                boolean active=src.hotkeyActive&&hotkey.name.equals(src.hotkeyName);
                String label=(active?"● ":"○ ")+hotkey.name
                    +(hotkey.emote==null||hotkey.emote.isEmpty()
                        ?" → Main":" → "+hotkey.emote)
                    +(active&&src.hotkeyHeld?" (held)":"");
                Button b=btn(label,v->{
                    if(Engine.activity!=null)
                        Engine.activity.triggerModelHotkey(
                            src.modelName,hotkey.name,hotkey.emote,false);
                    if(panel!=null) showPanel(3);
                });
                b.setOnLongClickListener(v->{
                    if(Engine.activity!=null)
                        Engine.activity.triggerModelHotkey(
                            src.modelName,hotkey.name,hotkey.emote,true);
                    if(panel!=null) showPanel(3);
                    return true;
                });
                if(active) b.setBackground(roundBg(Color.rgb(214,101,0),16));
                LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(52));
                bp.topMargin=dp(8); col.addView(b,bp);
            }
        }
        TextView hint=tv("Tap triggers, long-press holds (Timer mode).",13,Color.LTGRAY,false);
        LinearLayout.LayoutParams hintP=new LinearLayout.LayoutParams(-1,-2);
        hintP.topMargin=dp(12); col.addView(hint,hintP);
    }
    void audioBody(LinearLayout body){
        body.addView(tv("Audio mixer",18,Color.rgb(255,121,0),true));
        final SharedPreferences prefs=getSharedPreferences("broadcaster",MODE_PRIVATE);
        ScrollView sv=new ScrollView(this);
        LinearLayout col=col(); sv.addView(col);
        int screenH=getResources().getDisplayMetrics().heightPixels;
        int bodyH=Math.min(dp(460),Math.max(dp(220),screenH-dp(230)));
        LinearLayout.LayoutParams svp=new LinearLayout.LayoutParams(-1,bodyH);
        svp.topMargin=dp(8); body.addView(sv,svp);

        // ---- microphone ----
        LinearLayout micBox=col();
        micBox.setBackground(roundBg(Color.rgb(38,28,66),12));
        micBox.setPadding(dp(12),dp(10),dp(12),dp(12));
        col.addView(micBox);
        micBox.addView(tv("🎤 Microphone",16,Color.WHITE,true));
        final TextView micLevel=levelView(); micBox.addView(micLevel);
        final TextView current=tv("Current: "+Engine.micDeviceLabel,13,Color.LTGRAY,false);
        micBox.addView(current);
        final List<AudioDeviceInfo> devices=MicDevices.inputs(this);
        ArrayList<String> labels=new ArrayList<>();
        labels.add("Auto (USB > Device > Bluetooth)");
        int sel=0;
        for(int i=0;i<devices.size();i++){
            labels.add(MicDevices.label(devices.get(i)));
            if(String.valueOf(devices.get(i).getId()).equals(Engine.micSelection)) sel=i+1;
        }
        LinearLayout micRow=new LinearLayout(this);
        micRow.setOrientation(LinearLayout.HORIZONTAL); micRow.setGravity(Gravity.CENTER_VERTICAL);
        Spinner spinner=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setBackground(roundBg(Color.rgb(240,240,240),10));
        spinner.setPadding(dp(8),0,dp(8),0);
        spinner.setSelection(sel);
        final boolean[] firstPick={true}; // swallow initial selection callback
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View view,int position,long id){
                if(firstPick[0]){ firstPick[0]=false; return; }
                Engine.micSelection=position==0?"auto"
                    :String.valueOf(devices.get(position-1).getId());
                prefs.edit().putString("micSelection",Engine.micSelection).apply();
            }
            public void onNothingSelected(AdapterView<?> parent){}
        });
        micRow.addView(spinner,new LinearLayout.LayoutParams(0,dp(52),1));
        Button refresh=btn("↻",v->showPanel(2));
        refresh.setTextSize(20); refresh.setContentDescription("Refresh microphones");
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(56),dp(52));
        rp.leftMargin=dp(8); micRow.addView(refresh,rp);
        LinearLayout.LayoutParams mrp=new LinearLayout.LayoutParams(-1,-2);
        mrp.topMargin=dp(8); micBox.addView(micRow,mrp);
        final TextView gainLabel=tv("Mic gain: "+Math.round(Engine.micGain*100)+"%",
            14,Color.WHITE,false);
        LinearLayout.LayoutParams glp=new LinearLayout.LayoutParams(-1,-2);
        glp.topMargin=dp(10); micBox.addView(gainLabel,glp);
        SeekBar gain=new SeekBar(this);
        gain.setMax(200);
        gain.setProgress(Math.max(0,Math.min(200,Math.round(Engine.micGain*100))));
        gain.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar sb,int v,boolean fromUser){
                if(!fromUser) return;
                Engine.micGain=v/100f;
                gainLabel.setText("Mic gain: "+v+"%");
                prefs.edit().putFloat("micGain",Engine.micGain).apply();
            }
            public void onStartTrackingTouch(SeekBar sb){}
            public void onStopTrackingTouch(SeekBar sb){}
        });
        micBox.addView(gain);
        final Button micMute=btn(micMuteLabel(),v->{
            Engine.micMuted=!Engine.micMuted;
            ((Button)v).setText(micMuteLabel());
            v.setBackground(roundBg(Engine.micMuted?Color.rgb(200,40,40)
                                                   :Color.rgb(255,121,0),16));
        });
        if(Engine.micMuted) micMute.setBackground(roundBg(Color.rgb(200,40,40),16));
        LinearLayout.LayoutParams mmp=new LinearLayout.LayoutParams(-1,dp(52));
        mmp.topMargin=dp(8); micBox.addView(micMute,mmp);

        // ---- current-scene audio sources ----
        TextView srcHead=tv("Scene audio sources",16,Color.WHITE,true);
        LinearLayout.LayoutParams shp=new LinearLayout.LayoutParams(-1,-2);
        shp.topMargin=dp(14); col.addView(srcHead,shp);
        final ArrayList<MainActivity.Layer> srcLayers=new ArrayList<>();
        final ArrayList<TextView> srcLevels=new ArrayList<>();
        if(Engine.activity!=null){
            try{
                for(MainActivity.Layer l:Engine.activity.layersSnapshot()){
                    if("music".equals(l.type)||"video".equals(l.type)
                      ||"web".equals(l.type)||"screen".equals(l.type)) srcLayers.add(l);
                }
            }catch(Throwable e){ android.util.Log.e("OCBBubble","layersSnapshot failed",e); }
        }
        if(srcLayers.isEmpty()){
            col.addView(tv("No audio sources in the current scene. Add a music, "
                +"video, web or screen-capture layer in Scene Setup.",
                14,Color.LTGRAY,false));
        }
        for(MainActivity.Layer layer:srcLayers){
            final MainActivity.Layer src=layer;
            LinearLayout box=col();
            box.setBackground(roundBg(Color.rgb(38,28,66),12));
            box.setPadding(dp(12),dp(10),dp(12),dp(12));
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);
            bp.topMargin=dp(8); col.addView(box,bp);
            String icon="music".equals(src.type)?"🎵 ":"video".equals(src.type)?"🎬 "
                :"web".equals(src.type)?"🌐 ":"🖥 ";
            String name=(src.name==null||src.name.trim().isEmpty())?src.type:src.name;
            box.addView(tv(icon+name+" ("+src.type+")",14,Color.WHITE,true));
            TextView level=levelView(); box.addView(level); srcLevels.add(level);
            LinearLayout row=new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            CheckBox mute=new CheckBox(this);
            mute.setText("Mute"); mute.setTextColor(Color.WHITE);
            mute.setChecked(src.mute);
            mute.setOnCheckedChangeListener((buttonView,isChecked)->{
                if(Engine.activity!=null) Engine.activity.audioLayerMute(src,isChecked);
            });
            row.addView(mute);
            final TextView pct=tv(Math.round(src.volume*100)+"%",13,Color.LTGRAY,false);
            pct.setGravity(Gravity.END);
            SeekBar vol=new SeekBar(this);
            vol.setMax(100);
            vol.setProgress(Math.max(0,Math.min(100,Math.round(src.volume*100))));
            vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar sb,int v,boolean fromUser){
                    pct.setText(v+"%");
                    if(fromUser&&Engine.activity!=null)
                        Engine.activity.audioLayerVolume(src,v/100f);
                }
                public void onStartTrackingTouch(SeekBar sb){}
                public void onStopTrackingTouch(SeekBar sb){}
            });
            row.addView(vol,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(pct,new LinearLayout.LayoutParams(dp(48),-2));
            box.addView(row);
        }

        // ---- smooth level poll 50ms: fast attack, slow release ----
        final double[] disp={0,0,0}; // mic, media, capture (smoothed rms)
        Runnable update=()->{
            double[] targets={Engine.micLevel,Engine.mediaLevel,Engine.captureLevel};
            for(int i=0;i<3;i++){
                double t=targets[i];
                // interpolate in dB-ish space via frac for smoothness
                double cur=levelFrac(disp[i]), want=levelFrac(t);
                double next=want>cur?cur+(want-cur)*0.55:cur+(want-cur)*0.16;
                disp[i]=next<=0?0:Math.pow(10,((next*60)-70)/20.0);
            }
            setLevel(micLevel,disp[0],Engine.micClipUntil);
            current.setText("Current: "+Engine.micDeviceLabel
                +(Engine.micMuted?" (muted)":""));
            String want=micMuteLabel();
            if(!want.equals(micMute.getText().toString())){
                micMute.setText(want);
                micMute.setBackground(roundBg(Engine.micMuted?Color.rgb(200,40,40)
                                                             :Color.rgb(255,121,0),16));
            }
            for(int i=0;i<srcLayers.size();i++){
                String type=srcLayers.get(i).type;
                if("music".equals(type)||"video".equals(type))
                    setLevel(srcLevels.get(i),disp[1],Engine.mediaClipUntil);
                else // web / screen share the capture level
                    setLevel(srcLevels.get(i),disp[2],0);
            }
        };
        update.run();
        chatPoll=new Runnable(){ public void run(){
            if(panel==null) return; update.run(); ui.postDelayed(this,50); } };
        ui.postDelayed(chatPoll,50);
    }
    void chatBody(LinearLayout body){
        body.addView(tv("Multi chat",18,Color.rgb(255,121,0),true));
        // Status: connected accounts only
        StringBuilder status=new StringBuilder();
        for(org.json.JSONObject a:Accounts.list(this,null)){
            String plat=a.optString("platform");
            if(plat.equals("Custom")) continue;
            status.append(Accounts.label(a));
            if(a.optBoolean("readOnly")) status.append(" read-only");
            else if(plat.equals("Twitch"))
                status.append(TwitchClient.get(this,a.optString("id")).isConnected()
                    ?" chat connected":" chat connecting…");
            else if(plat.equals("YouTube"))
                status.append(Engine.streaming?" live chat"
                    :" chat inactive (streaming only)");
            status.append("\n");
        }
        if(status.length()==0) status.append("No accounts connected — Connection > Add Account");
        body.addView(tv(status.toString().trim(),13,Color.WHITE,false));
        ScrollView sv=new ScrollView(this);
        LinearLayout list=col(); sv.addView(list);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(240));
        sp.topMargin=dp(8); body.addView(sv,sp);
        Runnable refresh=()->{
            list.removeAllViews();
            List<ChatStore.Message> msgs=ChatStore.snapshot();
            if(msgs.isEmpty()) list.addView(tv("No messages yet.",14,Color.LTGRAY,false));
            for(ChatStore.Message m:msgs){
                String icon=m.platform.equals("YouTube")?"🔴 ":m.platform.equals("Twitch")?"🟣 ":"💬 ";
                TextView t=tv((m.highlight?"⭐ ":"")+icon+m.user+": "+m.text,14,
                    m.highlight?Color.rgb(255,224,130):Color.WHITE,m.highlight);
                if(m.highlight){
                    t.setBackground(roundBg(Color.rgb(150,74,0),10));
                    t.setPadding(dp(8),dp(5),dp(8),dp(5));
                }else t.setPadding(0,dp(2),0,dp(2));
                LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2);
                if(m.highlight) mp.topMargin=dp(3);
                list.addView(t,mp);
            }
            sv.post(()->sv.fullScroll(View.FOCUS_DOWN));
        };
        refresh.run();
        chatPoll=new Runnable(){ public void run(){
            if(panel==null) return; refresh.run(); ui.postDelayed(this,1500); } };
        ui.postDelayed(chatPoll,1500);
        // Send-to: click opens small popup with User (Platform) toggles.
        // Unconnected hidden; YouTube read-only shown without toggle.
        final LinearLayout sendPopup=col();
        sendPopup.setVisibility(View.GONE);
        sendPopup.setBackground(roundBg(Color.rgb(38,28,66),12));
        sendPopup.setPadding(dp(12),dp(8),dp(12),dp(8));
        for(org.json.JSONObject a:Accounts.list(this,null)){
            String plat=a.optString("platform");
            if(plat.equals("Custom")) continue;
            final org.json.JSONObject acct=a;
            if(a.optBoolean("readOnly")){
                sendPopup.addView(tv(Accounts.label(a)+" — read-only",14,Color.GRAY,false));
            }else{
                CheckBox c=new CheckBox(this);
                c.setText(Accounts.label(a)); c.setTextColor(Color.WHITE);
                c.setChecked(a.optBoolean("chatOn",true));
                c.setOnCheckedChangeListener((b,on)->{
                    try{ acct.put("chatOn",on); }catch(Exception e){}
                    Accounts.upsert(this,acct);
                });
                sendPopup.addView(c);
            }
        }
        Button sendTo=btn("Send to ▾",v->{
            sendPopup.setVisibility(sendPopup.getVisibility()==View.VISIBLE
                ?View.GONE:View.VISIBLE);
            ui.post(()->fitPanelWindow());
        });
        body.addView(sendTo,new LinearLayout.LayoutParams(-1,dp(48)));
        body.addView(sendPopup);
        final Button[] sendBtnHolder=new Button[1];
        LinearLayout rowL=new LinearLayout(this); rowL.setOrientation(LinearLayout.HORIZONTAL);
        EditText input=new EditText(this);
        input.setHint("Type message — sends to selected");
        input.setTextColor(Color.WHITE); input.setHintTextColor(Color.GRAY);
        input.setSingleLine(true);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v,actionId,event)->{
            if(actionId==android.view.inputmethod.EditorInfo.IME_ACTION_SEND
                ||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER
                   &&event.getAction()==KeyEvent.ACTION_DOWN)){
                if(sendBtnHolder[0]!=null) sendBtnHolder[0].performClick(); return true;
            }
            return false;
        });
        rowL.addView(input,new LinearLayout.LayoutParams(0,dp(52),1));
        Button send=btn("Send",v->{
          try{
            String text=input.getText().toString().trim();
            if(text.isEmpty()) return;
            boolean sent=false, ytSkipped=false, twConnecting=false;
            for(org.json.JSONObject a:Accounts.list(this,null)){
                if(a.optBoolean("readOnly")||!a.optBoolean("chatOn",true)) continue;
                String plat=a.optString("platform"), id=a.optString("id");
                if(plat.equals("Twitch")){
                    // Twitch: send streaming or not.
                    TwitchClient tw=TwitchClient.get(this,id);
                    if(tw.isLoggedIn()){
                        if(tw.sendMessage(text)) sent=true;
                        else { tw.connectChat(); twConnecting=true; }
                    }
                }else if(plat.equals("YouTube")){
                    // YouTube: only when streaming; skip otherwise, no crash.
                    if(!Engine.streaming){ ytSkipped=true; continue; }
                    YouTubeClient yt=YouTubeClient.get(this,id);
                    if(yt.isLoggedIn()){
                        sent=true;
                        yt.sendMessage(text,new YouTubeClient.Callback(){
                            public void ok(String m){}
                            public void err(String m){ ui.post(()->Toast.makeText(
                                BubbleService.this,"YouTube: "+m,Toast.LENGTH_LONG).show()); }
                        });
                    }
                }
            }
            if(sent){ input.setText(""); refresh.run(); }
            else if(twConnecting) Toast.makeText(this,
                "Twitch chat connecting — try again in a moment",Toast.LENGTH_SHORT).show();
            else if(ytSkipped) Toast.makeText(this,
                "YouTube chat only when streaming",Toast.LENGTH_SHORT).show();
            else Toast.makeText(this,"No logged-in platform selected",Toast.LENGTH_SHORT).show();
          }catch(Throwable e){
            android.util.Log.e("OCBBubble","chat send failed",e);
            Toast.makeText(this,"Chat send failed",Toast.LENGTH_SHORT).show();
          }
        });
        sendBtnHolder[0]=send;
        rowL.addView(send,new LinearLayout.LayoutParams(dp(90),dp(52)));
        body.addView(rowL);
    }
    public void onDestroy(){
        Engine.bubbleServiceRunning=false;
        try{ hideBubble(); }catch(Throwable ignored){}
        try{ stopCaptureInternal(true); }catch(Throwable ignored){}
        foregroundAsserted=false; assertedFgsType=0;
        if(bgThread!=null) try{ bgThread.quitSafely(); }catch(Throwable ignored){}
        super.onDestroy();
    }
}
