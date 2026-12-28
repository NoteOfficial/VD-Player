package a.n.d.hid.tk;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.net.*;
import org.json.JSONObject;

/** JSON আনে, ফোনে সেভ রাখে (অফলাইনেও দেখায়), update=false হলে সরায় */
public class UpdateChecker implements Application.ActivityLifecycleCallbacks, Runnable {
    private static UpdateChecker me;
    private final Context app;
    private final String url;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WeakReference<Activity> resumed;
    private Dialog showing;
    private Activity owner;
    private String shownJson;
    private volatile boolean fetching;

    private UpdateChecker(Context c, String u) { app = c; url = u; }

    static void init(Context c) {
        try {
            Bundle b = c.getPackageManager().getProviderInfo(new ComponentName(c, UpdateProvider.class),
                    PackageManager.GET_META_DATA).metaData;
            if (b != null) start((Application) c.getApplicationContext(), b.getString("update_json_url"));
        } catch (Throwable ignored) {}
    }

    /** smali hook এই মেথড ডাকে */
    public static void check(Activity a, String u) {
        try {
            start(a.getApplication(), u);
            if (me != null && me.resumed == null) {
                me.resumed = new WeakReference<Activity>(a);
                me.main.post(new Runnable() { public void run() { me.refresh(); } });
            }
        } catch (Throwable ignored) {}
    }

    private static void start(Application a, String u) {
        if (me != null || u == null || u.trim().length() == 0) return;
        me = new UpdateChecker(a, u.trim());
        a.registerActivityLifecycleCallbacks(me);
        me.main.post(me);
    }

    /** অ্যাপ সামনে থাকলে প্রতি ১৫ সেকেন্ডে অনলাইনে চেক করে */
    public void run() {
        main.removeCallbacks(this);
        if (!fetching) {
            fetching = true;
            new Thread() { public void run() { fetch(); fetching = false; } }.start();
        }
        main.postDelayed(this, 15000);
    }

    private SharedPreferences prefs() { return app.getSharedPreferences("andtk_update", 0); }

    private boolean active(JSONObject j) {
        if (!j.optBoolean("update", false)) return false;
        long latest = j.optLong("latestVersionCode", 0);
        if (latest <= 0) return true;
        try {
            PackageInfo p = app.getPackageManager().getPackageInfo(app.getPackageName(), 0);
            long now = Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            return now < latest;
        } catch (Exception e) { return true; }
    }

    private void fetch() {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url + (url.contains("?") ? "&" : "?")
                    + "t=" + System.currentTimeMillis()).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setUseCaches(false);
            if (c.getResponseCode() != 200) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder s = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) s.append(line).append('\n');
            r.close();
            String raw = s.toString().replace("\uFEFF", "").replaceAll(",\\s*([}\\]])", "$1").trim();
            JSONObject j = new JSONObject(raw);
            if (!j.has("update")) return;
            if (j.optBoolean("update", false)) prefs().edit().putString("json", raw).commit();
            else prefs().edit().remove("json").commit();
            main.post(new Runnable() { public void run() { refresh(); } });
        } catch (Throwable ignored) {
            // ইন্টারনেট নেই: আগের সেভ করা ডাটাই থাকবে
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private void refresh() {
        try {
            Activity a = resumed == null ? null : resumed.get();
            if (a == null || a.isFinishing()) return;
            String raw = prefs().getString("json", null);
            JSONObject j = raw == null ? null : new JSONObject(raw);
            if (j == null || !active(j)) { close(); return; }
            if (showing != null && owner == a && raw.equals(shownJson) && showing.isShowing()) return;
            close();
            showing = UpdateDialog.show(a, j);
            owner = a;
            shownJson = raw;
        } catch (Throwable ignored) {}
    }

    private void close() {
        try { if (showing != null) showing.dismiss(); } catch (Throwable ignored) {}
        showing = null;
        owner = null;
    }

    public void onActivityResumed(Activity a) {
        resumed = new WeakReference<Activity>(a);
        refresh();
        run();
    }
    public void onActivityPaused(Activity a) { main.removeCallbacks(this); }
    public void onActivityDestroyed(Activity a) { if (owner == a) close(); }
    public void onActivityCreated(Activity a, Bundle b) {}
    public void onActivityStarted(Activity a) {}
    public void onActivityStopped(Activity a) {}
    public void onActivitySaveInstanceState(Activity a, Bundle b) {}
}
