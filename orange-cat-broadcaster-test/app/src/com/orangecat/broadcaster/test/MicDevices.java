package com.orangecat.broadcaster.test;
import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import java.util.*;
// Connected microphone enumeration + Auto priority USB > Device > Bluetooth.
public class MicDevices {
    public static List<AudioDeviceInfo> inputs(Context c){
        List<AudioDeviceInfo> out=new ArrayList<>();
        try{
            AudioManager am=(AudioManager)c.getSystemService(Context.AUDIO_SERVICE);
            for(AudioDeviceInfo d:am.getDevices(AudioManager.GET_DEVICES_INPUTS)){
                int t=d.getType();
                if(t==AudioDeviceInfo.TYPE_BUILTIN_MIC||t==AudioDeviceInfo.TYPE_USB_DEVICE
                  ||t==AudioDeviceInfo.TYPE_USB_HEADSET||t==AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                  ||t==AudioDeviceInfo.TYPE_WIRED_HEADSET||t==AudioDeviceInfo.TYPE_BLE_HEADSET
                  ||t==AudioDeviceInfo.TYPE_HDMI) out.add(d);
            }
        }catch(Exception ignored){}
        out.sort(Comparator.comparingInt(MicDevices::priority));
        return out;
    }
    static int priority(AudioDeviceInfo d){
        switch(d.getType()){
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET: return 0;
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: return 1;
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return 2;
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
            case AudioDeviceInfo.TYPE_BLE_HEADSET: return 3;
            default: return 4;
        }
    }
    public static String kind(AudioDeviceInfo d){
        switch(d.getType()){
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET: return "USB";
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: return "Device";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return "Wired";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
            case AudioDeviceInfo.TYPE_BLE_HEADSET: return "Bluetooth";
            default: return "Mic";
        }
    }
    public static String label(AudioDeviceInfo d){
        String n="";
        try{ CharSequence pn=d.getProductName(); if(pn!=null)n=pn.toString().trim(); }catch(Exception ignored){}
        return kind(d)+(n.isEmpty()?"":" — "+n);
    }
    // Desired device for current Engine.micSelection; null = system default.
    public static AudioDeviceInfo desired(Context c){
        List<AudioDeviceInfo> list=inputs(c);
        if(list.isEmpty()) return null;
        if(!"auto".equals(Engine.micSelection)){
            try{ int id=Integer.parseInt(Engine.micSelection);
                for(AudioDeviceInfo d:list) if(d.getId()==id) return d;
            }catch(Exception ignored){}
            // selected device gone: fall back to Auto priority
        }
        return list.get(0);
    }
}
