package com.whatsapp;
import android.content.*;
public class R2 extends BroadcastReceiver {
    public void onReceive(Context c, Intent i) { android.util.Log.i("FAKEWA", "PRESSED " + i.getAction()); }
}
