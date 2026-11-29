package com.example.adminpanel;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import java.io.InputStream;
import java.util.Scanner;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WebView web = new WebView(this);
        web.setFitsSystemWindows(true);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        setContentView(web);
        try (InputStream in = getAssets().open("index.html");
             Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
            web.loadDataWithBaseURL("https://localhost/", s.next(), "text/html", "UTF-8", null);
        } catch (Exception e) {
            web.loadData(e.toString(), "text/plain", "UTF-8");
        }
    }
}
