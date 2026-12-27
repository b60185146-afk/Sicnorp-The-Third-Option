package com.whatsapp;
import android.app.Activity;
import android.os.Bundle;
public class Voip extends Activity {
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        android.util.Log.i("FAKEWA", "CALLBACK " + getIntent().getData());
        android.widget.TextView t = new android.widget.TextView(this);
        t.setText("FAKE WHATSAPP CALL " + getIntent().getData());
        t.setTextSize(30);
        setContentView(t);
    }
}
