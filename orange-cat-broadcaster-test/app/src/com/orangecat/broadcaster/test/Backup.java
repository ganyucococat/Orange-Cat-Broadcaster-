package com.orangecat.broadcaster.test;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.*;
import org.json.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;

// Backup / restore (0.19, Cat: "back ups, save them in DCIM > Orange Cat
// Back Ups as a json zip or a single file only"; backup in main Settings).
//
// One single .zip file in Documents/Orange Cat Back Ups/ containing:
//   backup.json   - scenes, active scenes, settings, sanitised accounts
//   assets/...    - layer media (image/video/music/still) + transition imgs
//   models/...    - PNGtuber models from DCIM/Orange Cat Broadcaster Test/
//                   PNGtuber/Models (state images, Emotes, emotes.txt)
//
// NEVER included: Twitch/YouTube access+refresh tokens, stream keys,
// Custom RTMP key, YouTube API key, OAuth verifier/state, recording
// folder SAF grant. Restoring on the same device keeps existing logins
// (tokens stay in prefs, keyed by the preserved account ids) and keeps an
// existing Custom RTMP key for the same account id; on a new device Cat
// re-logs in and re-enters the Custom key.
public class Backup {
    static final String BACKUP_DIR = "Documents/Orange Cat Back Ups";
    static final String MODELS_ROOT = "DCIM/Orange Cat Broadcaster Test/PNGtuber/Models";
    static final String TRANSITIONS_DIR = "DCIM/Orange Cat Broadcaster Test/transitions";
    static final String RESTORED_DIR = "DCIM/Orange Cat Broadcaster Test/Restored Assets";

    // Settings allowlist: key -> type. Anything not listed is not backed up.
    static final String[][] PREF_KEYS = {
        {"micGain","float"},{"micSelection","string"},
        {"recordQuality","string"},{"recordVod","bool"},
        {"orientH","bool"},{"orientV","bool"},
        {"transEnabled","bool"},{"transFadeMs","int"},{"transHoldMs","int"},
        {"bubbleLockedOpacityPercent","int"},
        {"bubblePanelScalePercent","int"},{"bubblePanelWidthDp","int"},
        {"yt_client_id","string"}, // public Android OAuth client id, not a secret
    };
    // Account fields safe to back up (no key/token/liveChatId/pending*).
    static final String[] ACCOUNT_FIELDS = {
        "id","platform","name","login","displayName","channelId",
        "outputOn","chatOn","readOnly","rtmpOutputId","server","bitrate"};

    public static class Result {
        public boolean ok; public String title, message;
        public ArrayList<String> importedNames = new ArrayList<>();
        Result(boolean ok,String t,String m){ this.ok=ok; title=t; message=m; }
    }
    public static class BackupFile {
        public Uri uri; public String name; public long size, modified;
    }

    // ---------------- export ----------------
    public static Result exportBackup(Context ctx){
        ContentResolver cr = ctx.getContentResolver();
        SharedPreferences prefs = ctx.getSharedPreferences("broadcaster",Context.MODE_PRIVATE);
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date());
        String fileName = "OrangeCatBroadcaster-Backup-"+stamp+".zip";
        Uri dest = null;
        try{
            // Collect scenes + assets first (dedupe by original uri).
            JSONArray scenes = new JSONArray(prefs.getString("scenes","[]"));
            JSONArray transitions = new JSONArray(prefs.getString("transitionUris","[]"));
            LinkedHashMap<String,JSONObject> assets = new LinkedHashMap<>(); // uri -> meta
            for(int i=0;i<scenes.length();i++){
                JSONObject sc=scenes.optJSONObject(i); if(sc==null) continue;
                JSONArray ls=sc.optJSONArray("layers"); if(ls==null) continue;
                for(int j=0;j<ls.length();j++){
                    JSONObject l=ls.optJSONObject(j); if(l==null) continue;
                    String uri=l.optString("uri","");
                    if(uri.isEmpty() || !isLocalUri(uri)) continue;
                    if(!assets.containsKey(uri))
                        assets.put(uri,assetMeta(ctx,uri,"layer",l.optString("name","asset")));
                }
            }
            for(int i=0;i<transitions.length();i++){
                String uri=transitions.optString(i,"");
                if(uri.isEmpty() || !isLocalUri(uri)) continue;
                if(!assets.containsKey(uri))
                    assets.put(uri,assetMeta(ctx,uri,"transition","transition"));
                else assets.get(uri).put("kind","transition"); // restore to transitions folder
            }
            int n=0;
            for(JSONObject a:assets.values()){
                n++;
                a.put("entry",String.format(Locale.US,"assets/%04d-%s",n,
                    sanitizeFile(a.optString("name","asset"))));
            }
            // Rewrite scene/transition uris to asset refs in the backed-up copy.
            JSONArray scenesOut = new JSONArray(scenes.toString());
            for(int i=0;i<scenesOut.length();i++){
                JSONObject sc=scenesOut.optJSONObject(i); if(sc==null) continue;
                JSONArray ls=sc.optJSONArray("layers"); if(ls==null) continue;
                for(int j=0;j<ls.length();j++){
                    JSONObject l=ls.optJSONObject(j); if(l==null) continue;
                    JSONObject a=assets.get(l.optString("uri",""));
                    if(a!=null){
                        l.put("backupAsset",a.optString("entry"));
                        l.put("originalUri",l.optString("uri"));
                        l.put("uri","");
                    }
                }
            }
            JSONArray transOut = new JSONArray();
            for(int i=0;i<transitions.length();i++){
                String uri=transitions.optString(i,"");
                JSONObject a=assets.get(uri);
                JSONObject t=new JSONObject();
                if(a!=null){ t.put("backupAsset",a.optString("entry")); t.put("originalUri",uri); }
                else t.put("originalUri",uri);
                transOut.put(t);
            }

            ContentValues v=new ContentValues();
            v.put(MediaStore.Files.FileColumns.DISPLAY_NAME,fileName);
            v.put(MediaStore.Files.FileColumns.MIME_TYPE,"application/zip");
            v.put(MediaStore.Files.FileColumns.RELATIVE_PATH,BACKUP_DIR);
            if(Build.VERSION.SDK_INT>=29) v.put(MediaStore.Files.FileColumns.IS_PENDING,1);
            dest=cr.insert(MediaStore.Files.getContentUri("external"),v);
            if(dest==null) return new Result(false,"Backup failed",
                "Could not create "+fileName+" in "+BACKUP_DIR+".");

            int assetsOk=0, modelFiles=0;
            ArrayList<String> missing=new ArrayList<>();
            HashSet<String> written=new HashSet<>();
            try(OutputStream raw=cr.openOutputStream(dest);
                ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(raw))){
                zip.setLevel(1); // assets are mostly already-compressed media
                if(raw==null) throw new IOException("openOutputStream returned null");
                // Assets first, manifest last (restore reads it by name).
                for(Map.Entry<String,JSONObject> e:assets.entrySet()){
                    JSONObject a=e.getValue();
                    try(InputStream in=cr.openInputStream(Uri.parse(e.getKey()))){
                        if(in==null) throw new IOException("null stream");
                        zip.putNextEntry(new ZipEntry(a.optString("entry")));
                        copy(in,zip); zip.closeEntry();
                        a.put("bundled",true); assetsOk++;
                    }catch(Exception ex){
                        a.put("bundled",false);
                        missing.add(a.optString("name",e.getKey()));
                    }
                }
                modelFiles = writeModels(ctx,zip,written);
                JSONObject manifest=buildManifest(ctx,prefs,scenesOut,transOut,assets,missing);
                zip.putNextEntry(new ZipEntry("backup.json"));
                zip.write(manifest.toString(2).getBytes("UTF-8"));
                zip.closeEntry();
            }
            if(Build.VERSION.SDK_INT>=29){
                ContentValues done=new ContentValues();
                done.put(MediaStore.Files.FileColumns.IS_PENDING,0);
                cr.update(dest,done,null,null);
            }
            long size=querySize(cr,dest);
            StringBuilder msg=new StringBuilder();
            msg.append(BACKUP_DIR).append("/\n").append(fileName);
            if(size>0) msg.append("\n").append(humanSize(size));
            msg.append("\n\nScenes: ").append(scenes.length())
               .append("\nAssets bundled: ").append(assetsOk)
               .append(" / ").append(assets.size())
               .append("\nPNGtuber model files: ").append(modelFiles)
               .append("\n\nTokens and stream keys are NOT in the backup. ")
               .append("On a new device, log in again and re-enter any Custom RTMP key.");
            if(!missing.isEmpty()){
                msg.append("\n\nCould not read ").append(missing.size())
                   .append(" asset(s) (kept as original references only):");
                for(String m:missing) msg.append("\n- ").append(m);
            }
            return new Result(true,"Backup saved",msg.toString());
        }catch(Exception e){
            if(dest!=null){ try{ cr.delete(dest,null,null); }catch(Exception ignored){} }
            return new Result(false,"Backup failed",String.valueOf(e.getMessage()));
        }
    }

    static JSONObject buildManifest(Context ctx,SharedPreferences prefs,JSONArray scenes,
            JSONArray transitions,LinkedHashMap<String,JSONObject> assets,
            ArrayList<String> missing) throws Exception{
        JSONObject m=new JSONObject();
        m.put("format","orange-cat-broadcaster-backup");
        m.put("formatVersion",1);
        m.put("app","Orange Cat Broadcaster");
        m.put("appVersion","0.24");
        m.put("createdAt",System.currentTimeMillis());
        m.put("createdAtText",new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new Date()));
        m.put("scenes",scenes);
        m.put("activeScenes",new JSONArray(prefs.getString("activeScenes","[]")));
        m.put("transitions",transitions);
        JSONArray assetArr=new JSONArray();
        for(JSONObject a:assets.values()) assetArr.put(a);
        m.put("assets",assetArr);
        JSONObject prefObj=new JSONObject();
        for(String[] kv:PREF_KEYS){
            if(!prefs.contains(kv[0])) continue;
            JSONObject p=new JSONObject(); p.put("type",kv[1]);
            switch(kv[1]){
                case "bool": p.put("value",prefs.getBoolean(kv[0],false)); break;
                case "int": p.put("value",prefs.getInt(kv[0],0)); break;
                case "float": p.put("value",(double)prefs.getFloat(kv[0],0f)); break;
                default: p.put("value",prefs.getString(kv[0],"")); break;
            }
            prefObj.put(kv[0],p);
        }
        m.put("settings",prefObj);
        // Accounts, sanitised.
        JSONArray accts=new JSONArray();
        for(JSONObject a:Accounts.list(ctx,null)){
            JSONObject o=new JSONObject();
            for(String f:ACCOUNT_FIELDS) if(a.has(f)) o.put(f,a.get(f));
            accts.put(o);
        }
        m.put("accounts",accts);
        m.put("excluded","OAuth tokens, stream keys, Custom RTMP key, YouTube API key, "
            +"recording folder grant. Re-login / re-enter keys after restoring on a new device.");
        if(!missing.isEmpty()) m.put("missingAssets",new JSONArray(missing));
        return m;
    }

    // Model state images + emotes.txt from the Broadcaster models folder.
    static int writeModels(Context ctx,ZipOutputStream zip,HashSet<String> written){
        ContentResolver cr=ctx.getContentResolver(); int count=0;
        String[] cols={MediaStore.Images.Media._ID,MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH};
        try(Cursor c=cr.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,cols,
                MediaStore.Images.Media.RELATIVE_PATH+" LIKE ?",
                new String[]{MODELS_ROOT+"/%"},MediaStore.Images.Media.RELATIVE_PATH)){
            if(c!=null) while(c.moveToNext()){
                String display=c.getString(1), rel=c.getString(2);
                if(display==null||rel==null) continue;
                String sub=rel.replaceAll("/+$","").substring(MODELS_ROOT.length()+1);
                if(sub.startsWith("Trashcan")) continue;
                String entry="models/"+sub+"/"+normalizeDisplay(display);
                if(!written.add(entry)) continue;
                Uri uri=Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    String.valueOf(c.getLong(0)));
                try(InputStream in=cr.openInputStream(uri)){
                    if(in==null) continue;
                    zip.putNextEntry(new ZipEntry(entry)); copy(in,zip); zip.closeEntry();
                    count++;
                }catch(Exception ignored){}
            }
        }catch(Exception ignored){}
        // emotes.txt + hotkeys.txt (text files, not in Images)
        try(Cursor c=cr.query(MediaStore.Files.getContentUri("external"),
                new String[]{MediaStore.Files.FileColumns._ID,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.RELATIVE_PATH},
                MediaStore.Files.FileColumns.RELATIVE_PATH+" LIKE ? AND ("+
                MediaStore.Files.FileColumns.DISPLAY_NAME+"=? OR "+
                MediaStore.Files.FileColumns.DISPLAY_NAME+"=?)",
                new String[]{MODELS_ROOT+"/%","emotes.txt","hotkeys.txt"},null)){
            if(c!=null) while(c.moveToNext()){
                String rel=c.getString(2); if(rel==null) continue;
                String display=c.getString(1);
                String sub=rel.replaceAll("/+$","").substring(MODELS_ROOT.length()+1);
                if(sub.startsWith("Trashcan")) continue;
                String entry="models/"+sub+"/"+display;
                if(!written.add(entry)) continue;
                Uri uri=Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),
                    String.valueOf(c.getLong(0)));
                try(InputStream in=cr.openInputStream(uri)){
                    if(in==null) continue;
                    zip.putNextEntry(new ZipEntry(entry)); copy(in,zip); zip.closeEntry();
                    count++;
                }catch(Exception ignored){}
            }
        }catch(Exception ignored){}
        return count;
    }

    // ---------------- restore ----------------
    public static ArrayList<BackupFile> listBackups(Context ctx){
        ArrayList<BackupFile> out=new ArrayList<>();
        ContentResolver cr=ctx.getContentResolver();
        try(Cursor c=cr.query(MediaStore.Files.getContentUri("external"),
                new String[]{MediaStore.Files.FileColumns._ID,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.DATE_MODIFIED},
                MediaStore.Files.FileColumns.RELATIVE_PATH+" LIKE ?",
                new String[]{BACKUP_DIR+"%"},
                MediaStore.Files.FileColumns.DATE_MODIFIED+" DESC")){
            if(c!=null) while(c.moveToNext()){
                String name=c.getString(1);
                if(name==null||!name.toLowerCase(Locale.US).endsWith(".zip")) continue;
                BackupFile b=new BackupFile();
                b.uri=Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),
                    String.valueOf(c.getLong(0)));
                b.name=name; b.size=c.getLong(2); b.modified=c.getLong(3)*1000L;
                out.add(b);
            }
        }catch(Exception ignored){}
        return out;
    }

    public static Result restoreBackup(Context ctx,Uri zipUri,String zipName){
        ContentResolver cr=ctx.getContentResolver();
        SharedPreferences prefs=ctx.getSharedPreferences("broadcaster",Context.MODE_PRIVATE);
        File tmp=null;
        try{
            // Copy to cache so ZipFile can random-access (manifest + assets).
            tmp=File.createTempFile("ocb-restore",".zip",ctx.getCacheDir());
            try(InputStream in=cr.openInputStream(zipUri);
                OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){
                if(in==null) throw new IOException("Could not open "+zipName);
                copy(in,out);
            }
            try(ZipFile zip=new ZipFile(tmp)){
                ZipEntry manEntry=zip.getEntry("backup.json");
                if(manEntry==null) return new Result(false,"Restore failed",
                    zipName+" has no backup.json - not an Orange Cat Broadcaster backup.");
                JSONObject m;
                try(InputStream in=zip.getInputStream(manEntry)){
                    m=new JSONObject(readAll(in));
                }
                if(!"orange-cat-broadcaster-backup".equals(m.optString("format")))
                    return new Result(false,"Restore failed",
                        zipName+" is not an Orange Cat Broadcaster backup.");

                // Extract assets -> new content uris.
                HashMap<String,String> extracted=new HashMap<>(); // entry -> uri
                int assetsOk=0, assetsMissing=0, modelFiles=0;
                JSONArray assetArr=m.optJSONArray("assets");
                if(assetArr!=null) for(int i=0;i<assetArr.length();i++){
                    JSONObject a=assetArr.optJSONObject(i); if(a==null) continue;
                    String entry=a.optString("entry","");
                    ZipEntry ze=safeEntry(zip,entry);
                    if(ze==null){ assetsMissing++; continue; }
                    String kind=a.optString("kind","layer");
                    String dir=kind.equals("transition")?TRANSITIONS_DIR:RESTORED_DIR;
                    Uri dest=insertMedia(ctx,a.optString("name","asset"),
                        a.optString("mime","application/octet-stream"),dir);
                    if(dest==null){ assetsMissing++; continue; }
                    try(InputStream in=zip.getInputStream(ze);
                        OutputStream out=cr.openOutputStream(dest)){
                        if(out==null) throw new IOException("null out");
                        copy(in,out);
                    }catch(Exception e){
                        try{ cr.delete(dest,null,null); }catch(Exception ignored){}
                        assetsMissing++; continue;
                    }
                    finishPending(cr,dest);
                    extracted.put(entry,dest.toString()); assetsOk++;
                }
                // Extract models back into the Broadcaster models folder.
                Enumeration<? extends ZipEntry> en=zip.entries();
                while(en.hasMoreElements()){
                    ZipEntry ze=en.nextElement();
                    String name=ze.getName();
                    if(ze.isDirectory()||!name.startsWith("models/")) continue;
                    String rel=name.substring("models/".length());
                    if(rel.contains("..")||rel.startsWith("/")) continue;
                    int slash=rel.lastIndexOf('/');
                    if(slash<=0) continue;
                    String dir=MODELS_ROOT+"/"+rel.substring(0,slash)+"/";
                    String display=rel.substring(slash+1);
                    boolean text=display.equals("emotes.txt")
                        ||display.equals("hotkeys.txt");
                    deleteDcim(ctx,dir,display);
                    Uri dest=text?insertFile(ctx,display,"text/plain",dir)
                        :insertMedia(ctx,display,"image/png",dir);
                    if(dest==null) continue;
                    try(InputStream in=zip.getInputStream(ze);
                        OutputStream out=cr.openOutputStream(dest)){
                        if(out==null) throw new IOException("null out");
                        copy(in,out);
                    }catch(Exception e){
                        try{ cr.delete(dest,null,null); }catch(Exception ignored){}
                        continue;
                    }
                    finishPending(cr,dest); modelFiles++;
                }

                // Scenes: point layers at extracted assets (fallback original).
                JSONArray scenes=m.optJSONArray("scenes");
                if(scenes==null) scenes=new JSONArray();
                for(int i=0;i<scenes.length();i++){
                    JSONObject sc=scenes.optJSONObject(i); if(sc==null) continue;
                    JSONArray ls=sc.optJSONArray("layers"); if(ls==null) continue;
                    for(int j=0;j<ls.length();j++){
                        JSONObject l=ls.optJSONObject(j); if(l==null) continue;
                        String entry=l.optString("backupAsset","");
                        if(!entry.isEmpty()){
                            String uri=extracted.get(entry);
                            l.put("uri",uri!=null?uri:l.optString("originalUri",""));
                            l.remove("backupAsset"); l.remove("originalUri");
                        }
                    }
                }
                JSONArray transUris=new JSONArray();
                JSONArray trans=m.optJSONArray("transitions");
                if(trans!=null) for(int i=0;i<trans.length();i++){
                    JSONObject t=trans.optJSONObject(i); if(t==null) continue;
                    String uri=extracted.get(t.optString("backupAsset",""));
                    if(uri==null) uri=t.optString("originalUri","");
                    if(!uri.isEmpty()) transUris.put(uri);
                }

                SharedPreferences.Editor ed=prefs.edit();
                ed.putString("scenes",scenes.toString());
                JSONArray act=m.optJSONArray("activeScenes");
                ed.putString("activeScenes",act==null?"[]":act.toString());
                ed.putString("transitionUris",transUris.toString());
                JSONObject settings=m.optJSONObject("settings");
                int settingsCount=0;
                if(settings!=null){
                    for(String[] kv:PREF_KEYS){
                        JSONObject p=settings.optJSONObject(kv[0]); if(p==null) continue;
                        switch(kv[1]){
                            case "bool": ed.putBoolean(kv[0],p.optBoolean("value")); break;
                            case "int": ed.putInt(kv[0],p.optInt("value")); break;
                            case "float": ed.putFloat(kv[0],(float)p.optDouble("value")); break;
                            default: ed.putString(kv[0],p.optString("value","")); break;
                        }
                        settingsCount++;
                    }
                }
                ed.commit();

                // Accounts: replace list, but preserve this device's Custom
                // key / pending broadcast for matching ids (tokens untouched).
                JSONArray accts=m.optJSONArray("accounts");
                int acctCount=0;
                if(accts!=null){
                    HashMap<String,JSONObject> existing=new HashMap<>();
                    for(JSONObject a:Accounts.list(ctx,null))
                        existing.put(a.optString("id"),a);
                    JSONArray out=new JSONArray();
                    for(int i=0;i<accts.length();i++){
                        JSONObject a=accts.optJSONObject(i); if(a==null) continue;
                        JSONObject o=new JSONObject();
                        for(String f:ACCOUNT_FIELDS) if(a.has(f)) o.put(f,a.get(f));
                        JSONObject old=existing.get(o.optString("id"));
                        if(old!=null){
                            for(String f:new String[]{"key","liveChatId",
                                    "pendingBroadcastId","pendingBroadcastTitle"})
                                if(old.has(f)) o.put(f,old.get(f));
                        }
                        out.put(o); acctCount++;
                    }
                    Accounts.save(ctx,out);
                }

                StringBuilder msg=new StringBuilder();
                msg.append("Restored from ").append(zipName)
                   .append("\n\nScenes: ").append(scenes.length())
                   .append("\nSettings: ").append(settingsCount)
                   .append("\nAccounts listed: ").append(acctCount)
                   .append("\nAssets extracted: ").append(assetsOk);
                if(assetsMissing>0) msg.append(" (").append(assetsMissing).append(" missing)");
                msg.append("\nPNGtuber model files: ").append(modelFiles)
                   .append("\n\nLogins already on this device still work. ")
                   .append("On a new device, log in again and re-enter any Custom RTMP key ")
                   .append("(tokens/keys are never in the backup).");
                return new Result(true,"Restore done",msg.toString());
            }
        }catch(Exception e){
            return new Result(false,"Restore failed",String.valueOf(e.getMessage()));
        }finally{
            if(tmp!=null){ try{ tmp.delete(); }catch(Exception ignored){} }
        }
    }


    // ---------------- shared model export / import (0.20) ----------------
    // Same zip format as Orange Cat PNG Camera: model.json +
    // models/<Model>/... so exports cross-import between the two apps.
    // Import also accepts either app's full backup zip (models only) and
    // renames on name clash; full restore above overwrites (restore).
    public static Result exportModel(Context ctx, String modelName) {
        ContentResolver cr = ctx.getContentResolver();
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        String fileName = "OrangeCatModel-" + sanitizeFile(modelName) + "-" + stamp + ".zip";
        Uri dest = null;
        try {
            dest = insertZip(ctx, fileName);
            if (dest == null) return new Result(false, "Export failed",
                    "Could not create " + fileName + " in " + BACKUP_DIR + ".");
            int files;
            try (OutputStream raw = cr.openOutputStream(dest);
                 ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(raw))) {
                if (raw == null) throw new IOException("openOutputStream returned null");
                zip.setLevel(1);
                HashSet<String> written = new HashSet<>();
                files = writeModelTree(ctx, zip, written,
                        MODELS_ROOT + "/" + modelName, "models/" + modelName);
                JSONObject m = new JSONObject();
                m.put("format", "orange-cat-model");
                m.put("formatVersion", 1);
                m.put("app", "Orange Cat Broadcaster");
                m.put("name", modelName);
                m.put("createdAt", System.currentTimeMillis());
                zip.putNextEntry(new ZipEntry("model.json"));
                zip.write(m.toString(2).getBytes("UTF-8"));
                zip.closeEntry();
            }
            if (files == 0) {
                try { cr.delete(dest, null, null); } catch (Exception ignored) {}
                return new Result(false, "Export failed",
                        "No files found for model \"" + modelName + "\".");
            }
            finishPending(cr, dest);
            long size = querySize(cr, dest);
            return new Result(true, "Model exported",
                    BACKUP_DIR + "/\n" + fileName
                    + (size > 0 ? "\n" + humanSize(size) : "")
                    + "\n\nFiles: " + files
                    + "\n\nImportable into Orange Cat Broadcaster and "
                    + "Orange Cat PNG Camera.");
        } catch (Exception e) {
            if (dest != null) { try { cr.delete(dest, null, null); } catch (Exception ignored) {} }
            return new Result(false, "Export failed", String.valueOf(e.getMessage()));
        }
    }

    public static Result importModels(Context ctx, Uri zipUri, String zipName) {
        return importModels(ctx, zipUri, zipName, null);
    }
    public static Result importModels(Context ctx, Uri zipUri, String zipName,
                                      Map<String, String> chosen) {
        try {
            ArrayList<String> models = peekModelNames(ctx, zipUri, zipName);
            if (models.isEmpty()) return new Result(false, "Import failed",
                    zipName + " has no models/ entries - not an Orange Cat "
                    + "model or backup zip.");
            LinkedHashMap<String, String> rename = new LinkedHashMap<>();
            HashSet<String> existing = new HashSet<>(modelNames(ctx));
            for (String model : models) {
                String desired = chosen != null && chosen.containsKey(model)
                        ? chosen.get(model) : model;
                desired = desired == null ? model
                        : desired.replaceAll("[\\\\/]", " ").trim();
                if (desired.isEmpty()) desired = model;
                String target = desired; int k = 2;
                while (existing.contains(target)) target = desired + " (" + (k++) + ")";
                existing.add(target);
                rename.put(model, target);
            }
            int files = 0, entries = 0;
            ArrayList<String> failures = new ArrayList<>();
            try (InputStream raw = ctx.getContentResolver().openInputStream(zipUri)) {
                if (raw == null) throw new IOException("Could not open " + zipName);
                ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw));
                ZipEntry ze;
                while ((ze = zis.getNextEntry()) != null) {
                    if (ze.isDirectory()) continue;
                    String name = normalizeEntry(ze.getName());
                    String model = modelOfEntry(name);
                    String rel;
                    if (model != null) {
                        rel = name.substring("models/".length() + model.length() + 1);
                    } else if (models.size() == 1) {
                        String base = name.substring(name.lastIndexOf('/') + 1);
                        if (!isStateDisplay(base) && !base.equals("emotes.txt")
                                && !base.equals("hotkeys.txt")
                                && !name.contains("/Emotes/")) continue;
                        model = models.get(0);
                        int ei = name.indexOf("/Emotes/");
                        rel = ei >= 0 ? name.substring(ei + 1) : base;
                    } else continue;
                    if (rel.contains("..") || rel.startsWith("/")) continue;
                    entries++;
                    String target = rename.getOrDefault(model, model);
                    int slash = rel.lastIndexOf('/');
                    String dir = MODELS_ROOT + "/" + target
                            + (slash > 0 ? "/" + rel.substring(0, slash) : "") + "/";
                    String display = normalizeDisplay(
                            slash >= 0 ? rel.substring(slash + 1) : rel);
                    boolean text = display.endsWith(".txt");
                    deleteDcim(ctx, dir, display);
                    lastInsertError = "";
                    Uri dest = text ? insertFile(ctx, display, "text/plain", dir)
                            : insertMedia(ctx, display, "image/png", dir);
                    if (dest == null) {
                        failures.add(display + ": could not create in " + dir
                                + (lastInsertError.isEmpty() ? "" : " (" + lastInsertError + ")"));
                        continue;
                    }
                    try (OutputStream out = ctx.getContentResolver().openOutputStream(dest)) {
                        if (out == null) throw new IOException("null out");
                        copy(zis, out);
                    } catch (Exception e) {
                        try { ctx.getContentResolver().delete(dest, null, null); }
                        catch (Exception ignored) {}
                        failures.add(display + ": " + e.getMessage());
                        continue;
                    }
                    finishPending(ctx.getContentResolver(), dest);
                    files++;
                }
            }
            StringBuilder msg = new StringBuilder("Imported from " + zipName + "\n");
            for (Map.Entry<String, String> e : rename.entrySet())
                msg.append("\n- ").append(e.getValue())
                   .append(e.getKey().equals(e.getValue()) ? ""
                           : " (renamed from " + e.getKey() + ")");
            msg.append("\n\nFiles: ").append(files).append(" / ").append(entries);
            if (!failures.isEmpty()) {
                msg.append("\nFailed: ").append(failures.size());
                for (int i = 0; i < Math.min(3, failures.size()); i++)
                    msg.append("\n- ").append(failures.get(i));
            }
            Result r = new Result(files > 0,
                    files > 0 ? "Model imported" : "Import failed", msg.toString());
            if (files > 0) r.importedNames.addAll(rename.values());
            return r;
        } catch (Exception e) {
            return new Result(false, "Import failed",
                    zipName + ": " + e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : " - " + e.getMessage()));
        }
    }

    // ---- zip import robustness (0.23/0.37) ----
    // Cat: zip importing not working in Broadcaster; PNG zip select works
    // but import fails. Likely causes fixed here: SAF mime filtering,
    // ZipFile cache copy, nested/backslash entry paths, duplicate-suffix
    // state filenames ("closed-open (1).png" loaders ignore), silent
    // extraction failures, and deleted-but-hidden PNG models (files stay
    // in DCIM, hidden-models.txt hides them; re-import stayed invisible).
    static String lastInsertError = "";
    static String normalizeEntry(String n) {
        if (n == null) return "";
        n = n.replace('\\', '/');
        while (n.startsWith("./") || n.startsWith("/")) n = n.substring(n.startsWith("./") ? 2 : 1);
        int i = n.indexOf("models/");
        if (i > 0) n = n.substring(i);
        return n;
    }
    static String normalizeDisplay(String d) {
        d = d.replaceAll(" \\(\\d+\\)(\\.[^.]+)$", "$1");
        if (!d.contains(".")) d = d + ".png";
        return d;
    }
    static boolean isStateDisplay(String d) {
        String base = normalizeDisplay(d).replaceAll("\\.[^.]+$", "");
        for (String s : new String[]{"closed-mouth-open-eyes","open-mouth-open-eyes",
                "closed-mouth-closed-eyes","open-mouth-closed-eyes"})
            if (s.equals(base)) return true;
        return false;
    }
    public static ArrayList<String> peekModelNames(Context ctx, Uri uri, String zipName)
            throws Exception {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        String jsonName = null; boolean rootStates = false;
        try (InputStream raw = ctx.getContentResolver().openInputStream(uri)) {
            if (raw == null) throw new IOException("Could not open " + zipName);
            ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw));
            ZipEntry ze;
            while ((ze = zis.getNextEntry()) != null) {
                String name = normalizeEntry(ze.getName());
                if (ze.isDirectory()) continue;
                if (name.equals("model.json") || name.endsWith("/model.json")) {
                    try {
                        JSONObject m = new JSONObject(readAll(zis));
                        jsonName = m.optString("name", null);
                    } catch (Exception ignored) {}
                    continue;
                }
                String model = modelOfEntry(name);
                if (model != null) { names.add(model); continue; }
                String base = name.substring(name.lastIndexOf('/') + 1);
                if (isStateDisplay(base) || base.equals("emotes.txt")) rootStates = true;
            }
        }
        if (names.isEmpty() && (jsonName != null || rootStates)) {
            String n = jsonName;
            if (n == null || n.trim().isEmpty()) {
                n = zipName == null ? "Imported Model" : zipName.replaceAll("(?i)\\.zip$", "");
                n = n.replaceAll("^OrangeCatModel-", "").replaceAll("-\\d{8}-\\d{6}$", "");
            }
            names.add(n.trim());
        }
        return new ArrayList<>(names);
    }
    static HashSet<String> hiddenModelNames(Context ctx, String modelsRoot) {
        HashSet<String> out = new HashSet<>();
        int slash = modelsRoot.lastIndexOf('/');
        if (slash <= 0) return out;
        String parent = modelsRoot.substring(0, slash);
        try (Cursor c = ctx.getContentResolver().query(
                MediaStore.Files.getContentUri("external"),
                new String[]{MediaStore.Files.FileColumns._ID},
                MediaStore.Files.FileColumns.RELATIVE_PATH + " IN (?,?) AND "
                        + MediaStore.Files.FileColumns.DISPLAY_NAME + "=?",
                new String[]{parent, parent + "/", "hidden-models.txt"},
                MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC")) {
            if (c != null && c.moveToFirst()) {
                Uri uri = Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),
                        String.valueOf(c.getLong(0)));
                try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                    if (in != null) for (String line : readAll(in).split("\n"))
                        if (!line.trim().isEmpty()) out.add(line.trim());
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    static String modelOfEntry(String name) {
        if (name == null || !name.startsWith("models/")) return null;
        String rel = name.substring("models/".length());
        int slash = rel.indexOf('/');
        if (slash <= 0) return null;
        String model = rel.substring(0, slash);
        if (model.equals("Trashcan") || model.contains("..")) return null;
        return model;
    }

    public static ArrayList<String> modelNames(Context ctx) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        HashSet<String> hidden = hiddenModelNames(ctx, MODELS_ROOT);
        try (Cursor c = ctx.getContentResolver().query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.Images.Media.RELATIVE_PATH},
                MediaStore.Images.Media.RELATIVE_PATH + " LIKE ?",
                new String[]{MODELS_ROOT + "/%"}, null)) {
            if (c != null) while (c.moveToNext()) {
                String rel = c.getString(0);
                if (rel == null) continue;
                String sub = rel.replaceAll("/+$", "");
                if (sub.length() <= MODELS_ROOT.length()) continue;
                sub = sub.substring(MODELS_ROOT.length() + 1);
                int slash = sub.indexOf('/');
                String model = slash >= 0 ? sub.substring(0, slash) : sub;
                if (!model.equals("Trashcan") && !model.isEmpty() && !hidden.contains(model)) names.add(model);
            }
        } catch (Exception ignored) {}
        return new ArrayList<>(names);
    }

    static int writeModelTree(Context ctx, ZipOutputStream zip, HashSet<String> written,
                              String dcimDir, String entryPrefix) {
        ContentResolver cr = ctx.getContentResolver();
        int count = 0;
        String[] cols = {MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.RELATIVE_PATH};
        try (Cursor c = cr.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cols,
                MediaStore.Images.Media.RELATIVE_PATH + " LIKE ?",
                new String[]{dcimDir + "/%"}, MediaStore.Images.Media.RELATIVE_PATH)) {
            if (c != null) while (c.moveToNext()) {
                String display = c.getString(1), rel = c.getString(2);
                if (display == null || rel == null) continue;
                String sub = rel.replaceAll("/+$", "");
                if (sub.length() <= dcimDir.length()) continue;
                sub = sub.substring(dcimDir.length() + 1);
                String entry = entryPrefix + "/" + sub + "/" + normalizeDisplay(display);
                if (!written.add(entry)) continue;
                Uri uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        String.valueOf(c.getLong(0)));
                if (writeUri(cr, zip, uri, entry)) count++;
            }
        } catch (Exception ignored) {}
        try (Cursor c = cr.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cols,
                MediaStore.Images.Media.RELATIVE_PATH + " IN (?,?)",
                new String[]{dcimDir, dcimDir + "/"}, null)) {
            if (c != null) while (c.moveToNext()) {
                String display = c.getString(1);
                if (display == null) continue;
                String entry = entryPrefix + "/" + normalizeDisplay(display);
                if (!written.add(entry)) continue;
                Uri uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        String.valueOf(c.getLong(0)));
                if (writeUri(cr, zip, uri, entry)) count++;
            }
        } catch (Exception ignored) {}
        try (Cursor c = cr.query(MediaStore.Files.getContentUri("external"),
                new String[]{MediaStore.Files.FileColumns._ID,
                        MediaStore.Files.FileColumns.DISPLAY_NAME,
                        MediaStore.Files.FileColumns.RELATIVE_PATH},
                MediaStore.Files.FileColumns.RELATIVE_PATH + " LIKE ? AND ("
                        + MediaStore.Files.FileColumns.DISPLAY_NAME + "=? OR "
                        + MediaStore.Files.FileColumns.DISPLAY_NAME + "=?)",
                new String[]{dcimDir + "/%", "emotes.txt", "hotkeys.txt"}, null)) {
            if (c != null) while (c.moveToNext()) {
                String display = c.getString(1), rel = c.getString(2);
                if (display == null || rel == null) continue;
                String sub = rel.replaceAll("/+$", "");
                if (sub.length() <= dcimDir.length()) continue;
                sub = sub.substring(dcimDir.length() + 1);
                String entry = entryPrefix + "/" + sub + "/" + normalizeDisplay(display);
                if (!written.add(entry)) continue;
                Uri uri = Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),
                        String.valueOf(c.getLong(0)));
                if (writeUri(cr, zip, uri, entry)) count++;
            }
        } catch (Exception ignored) {}
        // emotes.txt directly in the model folder
        try (Cursor c = cr.query(MediaStore.Files.getContentUri("external"),
                new String[]{MediaStore.Files.FileColumns._ID,
                        MediaStore.Files.FileColumns.DISPLAY_NAME},
                MediaStore.Files.FileColumns.RELATIVE_PATH + " IN (?,?) AND ("
                        + MediaStore.Files.FileColumns.DISPLAY_NAME + "=? OR "
                        + MediaStore.Files.FileColumns.DISPLAY_NAME + "=?)",
                new String[]{dcimDir, dcimDir + "/", "emotes.txt", "hotkeys.txt"}, null)) {
            if (c != null) while (c.moveToNext()) {
                String display = c.getString(1);
                if (display == null) continue;
                String entry = entryPrefix + "/" + normalizeDisplay(display);
                if (!written.add(entry)) continue;
                Uri uri = Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),
                        String.valueOf(c.getLong(0)));
                if (writeUri(cr, zip, uri, entry)) count++;
            }
        } catch (Exception ignored) {}
        return count;
    }

    static boolean writeUri(ContentResolver cr, ZipOutputStream zip, Uri uri, String entry) {
        try (InputStream in = cr.openInputStream(uri)) {
            if (in == null) return false;
            zip.putNextEntry(new ZipEntry(entry));
            copy(in, zip);
            zip.closeEntry();
            return true;
        } catch (Exception e) { return false; }
    }

    static Uri insertZip(Context ctx, String fileName) {
        ContentValues v = new ContentValues();
        v.put(MediaStore.Files.FileColumns.DISPLAY_NAME, fileName);
        v.put(MediaStore.Files.FileColumns.MIME_TYPE, "application/zip");
        v.put(MediaStore.Files.FileColumns.RELATIVE_PATH, BACKUP_DIR);
        if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.Files.FileColumns.IS_PENDING, 1);
        try {
            return ctx.getContentResolver().insert(MediaStore.Files.getContentUri("external"), v);
        } catch (Exception e) { return null; }
    }

    // ---------------- helpers ----------------
    static boolean isLocalUri(String uri){
        return uri.startsWith("content://")||uri.startsWith("file://")
            ||uri.startsWith("android.resource://");
    }
    static JSONObject assetMeta(Context ctx,String uriStr,String kind,String fallbackName)
            throws Exception{
        JSONObject a=new JSONObject();
        Uri uri=Uri.parse(uriStr);
        String name=queryDisplayName(ctx,uri);
        if(name==null||name.isEmpty()) name=fallbackName;
        String mime=null;
        try{ mime=ctx.getContentResolver().getType(uri); }catch(Exception ignored){}
        if(mime==null) mime="application/octet-stream";
        if(!name.contains(".")){
            String ext=android.webkit.MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mime);
            if(ext!=null) name=name+"."+ext;
        }
        a.put("name",name); a.put("mime",mime); a.put("kind",kind);
        a.put("originalUri",uriStr);
        return a;
    }
    static String queryDisplayName(Context ctx,Uri uri){
        try(Cursor c=ctx.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()) return c.getString(0);
        }catch(Exception ignored){}
        String seg=uri.getLastPathSegment();
        return seg;
    }
    static long querySize(ContentResolver cr,Uri uri){
        try(Cursor c=cr.query(uri,new String[]{OpenableColumns.SIZE},null,null,null)){
            if(c!=null&&c.moveToFirst()) return c.getLong(0);
        }catch(Exception ignored){}
        return -1;
    }
    static String sanitizeFile(String name){
        String s=name.replaceAll("[\\\\/:*?\"<>|]","_").trim();
        if(s.isEmpty()||s.equals(".")||s.equals("..")) s="asset";
        if(s.length()>80){
            int dot=s.lastIndexOf('.');
            s=dot>0?s.substring(0,70)+s.substring(dot):s.substring(0,80);
        }
        return s;
    }
    static ZipEntry safeEntry(ZipFile zip,String entry){
        if(entry==null||entry.isEmpty()||entry.contains("..")
                ||entry.startsWith("/")) return null;
        return zip.getEntry(entry);
    }
    static Uri insertMedia(Context ctx,String name,String mime,String dir){
        ContentResolver cr=ctx.getContentResolver();
        Uri collection; String rel=dir;
        if(mime.startsWith("image/")) collection=MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        else if(mime.startsWith("video/")) collection=MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        else if(mime.startsWith("audio/")){
            collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            rel="Music/Orange Cat Broadcaster Test/Restored Assets"; // audio can't live in DCIM
        }else return insertFile(ctx,name,mime,dir);
        ContentValues v=new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME,sanitizeFile(name));
        v.put(MediaStore.MediaColumns.MIME_TYPE,mime);
        v.put(MediaStore.MediaColumns.RELATIVE_PATH,rel);
        if(Build.VERSION.SDK_INT>=29) v.put(MediaStore.MediaColumns.IS_PENDING,1);
        try{ Uri u=cr.insert(collection,v); if(u!=null) return u; }
        catch(Exception e){ lastInsertError=String.valueOf(e.getMessage()); }
        v.remove(MediaStore.MediaColumns.IS_PENDING);
        v.put(MediaStore.MediaColumns.RELATIVE_PATH,rel.replaceAll("/+$",""));
        try{ return cr.insert(collection,v); }
        catch(Exception e){ lastInsertError=String.valueOf(e.getMessage()); return null; }
    }
    static Uri insertFile(Context ctx,String name,String mime,String dir){
        ContentValues v=new ContentValues();
        v.put(MediaStore.Files.FileColumns.DISPLAY_NAME,sanitizeFile(name));
        v.put(MediaStore.Files.FileColumns.MIME_TYPE,mime);
        v.put(MediaStore.Files.FileColumns.RELATIVE_PATH,dir);
        if(Build.VERSION.SDK_INT>=29) v.put(MediaStore.Files.FileColumns.IS_PENDING,1);
        try{ Uri u=ctx.getContentResolver()
            .insert(MediaStore.Files.getContentUri("external"),v); if(u!=null) return u; }
        catch(Exception e){ lastInsertError=String.valueOf(e.getMessage()); }
        v.remove(MediaStore.Files.FileColumns.IS_PENDING);
        v.put(MediaStore.Files.FileColumns.RELATIVE_PATH,dir.replaceAll("/+$",""));
        try{ return ctx.getContentResolver()
            .insert(MediaStore.Files.getContentUri("external"),v); }
        catch(Exception e){ lastInsertError=String.valueOf(e.getMessage()); return null; }
    }
    static void finishPending(ContentResolver cr,Uri uri){
        if(Build.VERSION.SDK_INT<29) return;
        try{
            ContentValues done=new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING,0);
            cr.update(uri,done,null,null);
        }catch(Exception ignored){}
    }
    static void deleteDcim(Context ctx,String rel,String name){
        String trimmed=rel.replaceAll("/+$","");
        for(Uri collection:new Uri[]{MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Files.getContentUri("external")}){
            try{
                ctx.getContentResolver().delete(collection,
                    MediaStore.MediaColumns.RELATIVE_PATH+" IN (?,?) AND "+
                    MediaStore.MediaColumns.DISPLAY_NAME+"=?",
                    new String[]{rel,trimmed,name});
            }catch(Exception ignored){}
        }
    }
    static void copy(InputStream in,OutputStream out) throws IOException{
        byte[] buf=new byte[65536]; int n;
        while((n=in.read(buf))>0) out.write(buf,0,n);
    }
    static String readAll(InputStream in) throws IOException{
        ByteArrayOutputStream bos=new ByteArrayOutputStream();
        copy(in,bos); return bos.toString("UTF-8");
    }
    static String humanSize(long bytes){
        if(bytes<1024) return bytes+" B";
        if(bytes<1024*1024) return String.format(Locale.US,"%.1f KB",bytes/1024.0);
        if(bytes<1024L*1024*1024) return String.format(Locale.US,"%.1f MB",bytes/1048576.0);
        return String.format(Locale.US,"%.2f GB",bytes/1073741824.0);
    }
}
