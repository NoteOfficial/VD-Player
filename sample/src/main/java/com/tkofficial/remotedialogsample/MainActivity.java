package com.tkofficial.remotedialogsample;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import com.tkofficial.remotedialog.RemoteConfig;
import com.tkofficial.remotedialog.RemoteDialog;

public class MainActivity extends Activity {
    // Replace with your own HTTPS JSON endpoint.
    private static final String CONFIG_URL = "https://example.com/remote_config.json";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setPadding(32, 32, 32, 32);
        Button local = new Button(this);
        local.setText("Preview update dialog");
        local.setOnClickListener(v -> RemoteDialog.show(this, "DARK TK Update", "Version 1.2.0",
                "• Improved performance\\n• New features\\n• Bug fixes",
                "https://example.com/app"));
        layout.addView(local);
        setContentView(layout);
        // Uncomment after replacing CONFIG_URL with your real HTTPS JSON URL:
        // RemoteConfig.fetchAndShow(this, CONFIG_URL);
    }
}
