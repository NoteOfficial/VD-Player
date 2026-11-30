package com.premium.tkofficial.demo;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.view.Gravity;
import com.premium.tkofficial.update.RemoteUpdateDialog;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setGravity(Gravity.CENTER);
        root.setOrientation(LinearLayout.VERTICAL);
        TextView label = new TextView(this);
        label.setText("Remote Update Dialog Java Demo");
        label.setTextSize(20);
        root.addView(label);
        setContentView(root);
        // Replace this URL with your JSON Raw HTTPS link.
        RemoteUpdateDialog.mrtk(this, "https://raw.githubusercontent.com/USERNAME/REPOSITORY/main/remote_config.json");
    }
}
