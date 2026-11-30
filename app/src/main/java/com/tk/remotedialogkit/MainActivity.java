package com.tk.remotedialogkit;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView t = new TextView(this);
        t.setText("Remote Update Dialog Kit\\n\\nEdit app/src/main/assets/remote_config.json and connect your own app using the documented library integration.");
        t.setTextSize(18);
        t.setPadding(32,32,32,32);
        setContentView(t);
    }
}
