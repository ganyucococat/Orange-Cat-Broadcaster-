package com.orangecat.broadcaster.test;

// 0.26 (Cat): mic noise suppression with a captured noise profile.
// "Get Noise Profile" captures 10 seconds of raw mic (stay quiet);
// that average spectrum is subtracted from the mic in the recording /
// stream mix. The profile lives ONLY in memory (static fields), so it
// resets every time the app closes, as Cat asked. Tapping Get Noise
// Profile again re-records and replaces it. Toggle + amount persist
// in prefs (loaded by MainActivity / BubbleService); the profile does
// not. Default without profile: Android's built-in NoiseSuppressor
// effect on the recorder mic (see Recorder) plus the amount-controlled
// downward expander below. Profile when captured: spectral
// subtraction of the captured spectrum replaces the expander.
public class NoiseSuppressor {
    public static volatile boolean enabled=false;
    public static volatile int amount=50; // 0..100
    public static volatile boolean profileReady=false;
    public static volatile boolean capturing=false;
    public static volatile long captureEndsAt=0;
    public static volatile String status="No noise profile";

    static final int N=1024, BINS=N/2+1, HOP=N/2;
    private static final float[] window=new float[N];
    static{ for(int i=0;i<N;i++)
        window[i]=(float)(0.5-0.5*Math.cos(2*Math.PI*i/(N-1))); }

    // captured profile: average magnitude per bin (Hann-windowed FFT)
    private static volatile float[] profile=null;
    // capture accumulation
    private static final Object capLock=new Object();
    private static double[] capSum=null;
    private static int capFrames=0;
    private static final short[] capBuf=new short[N];
    private static int capBufLen=0;

    public static void startCapture(){
        synchronized(capLock){
            capSum=new double[BINS]; capFrames=0; capBufLen=0;
            capturing=true;
            captureEndsAt=System.currentTimeMillis()+10_000;
            status="Recording noise profile… stay quiet";
        }
    }
    public static int captureSecondsLeft(){
        if(!capturing) return 0;
        long ms=captureEndsAt-System.currentTimeMillis();
        return (int)Math.max(0,(ms+999)/1000);
    }
    // Feed raw 44.1k mono mic samples (recorder mic, or mouth mic when
    // not recording). No-op unless capturing.
    public static void feedCapture(short[] pcm,int n){
        if(!capturing) return;
        synchronized(capLock){
            if(!capturing) return;
            int off=0;
            while(off<n){
                int take=Math.min(N-capBufLen,n-off);
                System.arraycopy(pcm,off,capBuf,capBufLen,take);
                capBufLen+=take; off+=take;
                if(capBufLen==N){
                    float[] re=new float[N], im=new float[N];
                    for(int i=0;i<N;i++) re[i]=capBuf[i]*window[i];
                    fft(re,im,false);
                    for(int b=0;b<BINS;b++)
                        capSum[b]+=Math.hypot(re[b],im[b]);
                    capFrames++;
                    // 50% overlap for a steadier average
                    System.arraycopy(capBuf,HOP,capBuf,0,HOP);
                    capBufLen=HOP;
                }
            }
            finishIfDueLocked();
        }
    }
    // Called by the bubble countdown as well, so a capture with no mic
    // samples still ends (with a failure status) instead of hanging.
    public static void finishIfDue(){
        synchronized(capLock){ finishIfDueLocked(); }
    }
    private static void finishIfDueLocked(){
        if(!capturing||System.currentTimeMillis()<captureEndsAt) return;
        capturing=false;
        // ~43 frames/sec at 50% overlap; require a solid chunk of mic.
        if(capFrames>=100&&capSum!=null){
            float[] p=new float[BINS];
            for(int b=0;b<BINS;b++) p[b]=(float)(capSum[b]/capFrames);
            profile=p; profileReady=true;
            status="Noise profile ready";
        }else{
            status=profileReady
                ?"Noise profile kept (capture got no mic audio)"
                :"No noise profile (capture got no mic audio)";
        }
        capSum=null; capFrames=0; capBufLen=0;
    }

    // ---- streaming spectral subtraction (recorder audio thread) ----
    private final float[] prevIn=new float[HOP];   // previous hop input
    private final float[] ola=new float[HOP];      // overlap-add tail
    private final float[] gainSmooth=new float[BINS];
    private boolean primed=false;
    // default (no-profile) expander state
    private double floorDb=-45, gateGain=1;
    public NoiseSuppressor(){ java.util.Arrays.fill(gainSmooth,1f); }

    // Process one 1024-sample mic frame in place. No-op when disabled.
    // No profile yet: default downward expander (amount-controlled).
    // Profile captured: spectral subtraction (adds ~512 samples /
    // 12ms of latency from the overlap-add).
    public void process(short[] frame){
        if(!enabled||frame.length<N) return;
        if(!profileReady||profile==null){ processDefault(frame); return; }
        float[] out=new float[N];
        for(int hop=0;hop<2;hop++){
            float[] re=new float[N], im=new float[N];
            for(int i=0;i<HOP;i++) re[i]=prevIn[i]*window[i];
            for(int i=0;i<HOP;i++) re[HOP+i]=frame[hop*HOP+i]*window[HOP+i];
            for(int i=0;i<HOP;i++) prevIn[i]=frame[hop*HOP+i];
            fft(re,im,false);
            float amt=Math.max(0,Math.min(100,amount))/100f;
            // amount 0 = barely any subtraction, 100 = strong.
            float alpha=0.3f+2.7f*amt;
            float floor=0.15f-0.12f*amt; // 0.15 .. 0.03
            float[] prof=profile;
            for(int b=0;b<BINS;b++){
                double mag=Math.hypot(re[b],im[b]);
                float g;
                if(mag<1e-6) g=floor;
                else g=(float)Math.max(floor,1.0-alpha*prof[b]/mag);
                // smooth gains to avoid musical-noise warble
                gainSmooth[b]=0.65f*gainSmooth[b]+0.35f*g;
                float gg=gainSmooth[b];
                re[b]*=gg; im[b]*=gg;
                if(b>0&&b<N/2){ re[N-b]*=gg; im[N-b]*=gg; }
            }
            fft(re,im,true);
            if(!primed){ // first hop has no real history; still emit
                primed=true;
            }
            for(int i=0;i<HOP;i++){
                out[hop*HOP+i]=ola[i]+re[i];
                ola[i]=re[HOP+i];
            }
        }
        for(int i=0;i<N;i++){
            int v=Math.round(out[i]);
            frame[i]=(short)Math.max(-32768,Math.min(32767,v));
        }
    }

    // Default suppression without a captured profile: track the
    // background level (slowly, mostly during quiet frames) and pull
    // frames near that level down; voice well above it passes at full
    // gain. Amount sets how far above the background full gain starts
    // and how deep the pull-down goes. Gain is smoothed + ramped
    // across the frame so it does not click or pump hard.
    private void processDefault(short[] frame){
        double sum=0;
        for(int i=0;i<N;i++) sum+=(double)frame[i]*frame[i];
        double rms=Math.sqrt(sum/N)/32768.0;
        double db=20*Math.log10(Math.max(rms,1e-7));
        if(db<floorDb+6) floorDb=0.96*floorDb+0.04*db;
        else floorDb=Math.min(-25,floorDb+0.004*(db-floorDb));
        float amt=Math.max(0,Math.min(100,amount))/100f;
        double threshold=floorDb+4+amt*14;      // full gain above this
        double target=1;
        if(db<threshold){
            double cutDb=Math.min(4+amt*20,(threshold-db)*(0.4+amt*0.9));
            target=Math.pow(10,-cutDb/20);
        }
        // fast-ish attack (noise drop), slower release (voice onset)
        double coeff=target<gateGain?0.35:0.12;
        double from=gateGain;
        gateGain+=(target-gateGain)*coeff;
        for(int i=0;i<N;i++){
            double g=from+(gateGain-from)*(i+1)/(double)N;
            int v=(int)Math.round(frame[i]*g);
            frame[i]=(short)Math.max(-32768,Math.min(32767,v));
        }
    }

    // Iterative Cooley-Tukey FFT, N=1024. inverse=true scales by 1/N.
    static void fft(float[] re,float[] im,boolean inverse){
        int n=re.length;
        for(int i=1,j=0;i<n;i++){
            int bit=n>>1;
            for(; (j&bit)!=0; bit>>=1) j^=bit;
            j^=bit;
            if(i<j){
                float t=re[i]; re[i]=re[j]; re[j]=t;
                t=im[i]; im[i]=im[j]; im[j]=t;
            }
        }
        for(int len=2;len<=n;len<<=1){
            double ang=2*Math.PI/len*(inverse?1:-1);
            float wr=(float)Math.cos(ang), wi=(float)Math.sin(ang);
            for(int i=0;i<n;i+=len){
                float cwr=1f, cwi=0f;
                for(int k=0;k<len/2;k++){
                    int u=i+k, v=i+k+len/2;
                    float vr=re[v]*cwr-im[v]*cwi;
                    float vi=re[v]*cwi+im[v]*cwr;
                    re[v]=re[u]-vr; im[v]=im[u]-vi;
                    re[u]+=vr; im[u]+=vi;
                    float nwr=cwr*wr-cwi*wi;
                    cwi=cwr*wi+cwi*wr; cwr=nwr;
                }
            }
        }
        if(inverse) for(int i=0;i<n;i++){ re[i]/=n; im[i]/=n; }
    }
}
