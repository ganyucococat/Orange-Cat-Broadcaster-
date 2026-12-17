package com.orangecat.broadcaster.test;
import android.content.*;
import org.json.*;
import java.util.*;
// Saved accounts/profiles: Twitch, YouTube, Custom RTMP. Multiple per platform.
// Migrates 0.08 single Twitch login + Custom profiles on first load.
public class Accounts {
    public static synchronized JSONArray load(Context c){
        SharedPreferences p=c.getSharedPreferences("broadcaster",Context.MODE_PRIVATE);
        try{
            String s=p.getString("accounts",null);
            if(s!=null) return new JSONArray(s);
        }catch(Exception e){}
        JSONArray a=new JSONArray();
        try{
            String tw=p.getString("twitch_login",null);
            if(tw!=null&&!tw.isEmpty()){
                JSONObject o=new JSONObject();
                o.put("id","twitch-main"); o.put("platform","Twitch");
                o.put("name",tw); o.put("login",tw);
                o.put("outputOn",true); o.put("chatOn",true); o.put("readOnly",false);
                a.put(o);
            }
            JSONArray profs=new JSONArray(p.getString("profiles","[]"));
            for(int i=0;i<profs.length();i++){
                JSONObject pr=profs.optJSONObject(i); if(pr==null) continue;
                JSONObject o=new JSONObject(pr.toString());
                o.put("id","custom-"+i); o.put("platform","Custom");
                o.put("outputOn",true); o.put("chatOn",false); o.put("readOnly",false);
                a.put(o);
            }
        }catch(Exception e){}
        save(c,a); return a;
    }
    public static synchronized void save(Context c,JSONArray a){
        // commit (not apply): a newly added channel must survive an
        // immediate app update/kill and be visible in Stream Outputs.
        c.getSharedPreferences("broadcaster",Context.MODE_PRIVATE)
         .edit().putString("accounts",a.toString()).commit();
    }
    public static synchronized ArrayList<JSONObject> list(Context c,String platform){
        ArrayList<JSONObject> out=new ArrayList<>();
        JSONArray a=load(c);
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);
            if(o!=null&&(platform==null||platform.equals(o.optString("platform")))) out.add(o);
        }
        return out;
    }
    public static synchronized JSONObject byId(Context c,String id){
        for(JSONObject o:list(c,null)) if(id.equals(o.optString("id"))) return o;
        return null;
    }
    public static synchronized void upsert(Context c,JSONObject acct){
        JSONArray a=load(c); boolean found=false;
        try{
            for(int i=0;i<a.length();i++){
                JSONObject o=a.optJSONObject(i);
                if(o!=null&&acct.optString("id").equals(o.optString("id"))){
                    a.put(i,acct); found=true; break;
                }
            }
            if(!found) a.put(acct);
        }catch(Exception e){}
        save(c,a);
    }
    public static synchronized void remove(Context c,String id){
        JSONArray a=load(c), n=new JSONArray();
        for(int i=0;i<a.length();i++){
            JSONObject o=a.optJSONObject(i);
            if(o!=null&&!id.equals(o.optString("id"))) n.put(o);
        }
        save(c,n);
    }
    public static String newId(String platform){
        // UUID: timestamp ids could collide for accounts added in the
        // same millisecond, merging two channels into one entry/output.
        return platform.toLowerCase(Locale.US)+"-"+UUID.randomUUID().toString();
    }
    // Toggle one account's output by id, load-modify-save, so toggling
    // one channel can never overwrite another channel's stored fields
    // from a stale list snapshot. Each channel toggles independently.
    public static synchronized void setOutputOn(Context c,String id,boolean on){
        JSONArray a=load(c);
        try{
            for(int i=0;i<a.length();i++){
                JSONObject o=a.optJSONObject(i);
                if(o!=null&&id.equals(o.optString("id"))){ o.put("outputOn",on); break; }
            }
        }catch(Exception e){}
        save(c,a);
    }
    // Set one field by id, load-modify-save (cannot clobber other fields
    // from a stale snapshot, e.g. a stored pending YouTube broadcast).
    public static synchronized void setField(Context c,String id,String key,String value){
        JSONArray a=load(c);
        try{
            for(int i=0;i<a.length();i++){
                JSONObject o=a.optJSONObject(i);
                if(o!=null&&id.equals(o.optString("id"))){
                    if(value==null) o.remove(key); else o.put(key,value);
                    break;
                }
            }
        }catch(Exception e){}
        save(c,a);
    }
    public static String label(JSONObject o){
        String name=o.optString("displayName","");
        if(name.trim().isEmpty()) name=o.optString("name",o.optString("login","Account"));
        return name+" ("+o.optString("platform")+")";
    }
}
