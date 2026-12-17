package com.orangecat.broadcaster.test;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

// Orange Cat Broadcaster 0.07
public class MainActivity extends Activity {
    static final int ORANGE = Color.rgb(255,121,0), DARK = Color.rgb(23,16,46),
        GREY = Color.rgb(58,58,64), LGREY = Color.rgb(210,210,215),
        PANEL = Color.rgb(38,38,44), ROW = Color.rgb(70,70,78), ROWSEL = Color.rgb(90,90,100);
    static final String DCIM_BC = "DCIM/Orange Cat Broadcaster Test/PNGtuber";
    static final String DCIM_BC_MODELS = DCIM_BC + "/Models";
    static final String DCIM_PNG = "DCIM/Orange Cat PNGtuber";
    static final String DCIM_PNG_MODELS = DCIM_PNG + "/Models";
    static final String[] STATE_FILES = {
        "closed-mouth-open-eyes","open-mouth-open-eyes",
        "closed-mouth-closed-eyes","open-mouth-closed-eyes"};
    static final String[] STATE_LABELS = {
        "Closed mouth\nOpen eyes","Open mouth\nOpen eyes",
        "Closed mouth\nClosed eyes","Open mouth\nClosed eyes"};
    static final int REQ_ADD=1, REQ_REPLACE=2, REQ_STILL=3, REQ_EDITOR_SLOT=4, REQ_PERMS=5, REQ_PROJECTION=41, REQ_REC_DIR=42, REQ_TRANS=43, REQ_YT_THUMB=44, REQ_IMPORT_ZIP=45;

    SharedPreferences prefs;
    FrameLayout root;
    String screen = "splash";
    final Handler ui = new Handler(Looper.getMainLooper());

    // ---------- layers / scenes ----------
    static class Layer {
        String type="image"; // image video music web png
        String name="", uri="", modelName="";
        boolean loop=true, mute=false;
        float cx=.5f, cy=.5f, w=.5f, h=.5f, rotation=0, opacity=1f, volume=.8f, aspect=.5625f;
        // web (OBS browser source)
        String url="https://"; int webW=800, webH=600;
        String customCss="body { background-color: rgba(0,0,0,0); margin: 0px auto; overflow: hidden; }";
        boolean webRefresh=true, webShutdown=false, webControlAudio=false;
        JSONObject png = defaultPngSettings();
        JSONObject chat = ChatRenderer.defaults();
        // runtime
        View view; MediaPlayer player; Bitmap bmp; WebView web;
        Model model; Bitmap stillBmp; Bitmap videoFrame, webBmp; long videoFrameAt, webBmpAt; boolean ogMerged;
        // 0.27 lag fix: pre-scaled bitmaps for the 1080p composite
        // (software canvas scaling full-res images every frame was a
        // major cost), and TextureView frame-grab state.
        final HashMap<Bitmap,Bitmap> scaledCache=new HashMap<>();
        int scaledW=-1,scaledH=-1; long videoGrabMs=0; boolean videoGrabBusy=false; int videoGen=0;
        int exprIdx=-1, lastExprIdx=-2; long exprSince, holdUntil, bounceStart, popStart;
        // 0.28Test model hotkey runtime (triggered from bubble)
        boolean hotkeyActive, hotkeyHeld; String hotkeyName=""; long hotkeyUntil;
        boolean wasMouth;
        static JSONObject defaultPngSettings(){
            JSONObject o=new JSONObject();
            try{
                o.put("blinking",true); o.put("breathing",true);
                o.put("bounce",true); o.put("bounceAmt",10); o.put("bounceCont",false);
                o.put("float",false); o.put("floatAmt",10);
                o.put("popping",false); o.put("popAmt",10); o.put("popCont",false);
                o.put("sensitivity",45); o.put("autoMode","pitch"); // pitch|timer
                o.put("timerSec",10); o.put("modelChangeSec",5);
                o.put("minEmoteSec",3); o.put("silentSec",10);
                o.put("hotkeyMode","timer"); o.put("hotkeySec",3);
                o.put("hotkeys",new JSONArray());
            }catch(Exception e){}
            return o;
        }
    }
    ArrayList<Layer> layers = new ArrayList<>(); // 0 = topmost
    Layer selected, transform, replaceTarget;
    FrameLayout canvas; LinearLayout layerList, propsInner;
    TransformOverlay overlay;
    String pendingType="image";
    int sceneIndex=0; String sceneName="Scene 1"; boolean sceneDirty=false;
    int sceneListSel=0;

    // mic / png runtime
    AudioRecord mic; Thread micThread; volatile boolean micRunning;
    volatile boolean mouthOpen; volatile long mouthHoldUntil, lastAudioMs;
    volatile double currentRms, baselinePitch; volatile boolean pitchTrigger;
    boolean eyesClosed; long nextBlinkAt, blinkEndAt; boolean doubleBlink;
    int blinksUntilDouble=-1;
    // stream/record
    boolean streamBackground; String streamSceneName="";
    Recorder recorder; java.io.File recordTempFile;
    Button recordBtn, streamBtn, streamBackBtn, muteBtn; TextView streamStatus;
    String pendingProjection="none"; // enter|record|stream|retarget
    final ArrayList<RtmpClient> rtmpClients=new ArrayList<>(); boolean encoderStarted;
    LinearLayout streamPanel, outputsPanel, prepPanel; boolean vodRecording;
    ScrollView prepScroll;
    // YouTube broadcast dialog thumbnail pick (0.16)
    Uri ytThumbUri; ImageView ytThumbPreview; TextView ytThumbLabel;
    String prepTab="record"; Button recordTabBtn, streamTabBtn, outputsTabBtn, prepActionBtn;
    volatile boolean activityResumed, endingSession, stoppingEncoder;
    LinearLayout streamSceneList;
    Runnable pngTick;
    boolean layoutRetryPending; int layoutRetries;
    // undo/redo (scene setup, max 5) + autosave + transitions
    final ArrayDeque<String> undoStack=new ArrayDeque<>(), redoStack=new ArrayDeque<>();
    Runnable autosaveRun; long lastUndoPushAt;
    final HashMap<String,Bitmap> preloadBmps=new HashMap<>();
    final HashMap<String,MediaPlayer> preservePlayers=new HashMap<>();
    int currentMicDeviceId=-1; long lastMicDeviceCheck;
    // Mouth-mic watchdog (0.16)
    volatile long lastMouthReadAt, lastMouthRestartAt;
    volatile int micGen;
    // USB mic hot-plug for mouth detection (0.16 update)
    android.media.AudioDeviceCallback micDeviceCallback;
    Runnable micHotPlugRestart;
    View transitionView;

    protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs = getSharedPreferences("broadcaster", MODE_PRIVATE);
        Engine.micGain=prefs.getFloat("micGain",1f);
        // 0.26 noise suppression: toggle/amount persist; the captured
        // noise profile itself is memory-only and resets on app close.
        NoiseSuppressor.enabled=prefs.getBoolean("noiseSuppressOn",false);
        NoiseSuppressor.amount=prefs.getInt("noiseAmount",50);
        Engine.micSelection=prefs.getString("micSelection","auto");
        applyOrientation();
        Engine.activity=this; refreshActiveScenes();
        try{ ((AudioManager)getSystemService(AUDIO_SERVICE))
            .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL); }catch(Exception e){}
        Accounts.load(this); connectAllChats();
        registerMicDeviceCallback();
        root = new FrameLayout(this); setContentView(root);
        if(isYouTubeRedirect(getIntent())){
            showPlatformAccounts("YouTube"); // auto-load list immediately
            handleYouTubeRedirect(getIntent());
        }else showSplash();
    }
    protected void onResume(){ super.onResume(); activityResumed=true;
        // Auto-load: returning from browser sign-in (or reopening) refreshes
        // the account list + channel names without needing a reopen.
        if(screen.startsWith("connection-")){
            String plat=screen.substring("connection-".length());
            ui.post(()->{ showPlatformAccounts(plat);
                if(plat.equals("YouTube")) refreshYouTubeAccounts(); });
        }
        // Returning from background/bubble: canvas may have been rebuilt
        // while the window had no size, leaving layers at their initial
        // 200x112dp in the top-left (0.07 black/tiny canvas after End).
        if(screen.equals("streamMode")||screen.equals("sceneEdit")){
            layoutRetries=0;
            // Auto-load Stream Outputs: accounts/channels added in
            // Connection (or another return to this screen) must all
            // appear without needing to leave and re-enter prep.
            if(screen.equals("streamMode")&&!Engine.recording&&!Engine.streaming)
                ui.post(()->showPrepTab(prepTab));
            ui.post(()->{ layoutLayers(); if(canvas!=null) canvas.invalidate(); });
            ui.postDelayed(this::layoutLayers,350);
        }
    }
    protected void onPause(){ activityResumed=false; super.onPause(); }
    protected void onDestroy(){
        unregisterMicDeviceCallback();
        stopMic(); releaseLayerRuntime(); super.onDestroy();
    }
    // USB mic added/removed: re-acquire mouth mic automatically (no
    // unplug/replug, no scene change). While recording/streaming the
    // Recorder's own callback re-acquires the recording mic; here we
    // only handle the prep/scene mouth mic. On removal we fall back to
    // the device mic and keep watching for the USB mic to return.
    void registerMicDeviceCallback(){
        try{
            AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
            if(am==null||micDeviceCallback!=null) return;
            micDeviceCallback=new android.media.AudioDeviceCallback(){
                public void onAudioDevicesAdded(android.media.AudioDeviceInfo[] added){
                    for(android.media.AudioDeviceInfo d:added){
                        boolean preferred=false;
                        try{
                            android.media.AudioDeviceInfo want=
                                MicDevices.desired(MainActivity.this);
                            preferred=want!=null&&want.getId()==d.getId();
                        }catch(Exception ignored){}
                        if(Recorder.isUsbMic(d)||preferred){
                            android.util.Log.w("OCB","mouth mic hot-plug: device added "
                                +MicDevices.label(d)+", re-acquiring");
                            scheduleMouthMicRestart();
                            return;
                        }
                    }
                }
                public void onAudioDevicesRemoved(android.media.AudioDeviceInfo[] removed){
                    for(android.media.AudioDeviceInfo d:removed){
                        if(Recorder.isUsbMic(d)||d.getId()==currentMicDeviceId){
                            android.util.Log.w("OCB","mouth mic hot-plug: device removed "
                                +MicDevices.label(d)
                                +" — falling back, watching for USB return");
                            scheduleMouthMicRestart();
                            return;
                        }
                    }
                }
            };
            am.registerAudioDeviceCallback(micDeviceCallback,ui);
        }catch(Throwable e){
            android.util.Log.e("OCB","registerAudioDeviceCallback failed",e);
        }
    }
    void unregisterMicDeviceCallback(){
        try{
            AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
            if(am!=null&&micDeviceCallback!=null)
                am.unregisterAudioDeviceCallback(micDeviceCallback);
        }catch(Throwable ignored){}
        micDeviceCallback=null;
    }
    void scheduleMouthMicRestart(){
        // Debounce multi-device events; let the device settle first.
        if(micHotPlugRestart!=null) ui.removeCallbacks(micHotPlugRestart);
        micHotPlugRestart=()->{
            if(Engine.recording||Engine.streaming||recorder!=null)
                return; // Recorder callback owns the mic while live
            lastMouthRestartAt=System.currentTimeMillis();
            if(micRunning) stopMic();
            startMicIfNeeded();
            if(screen.equals("sceneEdit")||screen.equals("streamMode"))
                startPngTick(); // stopMic removed its callbacks
        };
        ui.postDelayed(micHotPlugRestart,450);
    }
    public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getAction()==KeyEvent.ACTION_DOWN&&e.isCtrlPressed()
                &&screen.equals("sceneEdit")){
            if(e.getKeyCode()==KeyEvent.KEYCODE_Z){ doUndo(); return true; }
            if(e.getKeyCode()==KeyEvent.KEYCODE_Y){ doRedo(); return true; }
        }
        return super.dispatchKeyEvent(e);
    }
    public void onBackPressed(){
        if(screen.equals("streamMode")){ if(!Engine.recording) showStreamChoice(); }
        else if(screen.equals("sceneEdit")) sceneBack();
        else if(screen.equals("editor")) editorBack();
        else if(!screen.equals("menu") && !screen.equals("splash")) showMenu();
        else super.onBackPressed();
    }

    // ---------- accounts / quality helpers ----------
    // Twitch chat: always (streaming or not, incl. recording only).
    // YouTube chat: capture/send only while streaming; otherwise the
    // account stays listed but inactive.
    void connectAllChats(){
        try{
            for(JSONObject a:Accounts.list(this,null)){
                String id=a.optString("id"), plat=a.optString("platform");
                if(plat.equals("Twitch")){
                    TwitchClient tw=TwitchClient.get(this,id);
                    if(tw.isLoggedIn()) tw.connectChat();
                }else if(plat.equals("YouTube")){
                    YouTubeClient yt=YouTubeClient.get(this,id);
                    if(Engine.streaming) yt.connectChat();
                    else yt.disconnectChat();
                }
            }
        }catch(Throwable e){ android.util.Log.e("OCB","connectAllChats",e); }
    }
    String recordQuality(){ return prefs.getString("recordQuality","High"); }
    int qualityBitrate(){
        String q=recordQuality();
        return q.equals("Low")?4_000_000:q.equals("Medium")?8_000_000:12_400_000;
    }
    Spinner qualitySpinner(){
        Spinner sp=new Spinner(this);
        ArrayAdapter<String> ad=new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,new String[]{"Low","Medium","High"});
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad); sp.setBackground(roundBg(Color.rgb(240,240,240),10));
        sp.setSelection(recordQuality().equals("Low")?0:recordQuality().equals("Medium")?1:2);
        final boolean[] first={true};
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> par,View v,int pos,long id){
                if(first[0]){ first[0]=false; return; }
                prefs.edit().putString("recordQuality",
                    new String[]{"Low","Medium","High"}[pos]).apply();
                toast("Recording quality: "+recordQuality()+" (1920x1080)");
            }
            public void onNothingSelected(AdapterView<?> par){}
        });
        return sp;
    }
    CheckBox vodCheck(){
        CheckBox c=new CheckBox(this);
        c.setText("Record VOD (record stream)"); c.setTextColor(Color.WHITE);
        c.setChecked(prefs.getBoolean("recordVod",true));
        c.setOnCheckedChangeListener((b,on)->
            prefs.edit().putBoolean("recordVod",on).apply());
        return c;
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent); setIntent(intent);
        handleYouTubeRedirect(intent);
    }
    boolean isYouTubeRedirect(Intent intent){
        if(intent==null||intent.getData()==null) return false;
        String sch=intent.getData().getScheme();
        return sch!=null&&(sch.equals("com.orangecat.broadcaster.test")
            ||sch.startsWith("com.googleusercontent.apps."));
    }
    // Sequentially refresh YouTube entries missing channel name/id;
    // removes token-less "YouTube" placeholders left by failed sign-ins
    // (0.10 saved the entry before auth, so duplicates piled up) and
    // dedupes entries that resolve to the same channel.
    void refreshYouTubeAccounts(){
        ArrayList<JSONObject> accts=Accounts.list(this,"YouTube");
        for(JSONObject a:new ArrayList<>(accts)){
            String id=a.optString("id");
            if(a.optBoolean("readOnly")) continue;
            YouTubeClient yt=YouTubeClient.get(this,id);
            if(!yt.isLoggedIn()&&a.optString("channelId").isEmpty()
                    &&(a.optString("name").equals("YouTube")
                       ||a.optString("name").equals("YouTube channel"))){
                Accounts.remove(this,id);
            }
        }
        refreshNextYouTube(Accounts.list(this,"YouTube"),0);
    }
    void refreshNextYouTube(ArrayList<JSONObject> accts,int idx){
        if(idx>=accts.size()){
            if(screen.equals("connection-YouTube")) showPlatformAccounts("YouTube");
            return;
        }
        String id=accts.get(idx).optString("id");
        YouTubeClient yt=YouTubeClient.get(this,id);
        if(!yt.needsChannelRefresh()){ refreshNextYouTube(accts,idx+1); return; }
        yt.refreshChannel(new YouTubeClient.Callback(){
            public void ok(String m){ refreshNextYouTube(accts,idx+1); }
            public void err(String m){ refreshNextYouTube(accts,idx+1); }
        });
    }
    void handleYouTubeRedirect(Intent intent){
        try{
            if(!isYouTubeRedirect(intent)) return;
            Uri uri=intent.getData();
            String code=uri.getQueryParameter("code");
            if(code!=null){
                String seen=prefs.getString("yt_last_code","");
                if(code.equals(seen)) return; // redelivered intent: skip
                prefs.edit().putString("yt_last_code",code).apply();
            }
            setIntent(new Intent());
            String acct=prefs.getString("yt_pending_account",null);
            if(acct==null) return;
            toast("YouTube sign-in finishing…");
            YouTubeClient.get(this,acct).handleRedirect(uri,new YouTubeClient.AuthCallback(){
                public void ok(String name){ ui.post(()->{
                    prefs.edit().remove("yt_pending_account").apply();
                    toast("YouTube: "+name);
                    showPlatformAccounts("YouTube"); refreshYouTubeAccounts(); }); }
                public void choose(java.util.List<String[]> channels,
                        YouTubeClient.ChannelPicker picker){ ui.post(()->{
                    String[] labels=new String[channels.size()];
                    for(int i=0;i<channels.size();i++)
                        labels[i]=channels.get(i)[1]+"\n"+channels.get(i)[0];
                    new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Choose YouTube channel")
                        .setItems(labels,(d,w)->picker.pick(
                            channels.get(w)[0],channels.get(w)[1]))
                        .setNegativeButton("Cancel",(d,w)->picker.pick(null,null))
                        .setOnCancelListener(d->picker.pick(null,null))
                        .show(); }); }
                public void err(String m){ ui.post(()->{
                    prefs.edit().remove("yt_pending_account").apply();
                    showPlatformAccounts("YouTube"); refreshYouTubeAccounts();
                    new AlertDialog.Builder(MainActivity.this)
                        .setTitle("YouTube sign-in failed").setMessage(m)
                        .setPositiveButton("OK",null).show(); }); }
            });
        }catch(Exception e){}
    }
    int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density); }
    TextView tv(String s,float sz,int col,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(sz); t.setTextColor(col);
        if(bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t;
    }
    GradientDrawable roundBg(int color,float radiusDp){
        GradientDrawable d=new GradientDrawable(); d.setColor(color);
        d.setCornerRadius(dp(radiusDp)); return d;
    }
    GradientDrawable roundStroke(int color,int stroke,float radiusDp){
        GradientDrawable d=roundBg(color,radiusDp); d.setStroke(dp(2),stroke); return d;
    }
    Button btn(String s, View.OnClickListener l){
        Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(17);
        b.setTextColor(Color.WHITE); b.setBackground(roundBg(ORANGE,18));
        b.setPadding(dp(18),dp(12),dp(18),dp(12)); b.setOnClickListener(l); return b;
    }
    Button smallBtn(String s, View.OnClickListener l){
        Button b=btn(s,l); b.setTextSize(14); b.setPadding(dp(10),dp(6),dp(10),dp(6)); return b;
    }
    LinearLayout col(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }
    LinearLayout.LayoutParams lp(int w,int h,float wt){ return new LinearLayout.LayoutParams(w,h,wt); }
    void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    void confirm(String title,String msg,Runnable yes){
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg)
            .setPositiveButton("Yes",(d,w)->yes.run())
            .setNegativeButton("No",null).show();
    }

    // ---------- Ghost drag reorder (Cat) ----------
    // Google-Drive-style: a lifted semi-transparent copy of the row
    // follows the finger, the original row stays as a faint
    // placeholder, and the other rows shift to open the drop slot.
    // Drag by the \u2261 handle, or long-press the row label where
    // wired. The \u2191\u2193 buttons still work too.
    class GhostDrag implements View.OnTouchListener {
        final View row; final LinearLayout list; final int startIndex;
        final boolean requireLongPress;
        final Runnable onStart;
        final java.util.function.IntConsumer onCommit;
        boolean dragging=false; int targetIndex;
        float downRawY, grabOffsetY; int rowTopScreen, slotH;
        ImageView ghost;
        GhostDrag(View row,LinearLayout list,int startIndex,boolean requireLongPress,
                  Runnable onStart,java.util.function.IntConsumer onCommit){
            this.row=row; this.list=list; this.startIndex=startIndex;
            this.targetIndex=startIndex; this.requireLongPress=requireLongPress;
            this.onStart=onStart; this.onCommit=onCommit;
        }
        boolean beginFromLongPress(){ return begin(downRawY); }
        boolean begin(float rawY){
            if(dragging||list.getChildCount()<=1||row.getWidth()<=0||row.getHeight()<=0)
                return false;
            if(onStart!=null) onStart.run();
            dragging=true; targetIndex=startIndex;
            int[] rowLoc=new int[2]; row.getLocationOnScreen(rowLoc);
            int[] rootLoc=new int[2]; root.getLocationOnScreen(rootLoc);
            rowTopScreen=rowLoc[1]; grabOffsetY=rawY-rowTopScreen;
            ViewGroup.LayoutParams rlp=row.getLayoutParams();
            int bottomMargin=(rlp instanceof ViewGroup.MarginLayoutParams)
                ?((ViewGroup.MarginLayoutParams)rlp).bottomMargin:0;
            slotH=row.getHeight()+bottomMargin;
            Bitmap bmp=Bitmap.createBitmap(row.getWidth(),row.getHeight(),
                Bitmap.Config.ARGB_8888);
            row.draw(new Canvas(bmp));
            ghost=new ImageView(MainActivity.this);
            ghost.setImageBitmap(bmp);
            ghost.setAlpha(.85f); ghost.setScaleX(1.03f); ghost.setScaleY(1.03f);
            ghost.setElevation(dp(12));
            ghost.setBackground(roundStroke(Color.TRANSPARENT,ORANGE,14));
            FrameLayout.LayoutParams gp=new FrameLayout.LayoutParams(
                row.getWidth(),row.getHeight());
            gp.leftMargin=rowLoc[0]-rootLoc[0];
            gp.topMargin=rowLoc[1]-rootLoc[1];
            root.addView(ghost,gp);
            row.setAlpha(.25f); // placeholder stays in the list
            if(row.getParent()!=null)
                row.getParent().requestDisallowInterceptTouchEvent(true);
            row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            return true;
        }
        void update(float rawY){
            if(!dragging||ghost==null) return;
            ghost.setTranslationY((rawY-grabOffsetY)-rowTopScreen);
            // Edge auto-scroll inside the enclosing ScrollView so a
            // long list can be dragged past the visible rows.
            ViewParent p=list.getParent();
            if(p instanceof ScrollView){
                ScrollView sv=(ScrollView)p;
                int[] svLoc=new int[2]; sv.getLocationOnScreen(svLoc);
                if(rawY<svLoc[1]+dp(56)) sv.scrollBy(0,-dp(14));
                else if(rawY>svLoc[1]+sv.getHeight()-dp(56)) sv.scrollBy(0,dp(14));
            }
            float ghostCentre=(rawY-grabOffsetY)+row.getHeight()/2f;
            int[] listLoc=new int[2]; list.getLocationOnScreen(listLoc);
            int target=0;
            for(int i=0;i<list.getChildCount();i++){
                if(i==startIndex) continue;
                View child=list.getChildAt(i);
                float mid=listLoc[1]+child.getTop()+child.getHeight()/2f;
                if(ghostCentre>mid) target++;
            }
            target=Math.max(0,Math.min(list.getChildCount()-1,target));
            if(target!=targetIndex){
                targetIndex=target;
                for(int i=0;i<list.getChildCount();i++){
                    if(i==startIndex) continue;
                    float shift=0;
                    if(targetIndex>startIndex&&i>startIndex&&i<=targetIndex) shift=-slotH;
                    else if(targetIndex<startIndex&&i>=targetIndex&&i<startIndex) shift=slotH;
                    list.getChildAt(i).animate().translationY(shift)
                        .setDuration(150).start();
                }
            }
        }
        void finish(boolean commit){
            if(!dragging) return;
            dragging=false;
            if(ghost!=null){ root.removeView(ghost); ghost=null; }
            row.setAlpha(1f);
            for(int i=0;i<list.getChildCount();i++){
                View child=list.getChildAt(i);
                child.animate().cancel(); child.setTranslationY(0);
            }
            if(commit&&targetIndex!=startIndex&&onCommit!=null)
                onCommit.accept(targetIndex);
        }
        public boolean onTouch(View v,MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    downRawY=e.getRawY();
                    if(!requireLongPress) return begin(e.getRawY());
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if(dragging){ update(e.getRawY()); return true; }
                    return false;
                case MotionEvent.ACTION_UP:
                    if(dragging){ finish(true); return true; }
                    return false;
                case MotionEvent.ACTION_CANCEL:
                    if(dragging){ finish(false); return true; }
                    return false;
            }
            return false;
        }
    }
    TextView dragHandle(){
        TextView h=tv("\u2261",20,LGREY,true);
        h.setGravity(Gravity.CENTER);
        h.setPadding(dp(6),dp(8),dp(10),dp(8));
        h.setContentDescription("Drag to reorder");
        return h;
    }
    CheckBox check(String label,boolean on,java.util.function.Consumer<Boolean> fn){
        CheckBox c=new CheckBox(this); c.setText(label); c.setTextColor(Color.WHITE); c.setChecked(on);
        c.setOnCheckedChangeListener((v,checked)->{ if(screen.equals("sceneEdit")) pushUndo(); fn.accept(checked); }); return c;
    }
    interface SeekFn{ void apply(int v); }
    SeekBar.OnSeekBarChangeListener seek(SeekFn f){
        return new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int v,boolean u){ if(u)f.apply(v); }
            public void onStartTrackingTouch(SeekBar s){ if(screen.equals("sceneEdit")) pushUndo(); }
            public void onStopTrackingTouch(SeekBar s){}
        };
    }
    EditText field(LinearLayout parent,String hint,String val){
        parent.addView(tv(hint,13,LGREY,false));
        EditText e=new EditText(this); e.setText(val); e.setSingleLine(true);
        e.setTextColor(Color.WHITE); e.setHintTextColor(Color.GRAY);
        e.setBackground(roundStroke(Color.rgb(48,42,70),ORANGE,12));
        e.setPadding(dp(10),dp(6),dp(10),dp(6));
        LinearLayout.LayoutParams p=lp(-1,-2,0); p.bottomMargin=dp(8); parent.addView(e,p); return e;
    }
    EditText dialogField(LinearLayout parent,String hint,String val){
        parent.addView(tv(hint,13,Color.DKGRAY,false));
        EditText e=new EditText(this); e.setText(val); e.setSingleLine(true); parent.addView(e); return e;
    }
    void requestMediaPerms(){
        ArrayList<String> want=new ArrayList<>();
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            want.add(android.Manifest.permission.RECORD_AUDIO);
        if(Build.VERSION.SDK_INT>=33 &&
           checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            want.add(android.Manifest.permission.READ_MEDIA_IMAGES);
        if(Build.VERSION.SDK_INT>=33 &&
           checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            want.add(android.Manifest.permission.POST_NOTIFICATIONS);
        if(!want.isEmpty()) requestPermissions(want.toArray(new String[0]),REQ_PERMS);
    }

    // ---------- Splash ----------
    void showSplash(){
        screen="splash"; root.removeAllViews(); root.setBackgroundColor(Color.BLACK);
        View splash = new View(this){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); long start=System.currentTimeMillis();
            protected void onDraw(Canvas c){
                float t=Math.min(1f,(System.currentTimeMillis()-start)/1400f);
                int bg=Color.rgb((int)(255*t),(int)(121*t),0);
                c.drawColor(bg);
                if(t>0.25f){
                    p.setColor(Color.argb((int)(255*Math.min(1f,(t-.25f)/.5f)),255,255,255));
                    float cx=getWidth()/2f, cy=getHeight()/2f, r=Math.min(getWidth(),getHeight())*.16f;
                    Path ear=new Path();
                    ear.moveTo(cx-r*.85f,cy-r*.35f); ear.lineTo(cx-r*.75f,cy-r*1.25f); ear.lineTo(cx-r*.15f,cy-r*.8f); ear.close();
                    ear.moveTo(cx+r*.85f,cy-r*.35f); ear.lineTo(cx+r*.75f,cy-r*1.25f); ear.lineTo(cx+r*.15f,cy-r*.8f); ear.close();
                    c.drawPath(ear,p); c.drawCircle(cx,cy,r,p);
                    p.setColor(bg);
                    c.drawCircle(cx-r*.35f,cy-r*.1f,r*.1f,p); c.drawCircle(cx+r*.35f,cy-r*.1f,r*.1f,p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r*.07f);
                    c.drawArc(cx-r*.3f,cy+r*.05f,cx,cy+r*.45f,20,120,false,p);
                    c.drawArc(cx,cy+r*.05f,cx+r*.3f,cy+r*.45f,40,120,false,p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb((int)(255*Math.min(1f,(t-.25f)/.5f)),255,255,255));
                    p.setTextAlign(Paint.Align.CENTER); p.setTextSize(r*.42f);
                    p.setTypeface(Typeface.DEFAULT_BOLD);
                    c.drawText("Orange Cat Broadcaster Test",cx,cy+r*1.9f,p);
                }
                if(t<1f) postInvalidateDelayed(16);
            }
        };
        root.addView(splash,new FrameLayout.LayoutParams(-1,-1));
        ui.postDelayed(this::showMenu,2100);
    }

    // ---------- Menu ----------
    void showMenu(){
        screen="menu"; stopMic(); releaseLayerRuntime();
        if(!Engine.recording&&!Engine.streaming&&Engine.projection!=null) cleanupCapture();
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setGravity(Gravity.CENTER); m.setPadding(dp(40),dp(20),dp(40),dp(20));
        TextView title=tv("🐱  Orange Cat Broadcaster Test",30,ORANGE,true); title.setGravity(Gravity.CENTER);
        m.addView(title);
        String[][] items={{"Stream / Record Mode","stream"},{"Scene Setup","scene"},
            {"Model Editor","editor"},{"Connection","conn"},{"Settings","settings"}};
        for(String[] it:items){
            Button b=btn(it[0],v->{
                if(it[1].equals("editor")) showModelGallery();
                else if(it[1].equals("scene")) showSceneList();
                else if(it[1].equals("conn")) showConnection();
                else if(it[1].equals("stream")) showStreamChoice();
                else if(it[1].equals("settings")) showMainSettings();
                else showPlaceholder(it[0]);
            });
            LinearLayout.LayoutParams p=lp(dp(420),dp(60),0); p.topMargin=dp(14); p.gravity=Gravity.CENTER_HORIZONTAL;
            m.addView(b,p);
        }
        TextView note=tv("0.29Test — Twitch + YouTube, multi-chat, Chat Box, Preview, Backup",13,LGREY,false);
        note.setGravity(Gravity.CENTER); note.setPadding(0,dp(18),0,0); m.addView(note);
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    void showPlaceholder(String name){
        screen="placeholder"; root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setGravity(Gravity.CENTER);
        TextView t=tv(name,28,ORANGE,true); t.setGravity(Gravity.CENTER); m.addView(t);
        TextView s=tv("Coming in a later build.",16,Color.WHITE,false); s.setGravity(Gravity.CENTER); m.addView(s);
        Button back=btn("← Back",v->showMenu());
        LinearLayout.LayoutParams p=lp(dp(200),dp(56),0); p.topMargin=dp(24); p.gravity=Gravity.CENTER_HORIZONTAL;
        m.addView(back,p);
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    Button backBtn(Runnable r){ Button b=btn("←",v->r.run()); b.setTextSize(20); return b; }
    LinearLayout header(String title,Runnable back){
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(backBtn(back),lp(dp(56),dp(48),0));
        TextView h=tv("  "+title,22,ORANGE,true); h.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(h,lp(0,dp(48),1)); return head;
    }

    // ---------- scenes store ----------
    JSONArray scenesStore(){
        try{
            String s=prefs.getString("scenes",null);
            if(s!=null) return new JSONArray(s);
        }catch(Exception e){}
        // migrate 0.01 single scene
        JSONArray arr=new JSONArray();
        try{
            JSONObject sc=new JSONObject(); sc.put("name","Scene 1");
            JSONArray old=new JSONArray(prefs.getString("scene","[]"));
            JSONArray ls=new JSONArray();
            for(int i=0;i<old.length();i++){
                JSONObject o=old.getJSONObject(i); JSONObject n=new JSONObject();
                n.put("type",o.optBoolean("video")?"video":"image");
                n.put("name",o.optString("name")); n.put("uri",o.optString("uri"));
                n.put("cx",o.optDouble("cx",.5)); n.put("cy",o.optDouble("cy",.5));
                n.put("w",o.optDouble("w",.5));
                double asp=o.optDouble("aspect",.5625);
                n.put("h",o.optDouble("w",.5)*asp*16.0/9.0); n.put("aspect",asp);
                n.put("loop",o.optBoolean("loop",true)); n.put("mute",o.optBoolean("mute"));
                n.put("volume",o.optDouble("volume",.8)); n.put("opacity",o.optDouble("opacity",1));
                ls.put(n);
            }
            sc.put("layers",ls); arr.put(sc);
            prefs.edit().putString("scenes",arr.toString()).apply();
        }catch(Exception e){}
        return arr;
    }
    void saveScenesStore(JSONArray a){ prefs.edit().putString("scenes",a.toString()).apply(); }
    JSONObject layerToJson(Layer l){
        JSONObject o=new JSONObject();
        try{
            o.put("type",l.type); o.put("name",l.name); o.put("uri",l.uri);
            o.put("modelName",l.modelName);
            o.put("cx",l.cx); o.put("cy",l.cy); o.put("w",l.w); o.put("h",l.h);
            o.put("rotation",l.rotation); o.put("aspect",l.aspect);
            o.put("loop",l.loop); o.put("mute",l.mute);
            o.put("volume",l.volume); o.put("opacity",l.opacity);
            o.put("url",l.url); o.put("webW",l.webW); o.put("webH",l.webH);
            o.put("customCss",l.customCss); o.put("webRefresh",l.webRefresh);
            o.put("webShutdown",l.webShutdown); o.put("webControlAudio",l.webControlAudio);
            o.put("png",l.png); o.put("chat",l.chat);
        }catch(Exception e){}
        return o;
    }
    Layer layerFromJson(JSONObject o){
        Layer l=new Layer();
        l.type=o.optString("type","image"); l.name=o.optString("name","Layer");
        l.uri=o.optString("uri"); l.modelName=o.optString("modelName");
        l.cx=(float)o.optDouble("cx",.5); l.cy=(float)o.optDouble("cy",.5);
        l.w=(float)o.optDouble("w",.5); l.aspect=(float)o.optDouble("aspect",.5625);
        l.h=(float)o.optDouble("h",l.w*l.aspect*16.0/9.0);
        l.rotation=(float)o.optDouble("rotation",0);
        l.loop=o.optBoolean("loop",true); l.mute=o.optBoolean("mute");
        l.volume=(float)o.optDouble("volume",.8); l.opacity=(float)o.optDouble("opacity",1);
        l.url=o.optString("url","https://"); l.webW=o.optInt("webW",800); l.webH=o.optInt("webH",600);
        l.customCss=o.optString("customCss",l.customCss);
        l.webRefresh=o.optBoolean("webRefresh",true);
        l.webShutdown=o.optBoolean("webShutdown",false);
        l.webControlAudio=o.optBoolean("webControlAudio",false);
        if(l.type.equals("image")&&preloadBmps.containsKey(l.uri)) l.bmp=preloadBmps.get(l.uri);
        JSONObject ch=o.optJSONObject("chat");
        if(ch!=null){ Iterator<String> it2=ch.keys();
            while(it2.hasNext()){ String k=it2.next(); try{ l.chat.put(k,ch.get(k)); }catch(Exception e){} } }
        JSONObject p=o.optJSONObject("png");
        if(p!=null&&!p.has("activeEmotes")) l.png.remove("activeEmotes");
        if(p!=null){ // merge over defaults
            Iterator<String> it=p.keys();
            while(it.hasNext()){ String k=it.next(); try{ l.png.put(k,p.get(k)); }catch(Exception e){} }
        }
        return l;
    }
    void markDirty(){
        sceneDirty=true;
        if(screen.equals("sceneEdit")){
            if(autosaveRun!=null) ui.removeCallbacks(autosaveRun);
            autosaveRun=()->{ if(screen.equals("sceneEdit")&&sceneDirty) commitSceneInternal(false); };
            ui.postDelayed(autosaveRun,900); // autosave draft
        }
    }
    String layersJson(){
        JSONArray ls=new JSONArray();
        for(Layer l:layers) ls.put(layerToJson(l));
        return ls.toString();
    }
    void pushUndo(){
        if(!screen.equals("sceneEdit")) return;
        long now=System.currentTimeMillis();
        String cur=layersJson();
        if(cur.equals(undoStack.peek())) return;
        if(now-lastUndoPushAt<250&&!undoStack.isEmpty()) return;
        lastUndoPushAt=now;
        undoStack.push(cur);
        while(undoStack.size()>5) undoStack.removeLast();
        redoStack.clear();
    }
    void restoreLayersJson(String json){
        try{
            JSONArray ls=new JSONArray(json);
            releaseLayerRuntime(); layers.clear();
            for(int i=0;i<ls.length();i++){
                JSONObject o=ls.optJSONObject(i); if(o!=null) layers.add(layerFromJson(o));
            }
            normalizeMusicBottom();
            selected=layers.isEmpty()?null:layers.get(0); transform=null;
            sceneDirty=true; rebuildCanvas(); refreshLayers(); refreshProps(); startMicIfNeeded();
            markDirty();
        }catch(Exception e){ toast("Undo failed"); }
    }
    void doUndo(){
        if(undoStack.isEmpty()){ toast("Nothing to undo"); return; }
        redoStack.push(layersJson());
        restoreLayersJson(undoStack.pop());
        toast("Undo");
    }
    void doRedo(){
        if(redoStack.isEmpty()){ toast("Nothing to redo"); return; }
        undoStack.push(layersJson());
        while(undoStack.size()>5) undoStack.removeLast();
        restoreLayersJson(redoStack.pop());
        toast("Redo");
    }
    void normalizeMusicBottom(){
        ArrayList<Layer> music=new ArrayList<>();
        for(Iterator<Layer> it=layers.iterator();it.hasNext();){
            Layer l=it.next(); if(l.type.equals("music")){ music.add(l); it.remove(); }
        }
        layers.addAll(music); // music always bottom of layers
    }
    void applyOrientation(){
        boolean h=prefs.getBoolean("orientH",true), v=prefs.getBoolean("orientV",false);
        if(h&&v) setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR);
        else if(v) setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
    }

    // ---------- Scene list (presets style) ----------
    void showSceneList(){
        screen="sceneList"; stopMic(); releaseLayerRuntime();
        root.removeAllViews(); root.setBackgroundColor(DARK);
        JSONArray scenes=scenesStore();
        if(sceneListSel>=scenes.length()) sceneListSel=Math.max(0,scenes.length()-1);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(16));
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(tv("Scene Setup",22,ORANGE,true),lp(0,dp(52),1));
        head.addView(btn("Back",v->showMenu()),lp(dp(160),dp(52),0));
        m.addView(head);
        LinearLayout addRow=row();
        Button add=btn("+ Add Scene",v->{
            try{
                JSONObject sc=new JSONObject();
                sc.put("name","Scene "+(scenes.length()+1)); sc.put("layers",new JSONArray());
                scenes.put(sc); saveScenesStore(scenes); sceneListSel=scenes.length()-1;
                showSceneList();
            }catch(Exception e){}
        });
        LinearLayout.LayoutParams ap=lp(dp(300),dp(54),0); ap.topMargin=dp(12); ap.bottomMargin=dp(12);
        ap.rightMargin=dp(10); addRow.addView(add,ap);
        Button transBtn=btn("Transition settings",v->showTransitions());
        LinearLayout.LayoutParams tp2=lp(dp(300),dp(54),0); tp2.topMargin=dp(12); tp2.bottomMargin=dp(12);
        addRow.addView(transBtn,tp2);
        m.addView(addRow);
        TextView dragHint=tv("Drag \u2261 or long-press a scene to reorder",13,LGREY,false);
        dragHint.setPadding(0,0,0,dp(8)); m.addView(dragHint);
        ScrollView sv=new ScrollView(this); LinearLayout list=col(); sv.addView(list);
        for(int i=0;i<scenes.length();i++){
            JSONObject sc=scenes.optJSONObject(i); if(sc==null) continue;
            final int idx=i;
            LinearLayout r=row(); r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(12),dp(8),dp(12),dp(8));
            r.setBackground(roundBg(idx==sceneListSel?ORANGE:ROW,16));
            boolean isActive=activeSceneNames().contains(sc.optString("name"));
            TextView name=tv((isActive?"★ ":"")+sc.optString("name","Scene")+(isActive?" (Active)":""),18,Color.WHITE,true);
            name.setOnClickListener(v->{ sceneListSel=idx; showSceneList(); });
            TextView sceneHandle=dragHandle();
            r.addView(sceneHandle,lp(-2,-2,0));
            r.addView(name,lp(0,-2,1));
            java.util.function.IntConsumer sceneCommit=target->{
                try{
                    ArrayList<JSONObject> order=new ArrayList<>();
                    for(int j=0;j<scenes.length();j++) order.add(scenes.optJSONObject(j));
                    JSONObject moved=order.remove(idx);
                    order.add(Math.max(0,Math.min(order.size(),target)),moved);
                    JSONArray na=new JSONArray();
                    for(JSONObject o:order) if(o!=null) na.put(o);
                    saveScenesStore(na); sceneListSel=target; showSceneList();
                }catch(Exception e){}
            };
            sceneHandle.setOnTouchListener(
                new GhostDrag(r,list,idx,false,null,sceneCommit));
            GhostDrag sceneLong=new GhostDrag(r,list,idx,true,null,sceneCommit);
            name.setOnTouchListener(sceneLong);
            name.setOnLongClickListener(v->sceneLong.beginFromLongPress());
            r.addView(smallBtn(isActive?"Unset Active":"Set Active",v->{
                toggleSceneActive(sc.optString("name")); showSceneList(); }));
            r.addView(smallBtn("Edit Scene",v->openScene(idx)));
            r.addView(smallBtn("↑",v->{ if(idx>0){ swapJson(scenes,idx,idx-1); saveScenesStore(scenes); sceneListSel=idx-1; showSceneList(); } }));
            r.addView(smallBtn("↓",v->{ if(idx<scenes.length()-1){ swapJson(scenes,idx,idx+1); saveScenesStore(scenes); sceneListSel=idx+1; showSceneList(); } }));
            r.addView(smallBtn("Duplicate",v->{
                try{
                    JSONObject copy=new JSONObject(sc.toString());
                    copy.put("name",uniqueSceneName(scenes,sc.optString("name","Scene")+" Copy"));
                    JSONArray na=new JSONArray();
                    for(int j=0;j<scenes.length();j++){ na.put(scenes.get(j)); if(j==idx) na.put(copy); }
                    saveScenesStore(na); showSceneList();
                }catch(Exception e){}
            }));
            r.addView(smallBtn("Rename",v->renameScene(scenes,idx)));
            r.addView(smallBtn("Delete",v->confirm("Delete scene?",
                "Delete \""+sc.optString("name")+"\"?",()->{
                    scenes.remove(idx);
                    if(scenes.length()==0){
                        try{ JSONObject n=new JSONObject(); n.put("name","Scene 1");
                             n.put("layers",new JSONArray()); scenes.put(n); }catch(Exception e){}
                    }
                    saveScenesStore(scenes);
                    saveActiveSceneNames(activeSceneNames()); showSceneList();
                })));
            LinearLayout.LayoutParams p=lp(-1,-2,0); p.bottomMargin=dp(8);
            list.addView(r,p);
        }
        m.addView(sv,lp(-1,0,1));
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    // ---------- active scenes ----------
    ArrayList<String> activeSceneNames(){
        ArrayList<String> out=new ArrayList<>();
        try{ JSONArray a=new JSONArray(prefs.getString("activeScenes","[]"));
            for(int i=0;i<a.length();i++) out.add(a.optString(i));
        }catch(Exception e){}
        // drop names that no longer exist
        JSONArray scenes=scenesStore(); ArrayList<String> valid=new ArrayList<>();
        for(String n:out){ for(int i=0;i<scenes.length();i++)
            if(n.equals(scenes.optJSONObject(i).optString("name"))) valid.add(n); }
        return valid;
    }
    void saveActiveSceneNames(ArrayList<String> names){
        JSONArray a=new JSONArray(); for(String n:names) a.put(n);
        prefs.edit().putString("activeScenes",a.toString()).apply();
        refreshActiveScenes();
    }
    void refreshActiveScenes(){
        Engine.activeSceneNames.clear();
        try{ JSONArray a=new JSONArray(prefs.getString("activeScenes","[]"));
            for(int i=0;i<a.length();i++) Engine.activeSceneNames.add(a.optString(i));
        }catch(Exception e){}
    }
    void toggleSceneActive(String name){
        ArrayList<String> names=activeSceneNames();
        if(names.contains(name)) names.remove(name);
        else names.add(name); // new active scenes go to the bottom
        saveActiveSceneNames(names);
    }
    void swapJson(JSONArray a,int i,int j){
        try{ Object t=a.get(i); a.put(i,a.get(j)); a.put(j,t); }catch(Exception e){}
    }
    String uniqueSceneName(JSONArray scenes,String base){
        String n=base; int k=2;
        while(true){
            boolean clash=false;
            for(int i=0;i<scenes.length();i++)
                if(n.equals(scenes.optJSONObject(i).optString("name"))) clash=true;
            if(!clash) return n; n=base+" "+(k++);
        }
    }
    void renameScene(JSONArray scenes,int idx){
        JSONObject sc=scenes.optJSONObject(idx);
        LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
        EditText e=dialogField(f,"Scene name",sc.optString("name"));
        new AlertDialog.Builder(this).setTitle("Rename scene").setView(f)
            .setPositiveButton("Save",(d,w)->{
                try{ String old=sc.optString("name");
                     String nn=e.getText().toString().trim().isEmpty()?"Scene":e.getText().toString().trim();
                     sc.put("name",nn); saveScenesStore(scenes);
                     ArrayList<String> act=activeSceneNames();
                     int ai=act.indexOf(old); if(ai>=0){ act.set(ai,nn); saveActiveSceneNames(act); }
                     showSceneList(); }catch(Exception ex){}
            }).setNegativeButton("Cancel",null).show();
    }

    // ---------- Scene editing ----------
    void openScene(int idx){
        JSONArray scenes=scenesStore();
        JSONObject sc=scenes.optJSONObject(idx); if(sc==null) return;
        sceneIndex=idx; sceneName=sc.optString("name","Scene"); sceneDirty=false;
        layers.clear(); selected=null; transform=null;
        JSONArray ls=sc.optJSONArray("layers");
        if(ls!=null) for(int i=0;i<ls.length();i++){
            JSONObject o=ls.optJSONObject(i); if(o!=null) layers.add(layerFromJson(o));
        }
        normalizeMusicBottom();
        undoStack.clear(); redoStack.clear();
        if(!layers.isEmpty()) selected=layers.get(0);
        showSceneEdit();
    }
    void showSceneEdit(){
        screen="sceneEdit"; requestMediaPerms();
        root.removeAllViews(); root.setBackgroundColor(Color.rgb(30,30,34));
        LinearLayout main=row(); main.setPadding(dp(10),dp(10),dp(10),dp(10));
        LinearLayout left=col();
        TextView h=tv(sceneName+" — 1920 × 1080",20,Color.WHITE,true);
        h.setGravity(Gravity.CENTER_VERTICAL); left.addView(h,lp(-1,dp(48),0));
        canvas=new FrameLayout(this); canvas.setBackgroundColor(Color.BLACK);
        canvas.setClipChildren(true); attachCanvasLayout();
        TextView cl=tv("1920 × 1080",13,Color.GRAY,false); cl.setPadding(dp(8),dp(4),0,0);
        canvas.addView(cl,new FrameLayout.LayoutParams(-2,-2));
        overlay=new TransformOverlay(this);
        overlay.setVisibility(View.GONE);
        left.addView(canvas,lp(-1,0,2.6f));
        ScrollView psv=new ScrollView(this);
        propsInner=col(); propsInner.setPadding(dp(12),dp(8),dp(12),dp(8));
        propsInner.setBackground(roundStroke(PANEL,ORANGE,14));
        psv.addView(propsInner);
        left.addView(psv,lp(-1,0,1.15f));
        main.addView(left,lp(0,-1,3));
        // right grey column: Save/Back above Add, then layers
        LinearLayout right=col(); right.setBackground(roundBg(GREY,14));
        right.setPadding(dp(10),dp(10),dp(10),dp(10));
        LinearLayout.LayoutParams rp=lp(0,-1,1); rp.leftMargin=dp(10);
        LinearLayout sb=row();
        Button save=btn("Save Scene",v->confirm("Save scene?",
            "Save changes to \""+sceneName+"\"?",this::commitScene));
        Button back=btn("Back",v->sceneBack());
        LinearLayout.LayoutParams sp=lp(0,dp(54),1); sp.rightMargin=dp(8);
        sb.addView(save,sp); sb.addView(back,lp(0,dp(54),1));
        right.addView(sb);
        Button add=btn("+  Add",v->addDialog());
        LinearLayout.LayoutParams addp=lp(-1,dp(56),0); addp.topMargin=dp(10);
        right.addView(add,addp);
        TextView lh=tv("Layers (drag \u2261 or long-press to rearrange)",14,Color.WHITE,true);
        lh.setPadding(0,dp(12),0,dp(6)); right.addView(lh);
        ScrollView sv=new ScrollView(this); layerList=col(); sv.addView(layerList);
        right.addView(sv,lp(-1,0,1));
        main.addView(right,rp);
        root.addView(main,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout ur=row();
        ur.addView(smallBtn("↩ Undo",v->doUndo()),lp(dp(110),dp(48),0));
        LinearLayout.LayoutParams redoP=lp(dp(110),dp(48),0); redoP.leftMargin=dp(8);
        ur.addView(smallBtn("Redo ↪",v->doRedo()),redoP);
        FrameLayout.LayoutParams urp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);
        urp.setMargins(0,0,dp(16),dp(16)); root.addView(ur,urp);
        rebuildCanvas(); refreshLayers(); refreshProps();
        canvas.post(this::layoutLayers);
        startMicIfNeeded(); startPngTick();
    }
    void commitScene(){ commitSceneInternal(true); }
    void commitSceneInternal(boolean showToast){
        JSONArray scenes=scenesStore();
        try{
            JSONObject sc=scenes.optJSONObject(sceneIndex);
            if(sc==null){ sc=new JSONObject(); sc.put("name",sceneName); scenes.put(sc); }
            JSONArray ls=new JSONArray();
            for(Layer l:layers) ls.put(layerToJson(l));
            sc.put("layers",ls); sc.put("name",sceneName);
            saveScenesStore(scenes); sceneDirty=false;
            if(showToast) toast("Scene saved");
        }catch(Exception e){ if(showToast) toast("Save failed"); }
    }
    void sceneBack(){
        if(!sceneDirty){ showSceneList(); return; }
        new AlertDialog.Builder(this).setTitle("Unsaved changes")
            .setMessage("Changes are not saved. Leave without saving?")
            .setPositiveButton("Yes",(d,w)->showSceneList())
            .setNegativeButton("No",null).show();
    }
    void addDialog(){
        new AlertDialog.Builder(this).setTitle("Add to scene")
            .setItems(new String[]{"Image","Video","Music","Web asset","PNGtuber model","Screen Capture","Chat Box"},(d,w)->{
                if(w==0) pick("image");
                else if(w==1) pick("video");
                else if(w==2) pick("music");
                else if(w==3) addWebLayer();
                else if(w==4) showPngModelPicker();
                else if(w==5) addScreenLayer();
                else addChatLayer();
            }).show();
    }
    void pick(String type){
        pendingType=type;
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType(type.equals("video")?"video/*":type.equals("music")?"audio/*":"image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, replaceTarget!=null?REQ_REPLACE:REQ_ADD);
    }
    String nameOf(Uri uri){
        String n=uri.getLastPathSegment(); if(n==null) return "Layer";
        int s=n.lastIndexOf('/'); if(s>=0) n=n.substring(s+1);
        int c=n.lastIndexOf(':'); if(c>=0) n=n.substring(c+1);
        return n;
    }
    Bitmap decode(Uri uri){
        try{
            BitmapFactory.Options o=new BitmapFactory.Options(); o.inJustDecodeBounds=true;
            try(InputStream in=getContentResolver().openInputStream(uri)){ BitmapFactory.decodeStream(in,null,o); }
            int sample=1; while(o.outWidth/sample>1280||o.outHeight/sample>1280) sample*=2;
            o.inJustDecodeBounds=false; o.inSampleSize=sample;
            try(InputStream in=getContentResolver().openInputStream(uri)){ return BitmapFactory.decodeStream(in,null,o); }
        }catch(Exception e){ return null; }
    }
    float mediaAspect(Uri uri){
        try{ MediaMetadataRetriever r=new MediaMetadataRetriever(); r.setDataSource(this,uri);
            String w=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String h=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            r.release(); if(w!=null&&h!=null) return Float.parseFloat(h)/Float.parseFloat(w);
        }catch(Exception e){}
        return .5625f;
    }
    void sizeFromAspect(Layer l,float wFrac){
        l.w=wFrac; l.h=wFrac*l.aspect*16f/9f;
    }
    void addLayer(Layer l){
        pushUndo();
        if(l.type.equals("music")) layers.add(l); // auto bottom, no visual
        else layers.add(0,l);
        selected=l; markDirty();
        rebuildCanvas(); refreshLayers(); refreshProps(); startMicIfNeeded();
        toast("Added. Double-tap it (or its layer) to transform, double-tap again to confirm.");
    }
    void addScreenLayer(){
        Layer l=new Layer(); l.type="screen"; l.name="Screen Capture";
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        l.aspect=(float)dm.heightPixels/Math.max(1,dm.widthPixels);
        l.w=1f; l.h=1f; l.cx=.5f; l.cy=.5f;
        addLayer(l);
        toast("Placeholder only in editor. Capture starts in Stream/Record Background mode.");
    }
    void addChatLayer(){
        Layer l=new Layer(); l.type="chat"; l.name="Chat Box";
        l.aspect=.75f; l.w=.34f; l.h=.51f; l.cx=.82f; l.cy=.5f;
        addLayer(l);
    }
    void addWebLayer(){
        Layer l=new Layer(); l.type="web"; l.name="Web asset"; l.aspect=600f/800f;
        l.w=800f/1920f; l.h=600f/1080f; addLayer(l);
    }
    protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==REQ_YT_THUMB){
            if(res==RESULT_OK&&data!=null&&data.getData()!=null){
                ytThumbUri=data.getData();
                try{ getContentResolver().takePersistableUriPermission(ytThumbUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION); }catch(Exception e){}
                if(ytThumbPreview!=null) ytThumbPreview.setImageBitmap(decode(ytThumbUri));
                if(ytThumbLabel!=null) ytThumbLabel.setText("Thumbnail: "+nameOf(ytThumbUri));
            }
            return;
        }
        if(req==REQ_IMPORT_ZIP){
            if(res==RESULT_OK&&data!=null&&data.getData()!=null){
                try{ getContentResolver().takePersistableUriPermission(data.getData(),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION); }catch(Exception e){}
                confirmImportZip(data.getData(),nameOf(data.getData()));
            }
            return;
        }
        if(req==REQ_PROJECTION){ onProjectionResult(res,data); return; }
        if(req==REQ_TRANS){
            if(res==RESULT_OK&&data!=null&&data.getData()!=null) addTransitionImage(data.getData());
            else showTransitions();
            return;
        }
        if(req==REQ_REC_DIR){
            if(res==RESULT_OK&&data!=null&&data.getData()!=null){
                Uri tree=data.getData();
                try{ getContentResolver().takePersistableUriPermission(tree,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION); }catch(Exception e){}
                prefs.edit().putString("recordTreeUri",tree.toString())
                    .putString("recordTreeName",nameOf(tree)).apply();
                toast("Recording folder set");
            }
            showMainSettings(); return;
        }
        if(res!=RESULT_OK||data==null||data.getData()==null){
            if(req==REQ_REPLACE) replaceTarget=null;
            if(req==REQ_EDITOR_SLOT) pickSlot=-1;
            return;
        }
        Uri uri=data.getData();
        try{ getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION); }catch(Exception e){}
        if(req==REQ_EDITOR_SLOT){ editorSlotPicked(uri); return; }
        if(req==REQ_STILL){
            Layer l=new Layer(); l.type="png"; l.name="Still Image"; l.uri=uri.toString();
            l.stillBmp=decode(uri);
            if(l.stillBmp!=null) l.aspect=(float)l.stillBmp.getHeight()/l.stillBmp.getWidth();
            sizeFromAspect(l,.4f); addLayer(l); return;
        }
        if(req==REQ_REPLACE&&replaceTarget!=null){
            Layer t=replaceTarget; replaceTarget=null;
            pushUndo(); // replace is undoable (snapshot holds old uri)
            // Stop old media first, else old video/music audio keeps
            // playing under the new file (rebuildCanvas reuses players).
            if((t.type.equals("music")||t.type.equals("video"))&&t.player!=null){
                try{ t.player.stop(); t.player.release(); }catch(Exception e){}
            }
            t.player=null; t.view=null; t.videoFrame=null; t.videoFrameAt=0; t.scaledCache.clear();
            t.uri=uri.toString(); t.name=nameOf(uri);
            if(t.type.equals("video")){
                t.aspect=mediaAspect(uri);
                sizeFromAspect(t,t.w); // keep width/position, height follows new aspect
            }else if(t.type.equals("music")){
                // no visual: position/loop/mute/volume all kept as-is;
                // rebuildCanvas starts the new track (unless muted)
            }else{
                t.bmp=decode(uri);
                if(t.bmp!=null){
                    t.aspect=(float)t.bmp.getHeight()/t.bmp.getWidth();
                    sizeFromAspect(t,t.w);
                }
            }
            markDirty();
            rebuildCanvas(); refreshLayers(); refreshProps();
            // 0.25: replaced file must enter the recording mix too.
            if(recorder!=null&&(Engine.recording||Engine.streaming))
                syncRecorderAudio();
            return;
        }
        Layer l=new Layer(); l.type=pendingType; l.uri=uri.toString(); l.name=nameOf(uri);
        if(l.type.equals("video")){ l.aspect=mediaAspect(uri); sizeFromAspect(l,.6f); }
        else if(l.type.equals("music")){ l.aspect=.5f; sizeFromAspect(l,.18f); }
        else { l.bmp=decode(uri);
            if(l.bmp!=null) l.aspect=(float)l.bmp.getHeight()/l.bmp.getWidth();
            sizeFromAspect(l,.5f); }
        addLayer(l);
    }

    // ---------- canvas ----------
    void releaseLayerRuntime(){
        for(Layer l:layers){
            if(l.player!=null&&!preservePlayers.containsValue(l.player)){
                try{ l.player.stop(); l.player.release(); }catch(Exception e){} }
            l.player=null;
            if(l.web!=null){
                if(l.webShutdown) l.web.loadUrl("about:blank");
                try{ l.web.destroy(); }catch(Exception e){} l.web=null;
            }
            l.view=null;
        }
        transform=null;
    }
    void rebuildCanvas(){
        if(canvas==null) return;
        for(int i=canvas.getChildCount()-1;i>=1;i--) canvas.removeViewAt(i);
        for(int i=layers.size()-1;i>=0;i--){
            Layer l=layers.get(i);
            View v;
            if(l.type.equals("music")){
                if(l.player==null&&!l.mute){
                    try{ l.player=new MediaPlayer();
                        l.player.setDataSource(this,Uri.parse(l.uri));
                        l.player.prepare(); applyAvProps(l); l.player.start();
                    }catch(Exception e){}
                }else if(l.player!=null) applyAvProps(l);
                l.view=null; continue; // no visual representation on scene
            }
            switch(l.type){
                case "video": {
                    // 0.27 lag fix: TextureView instead of VideoView so
                    // the recording composite can grab the actual
                    // playing frame (getBitmap) instead of seek-decoding
                    // with MediaMetadataRetriever every 500ms (2fps
                    // video in the recording + huge CPU contention
                    // making preview playback super laggy). The player
                    // is preserved across canvas rebuilds (no restart).
                    TextureView tvv=new TextureView(this);
                    tvv.setOpaque(true);
                    final int gen=++l.videoGen; // stale surface callbacks must not null the new surface
                    tvv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
                        public void onSurfaceTextureAvailable(SurfaceTexture st,int w,int h){
                            try{ if(gen==l.videoGen&&l.player!=null)
                                l.player.setSurface(new Surface(st)); }catch(Exception ignored){}
                        }
                        public void onSurfaceTextureSizeChanged(SurfaceTexture st,int w,int h){}
                        public boolean onSurfaceTextureDestroyed(SurfaceTexture st){
                            try{ if(gen==l.videoGen&&l.player!=null)
                                l.player.setSurface(null); }
                            catch(Exception ignored){}
                            return true;
                        }
                        public void onSurfaceTextureUpdated(SurfaceTexture st){}
                    });
                    if(l.player==null){
                        try{
                            MediaPlayer mp=new MediaPlayer();
                            l.player=mp;
                            mp.setDataSource(this,Uri.parse(l.uri));
                            mp.setOnPreparedListener(m->{
                                applyAvProps(l);
                                try{ if(tvv.isAvailable())
                                    m.setSurface(new Surface(tvv.getSurfaceTexture())); }
                                catch(Exception ignored){}
                                try{ m.start(); }catch(Exception ignored){}
                            });
                            mp.setOnErrorListener((m,what,extra)->true);
                            mp.prepareAsync();
                        }catch(Exception e){ toast("Could not play video"); }
                    }else{
                        applyAvProps(l);
                        try{ if(tvv.isAvailable())
                            l.player.setSurface(new Surface(tvv.getSurfaceTexture()));
                            if(!l.player.isPlaying()) l.player.start();
                        }catch(Exception ignored){}
                    }
                    v=tvv; break; }
                case "music": {
                    TextView t=tv("🎵\n"+l.name,16,Color.WHITE,true);
                    t.setGravity(Gravity.CENTER); t.setBackground(roundStroke(PANEL,ORANGE,16));
                    if(l.player==null){
                        try{
                            l.player=new MediaPlayer();
                            l.player.setDataSource(this,Uri.parse(l.uri));
                            l.player.prepare(); applyAvProps(l); l.player.start();
                        }catch(Exception e){ toast("Could not play music"); }
                    }
                    v=t; break; }
                case "web": {
                    WebView wv=new WebView(this);
                    wv.setBackgroundColor(Color.TRANSPARENT);
                    WebSettings ws=wv.getSettings();
                    ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true);
                    ws.setMediaPlaybackRequiresUserGesture(false);
                    wv.setWebViewClient(new WebViewClient(){
                        public void onPageFinished(WebView view,String url){
                            injectCss(l); applyWebAudio(l);
                        }
                    });
                    l.web=wv;
                    if(l.url!=null && l.url.startsWith("http")) wv.loadUrl(l.url);
                    v=wv; break; }
                case "screen": { v=new ScreenView(this,l); break; }
                case "chat": { v=new ChatBoxView(this,l); break; }
                case "png": {
                    if(l.model==null && l.modelName!=null && !l.modelName.isEmpty()){
                        l.model=loadModels(DCIM_BC_MODELS).get(l.modelName);
                        // Saved scene mix wins; only a layer that never
                        // had one starts from the model default.
                        if(l.model!=null&&!l.png.has("activeEmotes"))
                            applyModelDefaultActive(l,false);
                    }
                    if(l.stillBmp==null && l.uri!=null && !l.uri.isEmpty())
                        l.stillBmp=decode(Uri.parse(l.uri));
                    v=new PngView(this,l); break; }
                default: {
                    ImageView iv=new ImageView(this);
                    if(l.bmp==null && l.uri!=null && !l.uri.isEmpty()) l.bmp=decode(Uri.parse(l.uri));
                    iv.setImageBitmap(l.bmp); iv.setScaleType(ImageView.ScaleType.FIT_XY);
                    v=iv; break; }
            }
            l.view=v; v.setAlpha(l.opacity); v.setRotation(l.rotation);
            attachLayerGestures(l,v);
            canvas.addView(v,new FrameLayout.LayoutParams(dp(200),dp(112)));
        }
        transitionView=new TransitionView(this);
        canvas.addView(transitionView,new FrameLayout.LayoutParams(-1,-1));
        canvas.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        overlay.setVisibility(transform!=null?View.VISIBLE:View.GONE);
        canvas.post(this::layoutLayers);
    }
    void injectCss(Layer l){
        if(l.web==null) return;
        String css=l.customCss.replace("\\","\\\\").replace("'","\\'");
        l.web.evaluateJavascript(
            "(function(){var s=document.createElement('style');s.innerHTML='"+css+"';document.head.appendChild(s);})();",null);
    }
    void applyWebAudio(Layer l){
        if(l.web==null) return;
        // NOTE: webControlAudio does NOT mute here (0.04 bug: it silenced
        // the element everywhere while nothing captured it). Web audio
        // plays aloud; in Background it may be picked up by internal-audio
        // capture, in Active it cannot be mixed directly (WebView limit).
        l.web.evaluateJavascript(
            "(function(){var f=function(){document.querySelectorAll('video,audio')"
            +".forEach(function(m){m.muted="+l.mute+";m.volume="+l.volume+";});};"
            +"f();if(window.__ocbAudioTimer)clearInterval(window.__ocbAudioTimer);"
            +"window.__ocbAudioTimer=setInterval(f,1000);})();",null);
    }
    void attachCanvasLayout(){
        if(canvas==null) return;
        canvas.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{
            if(r-l>0&&b-t>0&&(r-l!=orr-ol||b-t!=ob-ot)) layoutLayers();
        });
    }
    void layoutLayers(){
        if(canvas==null) return;
        if(canvas.getWidth()==0||canvas.getHeight()==0){
            // Built while activity backgrounded/not yet laid out: retry
            // instead of leaving layers at initial 200x112dp top-left.
            if(!layoutRetryPending&&layoutRetries<50){
                layoutRetryPending=true; layoutRetries++;
                ui.postDelayed(()->{ layoutRetryPending=false; layoutLayers(); },120);
            }
            return;
        }
        layoutRetries=0;
        for(Layer l:layers){
            if(l.view==null) continue;
            int w=Math.max(dp(20),(int)(canvas.getWidth()*l.w));
            int h=Math.max(dp(20),(int)(canvas.getHeight()*l.h));
            FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w,h);
            p.leftMargin=(int)(l.cx*canvas.getWidth()-w/2f);
            p.topMargin=(int)(l.cy*canvas.getHeight()-h/2f);
            l.view.setLayoutParams(p); l.view.setRotation(l.rotation); l.view.setAlpha(l.opacity);
        }
        if(overlay!=null && transform!=null) overlay.invalidate();
    }
    void enterTransform(Layer l){
        if(screen.equals("sceneEdit")) pushUndo();
        selected=l; transform=l;
        if(overlay!=null){ overlay.setVisibility(View.VISIBLE); overlay.bringToFront(); }
        refreshLayers(); refreshProps(); layoutLayers();
        toast("Transform: drag move, dots resize, outside rotate, pinch scale, double-tap confirm");
    }
    void exitTransform(){
        if(transform==null){ if(overlay!=null) overlay.setVisibility(View.GONE); return; }
        if(overlay!=null) overlay.setVisibility(View.GONE);
        transform=null; markDirty();
        refreshLayers(); refreshProps(); layoutLayers();
    }
    void attachLayerGestures(Layer l,View v){
        GestureDetector gd=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
            public boolean onDoubleTap(MotionEvent e){ enterTransform(l); return true; }
            public boolean onSingleTapConfirmed(MotionEvent e){
                selected=l; refreshLayers(); refreshProps(); return true; }
        });
        v.setOnTouchListener((view,e)->{ gd.onTouchEvent(e); return true; });
    }
    // Transform exactly like PNGtuber ModelView: box + 8 dots,
    // corner proportional, edge stretch, outside rotate, pinch, double-tap confirm.
    class TransformOverlay extends View {
        final Paint boxPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint handlePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        GestureDetector gestures; ScaleGestureDetector scaleGestures;
        int dragMode; // 0 none 1 move 2 corner 3 edgeX 4 edgeY 5 rotate
        float lastX,lastY,startAngle,startRotation,startDist,startW,startH;
        TransformOverlay(Context c){
            super(c);
            boxPaint.setColor(Color.WHITE); boxPaint.setStyle(Paint.Style.STROKE);
            boxPaint.setStrokeWidth(dp(2));
            handlePaint.setColor(Color.WHITE); handlePaint.setStyle(Paint.Style.FILL);
            scaleGestures=new ScaleGestureDetector(c,
                new ScaleGestureDetector.SimpleOnScaleGestureListener(){
                    public boolean onScale(ScaleGestureDetector d){
                        if(transform==null) return false;
                        float f=d.getScaleFactor();
                        transform.w=Math.max(.03f,transform.w*f);
                        transform.h=Math.max(.03f,transform.h*f);
                        layoutLayers(); return true;
                    }
                });
            gestures=new GestureDetector(c,new GestureDetector.SimpleOnGestureListener(){
                public boolean onDoubleTap(MotionEvent e){ exitTransform(); return true; }
            });
        }
        float cxPx(){ return transform==null?getWidth()/2f:transform.cx*getWidth(); }
        float cyPx(){ return transform==null?getHeight()/2f:transform.cy*getHeight(); }
        float wPx(){ return transform==null?0:transform.w*getWidth(); }
        float hPx(){ return transform==null?0:transform.h*getHeight(); }
        PointF toLocal(float x,float y){
            if(transform==null) return new PointF(0,0);
            double rad=Math.toRadians(-transform.rotation);
            float dx=x-cxPx(), dy=y-cyPx();
            return new PointF((float)(dx*Math.cos(rad)-dy*Math.sin(rad)),
                              (float)(dx*Math.sin(rad)+dy*Math.cos(rad)));
        }
        PointF[] handlePoints(){
            if(transform==null) return new PointF[0];
            float hw=wPx()/2, hh=hPx()/2;
            float[][] local={{-hw,-hh},{0,-hh},{hw,-hh},{hw,0},{hw,hh},{0,hh},{-hw,hh},{-hw,0}};
            PointF[] out=new PointF[8];
            double rad=Math.toRadians(transform.rotation);
            for(int i=0;i<8;i++) out[i]=new PointF(
                cxPx()+(float)(local[i][0]*Math.cos(rad)-local[i][1]*Math.sin(rad)),
                cyPx()+(float)(local[i][0]*Math.sin(rad)+local[i][1]*Math.cos(rad)));
            return out;
        }
        protected void onDraw(Canvas c){
            if(transform==null) return;
            PointF[] h=handlePoints();
            for(int i=0;i<8;i+=2)
                c.drawLine(h[i].x,h[i].y,h[(i+2)%8].x,h[(i+2)%8].y,boxPaint);
            float r=dp(10);
            for(PointF p:h){
                c.drawRect(p.x-r,p.y-r,p.x+r,p.y+r,handlePaint);
                c.drawRect(p.x-r,p.y-r,p.x+r,p.y+r,boxPaint);
            }
            c.drawCircle(cxPx(),cyPx(),dp(4),handlePaint);
        }
        public boolean onTouchEvent(MotionEvent e){
            if(transform==null) return false;
            if(getParent()!=null) getParent().requestDisallowInterceptTouchEvent(true);
            scaleGestures.onTouchEvent(e);
            if(transform==null) return true;
            if(e.getPointerCount()>1) return true;
            gestures.onTouchEvent(e);
            // Double-tap confirm runs inside gestures and clears transform;
            // continuing into ACTION_DOWN geometry below was the 0.02 crash (NPE).
            if(transform==null) return true;
            float x=e.getX(), y=e.getY();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN: {
                    dragMode=0;
                    PointF[] h=handlePoints(); float touchR=dp(28);
                    for(int i=0;i<8;i++){
                        if(Math.hypot(x-h[i].x,y-h[i].y)<=touchR){
                            dragMode=(i%2==0)?2:(i==3||i==7)?3:4; break;
                        }
                    }
                    if(dragMode==0){
                        PointF p=toLocal(x,y);
                        boolean inside=Math.abs(p.x)<=wPx()/2 && Math.abs(p.y)<=hPx()/2;
                        dragMode=inside?1:5;
                    }
                    startDist=(float)Math.hypot(x-cxPx(),y-cyPx());
                    startW=transform.w; startH=transform.h;
                    startAngle=(float)Math.toDegrees(Math.atan2(y-cyPx(),x-cxPx()));
                    startRotation=transform.rotation;
                    lastX=x; lastY=y; break; }
                case MotionEvent.ACTION_MOVE: {
                    if(transform==null){ dragMode=0; break; }
                    if(dragMode==1){
                        transform.cx+=(x-lastX)/getWidth();
                        transform.cy+=(y-lastY)/getHeight();
                    }else if(dragMode==2){
                        float d=(float)Math.hypot(x-cxPx(),y-cyPx());
                        if(startDist>0){
                            float f=Math.max(.03f,d/startDist);
                            transform.w=startW*f; transform.h=startH*f;
                        }
                    }else if(dragMode==3){
                        PointF p=toLocal(x,y);
                        transform.w=Math.max(.03f,Math.abs(p.x)*2/getWidth());
                    }else if(dragMode==4){
                        PointF p=toLocal(x,y);
                        transform.h=Math.max(.03f,Math.abs(p.y)*2/getHeight());
                    }else if(dragMode==5){
                        float a=(float)Math.toDegrees(Math.atan2(y-cyPx(),x-cxPx()));
                        transform.rotation=startRotation+(a-startAngle);
                    }
                    lastX=x; lastY=y; layoutLayers(); break; }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragMode=0; break;
            }
            return true;
        }
    }
    String layerIcon(Layer l){
        switch(l.type){
            case "video": return "🎬 ";
            case "music": return "🎵 ";
            case "web": return "🌐 ";
            case "png": return "🐱 ";
            case "screen": return "🖥 ";
            case "chat": return "💬 ";
            default: return "🖼 ";
        }
    }
    void refreshLayers(){
        if(layerList==null) return;
        layerList.removeAllViews();
        if(layers.isEmpty()){
            layerList.addView(tv("No layers yet.\nTap + Add.",14,LGREY,false)); return;
        }
        for(int li=0;li<layers.size();li++){
            Layer l=layers.get(li); final int layerIdx=li;
            LinearLayout rowL=row(); rowL.setGravity(Gravity.CENTER_VERTICAL);
            rowL.setPadding(dp(10),dp(6),dp(6),dp(6));
            rowL.setBackground(roundBg(l==transform?ORANGE:(l==selected?ROWSEL:ROW),14));
            TextView rowV=tv(layerIcon(l)+l.name,15,Color.WHITE,l==selected);
            rowV.setPadding(0,dp(8),0,dp(8));
            TextView layerHandle=dragHandle();
            rowL.addView(layerHandle,lp(-2,-2,0));
            rowL.addView(rowV,lp(0,-2,1));
            Button ham=smallBtn("☰",v->layerMenu(l));
            rowL.addView(ham,lp(dp(52),dp(44),0));
            LinearLayout.LayoutParams p=lp(-1,-2,0); p.bottomMargin=dp(6);
            GestureDetector gd=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
                public boolean onDoubleTap(MotionEvent e){
                    if(transform==l) exitTransform(); else enterTransform(l);
                    return true;
                }
                public boolean onSingleTapConfirmed(MotionEvent e){
                    selected=l; refreshLayers(); refreshProps(); return true; }
            });
            java.util.function.IntConsumer layerCommit=target->{
                layers.remove(l);
                layers.add(Math.max(0,Math.min(layers.size(),target)),l);
                normalizeMusicBottom(); // music stays at the bottom
                markDirty(); rebuildCanvas(); refreshLayers(); refreshProps();
            };
            Runnable layerDragStart=()->{ pushUndo(); selected=l; };
            layerHandle.setOnTouchListener(new GhostDrag(
                rowL,layerList,layerIdx,false,layerDragStart,layerCommit));
            GhostDrag layerLong=new GhostDrag(
                rowL,layerList,layerIdx,true,layerDragStart,layerCommit);
            rowV.setOnLongClickListener(view->layerLong.beginFromLongPress());
            rowV.setOnTouchListener((view,e)->{
                if(layerLong.dragging){ layerLong.onTouch(view,e); return true; }
                gd.onTouchEvent(e);
                return layerLong.onTouch(view,e);
            });
            layerList.addView(rowL,p);
        }
    }
    void layerMenu(Layer l){
        selected=l; refreshLayers(); refreshProps();
        new AlertDialog.Builder(this).setTitle(l.name)
            .setItems(new String[]{"Rename","Duplicate","Move up","Move down","Delete"},(d,w)->{
                pushUndo();
                int idx=layers.indexOf(l);
                if(w==0){
                    LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
                    EditText e=dialogField(f,"Layer name",l.name);
                    new AlertDialog.Builder(this).setTitle("Rename layer").setView(f)
                        .setPositiveButton("Save",(dd,ww)->{
                            String nn=e.getText().toString().trim();
                            if(!nn.isEmpty()) l.name=nn;
                            markDirty(); refreshLayers(); refreshProps();
                        }).setNegativeButton("Cancel",null).show();
                }else if(w==1){
                    Layer copy=layerFromJson(layerToJson(l));
                    copy.name=l.name+" Copy";
                    copy.bmp=l.bmp; copy.stillBmp=l.stillBmp; copy.model=l.model;
                    layers.add(Math.max(0,idx),copy); selected=copy;
                    markDirty(); rebuildCanvas(); refreshLayers(); refreshProps();
                }else if(w==2){
                    if(idx>0){ Collections.swap(layers,idx,idx-1);
                        markDirty(); rebuildCanvas(); refreshLayers(); }
                }else if(w==3){
                    if(idx>=0&&idx<layers.size()-1){ Collections.swap(layers,idx,idx+1);
                        markDirty(); rebuildCanvas(); refreshLayers(); }
                }else{
                    confirm("Delete layer?","Delete \""+l.name+"\"?",()->{
                        if(l.player!=null){ try{l.player.stop();l.player.release();}catch(Exception e){} l.player=null; }
                        if(l.web!=null){ try{l.web.destroy();}catch(Exception e){} l.web=null; }
                        layers.remove(l); if(selected==l)selected=null; if(transform==l)transform=null;
                        markDirty(); rebuildCanvas(); refreshLayers(); refreshProps();
                    });
                }
            }).show();
    }
    void applyAvProps(Layer l){
        if(l.player!=null){
            try{ l.player.setLooping(l.loop);
                 float v=l.mute?0:l.volume; l.player.setVolume(v,v); }catch(Exception e){}
        }
    }
    void fitToScreen(Layer l){
        confirm("Fit to screen?",
            "Resize \""+l.name+"\" to fit the 1920 × 1080 canvas? No stretching.",()->{
                pushUndo();
                float a=l.aspect>0?l.aspect:.5625f;
                float wf=Math.min(1f,1f/(a*16f/9f));
                l.w=wf; l.h=wf*a*16f/9f; l.cx=.5f; l.cy=.5f; l.rotation=0;
                if(l.type.equals("web")){ l.webW=Math.round(l.w*1920); l.webH=Math.round(l.h*1080); }
                markDirty(); layoutLayers(); refreshProps();
            });
    }
    void fitToHeight(Layer l){
        confirm("Fit to height?","Resize \""+l.name+"\" to full canvas height? No stretching.",()->{
            pushUndo(); float a=l.aspect>0?l.aspect:.5625f;
            l.h=1f; l.w=9f/(16f*a); l.cx=.5f; l.cy=.5f; l.rotation=0;
            markDirty(); layoutLayers(); refreshProps();
        });
    }
    void fitToWidth(Layer l){
        confirm("Fit to width?","Resize \""+l.name+"\" to full canvas width? No stretching.",()->{
            pushUndo(); float a=l.aspect>0?l.aspect:.5625f;
            l.w=1f; l.h=a*16f/9f; l.cx=.5f; l.cy=.5f; l.rotation=0;
            markDirty(); layoutLayers(); refreshProps();
        });
    }
    void resetPosition(Layer l){
        confirm("Reset position?","Reset \""+l.name+"\" position, size, rotation and opacity?",()->{
            pushUndo();
            l.cx=.5f; l.cy=.5f; l.rotation=0; l.opacity=1f;
            switch(l.type){
                case "video": sizeFromAspect(l,.6f); break;
                case "web": l.w=800f/1920f; l.h=600f/1080f; l.webW=800; l.webH=600; break;
                case "chat": l.w=.34f; l.h=.51f; l.cx=.82f; break;
                case "screen": l.w=1f; l.h=1f; break;
                case "music": sizeFromAspect(l,.18f); break;
                default: sizeFromAspect(l,.5f); break;
            }
            markDirty(); layoutLayers(); refreshProps();
        });
    }
    // Audio panel (bubble) actions
    public void audioLayerMute(Layer l,boolean muted){
        l.mute=muted;
        if(l.type.equals("music")&&l.player!=null){
            try{
                if(muted){ if(l.player.isPlaying()) l.player.pause(); }
                else { l.player.seekTo(0); applyAvProps(l); l.player.start(); } // restart
            }catch(Exception e){
                // finished/released player: recreate on unmute
                if(!muted){ try{ l.player.release(); }catch(Exception ignored){}
                    l.player=null; rebuildCanvas(); }
            }
        }else if(l.type.equals("music")&&!muted&&l.player==null){
            rebuildCanvas();
        }
        if(l.type.equals("web")) applyWebAudio(l); else applyAvProps(l);
        if(recorder!=null) recorder.setMediaMuteVolume(l.uri,muted,l.volume);
        if(screen.equals("sceneEdit")) markDirty();
    }
    public void audioLayerVolume(Layer l,float vol){
        l.volume=vol;
        if(l.type.equals("web")) applyWebAudio(l); else applyAvProps(l);
        if(recorder!=null) recorder.setMediaMuteVolume(l.uri,l.mute,vol);
        if(screen.equals("sceneEdit")) markDirty();
    }

    // ---------- Properties ----------
    void refreshProps(){
        if(propsInner==null) return;
        propsInner.removeAllViews();
        propsInner.addView(tv("Properties",17,ORANGE,true));
        if(selected==null){ propsInner.addView(tv("Select a layer.",14,LGREY,false)); return; }
        Layer l=selected;
        String kind=l.type.equals("png")?"PNGtuber model":l.type.equals("web")?"Web asset":
            l.type.substring(0,1).toUpperCase()+l.type.substring(1);
        propsInner.addView(tv(kind+": "+l.name,14,Color.WHITE,false));
        // Fit row: images/videos get screen/height/width/reset; web reset only
        LinearLayout fitRow=row();
        if(!l.type.equals("web")&&!l.type.equals("music"))
            fitRow.addView(smallBtn("Fit to screen",v->fitToScreen(l)),lp(0,dp(46),1));
        if(l.type.equals("image")||l.type.equals("video")){
            fitRow.addView(smallBtn("Fit to height",v->fitToHeight(l)),lp(0,dp(46),1));
            fitRow.addView(smallBtn("Fit to width",v->fitToWidth(l)),lp(0,dp(46),1));
        }
        if(!l.type.equals("music"))
            fitRow.addView(smallBtn("Reset position",v->resetPosition(l)),lp(0,dp(46),1));
        LinearLayout.LayoutParams fp=lp(-1,dp(46),0); fp.topMargin=dp(8); fp.bottomMargin=dp(8);
        propsInner.addView(fitRow,fp);
        switch(l.type){
            case "video": case "music": {
                LinearLayout r=row();
                r.addView(check("Loop",l.loop,on->{ l.loop=on; applyAvProps(l); markDirty();
                    if(recorder!=null) recorder.setMediaLoop(l.uri,on); }));
                r.addView(check("Mute",l.mute,on->{ audioLayerMute(l,on); }));
                propsInner.addView(r);
                propsInner.addView(tv("Volume",14,LGREY,false));
                SeekBar vol=new SeekBar(this); vol.setMax(100); vol.setProgress((int)(l.volume*100));
                vol.setOnSeekBarChangeListener(seek(v->{ l.volume=v/100f; applyAvProps(l); markDirty();
                    if(recorder!=null) recorder.setMediaMuteVolume(l.uri,l.mute,l.volume); }));
                propsInner.addView(vol);
                Button repAv=smallBtn(l.type.equals("video")?"Replace video":"Replace music",
                    v->{ replaceTarget=l; pick(l.type); });
                LinearLayout.LayoutParams rpAv=lp(dp(220),dp(46),0); rpAv.topMargin=dp(8);
                propsInner.addView(repAv,rpAv);
                break; }
            case "web": webProps(l); break;
            case "png": pngProps(l); break;
            case "chat": chatProps(l); break;
            case "screen": {
                propsInner.addView(tv("Placeholder in editor / Active mode.\nReal capture (single app or whole screen) starts in Stream/Record Background mode.",13,LGREY,false));
                propsInner.addView(tv("Opacity",14,LGREY,false));
                SeekBar op2=new SeekBar(this); op2.setMax(100); op2.setProgress((int)(l.opacity*100));
                op2.setOnSeekBarChangeListener(seek(v->{ l.opacity=v/100f; layoutLayers(); markDirty(); }));
                propsInner.addView(op2);
                break; }
            default: {
                propsInner.addView(tv("Opacity",14,LGREY,false));
                SeekBar op=new SeekBar(this); op.setMax(100); op.setProgress((int)(l.opacity*100));
                op.setOnSeekBarChangeListener(seek(v->{ l.opacity=v/100f; layoutLayers(); markDirty(); }));
                propsInner.addView(op);
                Button rep=smallBtn("Replace image",v->{ replaceTarget=l; pick("image"); });
                propsInner.addView(rep,lp(dp(220),dp(46),0));
                break; }
        }
        Button del=smallBtn("Remove layer",v->{
            if(l.player!=null){ try{ l.player.stop(); l.player.release(); }catch(Exception e){} l.player=null; }
            if(l.web!=null){ try{ l.web.destroy(); }catch(Exception e){} l.web=null; }
            layers.remove(l); if(selected==l)selected=null; if(transform==l)transform=null;
            markDirty(); rebuildCanvas(); refreshLayers(); refreshProps();
        });
        LinearLayout.LayoutParams p=lp(dp(220),dp(46),0); p.topMargin=dp(10); propsInner.addView(del,p);
    }
    void colourPick(String title,int current,java.util.function.IntConsumer fn){
        String[] names={"White","Black","Orange","Red","Yellow","Green","Cyan","Blue","Purple","Pink"};
        int[] cols={Color.WHITE,Color.BLACK,ORANGE,Color.RED,Color.YELLOW,Color.GREEN,
            Color.CYAN,Color.BLUE,Color.rgb(145,70,255),Color.rgb(255,105,180)};
        new AlertDialog.Builder(this).setTitle(title).setItems(names,(d,w)->fn.accept(cols[w]))
            .setNegativeButton("Cancel",null).show();
    }
    void chatSlider(String label,int max,int val,SeekFn fn){
        TextView t=tv(label+": "+val,14,LGREY,false); propsInner.addView(t);
        SeekBar sb=new SeekBar(this); sb.setMax(max); sb.setProgress(val);
        sb.setOnSeekBarChangeListener(seek(v->{ t.setText(label+": "+v); fn.apply(v); }));
        propsInner.addView(sb);
    }
    void chatProps(Layer l){
        JSONObject st=l.chat;
        propsInner.addView(tv("Opacity",14,LGREY,false));
        SeekBar op=new SeekBar(this); op.setMax(100); op.setProgress((int)(l.opacity*100));
        op.setOnSeekBarChangeListener(seek(v->{ l.opacity=v/100f; layoutLayers(); markDirty(); }));
        propsInner.addView(op);
        Button font=smallBtn("Font: "+st.optString("font","Default"),v->{
            String[] fonts={"Default","Sans","Serif","Monospace","Cursive"};
            new AlertDialog.Builder(this).setTitle("Chat font").setItems(fonts,(d,w)->{
                try{st.put("font",fonts[w]);}catch(Exception e){}
                markDirty(); refreshProps(); if(l.view!=null)l.view.invalidate();
            }).show();
        });
        propsInner.addView(font,lp(dp(300),dp(46),0));
        chatSlider("Chat size",72,st.optInt("size",36),v->{
            try{st.put("size",Math.max(10,v));}catch(Exception e){}
            markDirty(); if(l.view!=null)l.view.invalidate(); });
        propsInner.addView(check("New messages on top",st.optBoolean("newTop",false),on->{
            try{st.put("newTop",on);}catch(Exception e){}
            markDirty(); if(l.view!=null)l.view.invalidate(); }));
        Button tc=smallBtn("Text colour",v->colourPick("Text colour",st.optInt("textColor",Color.WHITE),c->{
            try{st.put("textColor",c);}catch(Exception e){}
            markDirty(); if(l.view!=null)l.view.invalidate(); }));
        propsInner.addView(tc,lp(dp(260),dp(46),0));
        propsInner.addView(check("Drop shadow",st.optBoolean("shadow",true),on->{
            try{st.put("shadow",on);}catch(Exception e){}
            markDirty(); refreshProps(); if(l.view!=null)l.view.invalidate(); }));
        if(st.optBoolean("shadow",true)){
            chatSlider("Shadow opacity",100,st.optInt("shadowOpacity",70),v->{
                try{st.put("shadowOpacity",v);}catch(Exception e){}
                markDirty(); if(l.view!=null)l.view.invalidate(); });
            chatSlider("Shadow distance",30,st.optInt("shadowDistance",4),v->{
                try{st.put("shadowDistance",v);}catch(Exception e){}
                markDirty(); if(l.view!=null)l.view.invalidate(); });
            chatSlider("Shadow size",30,st.optInt("shadowSize",6),v->{
                try{st.put("shadowSize",v);}catch(Exception e){}
                markDirty(); if(l.view!=null)l.view.invalidate(); });
        }
        Button oc=smallBtn("Outline colour",v->colourPick("Outline colour",st.optInt("outlineColor",Color.BLACK),c->{
            try{st.put("outlineColor",c);}catch(Exception e){}
            markDirty(); if(l.view!=null)l.view.invalidate(); }));
        propsInner.addView(oc,lp(dp(260),dp(46),0));
        chatSlider("Outline thickness",12,st.optInt("outlineThickness",3),v->{
            try{st.put("outlineThickness",v);}catch(Exception e){}
            markDirty(); if(l.view!=null)l.view.invalidate(); });
    }
    void webProps(Layer l){
        // OBS Browser Source properties
        EditText url=field(propsInner,"URL",l.url);
        LinearLayout r=row();
        LinearLayout c1=col(), c2=col();
        EditText w=field(c1,"Width",String.valueOf(l.webW));
        EditText h=field(c2,"Height",String.valueOf(l.webH));
        r.addView(c1,lp(0,-2,1)); r.addView(c2,lp(0,-2,1));
        propsInner.addView(r);
        EditText css=field(propsInner,"Custom CSS",l.customCss); css.setSingleLine(false);
        propsInner.addView(check("Shutdown source when not visible",l.webShutdown,
            on->{ l.webShutdown=on; markDirty(); }));
        propsInner.addView(check("Refresh browser when scene becomes active",l.webRefresh,
            on->{ l.webRefresh=on; markDirty(); }));
        propsInner.addView(check("Control audio via OBS (mute)",l.webControlAudio,
            on->{ l.webControlAudio=on; markDirty(); applyWebAudio(l); }));
        propsInner.addView(check("Mute",l.mute,on->{ l.mute=on; markDirty(); applyWebAudio(l); }));
        propsInner.addView(tv("Volume",14,LGREY,false));
        SeekBar vol=new SeekBar(this); vol.setMax(100); vol.setProgress((int)(l.volume*100));
        vol.setOnSeekBarChangeListener(seek(v->{ l.volume=v/100f; applyWebAudio(l); markDirty(); }));
        propsInner.addView(vol);
        propsInner.addView(tv("Opacity",14,LGREY,false));
        SeekBar op=new SeekBar(this); op.setMax(100); op.setProgress((int)(l.opacity*100));
        op.setOnSeekBarChangeListener(seek(v->{ l.opacity=v/100f; layoutLayers(); markDirty(); }));
        propsInner.addView(op);
        LinearLayout br=row();
        br.addView(smallBtn("Apply / Reload",v->{
            l.url=url.getText().toString().trim();
            try{ l.webW=Math.max(50,Integer.parseInt(w.getText().toString().trim())); }catch(Exception e){}
            try{ l.webH=Math.max(50,Integer.parseInt(h.getText().toString().trim())); }catch(Exception e){}
            l.customCss=css.getText().toString();
            l.w=l.webW/1920f; l.h=l.webH/1080f; l.aspect=(float)l.webH/l.webW;
            l.name="Web: "+l.url.replaceFirst("https?://","");
            markDirty(); rebuildCanvas(); refreshLayers(); refreshProps();
        }));
        Button refresh=smallBtn("Refresh cache of current page",v->{
            if(l.web!=null){ l.web.clearCache(true); l.web.reload(); } });
        LinearLayout.LayoutParams rp2=lp(-2,-2,0); rp2.leftMargin=dp(8);
        br.addView(refresh,rp2);
        propsInner.addView(br);
    }
    // PNGtuber settings copied into Properties: Animation / Emotes / Hotkeys
    void pngProps(Layer l){
        JSONObject s=l.png;
        propsInner.addView(tv("Opacity",14,LGREY,false));
        SeekBar op=new SeekBar(this); op.setMax(100); op.setProgress((int)(l.opacity*100));
        op.setOnSeekBarChangeListener(seek(v->{ l.opacity=v/100f; layoutLayers(); markDirty(); }));
        propsInner.addView(op);
        // --- Animation ---
        propsInner.addView(sectionTitle("Animation"));
        propsInner.addView(check("Blinking",s.optBoolean("blinking",true),
            on->{ put(s,"blinking",on); markDirty(); }));
        propsInner.addView(check("Breathing",s.optBoolean("breathing",true),
            on->{ put(s,"breathing",on); markDirty(); }));
        propsInner.addView(check("Bounce (squash-pull when talking)",s.optBoolean("bounce",true),
            on->{ put(s,"bounce",on); markDirty(); refreshProps(); }));
        if(s.optBoolean("bounce",true)){
            amountSlider(l,"Bounce amount","bounceAmt");
            propsInner.addView(check("Bounce Continuous (keep bouncing while talking)",
                s.optBoolean("bounceCont"),on->{ put(s,"bounceCont",on); markDirty(); }));
        }
        propsInner.addView(check("Float (slow sway)",s.optBoolean("float"),
            on->{ put(s,"float",on); markDirty(); refreshProps(); }));
        if(s.optBoolean("float")) amountSlider(l,"Float amount","floatAmt");
        propsInner.addView(check("Popping (grow when talking)",s.optBoolean("popping"),
            on->{ put(s,"popping",on); markDirty(); refreshProps(); }));
        if(s.optBoolean("popping")){
            amountSlider(l,"Popping amount","popAmt");
            propsInner.addView(check("Popping Continuous",s.optBoolean("popCont"),
                on->{ put(s,"popCont",on); markDirty(); }));
        }
        propsInner.addView(tv("Mic sensitivity",14,LGREY,false));
        SeekBar sens=new SeekBar(this); sens.setMax(100); sens.setProgress(s.optInt("sensitivity",45));
        sens.setOnSeekBarChangeListener(seek(v->{ put(s,"sensitivity",v); markDirty(); }));
        propsInner.addView(sens);
        // --- Emotes (auto) ---
        propsInner.addView(sectionTitle("Emotes"));
        LinearLayout modeRow=row();
        boolean pitch="pitch".equals(s.optString("autoMode","pitch"));
        Button pitchBtn=smallBtn((pitch?"● ":"○ ")+"Pitch",v->{ put(s,"autoMode","pitch"); markDirty(); refreshProps(); });
        Button timerBtn=smallBtn((!pitch?"● ":"○ ")+"Timer",v->{ put(s,"autoMode","timer"); markDirty(); refreshProps(); });
        modeRow.addView(pitchBtn); LinearLayout.LayoutParams mp=lp(-2,-2,0); mp.leftMargin=dp(8);
        modeRow.addView(timerBtn,mp); propsInner.addView(modeRow);
        numberField(l,"Timer hold at Main (seconds)","timerSec");
        numberField(l,"Model Change speed — Main hold (seconds)","modelChangeSec");
        numberField(l,"Minimum emote duration (seconds)","minEmoteSec");
        numberField(l,"Silent after no audio (seconds)","silentSec");
        propsInner.addView(tv("Set Active (auto-switch mix)",15,Color.WHITE,true));
        if(l.model==null||l.model.expressions.isEmpty()){
            propsInner.addView(tv(l.stillBmp!=null?"Still image — no emotes.":
                "No expressions on this model. Add them in Model Editor.",13,LGREY,false));
        }else{
            // 0.26 (Cat): scene Active is this layer's auto-switch mix
            // only. It must NOT overwrite the model default (Edit Model
            // Active), which is what a freshly loaded model starts with
            // and what the Default button below restores.
            for(Expression e:l.model.expressions){
                boolean on=sceneEmoteActive(l,e);
                propsInner.addView(check(e.name+(e.silent?" (Silent)":""),on,checked->{
                    setSceneEmoteActive(l,e.name,checked); markDirty();
                }));
            }
            Button defBtn=smallBtn("Default",v->{
                applyModelDefaultActive(l,true);
                markDirty(); refreshProps();
                toast("Active set to model default");
            });
            LinearLayout.LayoutParams dbp=lp(dp(200),dp(46),0);
            dbp.topMargin=dp(8); propsInner.addView(defBtn,dbp);
        }
        // --- Hotkeys (0.28Test, Cat): hotkeys belong to the MODEL,
        // saved in the model data (hotkeys.txt, same format as PNG
        // Camera), so they are the same in every instance/scene of
        // this model and are triggered from the bubble Hotkeys tab.
        // Hotkey Mode/seconds stay per layer (trigger behaviour).
        propsInner.addView(sectionTitle("Hotkeys"));
        LinearLayout hkMode=row();
        boolean hkTimer="timer".equals(s.optString("hotkeyMode","timer"));
        hkMode.addView(tv("Hotkey Mode: ",14,LGREY,false));
        hkMode.addView(smallBtn((hkTimer?"● ":"○ ")+"Timer",
            v->{ put(s,"hotkeyMode","timer"); markDirty(); refreshProps(); }));
        Button clickBtn=smallBtn((!hkTimer?"● ":"○ ")+"Click",
            v->{ put(s,"hotkeyMode","click"); markDirty(); refreshProps(); });
        LinearLayout.LayoutParams cp=lp(-2,-2,0); cp.leftMargin=dp(8); hkMode.addView(clickBtn,cp);
        propsInner.addView(hkMode);
        numberField(l,"Hotkey trigger (seconds)","hotkeySec");
        if(l.model==null&&l.modelName!=null&&!l.modelName.isEmpty())
            l.model=loadModels(DCIM_BC_MODELS).get(l.modelName);
        if(l.model==null){
            propsInner.addView(tv(l.stillBmp!=null?"Still image — no hotkeys.":
                "No model loaded for this layer.",13,LGREY,false));
        }else{
            seedModelHotkeysFromLayer(l);
            for(int i=0;i<l.model.hotkeys.size();i++){
                Hotkey hk=l.model.hotkeys.get(i); final int idx=i;
                LinearLayout r=row(); r.setGravity(Gravity.CENTER_VERTICAL);
                r.addView(tv(hk.name+" → "+
                    (hk.emote==null||hk.emote.isEmpty()?"Main":hk.emote),
                    14,Color.WHITE,false),lp(0,-2,1));
                r.addView(smallBtn("Set Emote",v->setHotkeyEmote(l,idx)));
                r.addView(smallBtn("Rename",v->renameHotkey(l,idx)));
                r.addView(smallBtn("✕",v->{
                    l.model.hotkeys.remove(idx);
                    saveModelHotkeys(l.modelName,l.model.hotkeys);
                    refreshProps();
                }));
                propsInner.addView(r);
            }
            propsInner.addView(smallBtn("+ Add Hotkey",v->{
                Hotkey hk=new Hotkey();
                hk.name=String.format(Locale.US,"%02d",l.model.hotkeys.size()+1);
                hk.emote="";
                l.model.hotkeys.add(hk);
                saveModelHotkeys(l.modelName,l.model.hotkeys);
                refreshProps();
            }),lp(dp(200),dp(46),0));
            propsInner.addView(tv("Saved with the model — same in every scene. "
                +"Trigger from the bubble Hotkeys tab.",13,LGREY,false));
        }
    }
    TextView sectionTitle(String s){
        TextView t=tv(s,17,ORANGE,true); t.setPadding(0,dp(14),0,dp(4)); return t;
    }
    void put(JSONObject o,String k,Object v){ try{ o.put(k,v); }catch(Exception e){} }
    boolean jsonArrayContains(JSONArray a,String v){
        for(int i=0;i<a.length();i++) if(v.equals(a.optString(i))) return true;
        return false;
    }
    // 0.26 Active/Default split (Cat):
    // - Expression.active = MODEL DEFAULT, set in Edit Model, saved in
    //   the model's emotes.txt. A model loaded into a scene starts
    //   with exactly these Active.
    // - Layer png "activeEmotes" = THIS SCENE layer's auto-switch mix.
    //   Changing it in scene Properties never touches the model.
    // - "Default" button (bottom of Set Active) resets the scene mix
    //   back to the model default, re-read fresh from disk.
    boolean sceneEmoteActive(Layer l,Expression e){
        JSONArray a=l.png.optJSONArray("activeEmotes");
        if(a==null) return e.active; // never customised: model default
        return jsonArrayContains(a,e.name);
    }
    void setSceneEmoteActive(Layer l,String name,boolean on){
        // Materialise the effective mix first so toggling one emote
        // does not drop the others that came from the model default.
        JSONArray a=l.png.optJSONArray("activeEmotes");
        JSONArray out=new JSONArray();
        if(l.model!=null) for(Expression e:l.model.expressions){
            boolean cur=a==null?e.active:jsonArrayContains(a,e.name);
            if(e.name.equals(name)) cur=on;
            if(cur) out.put(e.name);
        }
        put(l.png,"activeEmotes",out);
    }
    // Set this layer's scene mix from the model default. reload=true
    // re-reads emotes.txt from disk first (Default button), so edits
    // made in Model Editor since the scene loaded are picked up.
    void applyModelDefaultActive(Layer l,boolean reload){
        if(l.model==null) return;
        if(reload&&l.modelName!=null&&!l.modelName.isEmpty()){
            try{
                Model fresh=loadModels(DCIM_BC_MODELS).get(l.modelName);
                if(fresh!=null) for(Expression e:l.model.expressions)
                    for(Expression fe:fresh.expressions)
                        if(e.name.equals(fe.name)){
                            e.active=fe.active; e.silent=fe.silent;
                        }
            }catch(Exception ignored){}
        }
        JSONArray a=new JSONArray();
        for(Expression e:l.model.expressions) if(e.active) a.put(e.name);
        put(l.png,"activeEmotes",a);
    }
    void amountSlider(Layer l,String label,String key){
        TextView t=tv(label+": "+l.png.optInt(key,10)+"%",14,LGREY,false);
        propsInner.addView(t);
        SeekBar sb=new SeekBar(this); sb.setMax(100); sb.setProgress(l.png.optInt(key,10));
        sb.setOnSeekBarChangeListener(seek(v->{
            put(l.png,key,v); t.setText(label+": "+v+"%"); markDirty(); }));
        propsInner.addView(sb);
    }
    void numberField(Layer l,String label,String key){
        LinearLayout r=row(); r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(tv(label,14,LGREY,false),lp(0,-2,1));
        EditText e=new EditText(this); e.setText(String.valueOf(l.png.optInt(key,3)));
        e.setSingleLine(true); e.setTextColor(Color.WHITE);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setBackground(roundStroke(Color.rgb(48,42,70),ORANGE,10));
        e.setPadding(dp(8),dp(4),dp(8),dp(4));
        e.setOnFocusChangeListener((v,has)->{
            if(!has){ try{ put(l.png,key,Math.max(0,Integer.parseInt(e.getText().toString().trim())));
                            markDirty(); }catch(Exception ex){} }
        });
        r.addView(e,lp(dp(90),-2,0));
        LinearLayout.LayoutParams p=lp(-1,-2,0); p.bottomMargin=dp(6);
        propsInner.addView(r,p);
    }
    // One-time migration: hotkeys assigned per-layer before 0.28Test
    // (scene JSON) seed the model data if the model has none yet.
    void seedModelHotkeysFromLayer(Layer l){
        if(l.model==null||!l.model.hotkeys.isEmpty()) return;
        JSONArray arr=l.png.optJSONArray("hotkeys");
        if(arr==null) return;
        for(int i=0;i<arr.length();i++){
            JSONObject o=arr.optJSONObject(i); if(o==null) continue;
            Hotkey hk=new Hotkey();
            hk.name=o.optString("name",String.format(Locale.US,"%02d",i+1));
            hk.emote=o.optString("emote","");
            l.model.hotkeys.add(hk);
        }
        if(!l.model.hotkeys.isEmpty())
            saveModelHotkeys(l.modelName,l.model.hotkeys);
    }
    // Persist model hotkeys to hotkeys.txt in the model folder
    // (name<TAB>emote per line, PNG Camera format), keeping the
    // same-name PNG Camera model in sync like emotes.txt.
    void saveModelHotkeys(String modelName,ArrayList<Hotkey> hotkeys){
        if(modelName==null||modelName.isEmpty()) return;
        StringBuilder sb=new StringBuilder();
        for(Hotkey hk:hotkeys)
            sb.append(hk.name==null?"":hk.name.replace("\t"," ").replace("\n"," "))
              .append("\t")
              .append(hk.emote==null?"":hk.emote.replace("\t"," ").replace("\n"," "))
              .append("\n");
        String text=sb.toString();
        new Thread(()->{
            writeDcimText(DCIM_BC_MODELS+"/"+modelName+"/","hotkeys.txt",text);
            try{
                if(loadModels(DCIM_PNG_MODELS).containsKey(modelName))
                    writeDcimText(DCIM_PNG_MODELS+"/"+modelName+"/","hotkeys.txt",text);
            }catch(Exception ignored){}
        }).start();
    }
    void setHotkeyEmote(Layer l,int idx){
        ArrayList<String> names=new ArrayList<>(); names.add("Main");
        if(l.model!=null) for(Expression e:l.model.expressions) names.add(e.name);
        new AlertDialog.Builder(this).setTitle("Set Emote")
            .setItems(names.toArray(new String[0]),(d,w)->{
                if(l.model!=null&&idx<l.model.hotkeys.size()){
                    l.model.hotkeys.get(idx).emote=w==0?"":names.get(w);
                    saveModelHotkeys(l.modelName,l.model.hotkeys);
                }
                refreshProps();
            }).show();
    }
    void renameHotkey(Layer l,int idx){
        if(l.model==null||idx>=l.model.hotkeys.size()) return;
        LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
        EditText e=dialogField(f,"Hotkey name",l.model.hotkeys.get(idx).name);
        new AlertDialog.Builder(this).setTitle("Rename hotkey").setView(f)
            .setPositiveButton("Save",(d,w)->{
                String nm=e.getText().toString().trim();
                if(!nm.isEmpty()){
                    l.model.hotkeys.get(idx).name=nm;
                    saveModelHotkeys(l.modelName,l.model.hotkeys);
                }
                refreshProps();
            }).setNegativeButton("Cancel",null).show();
    }

    // ---------- PNGtuber models (DCIM) ----------
    static class Expression {
        String name; Uri[] stateUris=new Uri[4]; Bitmap[] bitmaps=new Bitmap[4];
        boolean active, silent;
    }
    static class Hotkey { String name=""; String emote=""; }
    static class Model {
        String name; Uri[] stateUris=new Uri[4]; Bitmap[] bitmaps=new Bitmap[4];
        ArrayList<Expression> expressions=new ArrayList<>();
        // 0.28Test: model hotkeys from hotkeys.txt (model data)
        ArrayList<Hotkey> hotkeys=new ArrayList<>();
    }
    LinkedHashMap<String,Model> loadModels(String modelsRoot){
        LinkedHashMap<String,Model> models=new LinkedHashMap<>();
        // Deleted PNG Camera models stay in DCIM but are listed in
        // hidden-models.txt; never offer them for import (stale Model 01).
        java.util.Set<String> hiddenModels=new java.util.HashSet<>();
        if(DCIM_PNG_MODELS.equals(modelsRoot)){
            String txt=readDcimText(DCIM_PNG+"/","hidden-models.txt");
            if(txt!=null) for(String line:txt.split("\n"))
                if(!line.trim().isEmpty()) hiddenModels.add(line.trim());
        }
        String[] cols={MediaStore.Images.Media._ID,MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH};
        try(Cursor c=getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                cols,MediaStore.Images.Media.RELATIVE_PATH+" LIKE ?",
                new String[]{modelsRoot+"/%"},MediaStore.Images.Media.DISPLAY_NAME)){
            if(c!=null) while(c.moveToNext()){
                long id=c.getLong(0); String display=c.getString(1); String rel=c.getString(2);
                if(display==null||rel==null) continue;
                String[] parts=rel.replaceAll("/+$","").split("/");
                int mi=Arrays.asList(parts).indexOf("Models");
                if(mi<0||mi+1>=parts.length) continue;
                String modelName=parts[mi+1];
                if("Trashcan".equals(modelName)||hiddenModels.contains(modelName)) continue;
                String base=display.replaceAll("\\.[^.]+$","");
                Uri uri=Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,String.valueOf(id));
                for(int i=0;i<4;i++){
                    if(!STATE_FILES[i].equals(base)) continue;
                    Model m=models.computeIfAbsent(modelName,n->{ Model mm=new Model(); mm.name=n; return mm; });
                    if(parts.length==mi+2) m.stateUris[i]=uri;
                    else if(parts.length==mi+4&&"Emotes".equals(parts[mi+2])){
                        String en=parts[mi+3]; Expression ex=null;
                        for(Expression e:m.expressions) if(e.name.equals(en)) ex=e;
                        if(ex==null){ ex=new Expression(); ex.name=en; m.expressions.add(ex); }
                        ex.stateUris[i]=uri;
                    }
                }
            }
        }catch(Exception e){}
        for(Model m:models.values()){
            String hkTxt=readDcimText(modelsRoot+"/"+m.name+"/","hotkeys.txt");
            if(hkTxt!=null) for(String line:hkTxt.split("\n")){
                if(line.trim().isEmpty()) continue;
                String[] f=line.split("\t",-1);
                Hotkey hk=new Hotkey();
                hk.name=f[0].trim();
                hk.emote=f.length>1?f[1].trim():"";
                if(!hk.name.isEmpty()) m.hotkeys.add(hk);
            }
            String txt=readDcimText(modelsRoot+"/"+m.name+"/","emotes.txt");
            if(txt==null) continue;
            for(String line:txt.split("\n")){
                String[] f=line.split("\t"); if(f.length<3) continue;
                for(Expression e:m.expressions) if(e.name.equals(f[0])){
                    e.active="1".equals(f[1]); e.silent="1".equals(f[2]);
                }
            }
        }
        return models;
    }
    String readDcimText(String rel,String name){
        try(Cursor c=getContentResolver().query(MediaStore.Files.getContentUri("external"),
                new String[]{MediaStore.Files.FileColumns._ID},
                MediaStore.Files.FileColumns.RELATIVE_PATH+" LIKE ? AND "+
                MediaStore.Files.FileColumns.DISPLAY_NAME+"=?",
                new String[]{rel+"%",name},
                MediaStore.Files.FileColumns.DATE_MODIFIED+" DESC")){
            if(c!=null&&c.moveToFirst()){
                Uri uri=Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),
                    String.valueOf(c.getLong(0)));
                try(InputStream in=getContentResolver().openInputStream(uri);
                    ByteArrayOutputStream bos=new ByteArrayOutputStream()){
                    byte[] buf=new byte[4096]; int n;
                    while((n=in.read(buf))>0) bos.write(buf,0,n);
                    return bos.toString("UTF-8");
                }
            }
        }catch(Exception e){}
        return null;
    }
    void writeDcimText(String rel,String name,String text){
        deleteDcimFile(rel,name);
        try{
            ContentValues v=new ContentValues();
            v.put(MediaStore.Files.FileColumns.DISPLAY_NAME,name);
            v.put(MediaStore.Files.FileColumns.MIME_TYPE,"text/plain");
            v.put(MediaStore.Files.FileColumns.RELATIVE_PATH,rel);
            Uri uri=getContentResolver().insert(MediaStore.Files.getContentUri("external"),v);
            if(uri!=null) try(OutputStream out=getContentResolver().openOutputStream(uri)){
                out.write(text.getBytes("UTF-8"));
            }
        }catch(Exception e){}
    }
    void deleteDcimFile(String rel,String name){
        try{
            getContentResolver().delete(MediaStore.Files.getContentUri("external"),
                MediaStore.Files.FileColumns.RELATIVE_PATH+"=? AND "+
                MediaStore.Files.FileColumns.DISPLAY_NAME+"=?",
                new String[]{rel,name});
        }catch(Exception e){}
    }
    // copy an image uri into DCIM rel/name.png (replacing same name)
    boolean copyImageToDcim(Uri src,String rel,String name){
        try{
            deleteDcimFile(rel,name+".png");
            ContentValues v=new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME,name+".png");
            v.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH,rel);
            Uri dest=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            if(dest==null) return false;
            try(InputStream in=getContentResolver().openInputStream(src);
                OutputStream out=getContentResolver().openOutputStream(dest)){
                byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))>0) out.write(buf,0,n);
            }
            return true;
        }catch(Exception e){ return false; }
    }
    void deleteModelFiles(String modelsRoot,String modelName){
        // delete state images + emotes.txt under Models/<model>/
        try(Cursor c=getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.Images.Media._ID},
                MediaStore.Images.Media.RELATIVE_PATH+" LIKE ?",
                new String[]{modelsRoot+"/"+modelName+"/%"},null)){
            if(c!=null) while(c.moveToNext()){
                try{ getContentResolver().delete(Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,String.valueOf(c.getLong(0))),null,null);
                }catch(Exception e){}
            }
        }catch(Exception e){}
        deleteDcimFile(modelsRoot+"/"+modelName+"/","emotes.txt");
        deleteDcimFile(modelsRoot+"/"+modelName+"/","hotkeys.txt");
    }
    Bitmap loadBitmap(Uri uri){
        if(uri==null) return null;
        try(InputStream in=getContentResolver().openInputStream(uri)){
            return BitmapFactory.decodeStream(in);
        }catch(Exception e){ return null; }
    }
    void ensureBitmaps(Model m){
        if(m==null) return;
        for(int i=0;i<4;i++) if(m.bitmaps[i]==null) m.bitmaps[i]=loadBitmap(m.stateUris[i]);
        Bitmap[] src=m.bitmaps.clone();
        for(int i=0;i<4;i++){
            if(src[i]!=null) continue;
            m.bitmaps[i]=src[i^1]!=null?src[i^1]:src[i^2]!=null?src[i^2]:src[i^3];
        }
        for(Expression e:m.expressions){
            for(int i=0;i<4;i++) if(e.bitmaps[i]==null) e.bitmaps[i]=loadBitmap(e.stateUris[i]);
            Bitmap[] es=e.bitmaps.clone();
            for(int i=0;i<4;i++){
                if(es[i]!=null) continue;
                e.bitmaps[i]=es[i^1]!=null?es[i^1]:es[i^2]!=null?es[i^2]:es[i^3];
            }
        }
    }
    Bitmap modelThumb(Model m){
        ensureBitmaps(m);
        for(int i=0;i<4;i++) if(m.bitmaps[i]!=null) return m.bitmaps[i];
        return null;
    }

    // PNGtuber model picker: grid + Add Still Image at bottom
    void showPngModelPicker(){
        requestMediaPerms();
        LinkedHashMap<String,Model> models=loadModels(DCIM_BC_MODELS);
        LinearLayout box=col(); box.setPadding(dp(16),dp(8),dp(16),dp(8));
        ScrollView sv=new ScrollView(this); LinearLayout grid=col(); sv.addView(grid);
        if(models.isEmpty())
            grid.addView(tv("No models yet.\nMake or import one in Model Editor.",15,Color.DKGRAY,false));
        LinearLayout curRow=null; int colIdx=0;
        for(Model m:models.values()){
            if(colIdx%3==0){ curRow=row(); grid.addView(curRow); }
            LinearLayout card=col(); card.setGravity(Gravity.CENTER);
            card.setBackground(roundBg(Color.rgb(240,235,255),16));
            card.setPadding(dp(8),dp(8),dp(8),dp(8));
            ImageView iv=new ImageView(this); iv.setImageBitmap(modelThumb(m));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(iv,lp(dp(140),dp(110),0));
            TextView nm=tv(m.name,15,Color.DKGRAY,true); nm.setGravity(Gravity.CENTER);
            card.addView(nm);
            final Model fm=m;
            card.setOnClickListener(v->{
                Layer l=new Layer(); l.type="png"; l.name=m.name; l.modelName=m.name; l.model=fm;
                ensureBitmaps(fm);
                Bitmap b=modelThumb(fm);
                if(b!=null) l.aspect=(float)b.getHeight()/b.getWidth();
                sizeFromAspect(l,.35f); applyModelDefaultActive(l,false);
                addLayer(l);
            });
            LinearLayout.LayoutParams p=lp(0,-2,1); p.setMargins(dp(6),dp(6),dp(6),dp(6));
            curRow.addView(card,p); colIdx++;
        }
        box.addView(sv,lp(-1,dp(420),0));
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Select Model")
            .setView(box).setNegativeButton("Cancel",null).show();
        // tap card also dismisses
        for(int i=0;i<grid.getChildCount();i++){
            View r=grid.getChildAt(i);
            if(r instanceof LinearLayout){
                LinearLayout lr=(LinearLayout)r;
                for(int j=0;j<lr.getChildCount();j++){
                    View card=lr.getChildAt(j);
                    View.OnClickListener orig=null;
                    card.setOnClickListener(v->{ dlg.dismiss();
                        // re-run selection by finding model from tag order is complex;
                        // selection handled below via stored listener chain
                    });
                }
            }
        }
        // Rebuild with dismiss-aware listeners (simpler + correct)
        dlg.setOnDismissListener(null);
        Button still=btn("Add Still Image",v->{
            dlg.dismiss();
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i,REQ_STILL);
        });
        LinearLayout.LayoutParams sp=lp(-1,dp(52),0); sp.topMargin=dp(10);
        box.addView(still,sp);
        // patch card listeners to add + dismiss
        int idx=0; ArrayList<Model> list=new ArrayList<>(models.values());
        for(int i=0;i<grid.getChildCount();i++){
            View r=grid.getChildAt(i);
            if(!(r instanceof LinearLayout)) continue;
            LinearLayout lr=(LinearLayout)r;
            for(int j=0;j<lr.getChildCount()&&idx<list.size();j++,idx++){
                final Model fm=list.get(idx);
                lr.getChildAt(j).setOnClickListener(v->{
                    dlg.dismiss();
                    Layer l=new Layer(); l.type="png"; l.name=fm.name;
                    l.modelName=fm.name; l.model=fm; ensureBitmaps(fm);
                    Bitmap b=modelThumb(fm);
                    if(b!=null) l.aspect=(float)b.getHeight()/b.getWidth();
                    sizeFromAspect(l,.35f); applyModelDefaultActive(l,false);
                    addLayer(l);
                });
            }
        }
    }

    // ---------- PNG layer view + animation ----------
    class PngView extends View {
        Layer layer; final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        PngView(Context c,Layer l){ super(c); layer=l; }
        protected void onDraw(Canvas c){
            Bitmap b=currentPngBitmap(layer);
            if(b==null){
                Paint t=new Paint(Paint.ANTI_ALIAS_FLAG);
                t.setColor(Color.WHITE); t.setTextSize(dp(16)); t.setTextAlign(Paint.Align.CENTER);
                c.drawText("🐱 "+layer.name,getWidth()/2f,getHeight()/2f,t);
                return;
            }
            JSONObject s=layer.png; long now=System.currentTimeMillis();
            float offX=0,offY=0,sx=1,sy=1;
            if(s.optBoolean("float")){
                float amt=50f*(s.optInt("floatAmt",10)/100f); // standalone: 50 * amount
                offX=amt*(float)Math.sin(now/1000.0*2*Math.PI/5.0);
                offY=amt*(float)Math.sin(now/1000.0*2*Math.PI/3.6);
            }
            if(s.optBoolean("breathing"))
                sy*=1f+0.012f*(float)Math.sin(now/1000.0*2*Math.PI/3.2);
            if(s.optBoolean("bounce")&&layer.bounceStart>0){
                float phase=(now-layer.bounceStart)/450f;
                if(phase<1f){
                    float amt=s.optInt("bounceAmt",10)/100f;
                    if(phase<0.55f){
                        float t=(float)Math.sin(phase/0.55f*Math.PI/2);
                        sy*=1f+0.25f*amt*t; sx*=1f-0.12f*amt*t; offY-=30f*amt*t;
                    }else{
                        float t=(float)Math.sin((phase-0.55f)/0.45f*Math.PI);
                        sy*=1f-0.20f*amt*t; sx*=1f+0.16f*amt*t;
                    }
                }
            }
            if(s.optBoolean("popping")&&layer.popStart>0){
                float phase=(now-layer.popStart)/180f;
                if(phase<1f){
                    float pop=1f+0.20f*(s.optInt("popAmt",10)/100f)*(float)Math.sin(phase*Math.PI);
                    sx*=pop; sy*=pop;
                }
            }
            float fit=Math.min(getWidth()/(float)b.getWidth(),getHeight()/(float)b.getHeight());
            float dw=b.getWidth()*fit*sx, dh=b.getHeight()*fit*sy;
            float bottom=getHeight()/2f+ (b.getHeight()*fit)/2f + offY;
            Matrix m=new Matrix();
            m.postScale(dw/b.getWidth(),dh/b.getHeight());
            m.postTranslate(getWidth()/2f+offX-dw/2,bottom-dh);
            c.drawBitmap(b,m,paint);
        }
    }
    Bitmap currentPngBitmap(Layer l){
        if(l.stillBmp!=null && (l.modelName==null||l.modelName.isEmpty())) return l.stillBmp;
        if(l.model==null) return l.stillBmp;
        ensureBitmaps(l.model);
        int state=(mouthOpen?1:0)+(eyesClosed&&l.png.optBoolean("blinking",true)?2:0);
        if(l.exprIdx>=0&&l.exprIdx<l.model.expressions.size()){
            Bitmap b=l.model.expressions.get(l.exprIdx).bitmaps[state];
            if(b!=null) return b;
        }
        return l.model.bitmaps[state];
    }
    void startPngTick(){
        if(pngTick!=null) ui.removeCallbacks(pngTick);
        nextBlinkAt=System.currentTimeMillis()+10000+new Random().nextInt(20001); blinksUntilDouble=-1;
        pngTick=new Runnable(){
            public void run(){
                if(!screen.equals("sceneEdit")&&!screen.equals("streamMode")) return;
                long now=System.currentTimeMillis();
                // blink
                if(now>=nextBlinkAt&&!eyesClosed){
                    eyesClosed=true; blinkEndAt=now+250;
                    if(blinksUntilDouble<0) blinksUntilDouble=5+new Random().nextInt(6);
                    doubleBlink=--blinksUntilDouble<=0;
                    if(doubleBlink) blinksUntilDouble=5+new Random().nextInt(6);
                }
                if(eyesClosed&&now>=blinkEndAt){
                    eyesClosed=false;
                    if(doubleBlink){ doubleBlink=false; nextBlinkAt=now+250; }
                    else nextBlinkAt=now+10000+new Random().nextInt(20001);
                }
                // Mouth-mic watchdog: read stalled >2s (mic died) ->
                // restart it here instead of waiting for a scene change.
                // (While recording/streaming the Recorder watchdog owns
                // the mic and mouth is driven from the recorder level.)
                if(micRunning&&lastMouthReadAt>0&&now-lastMouthReadAt>2000
                        &&now-lastMouthRestartAt>5000
                        &&!Engine.recording&&!Engine.streaming){
                    lastMouthRestartAt=now;
                    android.util.Log.w("OCB","mouth mic watchdog: read stalled "
                        +(now-lastMouthReadAt)+"ms, restarting mic");
                    stopMic(); startMicIfNeeded();
                }
                if(now-lastMicDeviceCheck>1000){
                    lastMicDeviceCheck=now;
                    try{
                        android.media.AudioDeviceInfo dev=MicDevices.desired(MainActivity.this);
                        if(dev!=null&&micRunning&&dev.getId()!=currentMicDeviceId
                                &&!Engine.recording&&!Engine.streaming){
                            stopMic(); startMicIfNeeded(); // USB hot-plug / selection change
                        }
                    }catch(Exception ignored){}
                }
                if(transitionView!=null&&Engine.transitionAlpha>0) transitionView.invalidate();
                for(Layer l:layers){
                    if(l.type.equals("chat")||l.type.equals("screen")){
                        if(l.view!=null) l.view.invalidate(); continue; }
                    if(!l.type.equals("png")) continue;
                    updateEmoteAuto(l,now);
                    if(mouthOpen&&!l.wasMouth){ l.bounceStart=now; l.popStart=now; }
                    if(mouthOpen&&l.png.optBoolean("bounceCont")&&now-l.bounceStart>450) l.bounceStart=now;
                    if(mouthOpen&&l.png.optBoolean("popCont")&&now-l.popStart>180) l.popStart=now;
                    l.wasMouth=mouthOpen;
                    if(l.view!=null) l.view.invalidate();
                }
                ui.postDelayed(this,33);
            }
        };
        ui.post(pngTick);
    }
    void updateEmoteAuto(Layer l,long now){
        // 0.28Test: a bubble-triggered model hotkey overrides
        // auto-switch (and Silent) until it expires/releases.
        if(l.hotkeyActive){
            boolean timer="timer".equals(l.png.optString("hotkeyMode","timer"));
            if(timer&&!l.hotkeyHeld&&now>l.hotkeyUntil){
                l.hotkeyActive=false; l.hotkeyName="";
                l.exprIdx=-1;
                l.holdUntil=now+l.png.optInt("modelChangeSec",5)*1000L;
            }
            return;
        }
        if(l.model==null||l.model.expressions.isEmpty()){ l.exprIdx=-1; return; }
        JSONObject s=l.png;
        ArrayList<Integer> active=new ArrayList<>();
        JSONArray arr=s.optJSONArray("activeEmotes");
        for(int i=0;i<l.model.expressions.size();i++){
            Expression e=l.model.expressions.get(i);
            if(e.silent) continue;
            if(arr==null?e.active:jsonArrayContains(arr,e.name)) active.add(i);
        }
        // silent emote after silence
        int silentIdx=-1;
        for(int i=0;i<l.model.expressions.size();i++)
            if(l.model.expressions.get(i).silent) silentIdx=i;
        boolean silentLong=now-lastAudioMs>s.optInt("silentSec",10)*1000L&&lastAudioMs>0;
        if(silentLong&&silentIdx>=0){ l.exprIdx=silentIdx; return; }
        if(l.exprIdx==silentIdx) l.exprIdx=-1;
        if(active.isEmpty()){ l.exprIdx=-1; return; }
        if(l.exprIdx>=0){
            long minHold=Math.max(s.optInt("minEmoteSec",3),
                s.optInt("modelChangeSec",5)+2)*1000L;
            if(now-l.exprSince>minHold){ l.lastExprIdx=l.exprIdx; l.exprIdx=-1; l.holdUntil=
                now+s.optInt("modelChangeSec",5)*1000L; }
            return;
        }
        // at Main: trigger?
        boolean timer="timer".equals(s.optString("autoMode","pitch"));
        boolean trigger;
        if(timer) trigger=now>=l.holdUntil&&l.holdUntil>0||l.holdUntil==0&&
            now-l.exprSince>s.optInt("timerSec",10)*1000L;
        else trigger=pitchTrigger&&now>=l.holdUntil;
        if(trigger&&mouthOpen||timer&&trigger){
            ArrayList<Integer> pool=new ArrayList<>(active);
            pool.remove(Integer.valueOf(l.lastExprIdx));
            if(pool.isEmpty()) pool=active;
            l.exprIdx=pool.get(new Random().nextInt(pool.size()));
            l.exprSince=now; pitchTrigger=false;
        }
    }
    // 0.28Test (Cat): trigger a model hotkey from the bubble.
    // Applies to EVERY instance of that model in the current scene.
    // Timer mode: shows for the layer's hotkey seconds; long-press
    // holds, long-press again releases. Click mode: tap toggles.
    // A Main (empty emote) hotkey returns to Main immediately.
    public void triggerModelHotkey(String modelName,String hotkeyName,
                                   String emote,boolean longPress){
        ui.post(()->{
            long now=System.currentTimeMillis();
            for(Layer l:layersSnapshot()){
                if(!l.type.equals("png")) continue;
                if(modelName==null||!modelName.equals(l.modelName)) continue;
                if(l.model==null)
                    l.model=loadModels(DCIM_BC_MODELS).get(l.modelName);
                if(l.model==null) continue;
                ensureBitmaps(l.model);
                int target=-1;
                if(emote!=null&&!emote.isEmpty()&&!"Main".equals(emote))
                    for(int i=0;i<l.model.expressions.size();i++)
                        if(l.model.expressions.get(i).name.equals(emote)) target=i;
                boolean timer="timer".equals(l.png.optString("hotkeyMode","timer"));
                long secs=Math.max(1,l.png.optInt("hotkeySec",3))*1000L;
                if(target<0){
                    l.hotkeyActive=false; l.hotkeyHeld=false; l.hotkeyName="";
                    l.exprIdx=-1;
                    l.holdUntil=now+l.png.optInt("modelChangeSec",5)*1000L;
                    continue;
                }
                boolean same=l.hotkeyActive&&hotkeyName!=null
                    &&hotkeyName.equals(l.hotkeyName)&&l.exprIdx==target;
                if(!timer&&same&&!longPress){
                    l.hotkeyActive=false; l.hotkeyHeld=false; l.hotkeyName="";
                    l.exprIdx=-1;
                    l.holdUntil=now+l.png.optInt("modelChangeSec",5)*1000L;
                    continue;
                }
                if(timer&&longPress&&same){
                    l.hotkeyHeld=!l.hotkeyHeld;
                    if(!l.hotkeyHeld) l.hotkeyUntil=now+secs;
                    continue;
                }
                l.hotkeyActive=true; l.hotkeyName=hotkeyName==null?"":hotkeyName;
                l.hotkeyHeld=timer&&longPress;
                l.hotkeyUntil=now+secs;
                l.exprIdx=target; l.exprSince=now;
                if(l.view!=null) l.view.invalidate();
            }
        });
    }
    // ---------- mic ----------
    // Mouth mic with watchdog (0.16): the reader thread recreates the
    // AudioRecord (preferred device) on read errors or sustained
    // exact-zero frames; pngTick restarts it if read() stalls >2s.
    // While recording/streaming the Recorder owns the mic and mouth is
    // driven from the recorder level (onRecorderLevel), whose own
    // watchdog revives a dead mic without a scene change.
    AudioRecord createMouthMic(){
        try{
            int rate=44100;
            int minBuf=AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
            AudioRecord rec=new AudioRecord(MediaRecorder.AudioSource.MIC,rate,
                AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,
                Math.max(minBuf,4096));
            if(rec.getState()!=AudioRecord.STATE_INITIALIZED){
                rec.release();
                android.util.Log.e("OCB","mouth mic uninitialised");
                return null;
            }
            try{
                android.media.AudioDeviceInfo dev=MicDevices.desired(this);
                if(dev!=null){ rec.setPreferredDevice(dev);
                    Engine.micDeviceLabel=MicDevices.label(dev);
                    currentMicDeviceId=dev.getId(); }
            }catch(Exception ignored){}
            rec.startRecording();
            if(rec.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING){
                rec.release();
                android.util.Log.e("OCB","mouth mic not recording");
                return null;
            }
            return rec;
        }catch(Exception e){
            android.util.Log.e("OCB","mouth mic create failed",e);
            return null;
        }
    }
    void startMicIfNeeded(){
        if(Engine.recording||Engine.streaming||encoderStarted||recorder!=null
                ||endingSession||stoppingEncoder) return; // recorder owns the mic
        boolean need=screen.equals("streamMode");
        for(Layer l:layers) if(l.type.equals("png")) need=true;
        if(!need||micRunning) return;
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                !=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestMediaPerms(); return;
        }
        micRunning=true; lastAudioMs=System.currentTimeMillis();
        lastMouthReadAt=System.currentTimeMillis();
        final int gen=++micGen;
        micThread=new Thread(()->{
            short[] buf=new short[2048];
            int errors=0; long zeroSince=0;
            while(micRunning&&gen==micGen){
                AudioRecord rec=mic;
                if(rec==null){
                    rec=createMouthMic();
                    if(rec==null){
                        try{ Thread.sleep(700); }catch(Exception ignored){}
                        continue;
                    }
                    mic=rec; errors=0; zeroSince=0;
                    lastMouthReadAt=System.currentTimeMillis();
                }
                int n;
                try{ n=rec.read(buf,0,buf.length); }catch(Exception e){ n=-1; }
                if(!micRunning||gen!=micGen) break;
                if(n<=0){
                    if(++errors>25){
                        android.util.Log.w("OCB","mouth mic watchdog: read failing ("
                            +n+"), recreating mic");
                        lastMouthRestartAt=System.currentTimeMillis();
                        try{ rec.stop(); }catch(Exception ignored){}
                        try{ rec.release(); }catch(Exception ignored){}
                        if(mic==rec) mic=null;
                        errors=0;
                        try{ Thread.sleep(300); }catch(Exception ignored){}
                    }else{
                        try{ Thread.sleep(20); }catch(Exception ignored){}
                    }
                    continue;
                }
                errors=0;
                lastMouthReadAt=System.currentTimeMillis();
                NoiseSuppressor.feedCapture(buf,n); // 0.26 profile capture
                boolean allZero=true;
                for(int i=0;i<n;i++) if(buf[i]!=0){ allZero=false; break; }
                long nowZ=System.currentTimeMillis();
                if(allZero){
                    if(zeroSince==0) zeroSince=nowZ;
                    else if(nowZ-zeroSince>2500&&nowZ-lastMouthRestartAt>10000){
                        android.util.Log.w("OCB","mouth mic watchdog: zero frames for "
                            +(nowZ-zeroSince)+"ms, recreating mic");
                        lastMouthRestartAt=nowZ;
                        try{ rec.stop(); }catch(Exception ignored){}
                        try{ rec.release(); }catch(Exception ignored){}
                        if(mic==rec) mic=null;
                        zeroSince=0;
                        try{ Thread.sleep(300); }catch(Exception ignored){}
                        continue;
                    }
                }else zeroSince=0;
                double sum=0; boolean clip=false;
                for(int i=0;i<n;i++){ double v=buf[i]*Engine.micGain;
                    if(Math.abs(v)>=32700) clip=true; sum+=v*v; }
                if(clip) Engine.micClipUntil=System.currentTimeMillis()+600;
                double rms=Math.sqrt(sum/n)/32768.0;
                currentRms=rms; Engine.micLevel=rms;
                float sens=0.045f;
                for(Layer l:layers) if(l.type.equals("png"))
                    sens=Math.max(.005f,(100-l.png.optInt("sensitivity",45))/100f*0.08f);
                long now=System.currentTimeMillis();
                if(rms>sens){ mouthHoldUntil=now+140; lastAudioMs=now; }
                mouthOpen=now<mouthHoldUntil;
                // crude pitch via autocorrelation (for Pitch auto-switch)
                if(rms>sens*0.6){
                    double pitch=estimatePitch(buf,n,44100);
                    if(pitch>60&&pitch<600){
                        if(baselinePitch==0) baselinePitch=pitch;
                        else{
                            if(pitch>baselinePitch*1.18||pitch<baselinePitch*0.85)
                                pitchTrigger=true;
                            baselinePitch=baselinePitch*0.98+pitch*0.02;
                        }
                    }
                }
            }
        },"ocb-mouth-mic");
        micThread.start();
    }
    double estimatePitch(short[] buf,int n,int rate){
        int minLag=rate/600, maxLag=Math.min(n/2,rate/60);
        double best=0; int bestLag=-1;
        for(int lag=minLag;lag<maxLag;lag++){
            double corr=0;
            for(int i=0;i<n-lag;i+=2) corr+=(double)buf[i]*buf[i+lag];
            if(corr>best){ best=corr; bestLag=lag; }
        }
        return bestLag>0?(double)rate/bestLag:0;
    }
    void stopMic(){
        micRunning=false; mouthOpen=false; micGen++;
        if(mic!=null){ try{ mic.stop(); mic.release(); }catch(Exception e){} mic=null; }
        if(pngTick!=null) ui.removeCallbacks(pngTick);
    }
    // Stop the mouth mic and WAIT for its reader thread to finish before
    // the recorder opens its own AudioRecord. 0.04 released without
    // joining, so the recorder's mic commonly came up uninitialised /
    // silenced and (mixer being mic-driven) media audio died with it.
    void stopMicAndWait(){
        micRunning=false; mouthOpen=false; micGen++;
        AudioRecord m=mic; mic=null;
        if(m!=null){ try{ m.stop(); }catch(Exception e){} }
        Thread t=micThread; micThread=null;
        if(t!=null&&t!=Thread.currentThread()){
            try{ t.join(900); }catch(Exception ignored){}
        }
        if(m!=null){ try{ m.release(); }catch(Exception e){} }
    }

    // ---------- Model Editor ----------
    String editingName; // null = new
    Uri[] editorUris=new Uri[4]; Uri[] editorOrigUris=new Uri[4];
    boolean editorDirty; int pickSlot=-1, pickExpr=-1;
    static class EditorExpr{
        String name="", origName=""; Uri[] uris=new Uri[4]; Uri[] origUris=new Uri[4];
        boolean active, silent; EditText nameField;
    }
    ArrayList<EditorExpr> editorExprs=new ArrayList<>();
    ArrayList<Hotkey> editorHotkeys=new ArrayList<>(); // 0.28Test model data
    ArrayList<String> deletedExprNames=new ArrayList<>();
    EditText editorNameField;

    void showModelGallery(){
        screen="gallery"; requestMediaPerms();
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(16));
        m.addView(header("Model Editor",this::showMenu));
        LinearLayout br=row();
        Button make=btn("+ Make New Model",v->openEditor(null));
        Button imp=btn("Import Model",v->importModelChooser());
        LinearLayout.LayoutParams bp=lp(0,dp(56),1); bp.topMargin=dp(12); bp.rightMargin=dp(10);
        br.addView(make,bp);
        LinearLayout.LayoutParams bp2=lp(0,dp(56),1); bp2.topMargin=dp(12);
        br.addView(imp,bp2); m.addView(br);
        m.addView(tv("Models save to DCIM/Orange Cat Broadcaster Test/PNGtuber/Models",
            13,LGREY,false));
        ScrollView sv=new ScrollView(this); LinearLayout grid=col(); sv.addView(grid);
        LinkedHashMap<String,Model> models=loadModels(DCIM_BC_MODELS);
        if(models.isEmpty())
            grid.addView(tv("No models yet. Make new, or import from Orange Cat PNG Camera.",
                15,LGREY,false));
        LinearLayout curRow=null; int colIdx=0;
        for(Model model:models.values()){
            if(colIdx%3==0){ curRow=row(); grid.addView(curRow); }
            // Card like Thumbnail Maker project card: preview, name,
            // subtitle, Open + menu buttons. 3 per row.
            LinearLayout card=col();
            card.setBackground(roundStroke(Color.rgb(38,38,44),ORANGE,18));
            card.setPadding(dp(10),dp(10),dp(10),dp(10));
            ImageView iv=new ImageView(this); iv.setImageBitmap(modelThumb(model));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setBackgroundColor(Color.rgb(23,16,46));
            card.addView(iv,lp(-1,dp(150),0));
            TextView nm=tv(model.name,17,Color.WHITE,true);
            nm.setPadding(0,dp(8),0,0); card.addView(nm);
            int expr=model.expressions==null?0:model.expressions.size();
            card.addView(tv("Main + "+expr+" expression"+(expr==1?"":"s"),13,LGREY,false));
            LinearLayout btnRow=row();
            Button open=btn("Open",v->openEditor(model)); open.setTextSize(15);
            Button menu=btn("☰",v->modelCardMenu(model)); menu.setTextSize(15);
            LinearLayout.LayoutParams op=lp(0,dp(48),1); op.rightMargin=dp(8); op.topMargin=dp(8);
            LinearLayout.LayoutParams mp2=lp(0,dp(48),1); mp2.topMargin=dp(8);
            btnRow.addView(open,op); btnRow.addView(menu,mp2);
            card.addView(btnRow);
            card.setOnClickListener(v->openEditor(model));
            card.setOnLongClickListener(v->{ modelCardMenu(model); return true; });
            LinearLayout.LayoutParams p=lp(0,-2,1); p.setMargins(dp(6),dp(6),dp(6),dp(6));
            curRow.addView(card,p); colIdx++;
        }
        if(curRow!=null) while(colIdx%3!=0){ // spacers keep cards 1/3 width
            View sp=new View(this);
            LinearLayout.LayoutParams p=lp(0,dp(10),1); p.setMargins(dp(6),dp(6),dp(6),dp(6));
            curRow.addView(sp,p); colIdx++;
        }
        m.addView(sv,lp(-1,0,1));
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    void modelCardMenu(Model model){
        new AlertDialog.Builder(this).setTitle(model.name)
            .setItems(new String[]{"Edit","Duplicate","Export (zip)","Delete"},(d,w)->{
                if(w==0) openEditor(model);
                else if(w==1) duplicateModel(model);
                else if(w==2) exportModelRun(model.name);
                else confirm("Delete model?",
                    "Delete \""+model.name+"\" and its files from DCIM?",()->{
                        deleteModelFiles(DCIM_BC_MODELS,model.name);
                        toast("Deleted"); showModelGallery();
                    });
            }).show();
    }
    void duplicateModel(Model model){
        LinkedHashMap<String,Model> existing=loadModels(DCIM_BC_MODELS);
        String base=model.name+" Copy", name=base; int k=2;
        while(existing.containsKey(name)) name=base+" "+(k++);
        copyModelTo(model,DCIM_BC_MODELS,name);
        toast("Duplicated as "+name); showModelGallery();
    }
    boolean copyModelTo(Model model,String destRoot,String destName){
        boolean ok=true;
        for(int i=0;i<4;i++) if(model.stateUris[i]!=null)
            ok&=copyImageToDcim(model.stateUris[i],destRoot+"/"+destName+"/",STATE_FILES[i]);
        StringBuilder sb=new StringBuilder();
        for(Expression e:model.expressions){
            for(int i=0;i<4;i++) if(e.stateUris[i]!=null)
                ok&=copyImageToDcim(e.stateUris[i],
                    destRoot+"/"+destName+"/Emotes/"+e.name+"/",STATE_FILES[i]);
            sb.append(e.name).append("\t").append(e.active?1:0)
              .append("\t").append(e.silent?1:0).append("\n");
        }
        if(sb.length()>0) writeDcimText(destRoot+"/"+destName+"/","emotes.txt",sb.toString());
        if(model.hotkeys!=null&&!model.hotkeys.isEmpty()){
            StringBuilder hb=new StringBuilder();
            for(Hotkey hk:model.hotkeys)
                hb.append(hk.name).append("\t")
                  .append(hk.emote==null?"":hk.emote).append("\n");
            writeDcimText(destRoot+"/"+destName+"/","hotkeys.txt",hb.toString());
        }
        return ok;
    }
    void importModelChooser(){
        new AlertDialog.Builder(this).setTitle("Import Model")
            .setItems(new String[]{"From Orange Cat PNG Camera","From zip file..."},
                (d,w)->{ if(w==0) showImportPicker(); else importModelZipPick(); })
            .setNegativeButton("Cancel",null).show();
    }
    void showImportPicker(){
        requestMediaPerms();
        LinkedHashMap<String,Model> src=loadModels(DCIM_PNG_MODELS);
        if(src.isEmpty()){
            new AlertDialog.Builder(this).setTitle("Import Model")
                .setMessage("No models found in DCIM/Orange Cat PNGtuber/Models.\n"+
                    "If models exist there, allow Photos permission and try again.")
                .setPositiveButton("OK",null).show();
            return;
        }
        ArrayList<Model> list=new ArrayList<>(src.values());
        String[] names=new String[list.size()];
        for(int i=0;i<list.size();i++) names[i]=list.get(i).name;
        new AlertDialog.Builder(this).setTitle("Import from Orange Cat PNG Camera")
            .setItems(names,(d,w)->{
                Model model=list.get(w);
                renameImportPopup(java.util.Collections.singletonList(model.name),0,
                    new LinkedHashMap<>(),chosen->{
                        String desired=chosen.getOrDefault(model.name,model.name);
                        LinkedHashMap<String,Model> existing=loadModels(DCIM_BC_MODELS);
                        String name=desired, base=name; int k=2;
                        while(existing.containsKey(name)) name=base+" ("+(k++)+")";
                        boolean ok=copyModelTo(model,DCIM_BC_MODELS,name);
                        toast(ok?"Imported "+name:"Import finished with errors — check model");
                        showModelGallery();
                    });
            }).setNegativeButton("Cancel",null).show();
    }
    void openEditor(Model model){
        editingName=model==null?null:model.name;
        editorUris=new Uri[4]; editorOrigUris=new Uri[4];
        editorExprs.clear(); deletedExprNames.clear(); editorDirty=false;
        editorHotkeys.clear();
        if(model!=null) for(Hotkey hk:model.hotkeys){
            Hotkey c=new Hotkey(); c.name=hk.name; c.emote=hk.emote;
            editorHotkeys.add(c);
        }
        if(model!=null){
            for(int i=0;i<4;i++){ editorUris[i]=model.stateUris[i]; editorOrigUris[i]=model.stateUris[i]; }
            for(Expression e:model.expressions){
                EditorExpr ee=new EditorExpr();
                ee.name=e.name; ee.origName=e.name; ee.active=e.active; ee.silent=e.silent;
                for(int i=0;i<4;i++){ ee.uris[i]=e.stateUris[i]; ee.origUris[i]=e.stateUris[i]; }
                editorExprs.add(ee);
            }
        }
        showEditor();
    }
    String autoModelName(){
        LinkedHashMap<String,Model> existing=loadModels(DCIM_BC_MODELS);
        int k=1; while(existing.containsKey(String.format("Model %02d",k))) k++;
        return String.format("Model %02d",k);
    }
    void showEditor(){
        screen="editor";
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(20),dp(12),dp(20),dp(12));
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(btn("← Back",v->editorBack()),lp(dp(130),dp(50),0));
        TextView title=tv(editingName==null?"New Model":"Edit Model",24,ORANGE,true);
        title.setGravity(Gravity.CENTER); head.addView(title,lp(0,dp(50),1));
        head.addView(btn("Save",v->saveEditor()),lp(dp(130),dp(50),0));
        m.addView(head);
        ScrollView sv=new ScrollView(this); LinearLayout body=col(); sv.addView(body);
        body.addView(tv("Model name",14,LGREY,false));
        editorNameField=new EditText(this);
        editorNameField.setText(editingName==null?autoModelName():editingName);
        editorNameField.setSingleLine(true); editorNameField.setTextColor(Color.WHITE);
        editorNameField.setBackground(roundStroke(Color.rgb(48,42,70),ORANGE,12));
        editorNameField.setPadding(dp(10),dp(8),dp(10),dp(8));
        body.addView(editorNameField,lp(dp(420),-2,0));
        body.addView(tv("(Main)",20,Color.WHITE,true));
        body.addView(slotGrid(-1,editorUris));
        for(int i=0;i<editorExprs.size();i++){
            EditorExpr ee=editorExprs.get(i); final int idx=i;
            LinearLayout hr=row(); hr.setGravity(Gravity.CENTER_VERTICAL);
            ee.nameField=new EditText(this); ee.nameField.setText(ee.name);
            ee.nameField.setSingleLine(true); ee.nameField.setTextColor(Color.WHITE);
            ee.nameField.setTextSize(18); ee.nameField.setTypeface(Typeface.DEFAULT_BOLD);
            ee.nameField.setBackground(roundStroke(Color.rgb(48,42,70),ORANGE,12));
            ee.nameField.setPadding(dp(10),dp(6),dp(10),dp(6));
            hr.addView(ee.nameField,lp(dp(300),-2,0));
            hr.addView(check("Active (Default)",ee.active,on->{ ee.active=on; editorDirty=true; }));
            hr.addView(check("Silent",ee.silent,on->{
                ee.silent=on; editorDirty=true;
                if(on) for(EditorExpr o:editorExprs) if(o!=ee) o.silent=false;
                syncEditorFields(); showEditor();
            }));
            hr.addView(smallBtn("Delete Expression",v->confirm("Delete expression?",
                "Delete \""+ee.name+"\"? Its files are deleted on save.",()->{
                    syncEditorFields();
                    if(!ee.origName.isEmpty()) deletedExprNames.add(ee.origName);
                    editorExprs.remove(idx); editorDirty=true; showEditor();
                })));
            body.addView(hr);
            body.addView(slotGrid(idx,ee.uris));
        }
        Button addExpr=btn("+ Add Expression",v->{
            syncEditorFields();
            EditorExpr ee=new EditorExpr();
            ee.name=String.format("Emote %02d",editorExprs.size()+1);
            ee.active=true; editorExprs.add(ee); editorDirty=true; showEditor();
        });
        LinearLayout.LayoutParams ap=lp(dp(320),dp(54),0); ap.topMargin=dp(14);
        body.addView(addExpr,ap);
        // 0.28Test (Cat): hotkeys are part of the model data, same
        // in every instance; triggered from the bubble Hotkeys tab.
        body.addView(sectionTitle("Hotkeys"));
        for(int i=0;i<editorHotkeys.size();i++){
            Hotkey hk=editorHotkeys.get(i); final int idx=i;
            LinearLayout r=row(); r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(tv(hk.name+" → "+
                (hk.emote==null||hk.emote.isEmpty()?"Main":hk.emote),
                15,Color.WHITE,false),lp(0,-2,1));
            r.addView(smallBtn("Set Emote",v->{
                syncEditorFields();
                ArrayList<String> names=new ArrayList<>(); names.add("Main");
                for(EditorExpr ee:editorExprs)
                    if(!ee.name.isEmpty()) names.add(ee.name);
                new AlertDialog.Builder(this).setTitle("Set Emote")
                    .setItems(names.toArray(new String[0]),(d,w)->{
                        editorHotkeys.get(idx).emote=w==0?"":names.get(w);
                        editorDirty=true; showEditor();
                    }).show();
            }));
            r.addView(smallBtn("Rename",v->{
                LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
                EditText e=dialogField(f,"Hotkey name",editorHotkeys.get(idx).name);
                new AlertDialog.Builder(this).setTitle("Rename hotkey").setView(f)
                    .setPositiveButton("Save",(d,w)->{
                        String nm=e.getText().toString().trim();
                        if(!nm.isEmpty()){
                            syncEditorFields();
                            editorHotkeys.get(idx).name=nm;
                            editorDirty=true; showEditor();
                        }
                    }).setNegativeButton("Cancel",null).show();
            }));
            r.addView(smallBtn("✕",v->{
                syncEditorFields();
                editorHotkeys.remove(idx); editorDirty=true; showEditor();
            }));
            body.addView(r);
        }
        body.addView(smallBtn("+ Add Hotkey",v->{
            syncEditorFields();
            Hotkey hk=new Hotkey();
            hk.name=String.format(Locale.US,"%02d",editorHotkeys.size()+1);
            hk.emote="";
            editorHotkeys.add(hk); editorDirty=true; showEditor();
        }),lp(dp(220),dp(46),0));
        if(editingName!=null){
            LinearLayout br=row();
            Button dup=btn("Duplicate Model",v->{
                LinkedHashMap<String,Model> all=loadModels(DCIM_BC_MODELS);
                Model cur=all.get(editingName);
                if(cur!=null){ duplicateModel(cur); }
            });
            Button del=btn("Delete Model",v->confirm("Delete model?",
                "Delete \""+editingName+"\" and its files from DCIM?",()->{
                    deleteModelFiles(DCIM_BC_MODELS,editingName);
                    toast("Deleted"); showModelGallery();
                }));
            LinearLayout.LayoutParams p1=lp(0,dp(54),1); p1.topMargin=dp(12); p1.rightMargin=dp(10);
            br.addView(dup,p1);
            LinearLayout.LayoutParams p2=lp(0,dp(54),1); p2.topMargin=dp(12);
            br.addView(del,p2); body.addView(br);
        }
        m.addView(sv,lp(-1,0,1));
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    LinearLayout slotGrid(int exprIdx,Uri[] uris){
        LinearLayout grid=col();
        for(int r=0;r<2;r++){
            LinearLayout rowL=row();
            for(int c=0;c<2;c++){
                int slot=r*2+c;
                LinearLayout card=col(); card.setGravity(Gravity.CENTER);
                card.setBackground(roundBg(Color.rgb(42,29,82),16));
                card.setPadding(dp(8),dp(8),dp(8),dp(8));
                ImageView iv=new ImageView(this);
                if(uris[slot]!=null) iv.setImageBitmap(decode(uris[slot]));
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                card.addView(iv,lp(dp(150),dp(110),0));
                TextView lb=tv(STATE_LABELS[slot],13,LGREY,false);
                lb.setGravity(Gravity.CENTER); card.addView(lb);
                card.setOnClickListener(v->{
                    syncEditorFields(); pickExpr=exprIdx; pickSlot=slot;
                    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|
                               Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(i,REQ_EDITOR_SLOT);
                });
                LinearLayout.LayoutParams p=lp(0,-2,1); p.setMargins(dp(6),dp(6),dp(6),dp(6));
                rowL.addView(card,p);
            }
            grid.addView(rowL);
        }
        return grid;
    }
    void syncEditorFields(){
        for(EditorExpr ee:editorExprs)
            if(ee.nameField!=null) ee.name=ee.nameField.getText().toString().trim();
    }
    void editorSlotPicked(Uri uri){
        if(pickSlot<0) return;
        if(pickExpr<0) editorUris[pickSlot]=uri;
        else if(pickExpr<editorExprs.size()) editorExprs.get(pickExpr).uris[pickSlot]=uri;
        pickSlot=-1; pickExpr=-1; editorDirty=true; showEditor();
    }
    void editorBack(){
        if(!editorDirty){ showModelGallery(); return; }
        new AlertDialog.Builder(this).setTitle("Unsaved changes")
            .setMessage("Are you sure? Changes are not saved.")
            .setPositiveButton("Yes",(d,w)->showModelGallery())
            .setNegativeButton("No",null).show();
    }
    void saveEditor(){
        syncEditorFields();
        String name=editorNameField.getText().toString().trim();
        if(name.isEmpty()){ toast("Model name needed"); return; }
        boolean any=false; for(Uri u:editorUris) if(u!=null) any=true;
        if(!any){ toast("Add at least one Main image"); return; }
        boolean renamed=editingName!=null&&!editingName.equals(name);
        boolean ok=true;
        for(int i=0;i<4;i++){
            if(editorUris[i]==null) continue;
            if(!renamed&&editorUris[i].equals(editorOrigUris[i])) continue;
            ok&=copyImageToDcim(editorUris[i],DCIM_BC_MODELS+"/"+name+"/",STATE_FILES[i]);
        }
        StringBuilder sb=new StringBuilder();
        for(EditorExpr ee:editorExprs){
            String en=ee.name.isEmpty()?"Emote":ee.name;
            for(int i=0;i<4;i++){
                if(ee.uris[i]==null) continue;
                if(!renamed&&en.equals(ee.origName)&&ee.uris[i].equals(ee.origUris[i])) continue;
                ok&=copyImageToDcim(ee.uris[i],
                    DCIM_BC_MODELS+"/"+name+"/Emotes/"+en+"/",STATE_FILES[i]);
            }
            if(!renamed&&!ee.origName.isEmpty()&&!en.equals(ee.origName)){
                // renamed expression: remove old folder files
                for(int i=0;i<4;i++)
                    deleteDcimFile(DCIM_BC_MODELS+"/"+name+"/Emotes/"+ee.origName+"/",
                        STATE_FILES[i]+".png");
            }
            sb.append(en).append("\t").append(ee.active?1:0)
              .append("\t").append(ee.silent?1:0).append("\n");
        }
        for(String dn:deletedExprNames)
            for(int i=0;i<4;i++)
                deleteDcimFile(DCIM_BC_MODELS+"/"+name+"/Emotes/"+dn+"/",STATE_FILES[i]+".png");
        // 0.26: Active (Default) + Silent must actually land in
        // emotes.txt — write, then read back and verify, instead of
        // assuming. Also keep the same-name PNG Camera model in sync
        // (previous cross-app behaviour), so its Active matches.
        writeDcimText(DCIM_BC_MODELS+"/"+name+"/","emotes.txt",sb.toString());
        String back=readDcimText(DCIM_BC_MODELS+"/"+name+"/","emotes.txt");
        boolean activeSaved=sb.length()==0
            ||(back!=null&&back.trim().equals(sb.toString().trim()));
        if(!activeSaved) ok=false;
        try{
            if(loadModels(DCIM_PNG_MODELS).containsKey(name))
                writeDcimText(DCIM_PNG_MODELS+"/"+name+"/","emotes.txt",sb.toString());
        }catch(Exception ignored){}
        // 0.28Test: model hotkeys saved with the model (hotkeys.txt),
        // PNG Camera model kept in sync. Expression renames follow.
        StringBuilder hb=new StringBuilder();
        for(Hotkey hk:editorHotkeys){
            String em=hk.emote==null?"":hk.emote;
            for(EditorExpr ee:editorExprs)
                if(!ee.origName.isEmpty()&&ee.origName.equals(em)
                        &&!ee.name.isEmpty()) em=ee.name;
            hb.append(hk.name==null?"":hk.name).append("\t").append(em).append("\n");
        }
        writeDcimText(DCIM_BC_MODELS+"/"+name+"/","hotkeys.txt",hb.toString());
        try{
            if(loadModels(DCIM_PNG_MODELS).containsKey(name))
                writeDcimText(DCIM_PNG_MODELS+"/"+name+"/","hotkeys.txt",hb.toString());
        }catch(Exception ignored){}
        if(renamed) deleteModelFiles(DCIM_BC_MODELS,editingName);
        editorDirty=false;
        toast(!activeSaved?"Saved, but Active settings did not save — try Save again"
            :ok?"Saved to DCIM/Orange Cat Broadcaster Test/PNGtuber/Models/"+name
                :"Saved with errors — check model");
        showModelGallery();
    }


    // ---------- Main Settings ----------
    void showMainSettings(){
        screen="settings"; stopMic(); releaseLayerRuntime();
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(16));
        m.setGravity(Gravity.CENTER_HORIZONTAL);
        m.addView(header("Settings",this::showMenu));
        String tree=prefs.getString("recordTreeUri",null);
        TextView cur=tv("Recording / VOD save folder:\n"+(tree==null?
            "DCIM/Orange Cat Broadcaster Test/Recordings (default)":
            prefs.getString("recordTreeName",tree)),16,Color.WHITE,false);
        cur.setGravity(Gravity.CENTER); cur.setPadding(0,dp(24),0,dp(16)); m.addView(cur);
        Button pick=btn("Choose Recording Folder",v->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                |Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i,REQ_REC_DIR);
        });
        LinearLayout.LayoutParams pp=lp(dp(480),dp(60),0); pp.gravity=Gravity.CENTER_HORIZONTAL;
        m.addView(pick,pp);
        if(tree!=null){
            Button reset=btn("Reset to Default (DCIM)",v->{
                prefs.edit().remove("recordTreeUri").remove("recordTreeName").apply();
                showMainSettings();
            });
            LinearLayout.LayoutParams rp3=lp(dp(480),dp(60),0);
            rp3.topMargin=dp(14); rp3.gravity=Gravity.CENTER_HORIZONTAL; m.addView(reset,rp3);
        }
        TextView qh=tv("Recording quality (1920x1080)",18,ORANGE,true);
        qh.setPadding(0,dp(24),0,dp(6)); m.addView(qh);
        LinearLayout qrow=row(); qrow.setGravity(Gravity.CENTER);
        qrow.addView(qualitySpinner(),lp(dp(300),dp(54),0)); m.addView(qrow);
        LinearLayout vrow=row(); vrow.setGravity(Gravity.CENTER);
        vrow.addView(vodCheck()); m.addView(vrow);
        TextView oh=tv("Orientation",18,ORANGE,true); oh.setPadding(0,dp(28),0,dp(6));
        m.addView(oh);
        LinearLayout orow=row(); orow.setGravity(Gravity.CENTER);
        CheckBox hBox=new CheckBox(this); hBox.setText("Horizontal");
        hBox.setTextColor(Color.WHITE); hBox.setChecked(prefs.getBoolean("orientH",true));
        CheckBox vBox=new CheckBox(this); vBox.setText("Vertical");
        vBox.setTextColor(Color.WHITE); vBox.setChecked(prefs.getBoolean("orientV",false));
        hBox.setOnCheckedChangeListener((b,on)->{
            if(!on&&!vBox.isChecked()){
                b.setChecked(true);
                new AlertDialog.Builder(this).setTitle("Orientation")
                    .setMessage("At least 1 orientation must be left on.")
                    .setPositiveButton("OK",null).show();
                return;
            }
            prefs.edit().putBoolean("orientH",on).apply(); applyOrientation();
        });
        vBox.setOnCheckedChangeListener((b,on)->{
            if(!on&&!hBox.isChecked()){
                b.setChecked(true);
                new AlertDialog.Builder(this).setTitle("Orientation")
                    .setMessage("At least 1 orientation must be left on.")
                    .setPositiveButton("OK",null).show();
                return;
            }
            prefs.edit().putBoolean("orientV",on).apply(); applyOrientation();
        });
        orow.addView(hBox); orow.addView(vBox); m.addView(orow);
        m.addView(tv("Horizontal only / Vertical only / both = follow device. Default: Horizontal on only.",
            13,LGREY,false));
        // Backup / restore (0.19): single zip in Documents/Orange Cat Back Ups
        TextView bh=tv("Backup",18,ORANGE,true); bh.setPadding(0,dp(28),0,dp(6));
        m.addView(bh);
        TextView bnote=tv("One zip file (scenes, settings, assets, PNGtuber models) in "
            +"Documents/Orange Cat Back Ups. Tokens and stream keys are never included.",
            13,LGREY,false);
        bnote.setGravity(Gravity.CENTER); m.addView(bnote);
        Button backupBtn=btn("Backup now",v->backupNow());
        LinearLayout.LayoutParams bpp=lp(dp(480),dp(60),0);
        bpp.topMargin=dp(14); bpp.gravity=Gravity.CENTER_HORIZONTAL;
        m.addView(backupBtn,bpp);
        Button restoreBtn=btn("Restore from backup",v->restorePick());
        LinearLayout.LayoutParams rpp=lp(dp(480),dp(60),0);
        rpp.topMargin=dp(14); rpp.bottomMargin=dp(20);
        rpp.gravity=Gravity.CENTER_HORIZONTAL;
        m.addView(restoreBtn,rpp);
        rpp.bottomMargin=dp(20);
        ScrollView settingsScroll=new ScrollView(this);
        settingsScroll.addView(m);
        root.addView(settingsScroll,new FrameLayout.LayoutParams(-1,-1));
    }
    // ---------- Backup / restore (main Settings) ----------
    AlertDialog backupProgress(String msg){
        LinearLayout f=col(); f.setPadding(dp(24),dp(16),dp(24),dp(16));
        f.setGravity(Gravity.CENTER_HORIZONTAL);
        f.addView(new ProgressBar(this));
        TextView t=tv(msg,15,Color.WHITE,false); t.setGravity(Gravity.CENTER);
        t.setPadding(0,dp(12),0,0); f.addView(t);
        AlertDialog d=new AlertDialog.Builder(this).setView(f)
            .setCancelable(false).create();
        d.show(); return d;
    }
    void backupResult(Backup.Result r){
        new AlertDialog.Builder(this).setTitle(r.title).setMessage(r.message)
            .setPositiveButton("OK",null).show();
    }
    void backupNow(){
        if(Engine.recording||Engine.streaming){
            toast("Stop recording/streaming before backup"); return;
        }
        AlertDialog prog=backupProgress("Backing up scenes, settings and assets...");
        new Thread(()->{
            Backup.Result r=Backup.exportBackup(this);
            ui.post(()->{ prog.dismiss(); backupResult(r); });
        }).start();
    }
    void restorePick(){
        if(Engine.recording||Engine.streaming){
            toast("Stop recording/streaming before restore"); return;
        }
        AlertDialog prog=backupProgress("Looking in Documents/Orange Cat Back Ups...");
        new Thread(()->{
            ArrayList<Backup.BackupFile> files=Backup.listBackups(this);
            ui.post(()->{
                prog.dismiss();
                if(files.isEmpty()){
                    new AlertDialog.Builder(this).setTitle("Restore")
                        .setMessage("No backup zip found in Documents/Orange Cat Back Ups.\n\n"
                            +"Tap Backup now first, or copy a backup zip into that folder.")
                        .setPositiveButton("OK",null).show();
                    return;
                }
                String[] labels=new String[files.size()];
                java.text.SimpleDateFormat df=new java.text.SimpleDateFormat(
                    "yyyy-MM-dd HH:mm",Locale.US);
                for(int i=0;i<files.size();i++){
                    Backup.BackupFile b=files.get(i);
                    labels[i]=b.name+"\n"+df.format(new java.util.Date(b.modified))
                        +(b.size>0?"  -  "+Backup.humanSize(b.size):"");
                }
                new AlertDialog.Builder(this).setTitle("Restore from backup")
                    .setItems(labels,(d,which)->{
                        Backup.BackupFile b=files.get(which);
                        confirm("Restore backup?",
                            "Restore "+b.name+"?\n\nThis replaces your current scenes, "
                            +"settings and account list. Assets and PNGtuber models are "
                            +"extracted back to DCIM. Logins already on this device stay; "
                            +"tokens/stream keys are not in the backup.",
                            ()->restoreRun(b));
                    })
                    .setNegativeButton("Cancel",null).show();
            });
        }).start();
    }
    void restoreRun(Backup.BackupFile b){
        AlertDialog prog=backupProgress("Restoring "+b.name+"...");
        new Thread(()->{
            Backup.Result r=Backup.restoreBackup(this,b.uri,b.name);
            ui.post(()->{
                prog.dismiss();
                if(r.ok){
                    refreshActiveScenes(); applyOrientation();
                    Engine.micGain=prefs.getFloat("micGain",1f);
                    Engine.micSelection=prefs.getString("micSelection","auto");
                    connectAllChats();
                    showMainSettings();
                }
                backupResult(r);
            });
        }).start();
    }

    // ---------- Model export / import zip (shared with PNG Camera) ----------
    void exportModelPick(){
        LinkedHashMap<String,Model> models=loadModels(DCIM_BC_MODELS);
        if(models.isEmpty()){ toast("No models to export"); return; }
        String[] names=models.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Export model")
            .setItems(names,(d,w)->exportModelRun(names[w])).show();
    }
    void exportModelRun(String name){
        AlertDialog prog=backupProgress("Exporting "+name+"...");
        new Thread(()->{
            Backup.Result r=Backup.exportModel(this,name);
            ui.post(()->{ prog.dismiss(); backupResult(r); });
        }).start();
    }
    void importModelZipPick(){
        AlertDialog prog=backupProgress("Looking in Documents/Orange Cat Back Ups...");
        new Thread(()->{
            ArrayList<Backup.BackupFile> files=Backup.listBackups(this);
            ui.post(()->{
                prog.dismiss();
                String[] labels=new String[files.size()+1];
                for(int i=0;i<files.size();i++)
                    labels[i]=files.get(i).name
                        +(files.get(i).size>0?"  -  "+Backup.humanSize(files.get(i).size):"");
                labels[files.size()]="Pick zip file...";
                new AlertDialog.Builder(this).setTitle("Import model")
                    .setMessage(files.isEmpty()
                        ?"No zip found in Documents/Orange Cat Back Ups yet. Pick the zip "
                         +"file instead (e.g. exported from Orange Cat PNG Camera)."
                        :null)
                    .setItems(labels,(d,w)->{
                        if(w==files.size()){
                            Intent it=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                            it.setType("*/*");
                            it.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{
                                "application/zip","application/x-zip-compressed",
                                "application/octet-stream"});
                            it.addCategory(Intent.CATEGORY_OPENABLE);
                            startActivityForResult(it,REQ_IMPORT_ZIP);
                        }else{
                            Backup.BackupFile b=files.get(w);
                            confirmImportZip(b.uri,b.name);
                        }
                    }).show();
            });
        }).start();
    }
    interface ChosenNames{ void done(LinkedHashMap<String,String> chosen); }
    // Rename popup on every import (Cat): original name prefilled, editable.
    void renameImportPopup(java.util.List<String> originals,int idx,
            LinkedHashMap<String,String> chosen,ChosenNames done){
        if(idx>=originals.size()){ done.done(chosen); return; }
        String original=originals.get(idx);
        EditText field=new EditText(this);
        field.setText(original); field.setSingleLine(true);
        field.setSelectAllOnFocus(true);
        boolean clash=loadModels(DCIM_BC_MODELS).containsKey(original);
        new AlertDialog.Builder(this).setTitle("Import model")
            .setMessage("Name for the imported model:"
                +(clash?"\n\n\""+original+"\" already exists here. Keeping this "
                    +"name imports it as \""+original+" (2)\" instead.":""))
            .setView(field)
            .setPositiveButton("Import",(d,w)->{
                String name=field.getText().toString().trim();
                chosen.put(original,name.isEmpty()?original:name);
                renameImportPopup(originals,idx+1,chosen,done);
            })
            .setNegativeButton("Cancel",(d,w)->toast("Import cancelled"))
            .show();
        field.requestFocus();
    }
    void confirmImportZip(Uri uri,String name){
        AlertDialog prog=backupProgress("Reading "+name+"...");
        new Thread(()->{
            ArrayList<String> models; String error=null;
            try{ models=Backup.peekModelNames(this,uri,name); }
            catch(Exception e){ models=new ArrayList<>();
                error=e.getClass().getSimpleName()
                    +(e.getMessage()==null?"":" - "+e.getMessage()); }
            final String err=error; final ArrayList<String> foundModels=models;
            ui.post(()->{
                prog.dismiss();
                if(foundModels.isEmpty()){
                    new AlertDialog.Builder(this).setTitle("Import failed")
                        .setMessage(err!=null?name+": "+err
                            :name+" has no models/ entries - not an Orange Cat "
                            +"model or backup zip.")
                        .setPositiveButton("OK",null).show();
                    return;
                }
                renameImportPopup(foundModels,0,new LinkedHashMap<>(),chosen->{
                    AlertDialog prog2=backupProgress("Importing "+name+"...");
                    new Thread(()->{
                        Backup.Result r=Backup.importModels(this,uri,name,chosen);
                        ui.post(()->{
                            prog2.dismiss();
                            if(r.ok&&"gallery".equals(screen)) showModelGallery();
                            backupResult(r);
                        });
                    }).start();
                });
            });
        }).start();
    }

    // ---------- Stream / Record ----------
    void showStreamChoice(){
        screen="streamChoice"; stopMic(); releaseLayerRuntime();
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setGravity(Gravity.CENTER); m.setPadding(dp(40),dp(20),dp(40),dp(20));
        TextView title=tv("Stream / Record Mode",28,ORANGE,true); title.setGravity(Gravity.CENTER);
        m.addView(title);
        Button active=btn("Active",v->enterStreamMode(false));
        Button bg=btn("Background",v->enterStreamMode(true));
        for(Button b:new Button[]{active,bg}){
            LinearLayout.LayoutParams p=lp(dp(420),dp(68),0);
            p.topMargin=dp(18); p.gravity=Gravity.CENTER_HORIZONTAL; m.addView(b,p);
        }
        TextView note=tv("Active: stay in app (screen capture NOT available).\nBackground: bubble over other apps, screen capture available.",
            14,LGREY,false);
        note.setGravity(Gravity.CENTER); note.setPadding(0,dp(20),0,0); m.addView(note);
        Button back=btn("← Back",v->showMenu());
        LinearLayout.LayoutParams bp=lp(dp(200),dp(56),0); bp.topMargin=dp(24);
        bp.gravity=Gravity.CENTER_HORIZONTAL; m.addView(back,bp);
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    void enterStreamMode(boolean background){
        connectAllChats();
        streamBackground=background; Engine.backgroundMode=background;
        ArrayList<String> act=activeSceneNames();
        String first=act.isEmpty()?null:act.get(0);
        if(first==null){
            JSONArray scenes=scenesStore();
            if(scenes.length()>0) first=scenes.optJSONObject(0).optString("name","Scene 1");
        }
        loadStreamScene(first==null?"Scene 1":first);
        preloadActiveScenes();
        showStreamMode();
        if(background&&sceneHasScreenLayer()&&Engine.projection==null)
            requestProjection("enter");
        if(!background){
            new AlertDialog.Builder(this).setTitle("Active mode")
                .setMessage("Screen capture is NOT available in Active mode.\nScreen Capture layers show the hexagon placeholder. Use Background mode to capture a single app or the whole screen.")
                .setPositiveButton("OK",null).show();
        }
        if(act.isEmpty()) toast("No active scenes set — set scenes Active in Scene Setup");
    }
    void loadStreamScene(String name){
        preservePlayers.clear();
        for(Layer l:layersSnapshot())
            if((l.type.equals("music")||l.type.equals("video"))&&l.player!=null
                    &&l.uri!=null&&!l.uri.isEmpty())
                preservePlayers.put(l.uri,l.player);
        releaseLayerRuntime();
        JSONArray scenes=scenesStore(); JSONObject found=null;
        for(int i=0;i<scenes.length();i++){
            JSONObject sc=scenes.optJSONObject(i);
            if(sc!=null&&name.equals(sc.optString("name"))){ found=sc; sceneIndex=i; break; }
        }
        streamSceneName=name; sceneName=name; Engine.currentSceneName=name;
        synchronized(layers){
            layers.clear(); selected=null; transform=null;
            if(found!=null){
                JSONArray ls=found.optJSONArray("layers");
                if(ls!=null) for(int i=0;i<ls.length();i++){
                    JSONObject o=ls.optJSONObject(i); if(o!=null) layers.add(layerFromJson(o));
                }
            }
        }
        normalizeMusicBottom();
        for(Layer l:layers){
            MediaPlayer kept=preservePlayers.remove(l.uri);
            if(kept!=null){ l.player=kept; applyAvProps(l); } // same file: no reset
        }
        for(MediaPlayer mp:preservePlayers.values()){
            try{ mp.stop(); mp.release(); }catch(Exception ignored){}
        }
        preservePlayers.clear();
        if(!layers.isEmpty()) selected=layers.get(0);
    }
    public void switchStreamScene(String name){
        ui.post(()->{
            if(name.equals(streamSceneName)) return;
            if(!prefs.getBoolean("transEnabled",true)||Engine.transitioning){
                doSwitchScene(name); return;
            }
            runTransition(()->doSwitchScene(name));
        });
    }
    void doSwitchScene(String name){
        loadStreamScene(name);
        if(screen.equals("streamMode")){ rebuildCanvas(); refreshStreamScenes(); updateStreamButtons(); }
        if(recorder!=null&&(Engine.recording||Engine.streaming))
            syncRecorderAudio(); // scene changed: re-route audio
        startMicIfNeeded();
        toast("Scene: "+name);
    }
    void runTransition(Runnable mid){
        Engine.transitioning=true;
        Engine.transitionBmp=randomTransitionBitmap(); // null = fade to black
        int fade=Math.max(0,prefs.getInt("transFadeMs",500));
        int hold=Math.max(1000,prefs.getInt("transHoldMs",1000));
        long start=System.currentTimeMillis();
        Runnable step=new Runnable(){ public void run(){
            long t=System.currentTimeMillis()-start;
            if(t<fade){
                Engine.transitionAlpha=fade==0?1f:(float)t/fade;
                if(transitionView!=null) transitionView.invalidate();
                ui.postDelayed(this,16);
            }else if(t<fade+hold){
                if(Engine.transitionAlpha<1f){
                    Engine.transitionAlpha=1f;
                    if(transitionView!=null) transitionView.invalidate();
                    mid.run(); // rebuild new scene under cover
                    if(transitionView!=null) transitionView.bringToFront();
                }
                ui.postDelayed(this,16);
            }else if(t<fade*2+hold){
                Engine.transitionAlpha=1f-(float)(t-fade-hold)/Math.max(1,fade);
                if(transitionView!=null) transitionView.invalidate();
                ui.postDelayed(this,16);
            }else{
                Engine.transitionAlpha=0f; Engine.transitioning=false;
                if(transitionView!=null) transitionView.invalidate();
            }
        } };
        ui.post(step);
    }
    void showStreamMode(){
        screen="streamMode"; requestMediaPerms();
        root.removeAllViews(); root.setBackgroundColor(Color.rgb(30,30,34));
        LinearLayout main=row(); main.setPadding(dp(10),dp(10),dp(10),dp(10));
        LinearLayout left=col();
        TextView h=tv((streamBackground?"Background":"Active")+" — "+streamSceneName+" — 1920 × 1080",
            20,Color.WHITE,true);
        h.setGravity(Gravity.CENTER_VERTICAL); left.addView(h,lp(-1,dp(48),0));
        canvas=new FrameLayout(this); canvas.setBackgroundColor(Color.BLACK);
        canvas.setClipChildren(true); attachCanvasLayout();
        TextView cl=tv("1920 × 1080",13,Color.GRAY,false); cl.setPadding(dp(8),dp(4),0,0);
        canvas.addView(cl,new FrameLayout.LayoutParams(-2,-2));
        overlay=new TransformOverlay(this); overlay.setVisibility(View.GONE);
        left.addView(canvas,lp(-1,0,2.6f));
        // properties area: Record / Stream / Streaming Options
        LinearLayout props=col(); props.setPadding(dp(12),dp(10),dp(12),dp(10));
        props.setBackground(roundStroke(PANEL,ORANGE,14));
        // Tabs: Record | Stream | Stream Outputs. One panel below,
        // action button bottom-right of panel (circled area).
        LinearLayout br=row();
        recordTabBtn=btn("Record",v->showPrepTab("record"));
        streamTabBtn=btn("Stream",v->showPrepTab("stream"));
        outputsTabBtn=btn("Stream Outputs",v->showPrepTab("outputs"));
        LinearLayout.LayoutParams b1=lp(0,dp(54),1); b1.rightMargin=dp(8);
        LinearLayout.LayoutParams b2=lp(0,dp(54),1); b2.rightMargin=dp(8);
        br.addView(recordTabBtn,b1); br.addView(streamTabBtn,b2);
        br.addView(outputsTabBtn,lp(0,dp(54),1));
        props.addView(br);
        ScrollView prepSv=new ScrollView(this);
        prepScroll=prepSv; prepSv.setFillViewport(true);
        prepPanel=col(); prepPanel.setPadding(dp(4),dp(6),dp(4),dp(2));
        prepSv.addView(prepPanel);
        LinearLayout.LayoutParams psvp=lp(-1,0,1); psvp.topMargin=dp(6);
        props.addView(prepSv,psvp);
        streamStatus=tv(Engine.recording?"Recording…":
            (streamBackground?"Background mode: Record sends app to background with bubble.":
            "Active mode: screen capture NOT available (hexagon placeholder)."),13,LGREY,false);
        streamStatus.setPadding(0,dp(4),0,0); props.addView(streamStatus);
        LinearLayout actRow=row(); actRow.setGravity(Gravity.CENTER_VERTICAL);
        View actSpacer=new View(this); actRow.addView(actSpacer,lp(0,dp(10),1));
        prepActionBtn=btn("● Record",v->onPrepAction());
        actRow.addView(prepActionBtn,lp(dp(300),dp(56),0));
        LinearLayout.LayoutParams arp=lp(-1,-2,0); arp.topMargin=dp(6);
        props.addView(actRow,arp);
        recordBtn=prepActionBtn; streamBtn=prepActionBtn;
        left.addView(props,lp(-1,0,1.35f));
        main.addView(left,lp(0,-1,3));
        // right: Mute Mic + Back top, active scenes below
        LinearLayout right=col(); right.setBackground(roundBg(GREY,14));
        right.setPadding(dp(10),dp(10),dp(10),dp(10));
        LinearLayout.LayoutParams rp=lp(0,-1,1); rp.leftMargin=dp(10);
        LinearLayout top=row();
        muteBtn=btn(Engine.micMuted?"Unmute Mic":"Mute Mic",v->{
            Engine.micMuted=!Engine.micMuted; updateStreamButtons();
            toast(Engine.micMuted?"Mic muted":"Mic unmuted");
        });
        streamBackBtn=btn("Back",v->{
            if(Engine.recording||Engine.streaming) return;
            confirm("Leave Stream / Record?","Go back to the main screen?",this::showMenu);
        });
        LinearLayout.LayoutParams mp=lp(0,dp(54),1); mp.rightMargin=dp(8);
        top.addView(muteBtn,mp); top.addView(streamBackBtn,lp(0,dp(54),1));
        right.addView(top);
        TextView lh=tv("Active scenes (double-tap to switch, drag ≡ or ↑↓ arrange)",14,Color.WHITE,true);
        lh.setPadding(0,dp(12),0,dp(6)); right.addView(lh);
        ScrollView sv=new ScrollView(this); streamSceneList=col(); sv.addView(streamSceneList);
        right.addView(sv,lp(-1,0,1));
        // Mic gain above transition window (bottom right of prep page)
        TextView gainLabel=tv("Mic gain "+Math.round(Engine.micGain*100)+"%",14,Color.WHITE,true);
        right.addView(gainLabel);
        SeekBar gain=new SeekBar(this); gain.setMax(200);
        gain.setProgress(Math.round(Engine.micGain*100));
        gain.setOnSeekBarChangeListener(seek(v->{
            Engine.micGain=v/100f;
            prefs.edit().putFloat("micGain",Engine.micGain).apply();
            gainLabel.setText("Mic gain "+v+"%");
        }));
        right.addView(gain);
        LinearLayout tw=col(); tw.setBackground(roundStroke(PANEL,ORANGE,14));
        tw.setPadding(dp(10),dp(8),dp(10),dp(8));
        tw.addView(tv("Transition",15,ORANGE,true));
        CheckBox transOn=new CheckBox(this); transOn.setText("Transitions on (off = cut)");
        transOn.setTextColor(Color.WHITE);
        transOn.setChecked(prefs.getBoolean("transEnabled",true));
        transOn.setOnCheckedChangeListener((b,on)->
            prefs.edit().putBoolean("transEnabled",on).apply());
        tw.addView(transOn);
        TextView fadeLabel=tv("Fade "+prefs.getInt("transFadeMs",500)+"ms",13,LGREY,false);
        tw.addView(fadeLabel);
        SeekBar fade=new SeekBar(this); fade.setMax(1500);
        fade.setProgress(prefs.getInt("transFadeMs",500));
        fade.setOnSeekBarChangeListener(seek(v->{
            prefs.edit().putInt("transFadeMs",v).apply();
            fadeLabel.setText("Fade "+v+"ms");
        }));
        tw.addView(fade);
        TextView holdLabel=tv("Hold "+prefs.getInt("transHoldMs",1000)+"ms",13,LGREY,false);
        tw.addView(holdLabel);
        SeekBar hold=new SeekBar(this); hold.setMax(3000);
        hold.setProgress(prefs.getInt("transHoldMs",1000));
        hold.setOnSeekBarChangeListener(seek(v->{
            prefs.edit().putInt("transHoldMs",Math.max(1000,v)).apply();
            holdLabel.setText("Hold "+Math.max(1000,v)+"ms");
        }));
        tw.addView(hold);
        tw.addView(smallBtn("Test transition",v->{
            if(!Engine.transitioning) runTransition(()->{});
        }),lp(-1,dp(44),0));
        LinearLayout.LayoutParams twp=lp(-1,-2,0); twp.topMargin=dp(8);
        right.addView(tw,twp);
        main.addView(right,rp);
        root.addView(main,new FrameLayout.LayoutParams(-1,-1));
        rebuildCanvas(); refreshStreamScenes(); showPrepTab(prepTab); updateStreamButtons();
        canvas.post(this::layoutLayers);
        startMicIfNeeded(); startPngTick();
    }
    void refreshStreamScenes(){
        if(streamSceneList==null) return;
        streamSceneList.removeAllViews();
        ArrayList<String> act=activeSceneNames();
        if(act.isEmpty()){
            streamSceneList.addView(tv("No active scenes.\nSet scenes Active in Scene Setup.",14,LGREY,false));
            return;
        }
        for(int i=0;i<act.size();i++){
            String name=act.get(i); final int idx=i;
            LinearLayout r=row(); r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(10),dp(6),dp(6),dp(6));
            r.setBackground(roundBg(name.equals(streamSceneName)?ORANGE:ROW,14));
            TextView nm=tv(name,16,Color.WHITE,name.equals(streamSceneName));
            nm.setPadding(0,dp(10),0,dp(10));
            TextView activeHandle=dragHandle();
            r.addView(activeHandle,lp(-2,-2,0));
            java.util.function.IntConsumer activeCommit=target->{
                ArrayList<String> order=new ArrayList<>(act);
                String moved=order.remove(idx);
                order.add(Math.max(0,Math.min(order.size(),target)),moved);
                saveActiveSceneNames(order); refreshStreamScenes();
            };
            activeHandle.setOnTouchListener(
                new GhostDrag(r,streamSceneList,idx,false,null,activeCommit));
            GhostDrag activeLong=new GhostDrag(
                r,streamSceneList,idx,true,null,activeCommit);
            GestureDetector gd=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
                public boolean onDoubleTap(MotionEvent e){ switchStreamScene(name); return true; }
                public void onLongPress(MotionEvent e){ activeLong.begin(e.getRawY()); }
            });
            nm.setOnTouchListener((v,e)->{
                if(activeLong.dragging){ activeLong.onTouch(v,e); return true; }
                gd.onTouchEvent(e); activeLong.onTouch(v,e); return true;
            });
            r.addView(nm,lp(0,-2,1));
            r.addView(smallBtn("↑",v->moveActiveScene(idx,-1)));
            r.addView(smallBtn("↓",v->moveActiveScene(idx,1)));
            LinearLayout.LayoutParams p=lp(-1,-2,0); p.bottomMargin=dp(6);
            streamSceneList.addView(r,p);
        }
    }
    void moveActiveScene(int idx,int dir){
        ArrayList<String> act=activeSceneNames();
        int j=idx+dir; if(j<0||j>=act.size()) return;
        Collections.swap(act,idx,j); saveActiveSceneNames(act); refreshStreamScenes();
    }
    void showPrepTab(String tab){
        prepTab=tab;
        if(recordTabBtn!=null){
            recordTabBtn.setBackground(roundBg(tab.equals("record")?ORANGE:Color.rgb(74,55,133),18));
            streamTabBtn.setBackground(roundBg(tab.equals("stream")?ORANGE:Color.rgb(74,55,133),18));
            outputsTabBtn.setBackground(roundBg(tab.equals("outputs")?ORANGE:Color.rgb(74,55,133),18));
        }
        if(prepPanel==null){ updateStreamButtons(); return; }
        prepPanel.removeAllViews();
        // Always start at the top: a retained scroll position could hide
        // the first output row(s) (e.g. Twitch) above the panel.
        if(prepScroll!=null) prepScroll.post(()->prepScroll.scrollTo(0,0));
        if(tab.equals("record")){
            LinearLayout qrow=row(); qrow.setGravity(Gravity.CENTER_VERTICAL);
            qrow.addView(tv("Recording quality  ",15,Color.WHITE,true));
            qrow.addView(qualitySpinner(),lp(dp(240),dp(50),0));
            prepPanel.addView(qrow);
            prepPanel.addView(tv("Records this scene to MP4 (1920x1080).",13,LGREY,false));
        }else if(tab.equals("stream")){
            prepPanel.addView(vodCheck());
            LinearLayout qrow=row(); qrow.setGravity(Gravity.CENTER_VERTICAL);
            qrow.addView(tv("Recording quality  ",15,Color.WHITE,true));
            qrow.addView(qualitySpinner(),lp(dp(240),dp(50),0));
            prepPanel.addView(qrow);
            prepPanel.addView(tv("Stream Outputs tab chooses where the feed goes.",13,LGREY,false));
        }else{
            // Every connected account/channel gets its own row + toggle:
            // multiple YouTube channels (1 channel = 1 entry), multiple
            // Twitch accounts and Custom profiles all listed, no
            // per-platform collapsing.
            // ALL accounts listed (Twitch + every YouTube channel +
            // Custom), in a scrollable panel starting at the top, each
            // row with a + button for stream setup (0.16).
            ArrayList<JSONObject> accts=Accounts.list(this,null);
            prepPanel.addView(tv("Stream Outputs ("+accts.size()+" connected)",17,ORANGE,true));
            prepPanel.addView(tv("Tick where the feed goes. + sets up that stream "
                +"(Twitch title/category/tags, YouTube broadcast, Custom profile). "
                +"Scroll for more outputs.",13,LGREY,false));
            if(accts.isEmpty())
                prepPanel.addView(tv("No connected accounts. Add in Connection.",14,LGREY,false));
            for(JSONObject a:accts){
                final JSONObject acct=a;
                final String acctId=a.optString("id");
                LinearLayout outRow=row(); outRow.setGravity(Gravity.CENTER_VERTICAL);
                CheckBox c=new CheckBox(this);
                String suffix=a.optBoolean("readOnly")?" — read-only chat"
                    :("YouTube".equals(a.optString("platform"))
                        &&"none".equals(a.optString("rtmpOutputId")))
                        ?" — chat only (RTMP: None)"
                    :("YouTube".equals(a.optString("platform"))
                        &&!a.optString("pendingBroadcastId").isEmpty())
                        ?" — broadcast ready: "+a.optString("pendingBroadcastTitle"):"";
                c.setText(Accounts.label(a)+suffix);
                c.setTextColor(Color.WHITE); c.setTextSize(16);
                c.setChecked(a.optBoolean("outputOn",true));
                c.setEnabled(!a.optBoolean("readOnly"));
                c.setOnCheckedChangeListener((b,on)->
                    Accounts.setOutputOn(this,acctId,on));
                outRow.addView(c,lp(0,dp(56),1));
                Button plus=btn("+",v->outputSetup(acct));
                plus.setTextSize(22);
                plus.setContentDescription("Set up "+Accounts.label(acct));
                plus.setPadding(dp(6),dp(4),dp(6),dp(4));
                outRow.addView(plus,lp(dp(58),dp(52),0));
                LinearLayout.LayoutParams orp=lp(-1,-2,0);
                orp.topMargin=dp(4); prepPanel.addView(outRow,orp);
            }
        }
        updateStreamButtons();
    }
    void onPrepAction(){
        if(prepTab.equals("record")) onRecordButton();
        else if(Engine.streaming) stopStream();
        else confirmStreamNow();
    }
    void updateStreamButtons(){
        if(prepActionBtn!=null) prepActionBtn.setText(
            prepTab.equals("record")
                ?(Engine.recording?"⏹ Stop Recording":"● Record")
                :(Engine.streaming?"⏹ Stop Stream":"Stream Now"));
        if(muteBtn!=null) muteBtn.setText(Engine.micMuted?"Unmute Mic":"Mute Mic");
        if(streamBackBtn!=null){
            boolean busy=Engine.recording||Engine.streaming;
            streamBackBtn.setEnabled(!busy);
            streamBackBtn.setBackground(roundBg(busy?Color.rgb(90,90,90):ORANGE,18));
            streamBackBtn.setTextColor(busy?Color.rgb(180,180,180):Color.WHITE);
        }
        if(streamStatus!=null&&(Engine.recording||Engine.streaming))
            streamStatus.setText((Engine.streaming?"Streaming ":"")+(Engine.recording?"Recording ":"")+streamSceneName+"…");
    }
    ArrayList<Layer> layersSnapshot(){
        synchronized(layers){ return new ArrayList<>(layers); }
    }
    boolean sceneHasScreenLayer(){
        for(Layer l:layersSnapshot()) if(l.type.equals("screen")) return true;
        return false;
    }
    boolean ensureOverlayPerm(){
        if(android.provider.Settings.canDrawOverlays(this)) return true;
        new AlertDialog.Builder(this).setTitle("Display over other apps")
            .setMessage("Background mode needs permission to show the bubble above other apps. Allow it, then try again.")
            .setPositiveButton("Open Settings",(d,w)->{
                Intent i=new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:"+getPackageName()));
                startActivity(i);
            }).setNegativeButton("Cancel",null).show();
        return false;
    }
    void requestProjection(String pending){
        pendingProjection=pending;
        try{
            android.media.projection.MediaProjectionManager mpm=
                (android.media.projection.MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(mpm.createScreenCaptureIntent(),REQ_PROJECTION);
            toast("Choose single app or whole screen to share");
        }catch(Throwable e){ pendingProjection="none";
            toast("Screen capture unavailable: "+e.getMessage()); }
    }
    public void requestRecordTarget(){
        ui.post(()->{
            try{
                if(pendingProjection.equals("retarget")) return;
                Intent i=new Intent(this,MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(i);
                // Consent must be launched from a resumed activity;
                // retry briefly instead of firing at 350ms blind.
                final int[] tries={0};
                Runnable attempt=new Runnable(){ public void run(){
                    if(activityResumed){ requestProjection("retarget"); return; }
                    if(++tries[0]>12){
                        toast("Record target: open the app and try again");
                        if(Engine.recording||Engine.streaming) moveTaskToBack(true);
                        return;
                    }
                    ui.postDelayed(this,250);
                } };
                ui.postDelayed(attempt,350);
            }catch(Throwable e){
                android.util.Log.e("OCB","record target failed",e);
                toast("Record target failed: "+e.getMessage());
            }
        });
    }
    void onRecordButton(){
        if(Engine.recording){ stopRecordingAndSave(); return; }
        long free=freeStorageBytes();
        if(free>=0&&free<2_000_000_000L){
            new AlertDialog.Builder(this).setTitle("Storage warning")
                .setMessage("Only "+String.format(Locale.US,"%.1f",free/1e9)
                    +" GB free. Recording at 1080p uses roughly 0.5-1 GB per 10 minutes. Record anyway?")
                .setPositiveButton("Record anyway",(d,w)->onRecordButtonConfirmed())
                .setNegativeButton("Cancel",null).show();
            return;
        }
        onRecordButtonConfirmed();
    }
    long freeStorageBytes(){
        try{
            android.os.StatFs st=new android.os.StatFs(getCacheDir().getAbsolutePath());
            return st.getAvailableBytes();
        }catch(Exception e){ return -1; }
    }
    void onRecordButtonConfirmed(){
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                !=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestMediaPerms(); toast("Microphone permission needed to record"); return;
        }
        if(streamBackground){
            if(!ensureOverlayPerm()) return;
            // Always trigger screen permission on Record in Background
            // (even if starting scene has no capture layer): any active
            // scene switched to later may need it, prepared in advance.
            if(Engine.projection==null){
                requestProjection("record"); return;
            }
            startBackgroundRecording();
        }else startRecordingInternal();
    }
    void onStreamButton(){ showPrepTab("stream"); }
    void toggleOutputsPanel(){ showPrepTab("outputs"); }
    ArrayList<JSONObject> enabledOutputs(){
        // All enabled accounts fan out: dedupe by account id only,
        // never by platform (two YouTube channels both stream).
        ArrayList<JSONObject> out=new ArrayList<>();
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(JSONObject a:Accounts.list(this,null)){
            String id=a.optString("id");
            if(!id.isEmpty()&&!seen.add(id)) continue;
            if(a.optBoolean("outputOn",true)&&!a.optBoolean("readOnly")
                &&!("YouTube".equals(a.optString("platform"))
                    &&"none".equals(a.optString("rtmpOutputId")))) out.add(a);
        }
        return out;
    }
    void confirmStreamNow(){
        ArrayList<JSONObject> outs=enabledOutputs();
        if(outs.isEmpty()){
            new AlertDialog.Builder(this).setTitle("No stream outputs on")
                .setMessage("Turn on at least one platform in Stream Outputs, or add an account in Connection.")
                .setPositiveButton("Stream Outputs",(d,w)->toggleOutputsPanel())
                .setNegativeButton("Cancel",null).show();
            return;
        }
        StringBuilder sb=new StringBuilder("Stream will be starting on:\n");
        for(JSONObject a:outs) sb.append(Accounts.label(a)).append("\n");
        if(prefs.getBoolean("recordVod",true))
            sb.append("\nRecord VOD: on (").append(recordQuality()).append(")");
        new AlertDialog.Builder(this).setTitle("Start stream?")
            .setMessage(sb.toString())
            .setPositiveButton("OK",(d,w)->beginStream())
            .setNegativeButton("Cancel",null).show();
    }
    void beginStream(){
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                !=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestMediaPerms(); toast("Microphone permission needed to stream"); return;
        }
        if(streamBackground){
            if(!ensureOverlayPerm()) return;
            if(Engine.projection==null){ requestProjection("stream"); return; }
        }
        startStreamInternal();
    }
    void onProjectionResult(int res,Intent data){
        String pending=pendingProjection; pendingProjection="none";
        if(res!=RESULT_OK||data==null){
            toast("Screen capture cancelled");
            if(pending.equals("retarget")&&(Engine.recording||Engine.streaming))
                moveTaskToBack(true);
            return;
        }
        // Service owns sequence: FGS mediaProjection -> getMediaProjection
        // -> callback -> createVirtualDisplay. No projection calls here.
        Intent i=new Intent(this,BubbleService.class);
        i.setAction(BubbleService.ACTION_PROJECTION);
        i.putExtra("resultCode",res); i.putExtra("data",data);
        pendingProjection=pending; // consumed in onCaptureReady
        try{
            if(Engine.bubbleServiceRunning) startService(i);
            else if(Build.VERSION.SDK_INT>=26) startForegroundService(i);
            else startService(i);
        }catch(Throwable e){
            pendingProjection="none";
            toast("Screen capture failed: "+e.getMessage());
        }
    }
    public void onCaptureReady(){
        ui.post(()->{
            try{
                String pending=pendingProjection; pendingProjection="none";
                toast("Screen capture live");
                if(recorder!=null){
                    recorder.updateProjection(Engine.projection);
                    syncRecorderAudio(); // target changed: re-route
                }
                // Rebuilding canvas/layers while encoder threads draw
                // races player/webview release; only rebuild when idle.
                if(screen.equals("streamMode")&&!Engine.recording&&!Engine.streaming){
                    rebuildCanvas(); canvas.post(this::layoutLayers);
                }
                if(pending.equals("record")) startBackgroundRecording();
                else if(pending.equals("stream")) startStreamInternal();
                else if(pending.equals("retarget")){
                    if(Engine.recording||Engine.streaming) moveTaskToBack(true);
                }
            }catch(Throwable e){
                android.util.Log.e("OCB","capture ready failed",e);
                toast("Screen capture error: "+e.getMessage());
            }
        });
    }
    public void onCaptureFailed(String msg){
        ui.post(()->{ pendingProjection="none";
            toast("Screen capture failed: "+msg); updateStreamButtons(); });
    }
    // If BubbleService already running, plain startService: no new
    // startForegroundService() 5-second obligation and no re-asserting
    // FGS types from background (research: DidNotStartInTime +
    // while-in-use microphone SecurityException on stop/retarget paths).
    void startBubbleAction(String action){
        Intent i=new Intent(this,BubbleService.class);
        i.setAction(action);
        try{
            if(Engine.bubbleServiceRunning) startService(i);
            else if(Build.VERSION.SDK_INT>=26) startForegroundService(i);
            else startService(i);
        }catch(Throwable e){
            android.util.Log.e("OCB","bubble service "+action+" failed",e);
            toast("Bubble failed: "+e.getMessage());
        }
    }
    void startBubbleService(){ startBubbleAction(BubbleService.ACTION_SHOW_BUBBLE); }
    // 0.27 (Cat: "Recording started, bubble did not appear"): the
    // bubble pops up whenever recording or streaming is active, in
    // Active mode too — previously it only appeared in Background
    // mode. Needs the overlay permission; without it, say so once.
    boolean bubblePermToastShown=false;
    void showBubbleForSession(){
        if(android.provider.Settings.canDrawOverlays(this)){
            startBubbleService();
        }else if(!bubblePermToastShown){
            bubblePermToastShown=true;
            toast("Allow 'Display over other apps' for the bubble during recording/streaming");
        }
    }
    void startBackgroundRecording(){
        Engine.backgroundMode=true;
        if(startRecordingInternal()){
            startBubbleService();
            toast("Recording in background — tap the cat bubble");
            moveTaskToBack(true);
        }
    }
    public void endBackgroundRecording(){
        ui.post(()->{
            try{
                if(endingSession) return; // double-tap End guard
                endingSession=true;
                boolean wasRecording=Engine.recording;
                if(Engine.streaming) stopStreamInternal();
                if(wasRecording){
                    // Serialised in stopRecordingAndSave: muxer stop ->
                    // encoder stop -> save off UI thread -> then UI.
                    stopRecordingAndSave(()->{
                        endingSession=false;
                        bringToFrontAndShowStream();
                    });
                }else{
                    maybeStopEncoder(()->{
                        endingSession=false;
                        hideBubbleService();
                        bringToFrontAndShowStream();
                    });
                }
            }catch(Throwable e){
                endingSession=false;
                android.util.Log.e("OCB","end background failed",e);
                toast("End failed: "+e.getMessage());
            }
        });
    }
    void bringToFrontAndShowStream(){
        ui.post(()->{
            try{
                Intent i=new Intent(this,MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(i);
                if(screen.equals("streamMode")){
                    // Display last used scene properly: reload it fresh
                    // (runtime views may be stale/released after End)
                    // and relayout once the window has a real size.
                    if(streamSceneName!=null&&!streamSceneName.isEmpty())
                        loadStreamScene(streamSceneName);
                    showStreamMode();
                    layoutRetries=0;
                    ui.postDelayed(this::layoutLayers,350);
                    ui.postDelayed(this::layoutLayers,900);
                }
                updateStreamButtons();
            }catch(Throwable e){ android.util.Log.e("OCB","bring front failed",e); }
        });
    }
    public void endStreamFromBubble(){
        ui.post(()->{
            try{
                stopStream();
                if(!Engine.recording) bringToFrontAndShowStream();
            }catch(Throwable e){ android.util.Log.e("OCB","end stream failed",e); }
        });
    }
    // Bubble Settings > Start Recording (0.16): works while streaming
    // (VOD-style, recording starts alongside the stream on the same
    // encoder) and while not recording at all. Reuses the existing
    // record start path.
    public void startRecordingFromBubble(){
        ui.post(()->{
            try{
                if(Engine.recording){ toast("Already recording"); return; }
                boolean wasStreaming=Engine.streaming;
                if(startRecordingInternal()){
                    if(wasStreaming) vodRecording=true; // End Stream saves it
                    startBubbleService();
                    toast(wasStreaming
                        ?"Recording started (stream continues)"
                        :"Recording started");
                }
            }catch(Throwable e){
                android.util.Log.e("OCB","start recording from bubble failed",e);
                toast("Start recording failed: "+e.getMessage());
            }
        });
    }
    // Bubble Settings > End Recording: while streaming, end only the
    // recording and keep streaming/background; recording-only keeps the
    // existing end-session-and-return flow.
    public void endRecordingFromBubble(){
        ui.post(()->{
            try{
                if(!Engine.recording){ toast("Not recording"); return; }
                if(Engine.streaming){
                    vodRecording=false;
                    stopRecordingAndSave();
                    toast("Recording ended — stream continues");
                }else{
                    endBackgroundRecording();
                }
            }catch(Throwable e){
                android.util.Log.e("OCB","end recording from bubble failed",e);
                toast("End recording failed: "+e.getMessage());
            }
        });
    }
    public Bitmap capturePreviewScreenshot(){
        try{
            Bitmap b=Bitmap.createBitmap(1920,1080,Bitmap.Config.ARGB_8888);
            drawSceneToCanvas(new Canvas(b),1920,1080);
            String stamp=new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US)
                .format(new java.util.Date());
            ContentValues v=new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME,"OrangeCatBroadcaster-"+stamp+".png");
            v.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH,"DCIM/Orange Cat Broadcaster Test/Screenshots");
            if(Build.VERSION.SDK_INT>=29) v.put(MediaStore.Images.Media.IS_PENDING,1);
            Uri dest=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            if(dest!=null){
                try(OutputStream out=getContentResolver().openOutputStream(dest)){
                    b.compress(Bitmap.CompressFormat.PNG,100,out);
                }
                if(Build.VERSION.SDK_INT>=29){
                    ContentValues done=new ContentValues();
                    done.put(MediaStore.Images.Media.IS_PENDING,0);
                    getContentResolver().update(dest,done,null,null);
                }
            }
            return b;
        }catch(Exception e){
            toast("Screenshot failed: "+e.getMessage()); return null;
        }
    }
    // Audio sources from scene layers: music AND video layer audio tracks
    // (0.04 only mixed music). Start position syncs to the layer player.
    boolean sceneHasWebLayer(){
        for(Layer l:layersSnapshot()) if(l.type.equals("web")) return true;
        return false;
    }
    boolean sceneHasMediaLayer(){
        for(Layer l:layersSnapshot())
            if(l.type.equals("music")||l.type.equals("video")) return true;
        return false;
    }
    // 0.28Test double-audio fix (Cat): a live Screen Capture layer
    // in the current scene means screen-capture audio is the only
    // non-mic source (scene music/video/web decoded audio OFF, it is
    // already inside the capture). No screen layer in the scene, or
    // capture not live (Active mode / changing target / projection
    // stopped) means scene-assets audio only, no internal capture.
    // Re-evaluated on scene switch, target change and capture
    // start/stop, so changing either flips the routing live.
    boolean screenCaptureLive(){
        return streamBackground&&Engine.projection!=null&&sceneHasScreenLayer();
    }
    void syncRecorderAudio(){
        if(recorder==null) return;
        recorder.updateMediaSpecs(mediaSpecs());
        boolean screenLive=screenCaptureLive();
        recorder.setAudioRouting(screenLive,
            !screenLive&&streamBackground&&Engine.projection!=null
                &&sceneHasWebLayer()&&!sceneHasMediaLayer());
    }
    public void onProjectionStopped(){
        ui.post(()->{
            if(recorder!=null){
                recorder.updateProjection(null);
                syncRecorderAudio(); // scene assets back on
            }
        });
    }
    ArrayList<Recorder.MediaSpec> mediaSpecs(){
        ArrayList<Recorder.MediaSpec> specs=new ArrayList<>();
        // 0.25 (Cat: scene audio playing but not recorded, music AND
        // video layers): music/video layers are ALWAYS decoded into
        // the mix. The old web-layer exclusion dropped them entirely
        // and relied on own-app playback capture, which can capture
        // nothing. Web capture is now only used when the scene has a
        // web layer and no music/video layer to double-count.
        for(Layer l:layersSnapshot()){
            if(!(l.type.equals("music")||l.type.equals("video"))) continue;
            if(l.uri==null||l.uri.isEmpty()) continue;
            long pos=0;
            try{ if(l.player!=null) pos=l.player.getCurrentPosition(); }
            catch(Exception ignored){}
            Recorder.MediaSpec spec=new Recorder.MediaSpec(Uri.parse(l.uri),l.loop,l.mute,
                l.volume,pos,l.name);
            spec.isVideo=l.type.equals("video");
            specs.add(spec);
        }
        return specs;
    }
    long recordStartedAt; Runnable recordStatusTick;
    String levelBar(double rms){
        // Same much-more-sensitive scale as the bubble meters (0.16):
        // -70dB empty .. -10dB full.
        double frac=rms<=0.00003?0
            :Math.min(1,Math.max(0,(20*Math.log10(rms)+70)/60.0));
        int n=(int)Math.round(frac*10);
        StringBuilder b=new StringBuilder();
        for(int i=0;i<10;i++) b.append(i<n?"▓":"░");
        return b.toString();
    }
    void startRecordStatusTick(){
        if(recordStatusTick!=null) ui.removeCallbacks(recordStatusTick);
        recordStartedAt=System.currentTimeMillis();
        recordStatusTick=new Runnable(){
            public void run(){
                if((!Engine.recording&&!Engine.streaming)||recorder==null) return;
                if(streamStatus!=null&&screen.equals("streamMode")){
                    long sec=(System.currentTimeMillis()-recordStartedAt)/1000;
                    String txt=String.format(Locale.US,
                        "● Recording %s %02d:%02d  Mic %s%s  Media %s",
                        streamSceneName,sec/60,sec%60,
                        levelBar(recorder.micRms),
                        Engine.micMuted?" (muted)":"",
                        levelBar(Math.max(recorder.mediaRms,recorder.captureRms)));
                    if(recorder.isScreenCaptureAudio())
                        txt+="  Screen audio "+levelBar(recorder.captureRms)
                            +" (scene audio off)";
                    else if(streamBackground&&Engine.projection!=null)
                        txt+="  Internal "+levelBar(recorder.captureRms);
                    if(recorder.micError!=null) txt+="\n⚠ "+recorder.micError;
                    else if(recorder.mediaError!=null) txt+="\n⚠ "+recorder.mediaError;
                    else if(recorder.captureError!=null&&streamBackground)
                        txt+="\n⚠ "+recorder.captureError;
                    streamStatus.setText(txt);
                }
                ui.postDelayed(this,400);
            }
        };
        ui.post(recordStatusTick);
    }
    boolean ensureEncoder(){
        if(recorder!=null&&encoderStarted) return true;
        try{
            stopMicAndWait();
            recorder=new Recorder(this,1920,1080,
                (c,w,h)->drawSceneToCanvas(c,w,h),
                (rms,pcm,n)->onRecorderLevel(rms,pcm,n),
                mediaSpecs(),
                streamBackground?Engine.projection:null);
            recorder.setVideoBitrate(qualityBitrate());
            boolean screenLive=screenCaptureLive();
            recorder.setAudioRouting(screenLive,
                !screenLive&&streamBackground&&Engine.projection!=null
                    &&sceneHasWebLayer()&&!sceneHasMediaLayer());
            recorder.start(null);
            encoderStarted=true;
            // Mic FGS (microphone type) asserted now, while the activity
            // is visible, so mic/meter/PNG mouth keep working when
            // other apps come to the foreground. Recorder updates
            // Engine.micLevel + mouth from its own threads and the
            // bubble Audio poll runs in the service, all independent of
            // MainActivity lifecycle.
            if(activityResumed||Engine.bubbleServiceRunning)
                startBubbleAction(BubbleService.ACTION_MIC_FGS);
            Engine.currentSceneName=streamSceneName;
            startPngTick(); startRecordStatusTick();
            return true;
        }catch(Exception e){
            android.util.Log.e("OCB","start encoder failed",e);
            toast("Could not start: "+e.getMessage());
            recorder=null; encoderStarted=false; startMicIfNeeded();
            return false;
        }
    }
    void stopMicFgsIfIdle(){
        if(Engine.recording||Engine.streaming||encoderStarted) return;
        if(Engine.projection!=null||streamBackground) return;
        if(Engine.bubbleServiceRunning)
            startBubbleAction(BubbleService.ACTION_STOP_CAPTURE);
    }
    void maybeStopEncoder(){ maybeStopEncoder(null); }
    void maybeStopEncoder(Runnable done){
        if(Engine.recording||Engine.streaming){
            if(done!=null) ui.post(done); return;
        }
        Recorder r=recorder; recorder=null; encoderStarted=false;
        if(recordStatusTick!=null) ui.removeCallbacks(recordStatusTick);
        if(r==null){
            ui.post(()->{ stopMicFgsIfIdle(); startMicIfNeeded();
                if(done!=null) done.run(); });
            return;
        }
        stoppingEncoder=true;
        new Thread(()->{
            try{ r.stop(); }catch(Throwable e){
                android.util.Log.e("OCB","encoder stop failed",e); }
            stoppingEncoder=false;
            // Mouth mic only AFTER recorder mic fully released.
            ui.post(()->{ stopMicFgsIfIdle(); startMicIfNeeded();
                if(done!=null) done.run(); });
        },"ocb-stop-encoder").start();
    }
    boolean startRecordingInternal(){
        connectAllChats(); // Twitch chat even recording only; YouTube streaming only
        try{
            Engine.recording=true;
            if(!ensureEncoder()){ Engine.recording=false; return false; }
            // 0.25: sync the mix to the CURRENT scene (music + video +
            // mic) even if the encoder was already running.
            syncRecorderAudio();
            recordTempFile=new java.io.File(getCacheDir(),
                "ocb-"+System.currentTimeMillis()+".mp4");
            ParcelFileDescriptor pfd=ParcelFileDescriptor.open(recordTempFile,
                ParcelFileDescriptor.MODE_CREATE|ParcelFileDescriptor.MODE_TRUNCATE
                |ParcelFileDescriptor.MODE_READ_WRITE);
            recorder.startRecordingFile(pfd);
            try{ pfd.close(); }catch(Exception e){}
            updateStreamButtons();
            showBubbleForSession(); // 0.27: bubble in Active too
            toast("Recording started");
            return true;
        }catch(Exception e){
            android.util.Log.e("OCB","start recording failed",e);
            toast("Could not start recording: "+e.getMessage());
            Engine.recording=false; maybeStopEncoder(); updateStreamButtons();
            return false;
        }
    }
    void startStreamInternal(){
        connectAllChats();
        ArrayList<JSONObject> outs=enabledOutputs();
        if(outs.isEmpty()){ toast("No stream outputs on"); return; }
        toast("Connecting stream outputs…");
        Engine.streaming=true;
        connectAllChats(); // now streaming: YouTube chat capture starts
        if(!ensureEncoder()){ Engine.streaming=false; connectAllChats(); return; }
        syncRecorderAudio(); // current scene audio mix + routing
        // Record VOD: record the stream at recording quality.
        if(prefs.getBoolean("recordVod",true)&&!Engine.recording){
            try{
                Engine.recording=true; vodRecording=true;
                recordTempFile=new java.io.File(getCacheDir(),
                    "ocb-"+System.currentTimeMillis()+".mp4");
                ParcelFileDescriptor pfd=ParcelFileDescriptor.open(recordTempFile,
                    ParcelFileDescriptor.MODE_CREATE|ParcelFileDescriptor.MODE_TRUNCATE
                    |ParcelFileDescriptor.MODE_READ_WRITE);
                recorder.startRecordingFile(pfd);
                try{ pfd.close(); }catch(Exception e){}
            }catch(Exception e){ Engine.recording=false; vodRecording=false;
                toast("VOD recording failed: "+e.getMessage()); }
        }
        final int[] pending={outs.size()}, started={0};
        Runnable maybeDone=()->{
            if(--pending[0]<=0&&started[0]==0){
                Engine.streaming=false; connectAllChats();
                toast("All stream outputs failed");
                if(Engine.recording) stopRecordingAndSave();
                else maybeStopEncoder();
                updateStreamButtons();
            }
        };
        java.util.function.Consumer<String> addOutput=url->ui.post(()->{
            try{
                RtmpClient rc=new RtmpClient(url);
                synchronized(rtmpClients){ rtmpClients.add(rc); }
                recorder.setSink(fanoutSink());
                rc.start(); started[0]++;
                updateStreamButtons();
                showBubbleForSession(); // 0.27: bubble in Active too
                if(streamBackground) moveTaskToBack(true);
            }catch(Exception e){ toast("Output failed: "+e.getMessage()); }
            maybeDone.run();
        });
        java.util.function.Consumer<String> fail=m->ui.post(()->{
            toast(m); maybeDone.run(); });
        for(JSONObject a:outs){
            String plat=a.optString("platform"), id=a.optString("id");
            String label=Accounts.label(a);
            if(plat.equals("Twitch")){
                TwitchClient tw=TwitchClient.get(this,id);
                if(!tw.isLoggedIn()){ fail.accept(label+": not logged in"); continue; }
                tw.fetchStreamKey(new TwitchClient.StreamKeyCallback(){
                    public void onError(String err){ fail.accept(label+": "+err); }
                    public void onStreamKey(String key){
                        addOutput.accept("rtmp://live.twitch.tv/app/"+key); }
                });
            }else if(plat.equals("YouTube")){
                String rtmpId=a.optString("rtmpOutputId");
                // "yt:<liveStreamId>" = chosen existing YouTube stream key,
                // handled inside prepareStream; only other ids are Custom.
                JSONObject custom=(rtmpId.isEmpty()||rtmpId.startsWith("yt:"))
                    ?null:Accounts.byId(this,rtmpId);
                if(custom!=null&&"Custom".equals(custom.optString("platform"))){
                    // This channel outputs via the chosen Custom RTMP profile
                    // instead of the automatic YouTube ingest.
                    String server=custom.optString("server"), key=custom.optString("key");
                    if(server.isEmpty()){ fail.accept(label+": chosen RTMP profile has no server URL"); continue; }
                    addOutput.accept(server.endsWith("/")||key.isEmpty()?server+key:server+"/"+key);
                    continue;
                }
                YouTubeClient.get(this,id).prepareStream(
                    "Orange Cat Broadcaster",new YouTubeClient.StreamCallback(){
                    public void ok(String url){ addOutput.accept(url); }
                    public void err(String m){ fail.accept(label+": "+m); }
                });
            }else{ // Custom RTMP
                String server=a.optString("server"), key=a.optString("key");
                if(server.isEmpty()){ fail.accept(label+": no server URL"); continue; }
                addOutput.accept(server.endsWith("/")||key.isEmpty()?server+key:server+"/"+key);
            }
        }
        updateStreamButtons();
    }
    Recorder.EncodedSink fanoutSink(){
        return new Recorder.EncodedSink(){
            public void onFormat(boolean video,MediaFormat f){
                synchronized(rtmpClients){
                    for(RtmpClient rc:rtmpClients)
                        if(video) rc.onVideoFormat(f); else rc.onAudioFormat(f);
                }
            }
            public void onSample(boolean video,byte[] d,long pts,boolean kf){
                if(d.length==0) return;
                synchronized(rtmpClients){
                    for(RtmpClient rc:rtmpClients) rc.onSample(video,d,pts,kf);
                }
            }
        };
    }
    void stopStreamInternal(){
        Engine.streaming=false;
        connectAllChats(); // YouTube chat off; Twitch chat stays connected
        try{ if(recorder!=null) recorder.setSink(null); }catch(Throwable ignored){}
        synchronized(rtmpClients){
            for(RtmpClient rc:rtmpClients) try{ rc.stop(); }catch(Throwable ignored){}
            rtmpClients.clear();
        }
    }
    void stopStream(){
        if(!Engine.streaming&&rtmpClients.isEmpty()) return;
        stopStreamInternal();
        toast("Stream ended");
        if(vodRecording&&Engine.recording){
            vodRecording=false; stopRecordingAndSave();
        }
        updateStreamButtons(); maybeStopEncoder();
        layoutRetries=0; ui.post(this::layoutLayers);
        if(canvas!=null) canvas.invalidate();
        if(!Engine.recording) hideBubbleService(); // 0.27
    }
    void hideBubbleService(){
        // Keep capture/FGS if projection held in Background mode; hide bubble only.
        startBubbleAction(Engine.projection!=null?BubbleService.ACTION_HIDE_BUBBLE
                                           :BubbleService.ACTION_STOP_CAPTURE);
    }
    void onRecorderLevel(double rms,short[] pcm,int n){
        float sens=0.045f;
        for(Layer l:layersSnapshot()) if(l.type.equals("png"))
            sens=Math.max(.005f,(100-l.png.optInt("sensitivity",45))/100f*0.08f);
        long now=System.currentTimeMillis();
        boolean open=!Engine.micMuted&&rms>sens;
        if(open){ mouthHoldUntil=now+140; lastAudioMs=now; }
        mouthOpen=now<mouthHoldUntil;
        if(!Engine.micMuted&&rms>sens*0.6){
            double pitch=estimatePitch(pcm,n,44100);
            if(pitch>60&&pitch<600){
                if(baselinePitch==0) baselinePitch=pitch;
                else{
                    if(pitch>baselinePitch*1.18||pitch<baselinePitch*0.85) pitchTrigger=true;
                    baselinePitch=baselinePitch*0.95+pitch*0.05;
                }
            }
        }
    }
    void stopRecordingAndSave(){ stopRecordingAndSave(null); }
    // Serialised teardown on a background thread: muxer stop, encoder
    // stop (if not still streaming), then file copy OFF the UI thread
    // (0.06 copied ~370 MB on UI thread at End -> ANR/crash), then UI.
    void stopRecordingAndSave(Runnable done){
        vodRecording=false;
        Recorder r=recorder;
        java.io.File temp=recordTempFile;
        Engine.recording=false;
        updateStreamButtons();
        if(r==null){
            if(done!=null) ui.post(done);
            return;
        }
        new Thread(()->{
            if(Engine.streaming){
                // Stream continues: close only the recording file.
                try{ r.stopRecordingFile(); }catch(Throwable e){
                    android.util.Log.e("OCB","stop recording file failed",e); }
            }else{
                // 0.25: stop the encoder FIRST — Recorder.stop drains
                // the final audio/video samples into the muxer and
                // then stops it. The old order stopped the muxer
                // first and threw the drained tail away.
                Recorder rr=recorder; recorder=null; encoderStarted=false;
                if(recordStatusTick!=null) ui.removeCallbacks(recordStatusTick);
                stoppingEncoder=true;
                try{ (rr!=null?rr:r).stop(); }catch(Throwable e){
                    android.util.Log.e("OCB","encoder stop failed",e); }
                stoppingEncoder=false;
            }
            saveRecordingFile(temp); // background thread; toasts post to UI
            ui.post(()->{
                try{
                    if(r.micPeak<0.001&&r.mediaPeak<0.001&&r.capturePeak<0.001)
                        toast("⚠ Recording audio was silent — check mic permission / mute");
                    else if(r.micPeak<0.001&&!Engine.micMuted)
                        toast("⚠ Mic was silent in that recording");
                    updateStreamButtons();
                    if(!Engine.streaming) hideBubbleService(); // 0.27
                    stopMicFgsIfIdle();
                    startMicIfNeeded();
                }catch(Throwable e){ android.util.Log.e("OCB","stop UI failed",e); }
                if(done!=null) done.run();
            });
        },"ocb-stop-recording").start();
    }
    void cleanupCapture(){
        if(Engine.bubbleServiceRunning)
            startBubbleAction(BubbleService.ACTION_STOP_CAPTURE);
    }
    void saveRecordingFile(java.io.File file){
        if(file==null||!file.exists()||file.length()==0){
            ui.post(()->toast("Recording failed — no file")); return; }
        String stamp=new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new java.util.Date());
        String name="OrangeCatBroadcaster-"+stamp+".mp4";
        String tree=prefs.getString("recordTreeUri",null);
        try{
            Uri dest=null;
            if(tree!=null){
                Uri treeUri=Uri.parse(tree);
                dest=android.provider.DocumentsContract.createDocument(getContentResolver(),
                    android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri,
                        android.provider.DocumentsContract.getTreeDocumentId(treeUri)),
                    "video/mp4",name);
            }
            if(dest==null){
                ContentValues v=new ContentValues();
                v.put(MediaStore.Video.Media.DISPLAY_NAME,name);
                v.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");
                v.put(MediaStore.Video.Media.RELATIVE_PATH,"DCIM/Orange Cat Broadcaster Test/Recordings");
                if(Build.VERSION.SDK_INT>=29) v.put(MediaStore.Video.Media.IS_PENDING,1);
                dest=getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);
            }
            if(dest==null) throw new Exception("no destination");
            try(InputStream in=new FileInputStream(file);
                OutputStream out=getContentResolver().openOutputStream(dest)){
                byte[] buf=new byte[65536]; int n;
                while((n=in.read(buf))>0) out.write(buf,0,n);
            }
            if(tree==null&&Build.VERSION.SDK_INT>=29){
                ContentValues v=new ContentValues(); v.put(MediaStore.Video.Media.IS_PENDING,0);
                getContentResolver().update(dest,v,null,null);
            }
            ui.post(()->{ toast("Recording saved: "+name);
                if(streamStatus!=null) streamStatus.setText("Saved "+name); });
        }catch(Throwable e){
            final String msg=String.valueOf(e.getMessage());
            ui.post(()->toast("Save failed: "+msg+" (kept in cache)"));
            return;
        }
        try{ file.delete(); }catch(Exception e){}
    }
    // ---------- scene compositing for recording ----------
    void drawHexagonPattern(Canvas c,float x,float y,float w,float h){
        c.save(); c.clipRect(x,y,x+w,y+h);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE); c.drawRect(x,y,x+w,y+h,p);
        p.setColor(Color.BLACK);
        float r=Math.max(14f,w/28f);
        float dx=r*1.732f, dy=r*1.5f;
        Path hex=new Path();
        int row=0;
        for(float cy=y-r;cy<y+h+r;cy+=dy,row++){
            float off=(row%2==0)?0:dx/2;
            for(float cx=x-r+off;cx<x+w+r;cx+=dx){
                hex.reset();
                for(int i=0;i<6;i++){
                    double a=Math.toRadians(60*i-30);
                    float px=cx+(float)(r*0.92*Math.cos(a)), py=cy+(float)(r*0.92*Math.sin(a));
                    if(i==0) hex.moveTo(px,py); else hex.lineTo(px,py);
                }
                hex.close(); c.drawPath(hex,p);
            }
        }
        c.restore();
    }
    class TransitionView extends View {
        TransitionView(Context c){ super(c); setClickable(false); }
        protected void onDraw(Canvas c){
            if(Engine.transitionAlpha<=0) return;
            Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
            if(Engine.transitionBmp!=null){
                p.setAlpha((int)(255*Math.max(0,Math.min(1,Engine.transitionAlpha))));
                Bitmap b=Engine.transitionBmp;
                float scale=Math.max((float)getWidth()/b.getWidth(),(float)getHeight()/b.getHeight());
                float w=b.getWidth()*scale, h=b.getHeight()*scale;
                c.drawBitmap(b,null,new RectF((getWidth()-w)/2,(getHeight()-h)/2,
                    (getWidth()+w)/2,(getHeight()+h)/2),p); // fill, crop, no distortion
            }else{ // fade to black (setColor resets alpha: colour first)
                p.setColor(Color.BLACK);
                p.setAlpha((int)(255*Math.max(0,Math.min(1,Engine.transitionAlpha))));
                c.drawRect(0,0,getWidth(),getHeight(),p);
            }
        }
    }
    // ---------- transition images ----------
    JSONArray transitionUris(){
        try{ return new JSONArray(prefs.getString("transitionUris","[]")); }
        catch(Exception e){ return new JSONArray(); }
    }
    void showTransitions(){
        screen="transitions"; stopMic(); releaseLayerRuntime();
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(16));
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(btn("+ Add Image",v->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i,REQ_TRANS);
        }),lp(dp(260),dp(54),0));
        head.addView(tv("  Transition settings",22,ORANGE,true),lp(0,dp(54),1));
        head.addView(btn("Back",v->showSceneList()),lp(dp(160),dp(54),0));
        m.addView(head);
        m.addView(tv("Random image covers the screen on scene swap (fade in, hold, fade out). Long-press to delete. No images = fade to black.",
            14,LGREY,false));
        ScrollView sv=new ScrollView(this); LinearLayout grid=col(); sv.addView(grid);
        JSONArray uris=transitionUris();
        if(uris.length()==0) grid.addView(tv("No transition images yet.",16,Color.WHITE,false));
        for(int r=0;r<uris.length();r+=3){
            LinearLayout rowL=row();
            for(int cix=0;cix<3&&r+cix<uris.length();cix++){
                String uriStr=uris.optString(r+cix);
                ImageView iv=new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(roundBg(ROW,12));
                Bitmap b=decode(Uri.parse(uriStr)); if(b!=null) iv.setImageBitmap(b);
                iv.setOnLongClickListener(v->{
                    new AlertDialog.Builder(this).setTitle("Delete transition image?")
                        .setPositiveButton("Delete",(d,w)->{
                            JSONArray na=new JSONArray();
                            for(int k=0;k<uris.length();k++)
                                if(!uris.optString(k).equals(uriStr)) na.put(uris.optString(k));
                            prefs.edit().putString("transitionUris",na.toString()).apply();
                            try{ getContentResolver().delete(Uri.parse(uriStr),null,null); }
                            catch(Exception ignored){}
                            showTransitions();
                        }).setNegativeButton("Cancel",null).show();
                    return true;
                });
                LinearLayout.LayoutParams ip=lp(0,dp(110),1); ip.setMargins(dp(6),dp(6),dp(6),dp(6));
                rowL.addView(iv,ip);
            }
            grid.addView(rowL);
        }
        m.addView(sv,lp(-1,0,1));
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    void addTransitionImage(Uri uri){
        // Copy into DCIM/Orange Cat Broadcaster Test/transitions
        String stored=uri.toString();
        try{
            String stamp=new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US)
                .format(new java.util.Date());
            ContentValues v=new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME,"transition-"+stamp+".png");
            v.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH,"DCIM/Orange Cat Broadcaster Test/transitions");
            if(Build.VERSION.SDK_INT>=29) v.put(MediaStore.Images.Media.IS_PENDING,1);
            Uri dest=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            Bitmap b=decode(uri);
            if(dest!=null&&b!=null){
                try(OutputStream out=getContentResolver().openOutputStream(dest)){
                    b.compress(Bitmap.CompressFormat.PNG,100,out);
                }
                if(Build.VERSION.SDK_INT>=29){
                    ContentValues done=new ContentValues();
                    done.put(MediaStore.Images.Media.IS_PENDING,0);
                    getContentResolver().update(dest,done,null,null);
                }
                stored=dest.toString();
            }
        }catch(Exception e){ toast("Saved reference only: "+e.getMessage()); }
        JSONArray uris=transitionUris(); uris.put(stored);
        prefs.edit().putString("transitionUris",uris.toString()).apply();
        showTransitions();
    }
    Bitmap randomTransitionBitmap(){
        JSONArray uris=transitionUris();
        if(uris.length()==0) return null;
        String u=uris.optString(new Random().nextInt(uris.length()));
        Bitmap b=preloadBmps.get(u);
        if(b==null){ b=decode(Uri.parse(u)); if(b!=null) preloadBmps.put(u,b); }
        return b;
    }
    void preloadActiveScenes(){
        new Thread(()->{
            try{
                JSONArray scenes=scenesStore();
                ArrayList<String> act=activeSceneNames();
                for(int i=0;i<scenes.length();i++){
                    JSONObject sc=scenes.optJSONObject(i); if(sc==null) continue;
                    if(!act.contains(sc.optString("name"))) continue;
                    JSONArray ls=sc.optJSONArray("layers"); if(ls==null) continue;
                    for(int j=0;j<ls.length();j++){
                        JSONObject o=ls.optJSONObject(j); if(o==null) continue;
                        String uri=o.optString("uri");
                        if(!uri.isEmpty()&&!preloadBmps.containsKey(uri)
                                &&o.optString("type").equals("image")){
                            Bitmap b=decode(Uri.parse(uri));
                            if(b!=null) preloadBmps.put(uri,b);
                        }
                    }
                }
                JSONArray tu=transitionUris();
                for(int i=0;i<tu.length();i++){
                    String u=tu.optString(i);
                    if(!preloadBmps.containsKey(u)){
                        Bitmap b=decode(Uri.parse(u));
                        if(b!=null) preloadBmps.put(u,b);
                    }
                }
            }catch(Exception ignored){}
        },"ocb-preload").start();
    }
    class ChatBoxView extends View {
        Layer layer; ChatBoxView(Context c,Layer l){ super(c); layer=l; }
        protected void onDraw(Canvas c){
            JSONObject st=layer.chat;
            try{ st.put("placeholder",false);
                 st.put("mock",!(Engine.recording||Engine.streaming)); }catch(Exception e){}
            ChatRenderer.draw(c,new RectF(0,0,getWidth(),getHeight()),st,layer.opacity);
        }
    }
    class ScreenView extends View {
        Layer layer;
        ScreenView(Context c,Layer l){ super(c); layer=l; }
        protected void onDraw(Canvas c){
            if(Engine.backgroundMode&&(Engine.screenFrame!=null||Engine.hasProjection)){
                Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
                drawCaptureLayer(c,new RectF(0,0,getWidth(),getHeight()),p);
            }else{
                drawHexagonPattern(c,0,0,getWidth(),getHeight());
                Paint t=new Paint(Paint.ANTI_ALIAS_FLAG);
                t.setColor(Color.rgb(255,121,0)); t.setTextSize(dp(18));
                t.setTypeface(Typeface.DEFAULT_BOLD); t.setTextAlign(Paint.Align.CENTER);
                c.drawText("🖥 Screen Capture",getWidth()/2f,getHeight()/2f,t);
            }
        }
    }
    // Screen-capture layer (0.17): the streamed screen is persistent.
    // Opening the bubble / clicking out pauses a single-app capture
    // (no frames, or near-black), so the last good frame stays frozen
    // full-opacity. The orange Loading spinner is only a last resort
    // when there is truly no feed (Engine.captureLoading thresholds).
    void drawCaptureLayer(Canvas c,RectF dest,Paint paint){
        int baseAlpha=paint.getAlpha();
        if(!Engine.captureLoading()){
            Bitmap show=Engine.captureDisplayFrame();
            if(show!=null){ c.drawBitmap(show,null,dest,paint); return; }
            // Capture just started, first frame not in yet (grace):
            // plain dark, no spinner yet.
            Paint dark=new Paint(); dark.setColor(Color.BLACK);
            dark.setAlpha(baseAlpha); c.drawRect(dest,dark);
            return;
        }
        Bitmap under=Engine.captureDisplayFrame();
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        if(under!=null){
            p.setAlpha((int)(baseAlpha*0.45f));
            c.drawBitmap(under,null,dest,p);
        }
        p.setAlpha((int)(baseAlpha*0.55f));
        p.setColor(Color.BLACK);
        c.drawRect(dest,p);
        // Orange segmented spinner, rotating.
        float cx=dest.centerX(), cy=dest.centerY();
        float r=Math.max(18f,Math.min(dest.width(),dest.height())*0.11f);
        float stroke=Math.max(4f,r*0.22f);
        long now=System.currentTimeMillis();
        float rot=(now%1200)/1200f*360f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(stroke);
        int segments=12;
        for(int i=0;i<segments;i++){
            float a=rot+i*360f/segments;
            float frac=i/(float)segments;
            p.setColor(Color.argb((int)(baseAlpha*(0.15f+0.85f*frac)),
                255,121,0));
            c.drawArc(cx-r,cy-r,cx+r,cy+r,a,360f/segments*0.62f,false,p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(baseAlpha,255,255,255));
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(Math.max(16f,r*0.62f));
        c.drawText("Loading…",cx,cy+r+stroke+p.getTextSize()*1.15f,p);
    }
    // 0.27 lag fix. Before: MediaMetadataRetriever seek+decode of a
    // full-res frame every 500ms on a fresh thread — recorded video
    // layers updated at 2fps and the seek-decode thrashed the CPU
    // against the encoder + preview decoder ("super laggy", and the
    // uploaded recording measured 24.6fps irregular instead of 30).
    // Now: grab the TextureView's actual playing frame, scaled to the
    // layer's composite size, at up to 30fps (adaptive: if a grab
    // takes >12ms, grab every other frame). Retriever is only the
    // fallback when the texture is unavailable (Background mode,
    // activity not visible), scaled + single-flight + adaptive.
    Bitmap videoFrameFor(Layer l,float destW,float destH){
        long now=System.currentTimeMillis();
        int gw=Math.max(160,Math.min(1280,(int)destW));
        int gh=Math.max(90,(int)(gw*(destH/Math.max(1f,destW))));
        if(l.view instanceof TextureView){
            TextureView tvv=(TextureView)l.view;
            if(tvv.isAvailable()){
                long interval=l.videoGrabMs>12?66:33;
                if(l.videoFrame==null||now-l.videoFrameAt>=interval){
                    long t0=System.nanoTime();
                    try{
                        if(l.videoFrame==null||l.videoFrame.getWidth()!=gw
                                ||l.videoFrame.getHeight()!=gh)
                            l.videoFrame=Bitmap.createBitmap(gw,gh,Bitmap.Config.ARGB_8888);
                        tvv.getBitmap(l.videoFrame);
                        l.videoFrameAt=now;
                    }catch(Exception ignored){}
                    l.videoGrabMs=(System.nanoTime()-t0)/1_000_000;
                }
                return l.videoFrame;
            }
        }
        // Fallback (Background): scaled retriever frame, single-flight.
        if(l.videoFrame!=null&&now-l.videoFrameAt<250) return l.videoFrame;
        if(l.videoGrabBusy) return l.videoFrame;
        if(now-l.videoFrameAt<250) return l.videoFrame;
        l.videoGrabBusy=true; l.videoFrameAt=now;
        new Thread(()->{
            try{
                MediaMetadataRetriever r=new MediaMetadataRetriever();
                r.setDataSource(this,Uri.parse(l.uri));
                long posUs=0;
                try{ if(l.player!=null) posUs=l.player.getCurrentPosition()*1000L; }catch(Exception e){}
                Bitmap b=null;
                try{ b=r.getScaledFrameAtTime(posUs,
                    MediaMetadataRetriever.OPTION_CLOSEST,gw,gh); }
                catch(Exception ignored){}
                if(b==null) b=r.getFrameAtTime(posUs,MediaMetadataRetriever.OPTION_CLOSEST);
                r.release();
                if(b!=null) l.videoFrame=b;
            }catch(Exception ignored){}
            l.videoGrabBusy=false;
        },"ocb-vframe").start();
        return l.videoFrame;
    }
    // Pre-scaled copy for the composite: 1:1 blit instead of software
    // scaling a full-res bitmap with filtering every frame.
    Bitmap scaledFor(Layer l,Bitmap b,int dw,int dh){
        if(b==null||dw<=0||dh<=0) return b;
        if(Math.abs(b.getWidth()-dw)<8&&Math.abs(b.getHeight()-dh)<8) return b;
        if(l.scaledW!=dw||l.scaledH!=dh){
            l.scaledCache.clear(); l.scaledW=dw; l.scaledH=dh;
        }
        Bitmap sc=l.scaledCache.get(b);
        if(sc==null){
            if(l.scaledCache.size()>24) l.scaledCache.clear();
            try{ sc=Bitmap.createScaledBitmap(b,dw,dh,true); }
            catch(Exception e){ return b; }
            l.scaledCache.put(b,sc);
        }
        return sc;
    }
    void drawSceneToCanvas(Canvas c,int W,int H){
        c.drawColor(Color.BLACK);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        ArrayList<Layer> drawLayers=layersSnapshot();
        for(int i=drawLayers.size()-1;i>=0;i--){
            Layer l=drawLayers.get(i);
            float lw=l.w*W, lh=l.h*H, cx=l.cx*W, cy=l.cy*H;
            c.save();
            c.translate(cx,cy); c.rotate(l.rotation);
            paint.setAlpha((int)(255*Math.max(0,Math.min(1,l.opacity))));
            RectF dest=new RectF(-lw/2,-lh/2,lw/2,lh/2);
            try{
                switch(l.type){
                    case "image": {
                        if(l.bmp==null&&l.uri!=null&&!l.uri.isEmpty()) l.bmp=decode(Uri.parse(l.uri));
                        if(l.bmp!=null) c.drawBitmap(
                            scaledFor(l,l.bmp,(int)lw,(int)lh),null,dest,paint);
                        break; }
                    case "video": {
                        Bitmap f=videoFrameFor(l,lw,lh);
                        if(f!=null) c.drawBitmap(f,null,dest,paint);
                        break; }
                    case "web": {
                        if(l.webBmp!=null) c.drawBitmap(l.webBmp,null,dest,paint);
                        break; }
                    case "screen": {
                        if(Engine.backgroundMode
                                &&(Engine.screenFrame!=null||Engine.hasProjection))
                            drawCaptureLayer(c,dest,paint);
                        else drawHexagonPattern(c,-lw/2,-lh/2,lw,lh);
                        break; }
                    case "png": {
                        Bitmap b=currentPngBitmap(l);
                        if(b!=null){
                            JSONObject s=l.png; long now=System.currentTimeMillis();
                            float offX=0,offY=0,sx=1,sy=1;
                            float scale=H/1080f;
                            if(s.optBoolean("float")){
                                float amt=50f*(s.optInt("floatAmt",10)/100f)*scale;
                                offX=amt*(float)Math.sin(now/1000.0*2*Math.PI/5.0);
                                offY=amt*(float)Math.sin(now/1000.0*2*Math.PI/3.6);
                            }
                            if(s.optBoolean("breathing"))
                                sy*=1f+0.012f*(float)Math.sin(now/1000.0*2*Math.PI/3.2);
                            if(s.optBoolean("bounce")&&l.bounceStart>0){
                                float phase=(now-l.bounceStart)/450f;
                                if(phase<1f){
                                    float amt=s.optInt("bounceAmt",10)/100f;
                                    if(phase<0.55f){
                                        float t=(float)Math.sin(phase/0.55f*Math.PI/2);
                                        sy*=1f+0.25f*amt*t; sx*=1f-0.12f*amt*t; offY-=30f*amt*t*scale;
                                    }else{
                                        float t=(float)Math.sin((phase-0.55f)/0.45f*Math.PI);
                                        sy*=1f-0.20f*amt*t; sx*=1f+0.16f*amt*t;
                                    }
                                }
                            }
                            if(s.optBoolean("popping")&&l.popStart>0){
                                float phase=(now-l.popStart)/180f;
                                if(phase<1f){
                                    float pop=1f+0.20f*(s.optInt("popAmt",10)/100f)
                                        *(float)Math.sin(phase*Math.PI);
                                    sx*=pop; sy*=pop;
                                }
                            }
                            float fit=Math.min(lw/b.getWidth(),lh/b.getHeight());
                            float dw=b.getWidth()*fit*sx, dh=b.getHeight()*fit*sy;
                            float bottom=(b.getHeight()*fit)/2f+offY;
                            RectF d=new RectF(offX-dw/2,bottom-dh,offX+dw/2,bottom);
                            // Cache at the un-animated size; bounce/pop
                            // scale from there (near 1:1 most frames).
                            Bitmap sb=scaledFor(l,b,
                                Math.max(8,(int)(b.getWidth()*fit)),
                                Math.max(8,(int)(b.getHeight()*fit)));
                            c.drawBitmap(sb,null,d,paint);
                        }
                        break; }
                    case "chat": {
                        try{ l.chat.put("placeholder",false);
                             l.chat.put("mock",!(Engine.recording||Engine.streaming));
                        }catch(Exception e){}
                        ChatRenderer.draw(c,dest,l.chat,l.opacity);
                        break; }
                    default: break; // music: audio only, not drawn
                }
            }catch(Exception e){}
            paint.setAlpha(255);
            c.restore();
        }
        if(Engine.transitionAlpha>0){
            Paint tp=new Paint(Paint.FILTER_BITMAP_FLAG);
            if(Engine.transitionBmp!=null){
                tp.setAlpha((int)(255*Math.max(0,Math.min(1,Engine.transitionAlpha))));
                Bitmap b=Engine.transitionBmp;
                float scale=Math.max((float)W/b.getWidth(),(float)H/b.getHeight());
                float w=b.getWidth()*scale, h=b.getHeight()*scale;
                c.drawBitmap(b,null,new RectF((W-w)/2,(H-h)/2,(W+w)/2,(H+h)/2),tp);
            }else{ tp.setColor(Color.BLACK);
                tp.setAlpha((int)(255*Math.max(0,Math.min(1,Engine.transitionAlpha))));
                c.drawRect(0,0,W,H,tp); }
        }
        // capture web frames on UI thread for next frames (0.27: only
        // post when a web layer actually needs a refresh — posting a
        // runnable to the UI thread 30x/s unconditionally added lag)
        boolean webDue=false;
        for(Layer l:drawLayers) if(l.type.equals("web")&&l.web!=null
                &&System.currentTimeMillis()-l.webBmpAt>500) webDue=true;
        if(webDue) ui.post(()->{
            for(Layer l:layersSnapshot()) if(l.type.equals("web")&&l.web!=null
                    &&l.web.getWidth()>0&&System.currentTimeMillis()-l.webBmpAt>500){
                try{
                    Bitmap b=Bitmap.createBitmap(l.web.getWidth(),l.web.getHeight(),Bitmap.Config.ARGB_8888);
                    l.web.draw(new Canvas(b)); l.webBmp=b; l.webBmpAt=System.currentTimeMillis();
                }catch(Exception e){}
            }
        });
    }

    // ---------- Connection ----------
    void showConnection(){
        screen="connection"; Accounts.load(this);
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(24));
        m.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(tv("Connection",24,ORANGE,true),lp(0,dp(54),1));
        head.addView(btn("Back",v->showMenu()),lp(dp(160),dp(54),0));
        m.addView(head);
        for(String plat:new String[]{"Twitch","YouTube","Custom"}){
            int n=Accounts.list(this,plat).size();
            Button b=btn(plat+(n>0?"  ("+n+")":""),v->showPlatformAccounts(plat));
            LinearLayout.LayoutParams pp=lp(dp(520),dp(64),0);
            pp.topMargin=dp(16); pp.gravity=Gravity.CENTER_HORIZONTAL;
            m.addView(b,pp);
        }
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    void showPlatformAccounts(String plat){
        screen="connection-"+plat; Accounts.load(this);
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(24));
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(btn("+ Add Account",v->addAccount(plat)),lp(dp(280),dp(54),0));
        head.addView(tv("  "+plat,24,ORANGE,true),lp(0,dp(54),1));
        head.addView(btn("Back",v->showConnection()),lp(dp(160),dp(54),0));
        m.addView(head);
        if(plat.equals("YouTube")){
            Button setup=btn("YouTube setup / override Client ID",v->youtubeSetupDialog());
            LinearLayout.LayoutParams sp=lp(dp(520),dp(54),0); sp.topMargin=dp(12);
            m.addView(setup,sp);
        }
        ScrollView sv=new ScrollView(this); LinearLayout list=col(); sv.addView(list);
        ArrayList<JSONObject> accts=Accounts.list(this,plat);
        if(accts.isEmpty())
            list.addView(tv("No "+plat+" accounts yet. Tap Add Account.",16,LGREY,false));
        for(JSONObject a:accts){
            final JSONObject acct=a; final String id=a.optString("id");
            LinearLayout card=row(); card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(roundBg(Color.rgb(48,42,70),16));
            card.setPadding(dp(16),dp(12),dp(12),dp(12));
            String sub=plat.equals("Custom")?a.optString("server")
                :a.optBoolean("readOnly")?"read-only chat"
                :plat.equals("YouTube")&&a.optString("channelId").isEmpty()
                    ?"loading channel…"
                :plat.equals("YouTube")?a.optString("channelId"):"connected";
            LinearLayout texts=col();
            texts.addView(tv(Accounts.label(a),18,Color.WHITE,true));
            texts.addView(tv(sub,13,LGREY,false));
            card.addView(texts,lp(0,-2,1));
            if(plat.equals("YouTube")&&!a.optBoolean("readOnly"))
                card.addView(smallBtn("Switch channel",v->{
                    try{ startActivity(YouTubeClient.get(this,id).authIntent());
                        toast("Pick Google account / channel to switch");
                    }catch(Exception e){ toast("YouTube sign-in failed: "+e.getMessage()); }
                }));
            card.addView(smallBtn("Remove",v->confirm("Remove account?",
                "Remove "+Accounts.label(acct)+"?",()->{
                    if(plat.equals("Twitch")) TwitchClient.get(this,id).logout();
                    if(plat.equals("YouTube")) YouTubeClient.get(this,id).logout();
                    Accounts.remove(this,id); showPlatformAccounts(plat);
                })));
            if(plat.equals("Custom")){
                card.setOnClickListener(v->rtmpForm(acct));
            }else{
                card.addView(smallBtn("Settings",v->channelSettings(acct)));
                card.setOnClickListener(v->channelSettings(acct));
            }
            LinearLayout.LayoutParams cp=lp(-1,-2,0); cp.topMargin=dp(10);
            list.addView(card,cp);
        }
        m.addView(sv,lp(-1,0,1));
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    void addAccount(String plat){
        if(plat.equals("Custom")){ rtmpForm(null); return; }
        if(plat.equals("Twitch")){
            String id=Accounts.newId("Twitch");
            twitchLogin(id); return;
        }
        // YouTube (baked-in default Client ID; override in setup dialog)
        if(YouTubeClient.DEFAULT_CLIENT_ID.isEmpty()
            &&prefs.getString("yt_client_id","").isEmpty()){ youtubeSetupDialog(); return; }
        String id=Accounts.newId("YouTube");
        try{
            // Entry is created only after OAuth succeeds (saveChannel);
            // saving a placeholder first left duplicate unnamed
            // "YouTube (YouTube)" entries when sign-in didn't return.
            startActivity(YouTubeClient.get(this,id).authIntent());
            toast("Pick Google account / channel, allow YouTube access");
        }catch(Exception e){ toast("YouTube sign-in failed: "+e.getMessage()); }
    }
    void youtubeSetupDialog(){
        LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
        TextView info=tv("Default Client ID is built in (project orange-cat-broadcaster).\nLeave blank to use it, or paste an override Client ID.\n\nTo register your own (no secret in app):\n"
            +"1. console.cloud.google.com > new project\n"
            +"2. APIs & Services > Library > enable YouTube Data API v3\n"
            +"3. Google Auth platform: External, Testing, add your Google account as test user; Data Access scope: youtube\n"
            +"4. Clients > Create client > Android: package com.orangecat.broadcaster.test\n"
            +"   SHA-1: "+YouTubeClient.SHA1+"\n"
            +"5. Open that client > Advanced Settings > Enable Custom URI Scheme\n"
            +"6. Paste its Client ID below as override, Save, then Add Account.",
            14,Color.DKGRAY,false);
        f.addView(info);
        EditText cid=dialogField(f,"Override Client ID (blank = built-in default)",
            prefs.getString("yt_client_id",""));
        EditText apiKey=dialogField(f,"API key (only for read-only chat, optional)",
            prefs.getString("yt_api_key",""));
        new AlertDialog.Builder(this).setTitle("Connect YouTube").setView(f)
            .setPositiveButton("Save",(d,w)->{
                prefs.edit().putString("yt_client_id",cid.getText().toString().trim())
                    .putString("yt_api_key",apiKey.getText().toString().trim()).apply();
                toast("Saved. Tap Add Account to sign in.");
                showPlatformAccounts("YouTube");
            })
            .setNeutralButton("Read-only chat",(d,w)->{
                prefs.edit().putString("yt_api_key",apiKey.getText().toString().trim()).apply();
                youtubeReadOnlyDialog();
            })
            .setNegativeButton("Cancel",null).show();
    }
    void youtubeReadOnlyDialog(){
        LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
        EditText name=dialogField(f,"Channel name","");
        EditText chatId=dialogField(f,"Live chat ID (from live broadcast)","");
        new AlertDialog.Builder(this).setTitle("YouTube read-only chat").setView(f)
            .setPositiveButton("Add",(d,w)->{
                try{
                    JSONObject a=new JSONObject();
                    String id=Accounts.newId("YouTube");
                    a.put("id",id); a.put("platform","YouTube");
                    a.put("name",name.getText().toString().trim().isEmpty()
                        ?"YouTube":name.getText().toString().trim());
                    a.put("liveChatId",chatId.getText().toString().trim());
                    a.put("readOnly",true); a.put("outputOn",false); a.put("chatOn",false);
                    Accounts.upsert(this,a);
                    YouTubeClient.get(this,id).connectChat();
                    showPlatformAccounts("YouTube");
                }catch(Exception e){}
            }).setNegativeButton("Cancel",null).show();
    }
    void twitchLogin(String accountId){ twitchLogin(accountId,null); }
    void twitchLogin(String accountId,Runnable after){
        TwitchClient tw=TwitchClient.get(this,accountId);
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Twitch sign-in")
            .setMessage("Requesting device code…").setNegativeButton("Cancel",null).show();
        tw.startDeviceLogin(new TwitchClient.AuthCallback(){
            public void onDeviceCode(String userCode,String verifyUrl,String verifyComplete){
                ui.post(()->{
                    dlg.setMessage("Go to:\n"+verifyUrl+"\n\nEnter code:\n"+userCode
                        +"\n\nLog in and Authorize. Waiting…");
                    try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(verifyUrl))); }
                    catch(Exception e){}
                });
            }
            public void onAuthSuccess(String login,String userId){
                ui.post(()->{ dlg.dismiss(); toast("Twitch connected: "+login);
                    try{
                        // Preserve existing fields on re-login (display
                        // name, output/chat toggles) for the same account.
                        JSONObject existing=Accounts.byId(MainActivity.this,accountId);
                        JSONObject a=existing!=null
                            ?new JSONObject(existing.toString()):new JSONObject();
                        a.put("id",accountId); a.put("platform","Twitch");
                        a.put("name",login); a.put("login",login);
                        if(!a.has("outputOn")) a.put("outputOn",true);
                        if(!a.has("chatOn")) a.put("chatOn",true);
                        a.put("readOnly",false);
                        Accounts.upsert(MainActivity.this,a);
                    }catch(Exception e){}
                    tw.connectChat();
                    if(after!=null) after.run();
                    else showPlatformAccounts("Twitch"); });
            }
            public void onAuthError(String err){
                ui.post(()->dlg.setMessage("Twitch sign-in failed: "+err));
            }
        });
    }
    // Per-channel settings: rename display name (Twitch + YouTube);
    // YouTube also chooses which RTMP output this channel streams via.
    void channelSettings(JSONObject acct){
        final String plat=acct.optString("platform"), id=acct.optString("id");
        screen="connection-"+plat+"-settings";
        root.removeAllViews(); root.setBackgroundColor(DARK);
        LinearLayout m=col(); m.setPadding(dp(24),dp(16),dp(24),dp(24));
        LinearLayout head=row(); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(tv(Accounts.label(acct)+" settings",24,ORANGE,true),lp(0,dp(54),1));
        head.addView(btn("Back",v->showPlatformAccounts(plat)),lp(dp(160),dp(54),0));
        m.addView(head);
        ScrollView sv=new ScrollView(this); LinearLayout body=col(); sv.addView(body);
        m.addView(sv,lp(-1,0,1));
        String real=plat.equals("YouTube")?acct.optString("name")
            :acct.optString("login",acct.optString("name"));
        body.addView(tv("Connected channel: "+real
            +(plat.equals("YouTube")&&!acct.optString("channelId").isEmpty()
                ?"\n"+acct.optString("channelId"):""),15,LGREY,false));
        TextView rn=tv("Display name (rename)",17,Color.WHITE,true);
        LinearLayout.LayoutParams rnp=lp(-1,-2,0); rnp.topMargin=dp(18); body.addView(rn,rnp);
        EditText nameField=new EditText(this);
        nameField.setText(acct.optString("displayName",""));
        nameField.setHint(real);
        nameField.setTextColor(Color.WHITE); nameField.setHintTextColor(Color.GRAY);
        nameField.setSingleLine(true);
        body.addView(nameField,lp(dp(520),dp(56),0));
        body.addView(tv("Blank = use the real channel name.",13,LGREY,false));
        if(plat.equals("YouTube")&&!acct.optBoolean("readOnly")){
            TextView rh=tv("RTMP output for this channel",17,Color.WHITE,true);
            LinearLayout.LayoutParams rhp=lp(-1,-2,0); rhp.topMargin=dp(22); body.addView(rh,rhp);
            body.addView(tv("Your existing YouTube stream keys are pulled from YouTube "
                +"(liveStreams) — pick which one this channel streams via. "
                +"Automatic uses the first/default key. A Custom RTMP profile sends "
                +"via that server/key instead (start the YouTube broadcast yourself "
                +"for chat). None = no video to this channel (chat only while "
                +"streaming elsewhere). Stream key values are never shown.",
                13,LGREY,false));
            final String cur=acct.optString("rtmpOutputId");
            RadioGroup group=new RadioGroup(this);
            ArrayList<String> values=new ArrayList<>();
            TextView loadStatus=tv("Pulling stream keys from YouTube…",14,LGREY,false);
            body.addView(loadStatus);
            body.addView(group);
            final boolean[] loaded={false}, rebuilding={false}, userPicked={false};
            group.setOnCheckedChangeListener((g,checkedId)->{
                if(!rebuilding[0]) userPicked[0]=true; });
            // Rebuilds radio options: Automatic, pulled YouTube keys,
            // Custom profiles, None. Preserves current/user selection.
            java.util.function.Consumer<java.util.List<YouTubeClient.YtStream>> rebuild=streams->{
                String keep=userPicked[0]
                    ?(values.isEmpty()?cur:values.get(Math.max(0,group.indexOfChild(
                        group.findViewById(group.getCheckedRadioButtonId())))))
                    :cur;
                rebuilding[0]=true;
                group.removeAllViews(); values.clear();
                RadioButton auto=new RadioButton(this);
                auto.setText("Automatic — first/default YouTube stream key");
                auto.setTextColor(Color.WHITE); auto.setTextSize(16);
                group.addView(auto); values.add("");
                boolean curFound=keep.isEmpty();
                if(streams!=null) for(YouTubeClient.YtStream ys:streams){
                    RadioButton rb=new RadioButton(this);
                    StringBuilder t=new StringBuilder("YouTube stream key: "+ys.title);
                    StringBuilder sub=new StringBuilder();
                    if(!ys.ingestionAddress.isEmpty()) sub.append(ys.ingestionAddress);
                    if(!ys.resolution.isEmpty()){
                        if(sub.length()>0) sub.append("  •  ");
                        sub.append(ys.resolution);
                        if(!ys.frameRate.isEmpty()) sub.append(" ").append(ys.frameRate);
                    }
                    if(!ys.status.isEmpty()){
                        if(sub.length()>0) sub.append("  •  ");
                        sub.append(ys.status);
                    }
                    if(sub.length()>0) t.append("\n").append(sub);
                    rb.setText(t.toString());
                    rb.setTextColor(Color.WHITE); rb.setTextSize(16);
                    group.addView(rb); values.add("yt:"+ys.id);
                    if(("yt:"+ys.id).equals(keep)) curFound=true;
                }
                if(keep.startsWith("yt:")&&!curFound){
                    RadioButton rb=new RadioButton(this);
                    rb.setText("YouTube stream key: previously chosen (not found on YouTube now — pick another)");
                    rb.setTextColor(Color.WHITE); rb.setTextSize(16);
                    group.addView(rb); values.add(keep);
                }
                for(JSONObject c:Accounts.list(this,"Custom")){
                    RadioButton rb=new RadioButton(this);
                    rb.setText("Custom RTMP: "+Accounts.label(c)
                        +"  ("+c.optString("server")+")");
                    rb.setTextColor(Color.WHITE); rb.setTextSize(16);
                    group.addView(rb); values.add(c.optString("id"));
                }
                RadioButton none=new RadioButton(this);
                none.setText("None — chat only, no video output");
                none.setTextColor(Color.WHITE); none.setTextSize(16);
                group.addView(none); values.add("none");
                int sel=values.indexOf(keep); if(sel<0) sel=0;
                ((RadioButton)group.getChildAt(sel)).setChecked(true);
                rebuilding[0]=false;
            };
            rebuild.accept(null);
            Runnable pullKeys=()->{
                loadStatus.setText("Pulling stream keys from YouTube…");
                YouTubeClient.get(this,id).fetchStreams(
                    new YouTubeClient.StreamsCallback(){
                    public void ok(java.util.List<YouTubeClient.YtStream> streams){
                        ui.post(()->{
                            loaded[0]=true;
                            loadStatus.setText(streams.isEmpty()
                                ?"No existing stream keys found on this channel — Automatic will create/use one when you stream."
                                :streams.size()+" stream key(s) pulled from YouTube:");
                            rebuild.accept(streams);
                        });
                    }
                    public void err(String m){
                        ui.post(()->{
                            loaded[0]=true;
                            loadStatus.setText("Could not pull stream keys: "+m
                                +"  (Automatic/Custom/None still available; tap Refresh to retry.)");
                            rebuild.accept(null);
                        });
                    }
                });
            };
            Button refresh=btn("Refresh stream keys",v->pullKeys.run());
            LinearLayout.LayoutParams rfp=lp(dp(320),dp(52),0); rfp.topMargin=dp(10);
            body.addView(refresh,rfp);
            pullKeys.run();
            Button save=btn("Save",v->{
                try{
                    JSONObject a=Accounts.byId(this,id);
                    if(a==null){ toast("Account gone"); showPlatformAccounts(plat); return; }
                    a.put("displayName",nameField.getText().toString().trim());
                    int checked=group.indexOfChild(
                        group.findViewById(group.getCheckedRadioButtonId()));
                    // If keys are still loading and Cat did not pick
                    // anything, keep the previously chosen key.
                    String chosen=(!loaded[0]&&!userPicked[0])?cur
                        :(checked>=0&&checked<values.size()?values.get(checked):"");
                    a.put("rtmpOutputId",chosen);
                    Accounts.upsert(this,a);
                    toast("Saved");
                    showPlatformAccounts(plat);
                }catch(Exception e){ toast("Save failed: "+e.getMessage()); }
            });
            LinearLayout.LayoutParams sp2=lp(dp(280),dp(56),0); sp2.topMargin=dp(20);
            body.addView(save,sp2);
        }else{
            if(plat.equals("Twitch")&&!acct.optBoolean("readOnly")){
                body.addView(tv("New in 0.16: editing Twitch title/category/tags and "
                    +"follow/sub highlights need extra Twitch permissions. "
                    +"If Twitch says permission missing, re-login and Authorize.",
                    13,LGREY,false));
                Button relogin=btn("Re-login Twitch (new permissions)",
                    v->twitchLogin(id,()->channelSettings(
                        Accounts.byId(this,id)!=null?Accounts.byId(this,id):acct)));
                LinearLayout.LayoutParams rlp=lp(dp(480),dp(56),0);
                rlp.topMargin=dp(12); body.addView(relogin,rlp);
            }
            Button save=btn("Save",v->{
                try{
                    JSONObject a=Accounts.byId(this,id);
                    if(a==null){ toast("Account gone"); showPlatformAccounts(plat); return; }
                    a.put("displayName",nameField.getText().toString().trim());
                    Accounts.upsert(this,a);
                    toast("Saved");
                    showPlatformAccounts(plat);
                }catch(Exception e){ toast("Save failed: "+e.getMessage()); }
            });
            LinearLayout.LayoutParams sp2=lp(dp(280),dp(56),0); sp2.topMargin=dp(20);
            body.addView(save,sp2);
        }
        root.addView(m,new FrameLayout.LayoutParams(-1,-1));
    }
    // ---------- Stream Outputs + setup (0.16) ----------
    void outputSetup(JSONObject acct){
        String plat=acct.optString("platform");
        if(acct.optBoolean("readOnly")){
            new AlertDialog.Builder(this).setTitle(Accounts.label(acct))
                .setMessage("Read-only chat account — no stream output to set up.")
                .setPositiveButton("OK",null).show();
            return;
        }
        if(plat.equals("Twitch")) twitchOutputDialog(acct);
        else if(plat.equals("YouTube")) youtubeOutputDialog(acct);
        else rtmpForm(acct,()->showPrepTab("outputs")); // Custom: edit profile
    }
    EditText darkField(LinearLayout parent,String hint,String val,boolean multi){
        parent.addView(tv(hint,13,LGREY,false));
        EditText e=new EditText(this); e.setText(val);
        e.setSingleLine(!multi);
        if(multi){ e.setMinLines(3); e.setGravity(Gravity.TOP); }
        e.setTextColor(Color.WHITE); e.setHintTextColor(Color.GRAY);
        e.setBackground(roundStroke(Color.rgb(48,42,70),ORANGE,12));
        e.setPadding(dp(10),dp(8),dp(10),dp(8));
        LinearLayout.LayoutParams pp=lp(-1,-2,0); pp.bottomMargin=dp(10);
        parent.addView(e,pp); return e;
    }
    Spinner darkSpinner(LinearLayout parent,String hint,java.util.List<String> labels){
        parent.addView(tv(hint,13,LGREY,false));
        Spinner sp=new Spinner(this);
        ArrayAdapter<String> ad=new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,labels);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad); sp.setBackground(roundBg(Color.rgb(240,240,240),10));
        LinearLayout.LayoutParams pp=lp(-1,dp(54),0); pp.bottomMargin=dp(10);
        parent.addView(sp,pp); return sp;
    }
    void twitchOutputDialog(JSONObject acct){
        final String id=acct.optString("id");
        TwitchClient tw=TwitchClient.get(this,id);
        LinearLayout f=col(); f.setPadding(dp(20),dp(10),dp(20),dp(10));
        f.setBackgroundColor(DARK);
        TextView status=tv("Loading current Twitch stream info…",14,LGREY,false);
        f.addView(status);
        EditText title=darkField(f,"Stream title","",false);
        EditText category=darkField(f,"Category / game (search, then tap a result)","",false);
        final String[] gameId={""};
        LinearLayout results=col(); f.addView(results);
        Button search=btn("Search categories",v->{
            String q=category.getText().toString().trim();
            if(q.isEmpty()){ status.setText("Type a category name to search."); return; }
            status.setText("Searching categories…");
            tw.searchCategories(q,new TwitchClient.CategoriesCallback(){
                public void ok(java.util.List<TwitchClient.Category> cats){
                    ui.post(()->{
                        results.removeAllViews();
                        if(cats.isEmpty()) status.setText("No categories found for \""+q+"\".");
                        else status.setText("Tap a category:");
                        for(TwitchClient.Category cat:cats){
                            Button b=smallBtn(cat.name,vv->{
                                gameId[0]=cat.id;
                                category.setText(cat.name);
                                results.removeAllViews();
                                status.setText("Category: "+cat.name);
                            });
                            LinearLayout.LayoutParams bp=lp(-1,dp(48),0);
                            bp.topMargin=dp(6); results.addView(b,bp);
                        }
                    });
                }
                public void err(String m){ ui.post(()->status.setText(m)); }
            });
        });
        f.addView(search,lp(-1,dp(52),0));
        EditText tags=darkField(f,"Tags (comma separated, max 10)","",false);
        Button relogin=btn("Re-login Twitch (new permissions)",v->
            twitchLogin(id,()->showPrepTab("outputs")));
        LinearLayout.LayoutParams rlp=lp(-1,dp(52),0); rlp.topMargin=dp(12);
        f.addView(relogin,rlp);
        f.addView(tv("Editing title/category/tags and follow/sub highlights need "
            +"the new 0.16 Twitch permissions. If saving says permission "
            +"missing, re-login above and Authorize.",13,LGREY,false));
        ScrollView sv=new ScrollView(this); sv.addView(f);
        AlertDialog dlg=new AlertDialog.Builder(this)
            .setTitle("Twitch — "+Accounts.label(acct)).setView(sv)
            .setPositiveButton("Save to Twitch",null)
            .setNegativeButton("Close",null).show();
        tw.fetchChannelInfo(new TwitchClient.ChannelCallback(){
            public void ok(TwitchClient.ChannelInfo info){
                ui.post(()->{
                    if(title.getText().toString().isEmpty()) title.setText(info.title);
                    if(category.getText().toString().isEmpty()){
                        category.setText(info.gameName); gameId[0]=info.gameId;
                    }
                    if(tags.getText().toString().isEmpty())
                        tags.setText(String.join(", ",info.tags));
                    status.setText("Current Twitch stream info loaded.");
                });
            }
            public void err(String m){ ui.post(()->status.setText(m)); }
        });
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String t=title.getText().toString().trim();
            if(t.isEmpty()){ status.setText("Title is empty."); return; }
            ArrayList<String> tagList=new ArrayList<>();
            for(String tag:tags.getText().toString().split(",")){
                String clean=tag.trim();
                if(!clean.isEmpty()) tagList.add(clean);
            }
            if(tagList.size()>10){
                status.setText("Max 10 tags — you have "+tagList.size()+".");
                return;
            }
            status.setText("Saving to Twitch…");
            // Only send game_id if a category was picked/loaded; typing
            // a name without tapping a result keeps the current game.
            tw.updateChannel(t,gameId[0],tagList,new TwitchClient.SimpleCallback(){
                public void ok(String m){ ui.post(()->{
                    status.setText(m); toast(m); dlg.dismiss(); }); }
                public void err(String m){ ui.post(()->status.setText(m)); }
            });
        });
    }
    void youtubeOutputDialog(JSONObject acct){
        final String id=acct.optString("id");
        YouTubeClient yt=YouTubeClient.get(this,id);
        ytThumbUri=null; ytThumbPreview=null; ytThumbLabel=null;
        LinearLayout f=col(); f.setPadding(dp(20),dp(10),dp(20),dp(10));
        f.setBackgroundColor(DARK);
        TextView status=tv("Create/schedule the YouTube broadcast here. "
            +"Stream Now will use it. Loading previous broadcasts, "
            +"categories and playlists…",14,LGREY,false);
        f.addView(status);
        // Reuse previous broadcast settings
        final ArrayList<YouTubeClient.BroadcastInfo> previous=new ArrayList<>();
        Spinner reuse=darkSpinner(f,"Reuse previous broadcast settings",
            new ArrayList<>(java.util.Collections.singletonList("— New broadcast —")));
        EditText title=darkField(f,"Title","",false);
        EditText desc=darkField(f,"Description","",true);
        // Category (fixed fallback, replaced by videoCategories.list)
        final ArrayList<YouTubeClient.YtCategory> categories=new ArrayList<>();
        String[][] fixedCats={{"20","Gaming"},{"24","Entertainment"},
            {"22","People & Blogs"},{"10","Music"},{"27","Education"},
            {"28","Science & Technology"},{"17","Sports"},{"25","News & Politics"},
            {"26","Howto & Style"},{"23","Comedy"},{"1","Film & Animation"},
            {"15","Pets & Animals"},{"19","Travel & Events"},{"2","Autos & Vehicles"}};
        for(String[] fc:fixedCats){
            YouTubeClient.YtCategory c=new YouTubeClient.YtCategory();
            c.id=fc[0]; c.title=fc[1]; categories.add(c);
        }
        ArrayList<String> catLabels=new ArrayList<>();
        for(YouTubeClient.YtCategory c:categories) catLabels.add(c.title);
        Spinner category=darkSpinner(f,"Category",catLabels);
        category.setSelection(0); // Gaming default
        // Thumbnail
        ytThumbLabel=tv("Thumbnail: none picked",13,LGREY,false);
        f.addView(ytThumbLabel);
        ytThumbPreview=new ImageView(this);
        ytThumbPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ytThumbPreview.setBackgroundColor(Color.rgb(48,42,70));
        LinearLayout.LayoutParams ivp=lp(dp(320),dp(180),0);
        ivp.bottomMargin=dp(8); f.addView(ytThumbPreview,ivp);
        Button pickThumb=btn("Pick thumbnail image",v->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                |Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i,REQ_YT_THUMB);
        });
        f.addView(pickThumb,lp(-1,dp(52),0));
        // Playlists multi-check
        f.addView(tv("Add to playlists",13,LGREY,false));
        LinearLayout playlistBox=col();
        playlistBox.addView(tv("Loading playlists…",14,LGREY,false));
        f.addView(playlistBox);
        final ArrayList<CheckBox> playlistChecks=new ArrayList<>();
        final ArrayList<String> playlistIds=new ArrayList<>();
        // Made for kids + visibility
        CheckBox madeForKids=new CheckBox(this);
        madeForKids.setText("Made for kids");
        madeForKids.setTextColor(Color.WHITE); madeForKids.setTextSize(16);
        f.addView(madeForKids,lp(-1,dp(52),0));
        Spinner visibility=darkSpinner(f,"Visibility",
            new ArrayList<>(java.util.Arrays.asList("public","unlisted","private")));
        // Schedule or go now
        CheckBox schedule=new CheckBox(this);
        schedule.setText("Schedule for later (off = go now when you tap Stream Now)");
        schedule.setTextColor(Color.WHITE); schedule.setTextSize(16);
        f.addView(schedule,lp(-1,dp(52),0));
        final java.util.Calendar when=java.util.Calendar.getInstance();
        when.add(java.util.Calendar.HOUR_OF_DAY,1);
        final TextView whenLabel=tv("",14,Color.WHITE,false);
        Runnable showWhen=()->whenLabel.setText("Scheduled: "
            +new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US)
                .format(when.getTime()));
        showWhen.run();
        f.addView(whenLabel);
        LinearLayout whenRow=row();
        Button pickDate=btn("Pick date",v->new DatePickerDialog(this,
            (view,year,month,day)->{
                when.set(java.util.Calendar.YEAR,year);
                when.set(java.util.Calendar.MONTH,month);
                when.set(java.util.Calendar.DAY_OF_MONTH,day);
                showWhen.run();
            },when.get(java.util.Calendar.YEAR),when.get(java.util.Calendar.MONTH),
            when.get(java.util.Calendar.DAY_OF_MONTH)).show());
        Button pickTime=btn("Pick time",v->new TimePickerDialog(this,
            (view,hour,minute)->{
                when.set(java.util.Calendar.HOUR_OF_DAY,hour);
                when.set(java.util.Calendar.MINUTE,minute);
                when.set(java.util.Calendar.SECOND,0);
                showWhen.run();
            },when.get(java.util.Calendar.HOUR_OF_DAY),
            when.get(java.util.Calendar.MINUTE),true).show());
        LinearLayout.LayoutParams pdp=lp(0,dp(52),1); pdp.rightMargin=dp(8);
        whenRow.addView(pickDate,pdp);
        whenRow.addView(pickTime,lp(0,dp(52),1));
        f.addView(whenRow);
        // Stream key choice already in channel settings (never shown)
        String rtmpId=acct.optString("rtmpOutputId");
        String keyChoice=rtmpId.isEmpty()
            ?"Stream key: Automatic (first/default YouTube stream key, set in Connection > YouTube > Settings)"
            :"none".equals(rtmpId)
            ?"Stream key: None — chat only (set in channel Settings); broadcast will not be bound"
            :rtmpId.startsWith("yt:")
            ?"Stream key: your chosen YouTube stream key from channel Settings (value never shown); broadcast will be bound to it"
            :"Stream key: Custom RTMP profile from channel Settings; broadcast will not be bound to a YouTube key";
        TextView keyNote=tv(keyChoice,13,LGREY,false);
        keyNote.setPadding(0,dp(12),0,0); f.addView(keyNote);
        f.addView(tv("Note: YouTube's API has no plain new-subscriber event, "
            +"so new subscribers cannot be highlighted; new members, "
            +"milestones, gifted memberships and Super Chats are.",13,LGREY,false));
        ScrollView sv=new ScrollView(this); sv.addView(f);
        AlertDialog dlg=new AlertDialog.Builder(this)
            .setTitle("YouTube — "+Accounts.label(acct)).setView(sv)
            .setPositiveButton("Create broadcast",null)
            .setNegativeButton("Close",null).show();
        // Load reuse list
        yt.fetchRecentBroadcasts(new YouTubeClient.BroadcastsCallback(){
            public void ok(java.util.List<YouTubeClient.BroadcastInfo> list){
                ui.post(()->{
                    previous.clear(); previous.addAll(list);
                    ArrayList<String> labels=new ArrayList<>();
                    labels.add("— New broadcast —");
                    for(YouTubeClient.BroadcastInfo b:list)
                        labels.add((b.title.isEmpty()?"(untitled)":b.title)
                            +(b.lifeCycleStatus.isEmpty()?"":" ["+b.lifeCycleStatus+"]"));
                    ArrayAdapter<String> ad=new ArrayAdapter<>(MainActivity.this,
                        android.R.layout.simple_spinner_item,labels);
                    ad.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item);
                    reuse.setAdapter(ad);
                    status.setText(list.isEmpty()
                        ?"No previous broadcasts found. Fill in the new broadcast."
                        :"Pick a previous broadcast to copy its title/description/"
                         +"category/visibility/made-for-kids, or fill in a new one.");
                });
            }
            public void err(String m){
                ui.post(()->status.setText("Could not load previous broadcasts: "+m));
            }
        });
        reuse.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View view,int pos,long itemId){
                if(pos<=0||pos-1>=previous.size()) return;
                YouTubeClient.BroadcastInfo b=previous.get(pos-1);
                title.setText(b.title);
                desc.setText(b.description);
                madeForKids.setChecked(b.madeForKids);
                String[] vis={"public","unlisted","private"};
                for(int i=0;i<vis.length;i++)
                    if(vis[i].equals(b.privacy)) visibility.setSelection(i);
                for(int i=0;i<categories.size();i++)
                    if(categories.get(i).id.equals(b.categoryId))
                        category.setSelection(i);
                status.setText("Copied settings from \""+b.title+"\". Edit, then Create.");
            }
            public void onNothingSelected(AdapterView<?> parent){}
        });
        // Load categories (assignable only), keep current selection id
        yt.fetchCategories(new YouTubeClient.CategoriesCallback(){
            public void ok(java.util.List<YouTubeClient.YtCategory> list){
                ui.post(()->{
                    String keepId=categories.isEmpty()?"20"
                        :categories.get(Math.max(0,Math.min(
                            category.getSelectedItemPosition(),categories.size()-1))).id;
                    categories.clear(); categories.addAll(list);
                    ArrayList<String> labels=new ArrayList<>();
                    int sel=0;
                    for(int i=0;i<list.size();i++){
                        labels.add(list.get(i).title);
                        if(list.get(i).id.equals(keepId)) sel=i;
                    }
                    ArrayAdapter<String> ad=new ArrayAdapter<>(MainActivity.this,
                        android.R.layout.simple_spinner_item,labels);
                    ad.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item);
                    category.setAdapter(ad);
                    category.setSelection(sel);
                });
            }
            public void err(String m){ /* fixed category list stays */ }
        });
        // Load playlists
        yt.fetchPlaylists(new YouTubeClient.PlaylistsCallback(){
            public void ok(java.util.List<YouTubeClient.PlaylistInfo> list){
                ui.post(()->{
                    playlistBox.removeAllViews();
                    playlistChecks.clear(); playlistIds.clear();
                    if(list.isEmpty())
                        playlistBox.addView(tv("No playlists on this channel.",14,LGREY,false));
                    for(YouTubeClient.PlaylistInfo pl:list){
                        CheckBox c=new CheckBox(MainActivity.this);
                        c.setText(pl.title); c.setTextColor(Color.WHITE);
                        c.setTextSize(15);
                        playlistBox.addView(c,lp(-1,dp(48),0));
                        playlistChecks.add(c); playlistIds.add(pl.id);
                    }
                });
            }
            public void err(String m){
                ui.post(()->{
                    playlistBox.removeAllViews();
                    playlistBox.addView(tv("Could not load playlists: "+m,14,LGREY,false));
                });
            }
        });
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String t=title.getText().toString().trim();
            if(t.isEmpty()){ status.setText("Title is empty."); return; }
            if(schedule.isChecked()
                    &&when.getTimeInMillis()<System.currentTimeMillis()-60000){
                status.setText("Scheduled time is in the past — pick a future date/time.");
                return;
            }
            YouTubeClient.BroadcastOptions opt=new YouTubeClient.BroadcastOptions();
            opt.title=t;
            opt.description=desc.getText().toString();
            int catPos=category.getSelectedItemPosition();
            opt.categoryId=(catPos>=0&&catPos<categories.size())
                ?categories.get(catPos).id:"20";
            opt.madeForKids=madeForKids.isChecked();
            opt.privacy=new String[]{"public","unlisted","private"}
                [Math.max(0,visibility.getSelectedItemPosition())];
            opt.scheduledStartMs=schedule.isChecked()?when.getTimeInMillis():0;
            for(int i=0;i<playlistChecks.size();i++)
                if(playlistChecks.get(i).isChecked())
                    opt.playlistIds.add(playlistIds.get(i));
            if(ytThumbUri!=null){
                Bitmap bmp=decode(ytThumbUri);
                if(bmp!=null){
                    // YouTube thumbnail: JPEG, ideally 1280x720, <2MB.
                    Bitmap scaled=bmp;
                    if(bmp.getWidth()>1280||bmp.getHeight()>720){
                        float scale=Math.min(1280f/bmp.getWidth(),720f/bmp.getHeight());
                        scaled=Bitmap.createScaledBitmap(bmp,
                            Math.max(1,(int)(bmp.getWidth()*scale)),
                            Math.max(1,(int)(bmp.getHeight()*scale)),true);
                    }
                    ByteArrayOutputStream bos=new ByteArrayOutputStream();
                    scaled.compress(Bitmap.CompressFormat.JPEG,90,bos);
                    opt.thumbnailJpeg=bos.toByteArray();
                }else{
                    status.setText("Thumbnail image could not be read — pick another or create without it.");
                    return;
                }
            }
            status.setText(schedule.isChecked()
                ?"Scheduling broadcast on YouTube…":"Creating broadcast on YouTube…");
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            yt.createBroadcastAndBind(opt,new YouTubeClient.Callback(){
                public void ok(String m){ ui.post(()->{
                    status.setText(m+"\nStream Now will use this broadcast.");
                    toast("YouTube broadcast ready");
                    dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    showPrepTab("outputs");
                }); }
                public void err(String m){ ui.post(()->{
                    status.setText("Failed: "+m);
                    dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                }); }
            });
        });
    }
    void rtmpForm(JSONObject existing){ rtmpForm(existing,null); }
    void rtmpForm(JSONObject existing,Runnable afterSave){
        LinearLayout f=col(); f.setPadding(dp(20),dp(8),dp(20),0);
        EditText name=dialogField(f,"Profile name",existing==null?"":existing.optString("name"));
        EditText server=dialogField(f,"Server URL (rtmp://…)",existing==null?"rtmp://":existing.optString("server"));
        // Stream key is never shown: blank keeps the existing key.
        EditText key=dialogField(f,existing==null?"Stream key"
            :"Stream key (leave blank to keep existing)","");
        key.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText bitrate=dialogField(f,"Video bitrate kbps (e.g. 3000)",existing==null?"3000":existing.optString("bitrate","3000"));
        new AlertDialog.Builder(this)
            .setTitle(existing!=null?"Edit profile":"Custom RTMP account").setView(f)
            .setPositiveButton("Save",(d,w)->{
                try{
                    JSONObject a=existing!=null?new JSONObject(existing.toString()):new JSONObject();
                    if(existing==null){ a.put("id",Accounts.newId("Custom"));
                        a.put("platform","Custom"); a.put("outputOn",true);
                        a.put("chatOn",false); a.put("readOnly",false); }
                    a.put("name",name.getText().toString().trim().isEmpty()
                        ?"RTMP profile":name.getText().toString().trim());
                    a.put("server",server.getText().toString().trim());
                    String newKey=key.getText().toString().trim();
                    if(existing==null||!newKey.isEmpty()) a.put("key",newKey);
                    a.put("bitrate",bitrate.getText().toString().trim().isEmpty()
                        ?"3000":bitrate.getText().toString().trim());
                    Accounts.upsert(this,a);
                    if(afterSave!=null) afterSave.run();
                    else showPlatformAccounts("Custom");
                }catch(Exception e){}
            }).setNegativeButton("Cancel",null).show();
    }
}
