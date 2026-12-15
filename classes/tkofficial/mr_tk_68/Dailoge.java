package tkofficial.mr_tk_68;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Random;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * TKxFreeApk - Spider Web 3D Dialog (Welcome + JSON Update, page-flip)
 * Package: tkofficial.mr_tk_68   Class: Dailoge   Method: modteamzone(Activity)
 * Hook: invoke-static {p0}, Ltkofficial/mr_tk_68/Dailoge;->modteamzone(Landroid/app/Activity;)V
 */
public class Dailoge {

    // ===================================================================
    // ===================== কাস্টমাইজ অংশ (এখানে বদলান) =====================
    // ===================================================================
    public static String CHANNEL = "[TKxFreeApk]";          // টাইটেল (চ্যানেল / অ্যাপের নাম)
    public static String ACCENT = "Apk";                    // টাইটেলের যে অংশ লাল রঙে হবে (ফাঁকা দিলে সব সাদা)
    public static String SUB_TEXT = "MODDED BY: Mr TK";     // নামের নিচের লেখা
    public static String LINK = "https://t.me/your_channel"; // জয়েন লিংক
    public static String BTN_TEXT = "JOIN TELEGRAM";        // বাটনের লেখা
    public static String FEATURE_1 = "Unlocked All Premium Features";
    public static String FEATURE_2 = "Click: JOIN TELEGRAM";
    public static String FEATURE_3 = "To Get Everything Premium Apps";
    public static String FEATURE_4 = "More + Lifetime...";
    public static int MAX_SHOW = 3;                         // ওয়েলকাম ডায়ালগ কতবার দেখাবে
    public static int JOIN_CLICKS_TO_CLOSE = 2;             // বাটনে কতবার চাপলে বন্ধ হবে
    public static int TILT_SIGN = 1;                        // কার্ড উল্টো দিকে হেললে 1 কে -1 করুন
    // ---- আপডেট (JSON) অংশ ----
    public static boolean UPDATE_ENABLED = true;            // false দিলে আপডেট সিস্টেম বন্ধ
    public static String CONTROL_URL = "https://raw.githubusercontent.com/YOUR_NAME/YOUR_REPO/main/control/update.json";
    public static String DEF_UPD_TITLE = "UPDATE AVAILABLE";
    public static String DEF_UPD_MSG = "A new version is ready. Please update now.";
    public static String DEF_UPD_BTN = "UPDATE NOW";
    // ===================================================================
    // ===================== কাস্টমাইজ অংশ শেষ ==============================
    // ===================================================================

    static final float DW = 900f;
    static final float DH = 1220f;
    static final String PREF = "tkofficial_mr_tk_68";
    static Dialog cur;
    static Ctl curCtl;
    static volatile boolean shown;
    static volatile boolean updShown;

    // ------------------------------------------------------------------
    // Entry point
    // ------------------------------------------------------------------
    public static void modteamzone(final Activity act) {
        s1.v(act);
        try {
            if (act == null) return;
            shown = false;
            updShown = false;
            final Handler h = new Handler(Looper.getMainLooper());
            h.postDelayed(new Runnable() {
                public void run() {
                    try {
                        first(act);
                    } catch (Throwable e) {
                    }
                }
            }, 400);
            if (UPDATE_ENABLED) fetch(act, h);
        } catch (Throwable e) {
        }
    }

    static boolean dead(Activity ac) {
        if (ac == null || ac.isFinishing()) return true;
        return Build.VERSION.SDK_INT >= 17 && ac.isDestroyed();
    }

    static void first(Activity act) {
        if (dead(act) || shown) return;
        SharedPreferences sp = act.getSharedPreferences(PREF, 0);
        if (UPDATE_ENABLED) {
            Upd u = parse(act, sp.getString("json", null));
            if (u != null && due(sp, u)) {
                show(act, u);
                return;
            }
        }
        int n = sp.getInt("n", 0);
        if (n < MAX_SHOW) {
            sp.edit().putInt("n", n + 1).apply();
            show(act, null);
        }
    }

    static void show(Activity act, Upd u) {
        if (dead(act)) return;
        try {
            if (cur != null) cur.dismiss();
        } catch (Throwable e) {
        }
        shown = true;
        if (u != null) updShown = true;
        try {
            new Ctl(act, u).open();
        } catch (Throwable e) {
        }
    }

    // ------------------------------------------------------------------
    // Update JSON
    // ------------------------------------------------------------------
    static final class Upd {
        String title, msg, btn, url, curName, newName;
        String[] lines;
        boolean force, maint;
        int hours;
    }

    static String clip(String s, int n) {
        if (s == null) return "";
        s = s.trim();
        return s.length() > n ? s.substring(0, n) : s;
    }

    static String okUrl(String s) {
        if (s == null) return null;
        s = s.trim();
        String l = s.toLowerCase();
        if (l.startsWith("https://") || l.startsWith("market://") || l.startsWith("tg://")) return s;
        if (l.startsWith("t.me/")) return "https://" + s;
        return null;
    }

    static long vc(Context cx) {
        try {
            PackageInfo pi = cx.getPackageManager().getPackageInfo(cx.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return pi.getLongVersionCode();
            return (long) pi.versionCode;
        } catch (Throwable e) {
            return 0L;
        }
    }

    static String vn(Context cx) {
        try {
            PackageInfo pi = cx.getPackageManager().getPackageInfo(cx.getPackageName(), 0);
            return pi.versionName == null ? "?" : clip(pi.versionName, 12);
        } catch (Throwable e) {
            return "?";
        }
    }

    static Upd parse(Activity act, String js) {
        try {
            if (js == null || js.length() == 0) return null;
            JSONObject j = new JSONObject(js);
            if (!j.optBoolean("enabled", true)) return null;
            long cu = vc(act);
            long latest = j.optLong("latest_version_code", 0L);
            long min = j.optLong("min_version_code", 0L);
            boolean maint = j.optBoolean("maintenance", false);
            boolean below = min > 0 && cu < min;
            if (!(latest > cu) && !below && !maint) return null;
            Upd u = new Upd();
            u.maint = maint;
            u.force = j.optBoolean("force", false) || below;
            u.hours = j.optInt("show_every_hours", 0);
            String title = clip(j.optString("title", ""), 40);
            String msg = clip(j.optString("message", ""), 400);
            if (maint) {
                String mm = clip(j.optString("maintenance_message", ""), 400);
                if (mm.length() > 0) msg = mm;
                if (title.length() == 0) title = "MAINTENANCE";
            }
            if (title.length() == 0) title = DEF_UPD_TITLE;
            if (msg.length() == 0) msg = DEF_UPD_MSG;
            u.title = title;
            u.msg = msg;
            ArrayList<String> ls = new ArrayList<String>();
            JSONArray ch = j.optJSONArray("changelog");
            if (ch != null && !maint) {
                for (int i = 0; i < ch.length() && ls.size() < 4; i++) {
                    String x = clip(ch.optString(i, ""), 60);
                    if (x.length() > 0) ls.add(x);
                }
            }
            if (ls.size() == 0) {
                String[] parts = msg.split("\n");
                for (int i = 0; i < parts.length && ls.size() < 4; i++) {
                    String x = clip(parts[i], 60);
                    if (x.length() > 0) ls.add(x);
                }
            }
            u.lines = ls.toArray(new String[ls.size()]);
            String bt = clip(j.optString("button_text", ""), 24);
            u.btn = bt.length() > 0 ? bt : DEF_UPD_BTN;
            String url = okUrl(j.optString("update_url", ""));
            u.url = url != null ? url : LINK;
            u.curName = vn(act);
            String nn = clip(j.optString("latest_version", ""), 12);
            u.newName = nn.length() > 0 ? nn : String.valueOf(latest);
            return u;
        } catch (Throwable e) {
            return null;
        }
    }

    static boolean due(SharedPreferences sp, Upd u) {
        if (u.force || u.maint) return true;
        if (u.hours <= 0) return true;
        long last = sp.getLong("upd_last", 0L);
        return System.currentTimeMillis() - last >= u.hours * 3600000L;
    }

    static void fetch(final Activity act, final Handler h) {
        final String url = CONTROL_URL;
        if (url == null || !url.startsWith("https://") || url.indexOf("YOUR_") >= 0) return;
        new Thread(new Runnable() {
            public void run() {
                HttpURLConnection cn = null;
                try {
                    cn = (HttpURLConnection) new URL(url).openConnection();
                    cn.setConnectTimeout(8000);
                    cn.setReadTimeout(8000);
                    cn.setUseCaches(false);
                    cn.setRequestMethod("GET");
                    if (cn.getResponseCode() != 200) return;
                    InputStream is = cn.getInputStream();
                    BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    char[] buf = new char[1024];
                    int r;
                    while ((r = br.read(buf)) > 0 && sb.length() < 20000) sb.append(buf, 0, r);
                    final String js = sb.toString();
                    new JSONObject(js);
                    act.getSharedPreferences(PREF, 0).edit().putString("json", js).apply();
                    h.post(new Runnable() {
                        public void run() {
                            try {
                                if (dead(act)) return;
                                Upd u = parse(act, js);
                                if (u == null || !due(act.getSharedPreferences(PREF, 0), u)) return;
                                Ctl c = curCtl;
                                if (c != null && c.alive) {
                                    if (c.u == null) c.swap(u);
                                } else if (!updShown) {
                                    show(act, u);
                                }
                            } catch (Throwable e) {
                            }
                        }
                    });
                } catch (Throwable e) {
                } finally {
                    try {
                        if (cn != null) cn.disconnect();
                    } catch (Throwable e) {
                    }
                }
            }
        }).start();
    }

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------
    static float sn(double v) {
        return (float) Math.sin(v);
    }

    static float cs(double v) {
        return (float) Math.cos(v);
    }

    static float cl(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float back(float p) {
        if (p <= 0f) return 0f;
        if (p >= 1f) return 1f;
        float q = p - 1f;
        return 1f + 2.70158f * q * q * q + 1.70158f * q * q;
    }

    static float eo(float p) {
        float q = 1f - cl(p, 0f, 1f);
        return 1f - q * q * q;
    }

    static float rf(int sd, int k) {
        int h = sd * 0x27d4eb2d + k * 0x165667b1;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65535f;
    }

    static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    static Paint line(int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(w);
        p.setColor(color);
        return p;
    }

    static Paint txt(int color, float size) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    static Paint txm(int color, float size) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Typeface tf = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        if (tf != null) p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    static float fit(Paint p, String s, float base, float maxW) {
        p.setTextSize(base);
        float w = p.measureText(s);
        if (w > maxW && w > 0f) {
            float z = base * maxW / w;
            p.setTextSize(z);
            return z;
        }
        return base;
    }

    /** Solid thickness: stacked copies of a path pushed along (ex, ey). */
    static void extr(Canvas cn, Path p, Paint tmp, int cFar, int cNear, int n, float ex, float ey) {
        for (int i = n; i >= 1; i--) {
            float f = i / (float) n;
            tmp.setColor(mix(cNear, cFar, f));
            cn.save();
            cn.translate(ex * f, ey * f);
            cn.drawPath(p, tmp);
            cn.restore();
        }
    }

    /** Solid thickness for text. */
    static void xtext(Canvas cn, String s, float x, float y, Paint ex, int n, float dx, float dy) {
        for (int i = n; i >= 1; i--) {
            float f = i / (float) n;
            ex.setColor(mix(0xFF7A0812, 0xFF260005, f));
            cn.drawText(s, x + dx * i, y + dy * i, ex);
        }
    }

    static void link(Activity act, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(i);
        } catch (Throwable e) {
        }
    }

    static void spider(Canvas cn, float x, float y, float sc, float sw, Paint body, Paint leg, Paint mark) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                float kx = x + side * (20 + i * 3) * sc;
                float ky = y + (-32 + i * 11) * sc;
                float fx = x + side * (42 + i * 2) * sc;
                float fy = y + (-14 + i * 16) * sc + sw * sc * (((i & 1) == 0) ? 1f : -1f) * side;
                cn.drawLine(x + side * 8 * sc, y + (-6 + i * 5) * sc, kx, ky, leg);
                cn.drawLine(kx, ky, fx, fy, leg);
            }
        }
        cn.drawCircle(x, y + 8 * sc, 15 * sc, body);
        cn.drawCircle(x, y - 9 * sc, 9 * sc, body);
        cn.drawCircle(x, y + 8 * sc, 5 * sc, mark);
    }

    static void web(Path p, float cx, float cy, float rx, float ry, float a0, float a1, int sp, int rg) {
        boolean full = Math.abs(a1 - a0) >= 359f;
        int n = full ? sp : sp - 1;
        for (int i = 0; i < sp; i++) {
            double a = Math.toRadians(a0 + (a1 - a0) * i / n);
            p.moveTo(cx, cy);
            p.lineTo(cx + (float) Math.cos(a) * rx, cy + (float) Math.sin(a) * ry);
        }
        for (int k = 1; k <= rg; k++) {
            float f = k / (float) rg;
            for (int j = 0; j < n; j++) {
                double a = Math.toRadians(a0 + (a1 - a0) * j / n);
                double b = Math.toRadians(a0 + (a1 - a0) * (j + 1) / n);
                double m = (a + b) / 2.0;
                p.moveTo(cx + (float) Math.cos(a) * rx * f, cy + (float) Math.sin(a) * ry * f);
                p.quadTo(cx + (float) Math.cos(m) * rx * f * 0.86f, cy + (float) Math.sin(m) * ry * f * 0.86f,
                        cx + (float) Math.cos(b) * rx * f, cy + (float) Math.sin(b) * ry * f);
            }
        }
    }

    static Path plane(float k) {
        Path p = new Path();
        p.moveTo(-15 * k, 1 * k);
        p.lineTo(17 * k, -14 * k);
        p.lineTo(8 * k, 15 * k);
        p.lineTo(1 * k, 4 * k);
        p.close();
        return p;
    }

    static Path hex(float r) {
        Path p = new Path();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(-90 + 60 * i);
            float x = (float) Math.cos(a) * r;
            float y = (float) Math.sin(a) * r;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    // ------------------------------------------------------------------
    // App icon -> round bitmap (background thread)
    // ------------------------------------------------------------------
    static Bitmap icn(Context cx) {
        try {
            Drawable d = cx.getPackageManager().getApplicationIcon(cx.getPackageName());
            final int N = 200;
            Bitmap out = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            oc.drawRect(0, 0, N, N, fill(0xFF2A060C));
            Bitmap fgb = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
            Canvas fc = new Canvas(fgb);
            if (Build.VERSION.SDK_INT >= 26 && d instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) d;
                int pad = (int) (N * 0.25f);
                Drawable b0 = ad.getBackground();
                Drawable f0 = ad.getForeground();
                if (b0 != null) {
                    b0.setBounds(-pad, -pad, N + pad, N + pad);
                    b0.draw(oc);
                }
                if (f0 != null) {
                    f0.setBounds(-pad, -pad, N + pad, N + pad);
                    f0.draw(fc);
                }
            } else {
                d.setBounds(0, 0, N, N);
                d.draw(fc);
            }
            place(fgb, oc, N);
            return out;
        } catch (Throwable e) {
            return null;
        }
    }

    static boolean light(int c) {
        return (c >>> 24) < 20 || (((c >> 16) & 255) > 225 && ((c >> 8) & 255) > 225 && (c & 255) > 225);
    }

    /** Makes the white outer background of a logo transparent (flood fill from the border). */
    static Bitmap clean(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        boolean[] vis = new boolean[w * h];
        int[] q = new int[w * h];
        int qh = 0, qt = 0;
        for (int x = 0; x < w; x++) {
            int a0 = x, a1 = (h - 1) * w + x;
            if (!vis[a0] && light(px[a0])) {
                vis[a0] = true;
                q[qt++] = a0;
            }
            if (!vis[a1] && light(px[a1])) {
                vis[a1] = true;
                q[qt++] = a1;
            }
        }
        for (int y = 0; y < h; y++) {
            int a0 = y * w, a1 = y * w + w - 1;
            if (!vis[a0] && light(px[a0])) {
                vis[a0] = true;
                q[qt++] = a0;
            }
            if (!vis[a1] && light(px[a1])) {
                vis[a1] = true;
                q[qt++] = a1;
            }
        }
        while (qh < qt) {
            int i = q[qh++];
            px[i] = 0;
            int x = i % w, y = i / w;
            if (x > 0 && !vis[i - 1] && light(px[i - 1])) {
                vis[i - 1] = true;
                q[qt++] = i - 1;
            }
            if (x < w - 1 && !vis[i + 1] && light(px[i + 1])) {
                vis[i + 1] = true;
                q[qt++] = i + 1;
            }
            if (y > 0 && !vis[i - w] && light(px[i - w])) {
                vis[i - w] = true;
                q[qt++] = i - w;
            }
            if (y < h - 1 && !vis[i + w] && light(px[i + w])) {
                vis[i + w] = true;
                q[qt++] = i + w;
            }
        }
        Bitmap o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        o.setPixels(px, 0, w, 0, 0, w, h);
        return o;
    }

    /** Your logo: assets/SpiderTK.png inside the APK. Returns null if missing. */
    static Bitmap logo(Context cx) {
        try {
            InputStream is = cx.getAssets().open("SpiderTK.png");
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is, null, o);
            is.close();
            int ss = 1;
            while (o.outWidth / ss > 520 || o.outHeight / ss > 520) ss *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = ss;
            InputStream is2 = cx.getAssets().open("SpiderTK.png");
            Bitmap b = BitmapFactory.decodeStream(is2, null, o2);
            is2.close();
            if (b == null) return null;
            return clean(b);
        } catch (Throwable e) {
            return null;
        }
    }

    static void place(Bitmap src, Canvas dst, int N) {
        int[] px = new int[N * N];
        src.getPixels(px, 0, N, 0, 0, N, N);
        int x0 = N, y0 = N, x1 = -1, y1 = -1;
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if ((px[y * N + x] >>> 24) > 24) {
                    if (x < x0) x0 = x;
                    if (x > x1) x1 = x;
                    if (y < y0) y0 = y;
                    if (y > y1) y1 = y;
                }
            }
        }
        if (x1 < 0) return;
        int cnt = 0, tot = 0;
        for (int y = N / 4; y < N * 3 / 4; y++) {
            for (int x = N / 4; x < N * 3 / 4; x++) {
                tot++;
                if ((px[y * N + x] >>> 24) > 230) cnt++;
            }
        }
        boolean filled = cnt * 10 > tot * 9;
        int bw = x1 - x0 + 1, bh = y1 - y0 + 1;
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (filled) {
            int sd = Math.min(bw, bh);
            int half = sd / 2 - Math.max(1, sd / 50);
            int mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
            dst.drawBitmap(src, new Rect(mx - half, my - half, mx + half, my + half), new Rect(0, 0, N, N), bp);
        } else {
            float k = Math.min(0.8f * N / bw, 0.8f * N / bh);
            float w = bw * k, h = bh * k;
            dst.drawBitmap(src, new Rect(x0, y0, x1 + 1, y1 + 1),
                    new RectF((N - w) / 2f, (N - h) / 2f, (N + w) / 2f, (N + h) / 2f), bp);
        }
    }

    // ==================================================================
    //  UI : Stage + parts
    // ==================================================================
    static final class Root extends FrameLayout {
        final Ctl ctl;

        Root(Context cx, Ctl c1) {
            super(cx);
            ctl = c1;
            setClipChildren(false);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            try {
                ctl.touch(ev);
            } catch (Throwable e) {
            }
            return true;
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            ctl.alive = false;
        }
    }

    static final class Stage extends FrameLayout {
        float s = 1f;
        float rx, ry;
        CreditV cv;
        BtnV bv;
        LogoV lg;
        FxV fx;
        final Ctl ctl;
        final ArrayList<P> ps = new ArrayList<P>();

        Stage(Context cx, Ctl c1) {
            super(cx);
            ctl = c1;
            setClipChildren(false);
            setClipToPadding(false);
        }

        void addP(P p) {
            p.st = this;
            ps.add(p);
            addView(p, new FrameLayout.LayoutParams(1, 1));
        }

        void clearP() {
            removeAllViews();
            ps.clear();
            cv = null;
            bv = null;
            lg = null;
            fx = null;
        }

        @Override
        protected void onMeasure(int wm, int hm) {
            float dn = getResources().getDisplayMetrics().density;
            int aw = View.MeasureSpec.getSize(wm);
            int ah = View.MeasureSpec.getSize(hm);
            if (aw <= 0) aw = (int) (DW * dn * 0.5f);
            if (ah <= 0) ah = (int) (DH * dn * 0.5f);
            float sc = Math.min(aw * 0.96f / DW, ah * 0.96f / DH);
            sc = Math.min(sc, 600f * dn / DW);
            s = sc;
            for (int i = 0; i < ps.size(); i++) {
                P p = ps.get(i);
                p.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1, (int) Math.ceil(p.dw * s)), View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(Math.max(1, (int) Math.ceil(p.dh * s)), View.MeasureSpec.EXACTLY));
            }
            setMeasuredDimension((int) (DW * s), (int) (DH * s));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t0, int r, int b0) {
            for (int i = 0; i < ps.size(); i++) {
                P p = ps.get(i);
                int pl = (int) Math.floor(p.dx * s);
                int pt = (int) Math.floor(p.dy * s);
                p.layout(pl, pt, pl + p.getMeasuredWidth(), pt + p.getMeasuredHeight());
            }
        }
    }

    static abstract class P extends View {
        final float dx, dy, dw, dh, depth;
        Stage st;
        boolean settled;

        P(Context cx, float x, float y, float w, float h, float dp) {
            super(cx);
            dx = x;
            dy = y;
            dw = w;
            dh = h;
            depth = dp;
        }

        abstract void d(Canvas cn, long now);

        @Override
        protected void onDraw(Canvas cn) {
            Stage s0 = st;
            if (s0 == null) return;
            try {
                long now = AnimationUtils.currentAnimationTimeMillis();
                cn.save();
                cn.translate(dx * s0.s - getLeft(), dy * s0.s - getTop());
                cn.scale(s0.s, s0.s);
                cn.translate(-dx, -dy);
                d(cn, now);
                cn.restore();
            } catch (Throwable e) {
            }
            postInvalidateOnAnimation();
        }
    }

    static final class Sheen {
        final Paint p;
        final LinearGradient g;
        final Matrix m = new Matrix();
        final float w;

        Sheen(Paint base, float w0) {
            w = w0;
            p = new Paint(base);
            p.clearShadowLayer();
            p.setColor(0xFFFFFFFF);
            g = new LinearGradient(0, 0, w0, 0, new int[]{0x00FFFFFF, 0xC8FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            p.setShader(g);
        }

        void draw(Canvas cn, String s, float x, float y, float pos) {
            if (s.length() == 0) return;
            m.setTranslate(pos, 0f);
            g.setLocalMatrix(m);
            cn.drawText(s, x, y, p);
        }
    }

    // ---------------- Solid plates behind the card ----------------
    static final class LayerV extends P {
        final int kind;
        final Paint pF = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pS = line(0xFF6A1420, 3f);
        final Paint pT = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pStripe = line(0xFFFF6070, 5f);
        final Path tab = new Path();
        final Path plate = new Path();
        final RectF rs = new RectF();

        LayerV(Context cx, int k, float dp) {
            super(cx, -80, -80, 1060, 1380, dp);
            kind = k;
            pT.setStyle(Paint.Style.FILL);
            tab.moveTo(560, 94);
            tab.lineTo(790, 94);
            tab.quadTo(850, 94, 850, 154);
            tab.lineTo(850, 270);
            tab.lineTo(560, 270);
            tab.close();
            pF.setShader(new LinearGradient(0, 94, 0, 1140, 0xFF2A1218, 0xFF12070A, Shader.TileMode.CLAMP));
            if (k == 0) rs.set(58, 100, 842, 1138);
            else rs.set(44, 150, 856, 1150);
            plate.addRoundRect(rs, 86, 86, Path.Direction.CW);
        }

        void d(Canvas cn, long now) {
            if (kind == 2) {
                extr(cn, tab, pT, 0xFF3A0008, 0xFF8A0A18, 8, -st.ry * 0.5f, 9f);
                pT.setShader(null);
                pT.setColor(0xFFD8142A);
                cn.drawPath(tab, pT);
                pStripe.setAlpha(150 + (int) (80 * sn(now / 600.0)));
                cn.drawLine(610, 118, 820, 118, pStripe);
                cn.drawLine(640, 140, 820, 140, pStripe);
                cn.drawPath(tab, pS);
            } else {
                extr(cn, plate, pT, 0xFF160508, 0xFF3A0C14, 7, -st.ry * 0.5f, 10f);
                cn.drawPath(plate, pF);
                cn.drawPath(plate, pS);
            }
        }
    }

    // ---------------- The card (solid, extruded, beveled) ----------------
    static final class CardV extends P {
        final Path card = new Path();
        final Path webs = new Path();
        final Path webC = new Path();
        final Path band = new Path();
        final Path spike = new Path();
        final Paint pShadow = fill(0xFF000000);
        final Paint pSide = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pCarbon = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pOver = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pWeb = line(0xFFFF6A7A, 2.1f);
        final Paint pWebC = line(0xFFFF2A3A, 1.5f);
        final Paint pInD = line(0xFF000000, 4f);
        final Paint pInL = line(0xFFFF3A4A, 2.4f);
        final Paint pPanel = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pPanelD = line(0xFF000000, 4f);
        final Paint pPanelL = line(0xFFFF4A5A, 2f);
        final Paint pG1 = line(0xFFFF1E2D, 26f);
        final Paint pG2 = line(0xFFFF1E2D, 14f);
        final Paint pB1 = line(0xFFB00E1C, 8f);
        final Paint pBev = line(0xFFFFFFFF, 3.6f);
        final Paint pSw = line(0xFFFFFFFF, 6f);
        final Paint pBand = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pSpark = line(0xFFFFFFFF, 2.6f);
        final Paint pSp = fill(0xFF0B0B10);
        final Paint pSpR = line(0xFFFF2A3A, 2.4f);
        final SweepGradient sweep;
        final Matrix mSw = new Matrix();
        final RectF rs = new RectF();
        final RectF rIn = new RectF(100, 240, 800, 1076);
        final RectF rPanel = new RectF(153, 552, 747, 849);
        final float[] spx = {130f, 700f, 810f, 95f, 450f, 790f};
        final float[] spy = {110f, 130f, 640f, 760f, 1115f, 1090f};

        CardV(Context cx) {
            super(cx, -60, -40, 1020, 1340, 0f);
            card.moveTo(75, 134);
            card.quadTo(75, 74, 135, 74);
            card.lineTo(505, 74);
            card.cubicTo(540, 74, 548, 124, 590, 124);
            card.lineTo(765, 124);
            card.quadTo(825, 124, 825, 184);
            card.lineTo(825, 1061);
            card.quadTo(825, 1121, 765, 1121);
            card.lineTo(135, 1121);
            card.quadTo(75, 1121, 75, 1061);
            card.close();

            Bitmap bm = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int v = (((x >> 1) + (y >> 1)) & 1) == 0 ? 0xFF0E0E12 : 0xFF1A1A20;
                    if ((x + y) % 8 == 0) v = 0xFF25252C;
                    bm.setPixel(x, y, v);
                }
            }
            BitmapShader bs = new BitmapShader(bm, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            Matrix mm = new Matrix();
            mm.setScale(1.6f, 1.6f);
            bs.setLocalMatrix(mm);
            pCarbon.setShader(bs);
            pOver.setShader(new LinearGradient(0, 74, 0, 1121, new int[]{0x00000000, 0x00000000, 0x66500008},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            pPanel.setShader(new LinearGradient(0, 552, 0, 849, 0xFF0C090D, 0xFF1A060A, Shader.TileMode.CLAMP));
            pBev.setShader(new LinearGradient(75, 74, 825, 1121, new int[]{0xFFFFB0B8, 0xFFFF3A4A, 0xFF6A0612, 0xFF2A0004},
                    new float[]{0f, 0.3f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            pBand.setShader(new LinearGradient(0, 0, 260, 0, new int[]{0x00FFFFFF, 0x14FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            band.moveTo(0, 1076);
            band.lineTo(90, 1076);
            band.lineTo(260, 240);
            band.lineTo(170, 240);
            band.close();
            sweep = new SweepGradient(450, 600, new int[]{0x00FF3040, 0xFFFF2A3A, 0xFFFFE0E4, 0x00FF3040, 0x00FF3040},
                    new float[]{0f, 0.2f, 0.26f, 0.34f, 1f});
            pSw.setShader(sweep);
            // corner claw: three tapered spikes
            spike.moveTo(0, 0);
            spike.lineTo(14, -12);
            spike.lineTo(66, 4);
            spike.lineTo(18, 14);
            spike.lineTo(8, 66);
            spike.lineTo(-12, 14);
            spike.lineTo(32, 32);
            spike.lineTo(14, 14);
            spike.close();
            web(webs, 100, 100, 250, 250, 0, 90, 7, 6);
            web(webs, 800, 150, 250, 250, 90, 180, 7, 6);
            web(webs, 100, 1096, 260, 260, 270, 360, 7, 6);
            web(webs, 800, 1096, 260, 260, 180, 270, 7, 6);
            web(webC, 450, 610, 340, 480, 0, 360, 14, 7);
        }

        void claw(Canvas cn, float x, float y, float sx, float sy) {
            cn.save();
            cn.translate(x, y);
            cn.scale(sx * 1.25f, sy * 1.25f);
            cn.drawPath(spike, pSp);
            cn.drawPath(spike, pSpR);
            cn.restore();
        }

        void d(Canvas cn, long now) {
            float ox = -st.ry * 2.5f, oy = 30f + st.rx * 2f;
            for (int i = 0; i < 6; i++) {
                float e = (5 - i) * 8f;
                pShadow.setAlpha(18);
                rs.set(75 - e + ox, 100 - e + oy, 825 + e + ox, 1121 + e + oy);
                cn.drawRoundRect(rs, 70 + e, 70 + e, pShadow);
            }
            // thickness (solid side wall)
            float exx = cl(-st.ry * 1.0f, -14f, 14f);
            float eyy = cl(18f + st.rx * 0.8f, 6f, 30f);
            extr(cn, card, pSide, 0xFF2A0408, 0xFF9A1020, 10, exx, eyy);
            // face
            cn.drawPath(card, pCarbon);
            cn.drawPath(card, pOver);
            pWebC.setAlpha(46);
            cn.drawPath(webC, pWebC);
            pWeb.setAlpha(175 + (int) (60 * sn(now / 900.0)));
            cn.drawPath(webs, pWeb);
            // inner frame : engraved (dark line + light line shifted)
            pInD.setAlpha(190);
            cn.drawRoundRect(rIn, 36, 36, pInD);
            cn.save();
            cn.translate(1.8f, 1.8f);
            pInL.setAlpha(190);
            cn.drawRoundRect(rIn, 36, 36, pInL);
            cn.restore();
            // feature panel : sunken tray
            cn.drawRoundRect(rPanel, 36, 36, pPanel);
            pPanelD.setAlpha(210);
            cn.drawRoundRect(rPanel, 36, 36, pPanelD);
            cn.save();
            cn.translate(1.5f, 2f);
            pPanelL.setAlpha(140);
            cn.drawRoundRect(rPanel, 36, 36, pPanelL);
            cn.restore();

            // border: glow + metal bevel + travelling light
            pG1.setAlpha(30);
            pG2.setAlpha(54);
            cn.drawPath(card, pG1);
            cn.drawPath(card, pG2);
            cn.drawPath(card, pB1);
            cn.drawPath(card, pBev);
            mSw.setRotate((now % 4200L) / 4200f * 360f, 450, 600);
            sweep.setLocalMatrix(mSw);
            cn.drawPath(card, pSw);

            // thorn corners
            claw(cn, 86, 90, 1f, 1f);
            claw(cn, 814, 140, -1f, 1f);
            claw(cn, 86, 1110, 1f, -1f);
            claw(cn, 814, 1110, -1f, -1f);

            for (int i = 0; i < spx.length; i++) {
                float p = ((now + i * 430L) % 2400L) / 2400f;
                float sz = 11f * sn(Math.PI * p);
                if (sz > 0.8f) {
                    pSpark.setAlpha((int) (255 * sz / 11f));
                    cn.drawLine(spx[i] - sz, spy[i], spx[i] + sz, spy[i], pSpark);
                    cn.drawLine(spx[i], spy[i] - sz, spx[i], spy[i] + sz, pSpark);
                }
            }
        }
    }

    // ---------------- Spiders that walk all over the dialog (never over the text) ----------------
    static final class WalkV extends P {
        static final int N = 10;
        final float[] x = new float[N], y = new float[N], hd = new float[N], tx = new float[N], ty = new float[N];
        final float[] sp = new float[N], ph = new float[N], sc = new float[N];
        final long[] pauseUntil = new long[N], nextPick = new long[N];
        final Random r = new Random();
        long last;
        final Paint pBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pRim = line(0xFFFF3040, 1.6f);
        final Paint pHi = fill(0xFFFFFFFF);
        final Paint pMark = fill(0xFFFF2A3A);
        final Paint pLegO = line(0xFF0A0306, 7.5f);
        final Paint pLeg = line(0xFFE02838, 3.6f);
        final Paint pLegH = line(0x66FFFFFF, 1.2f);
        final Paint pSh = fill(0xFF000000);

        WalkV(Context cx) {
            super(cx, 0, 0, DW, DH, 0.15f);
            pBody.setShader(new RadialGradient(-4, -5, 18, 0xFF6A1822, 0xFF0A0205, Shader.TileMode.CLAMP));
            for (int i = 0; i < N; i++) {
                pick(i, 0L);
                x[i] = tx[i];
                y[i] = ty[i];
                pick(i, 0L);
                hd[i] = rr(0, 6.28f);
                sc[i] = rr(0.75f, 1.1f);
                sp[i] = rr(45, 85);
                ph[i] = rr(0, 6f);
            }
        }

        static boolean inside(float px, float py) {
            return false;
        }

        float rr(float a, float b) {
            return a + r.nextFloat() * (b - a);
        }

        void pick(int i, long now) {
            float px = 450, py = 150;
            for (int k = 0; k < 40; k++) {
                px = rr(110, 790);
                py = rr(145, 1105);
                if (!inside(px, py)) break;
            }
            tx[i] = px;
            ty[i] = py;
            nextPick[i] = now + (long) rr(2500, 6000);
        }

        void d(Canvas cn, long now) {
            float dt = last == 0L ? 16f : Math.min(50f, (float) (now - last));
            last = now;
            for (int i = 0; i < N; i++) {
                boolean moving = false;
                if (now >= pauseUntil[i]) {
                    float ddx = tx[i] - x[i], ddy = ty[i] - y[i];
                    float dist = (float) Math.sqrt(ddx * ddx + ddy * ddy);
                    if (dist < 14f || now > nextPick[i]) {
                        pick(i, now);
                        if (r.nextInt(4) == 0) pauseUntil[i] = now + (long) rr(500, 1400);
                    } else {
                        float want = (float) Math.atan2(ddy, ddx);
                        float da = want - hd[i];
                        while (da > Math.PI) da -= 6.2831855f;
                        while (da < -Math.PI) da += 6.2831855f;
                        float mt = 3.2f * dt / 1000f;
                        hd[i] += cl(da, -mt, mt);
                        float v = sp[i] * (Math.abs(da) > 1.2f ? 0.3f : 1f);
                        float step = v * dt / 1000f;
                        float nx = x[i] + cs(hd[i]) * (step + 20f);
                        float ny = y[i] + sn(hd[i]) * (step + 20f);
                        if (!inside(x[i], y[i]) && inside(nx, ny)) {
                            pick(i, now);
                            hd[i] += 0.3f;
                        } else {
                            x[i] += cs(hd[i]) * step;
                            y[i] += sn(hd[i]) * step;
                        }
                        ph[i] += step * 0.022f;
                        moving = true;
                    }
                }
                draw(cn, x[i], y[i], hd[i], sc[i], ph[i], moving);
            }
        }

        void draw(Canvas cn, float px, float py, float h, float s, float phase, boolean moving) {
            cn.save();
            cn.translate(px, py);
            cn.rotate((float) Math.toDegrees(h));
            cn.scale(s, s);
            pSh.setAlpha(70);
            cn.drawCircle(4, 7, 16, pSh);
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int i = 0; i < 4; i++) {
                    float th = (float) Math.toRadians(32 + i * 38);
                    float sw = moving ? sn(phase * 6.2832f * 3f + i * 1.57f + (sd > 0 ? 0f : 3.14f)) * 0.32f : 0f;
                    float a1 = th + sw;
                    float bx = 7 - i * 5;
                    float jx = bx + cs(a1) * 20f;
                    float jy = sd * (5 + sn(a1) * 20f);
                    float a2 = a1 + (i < 2 ? 0.55f : -0.55f);
                    float fx = jx + cs(a2) * 17f;
                    float fy = jy + sd * sn(a2) * 17f;
                    cn.drawLine(bx, sd * 5, jx, jy, pLegO);
                    cn.drawLine(jx, jy, fx, fy, pLegO);
                    cn.drawLine(bx, sd * 5, jx, jy, pLeg);
                    cn.drawLine(jx, jy, fx, fy, pLeg);
                    cn.drawLine(bx, sd * 5 - 1f, jx, jy - 1f, pLegH);
                    cn.drawCircle(jx, jy, 2.6f, pMark);
                }
            }
            cn.drawCircle(-8, 0, 12.5f, pBody);
            cn.drawCircle(-8, 0, 12.5f, pRim);
            cn.drawCircle(8, 0, 8.5f, pBody);
            cn.drawCircle(8, 0, 8.5f, pRim);
            cn.drawCircle(-8, 0, 4, pMark);
            pHi.setAlpha(120);
            cn.drawCircle(-12, -6, 4.2f, pHi);
            cn.drawCircle(6, -4, 2.4f, pHi);
            cn.drawCircle(12, -3, 1.8f, pMark);
            cn.drawCircle(12, 3, 1.8f, pMark);
            cn.restore();
        }
    }

    // ---------------- Original chibi web-hero (my own design, not a licensed character) ----------------
    static final class HeroV extends P {
        final float bx, by, hs, fl, ax, ay, idleRot;
        final long off;
        final boolean spin;
        final Paint pL = line(0xFF000000, 12f);
        final Paint pHeadG = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pHeadD = fill(0xFF5A0610);
        final Paint pBlack = fill(0xFF0A0306);
        final Paint pDk = fill(0xFF14141C);
        final Paint pRed = fill(0xFFD01428);
        final Paint pEye = fill(0xFFF2FFFF);
        final Paint pEyeO = line(0xFF000000, 3.2f);
        final Paint pPupil = fill(0xFF0A2A35);
        final Paint pWhite = fill(0xFFFFFFFF);
        final Paint pHiS = fill(0x66FFFFFF);
        final Paint pWebL = line(0xFFFFFFFF, 2.4f);
        final Paint pWebG = line(0xFFFF8A94, 8f);
        final Paint pThin = line(0xFF12040A, 1.4f);
        final Paint pHeadW = line(0xAA3A0008, 1.7f);
        final Paint pHexO = line(0xFFFF8A94, 1.6f);
        final Paint pTorso = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pShd = fill(0xFF000000);
        final Path torso = new Path();
        final Path sideL = new Path();
        final Path sideR = new Path();
        final Path eyeL = new Path();
        final Path eyeR = new Path();
        final Path finL = new Path();
        final Path finR = new Path();
        final Path headWeb = new Path();
        final Path wp = new Path();
        final Path hx = hex(7f);
        final RectF rg = new RectF();

        HeroV(Context cx, float x, float y, float s, float f, float anx, float any, float irot, long o, boolean sp) {
            super(cx, 0, 0, DW, DH, 0.5f);
            bx = x;
            by = y;
            hs = s;
            fl = f;
            ax = anx;
            ay = any;
            idleRot = irot;
            off = o;
            spin = sp;
            torso.moveTo(-16, -30);
            torso.lineTo(16, -30);
            torso.lineTo(11, 2);
            torso.lineTo(-11, 2);
            torso.close();
            sideL.moveTo(-16, -30);
            sideL.lineTo(-9, -28);
            sideL.lineTo(-6, 2);
            sideL.lineTo(-11, 2);
            sideL.close();
            sideR.moveTo(16, -30);
            sideR.lineTo(9, -28);
            sideR.lineTo(6, 2);
            sideR.lineTo(11, 2);
            sideR.close();
            pTorso.setShader(new LinearGradient(-16, -30, 16, 2, 0xFFFF4A58, 0xFF8A0612, Shader.TileMode.CLAMP));
            pHeadG.setShader(new RadialGradient(-8, -64, 38, 0xFFFF6A78, 0xFFB00E1E, Shader.TileMode.CLAMP));
            eyeL.moveTo(-23, -64);
            eyeL.lineTo(-5, -57);
            eyeL.lineTo(-8, -44);
            eyeL.lineTo(-22, -51);
            eyeL.close();
            eyeR.moveTo(23, -64);
            eyeR.lineTo(5, -57);
            eyeR.lineTo(8, -44);
            eyeR.lineTo(22, -51);
            eyeR.close();
            finL.moveTo(-20, -74);
            finL.lineTo(-33, -92);
            finL.lineTo(-24, -60);
            finL.close();
            finR.moveTo(20, -74);
            finR.lineTo(33, -92);
            finR.lineTo(24, -60);
            finR.close();
            for (int i = 0; i < 8; i++) {
                double an = Math.toRadians(-170 + i * 20);
                headWeb.moveTo(0, -54);
                headWeb.lineTo((float) Math.cos(an) * 26f, -54 + (float) Math.sin(an) * 26f);
            }
            headWeb.moveTo(-24, -70);
            headWeb.quadTo(0, -62, 24, -70);
            headWeb.moveTo(-25, -40);
            headWeb.quadTo(0, -33, 25, -40);
            headWeb.moveTo(-14, -80);
            headWeb.quadTo(0, -74, 14, -80);
        }

        void limb(Canvas cn, float x0, float y0, float x1, float y1, int col, float w) {
            pL.setColor(0xFF0A0306);
            pL.setStrokeWidth(w + 4.5f);
            cn.drawLine(x0, y0, x1, y1, pL);
            pL.setColor(col);
            pL.setStrokeWidth(w);
            cn.drawLine(x0, y0, x1, y1, pL);
            pL.setColor(0x66FFFFFF);
            pL.setStrokeWidth(w * 0.26f);
            cn.drawLine(x0 - w * 0.2f, y0 - w * 0.2f, x1 - w * 0.2f, y1 - w * 0.2f, pL);
        }

        void stripe(Canvas cn, float x0, float y0, float x1, float y1) {
            pL.setColor(0xFFD01428);
            pL.setStrokeWidth(2.6f);
            cn.drawLine(x0 + 3.5f, y0, x1 + 3.5f, y1, pL);
        }

        void glove(Canvas cn, float x, float y, float ang) {
            cn.save();
            cn.translate(x, y);
            cn.rotate(-ang);
            rg.set(-9f, -3f, 9f, 15f);
            cn.drawRoundRect(rg, 8, 8, pBlack);
            rg.set(-7.4f, -1.6f, 7.4f, 13.4f);
            cn.drawRoundRect(rg, 7, 7, pDk);
            cn.drawLine(-3.5f, 7, -3.5f, 13, pThin);
            cn.drawLine(0.5f, 7, 0.5f, 13.4f, pThin);
            cn.drawLine(4.5f, 7, 4.5f, 13, pThin);
            cn.drawCircle(-3f, 1f, 2.2f, pHiS);
            cn.restore();
        }

        void boot(Canvas cn, float x, float y) {
            rg.set(x - 10f, y - 8f, x + 17f, y + 8f);
            cn.drawRoundRect(rg, 8, 8, pBlack);
            rg.set(x - 8.4f, y - 6.4f, x + 15.4f, y + 6.4f);
            cn.drawRoundRect(rg, 7, 7, pDk);
            cn.drawCircle(x - 2f, y - 8f, 5.2f, pRed);
            cn.drawCircle(x + 6f, y - 2f, 2.4f, pHiS);
        }

        void d(Canvas cn, long now) {
            long t = (now + off) % 8000L;
            float offx = 0f, offy = 0f, rot = idleRot, aimK = 0f, webP = 0f, webA = 1f;
            if (t < 2800L) {
                aimK = 0f;
            } else if (t < 3500L) {
                float p = (t - 2800L) / 700f;
                aimK = eo(p);
                webP = p;
            } else if (t < 5500L) {
                float q = (t - 3500L) / 2000f;
                aimK = 1f;
                webP = 1f;
                float ar = sn(Math.PI * q);
                offx = (ax - bx) * 0.2f * ar;
                offy = (ay - by) * 0.2f * ar + 12f * sn(q * 6.2832f);
                if (spin) rot = idleRot - 360f * eo(q) * fl;
                else rot = idleRot + 14f * sn(q * 6.2832f) * fl;
            } else if (t < 6500L) {
                float p = (t - 5500L) / 1000f;
                aimK = 1f - eo(p);
                webP = 1f - eo(p);
                webA = 1f - p * 0.6f;
                offy = -8f * sn(p * 3.1416f) * (1f - p);
            }
            float bob = sn(now / 320.0) * 2f;

            float sxw = bx + 16f * hs * fl, syw = by - 30f * hs;
            float ldx = (ax - sxw) / (hs * fl), ldy = (ay - syw) / hs;
            float aimT = (float) Math.toDegrees(Math.atan2(ldx, ldy));
            if (aimT < 0f) aimT += 360f;

            float uR = lerp(100f + bob * 2f, aimT, aimK);
            float fR = lerp(140f, aimT, aimK);
            float uL = -100f - aimK * 20f;
            float fL = -140f - aimK * 10f;
            float thR = 58f + 32f * aimK, shR = -24f - 46f * aimK;
            float thL = -58f - 32f * aimK, shL = 24f + 46f * aimK;

            float shRy = -30f + bob;
            float eRx = 16f + sn(Math.toRadians(uR)) * 17f, eRy = shRy + cs(Math.toRadians(uR)) * 17f;
            float hRx = eRx + sn(Math.toRadians(fR)) * 15f, hRy = eRy + cs(Math.toRadians(fR)) * 15f;
            float eLx = -16f + sn(Math.toRadians(uL)) * 17f, eLy = shRy + cs(Math.toRadians(uL)) * 17f;
            float hLx = eLx + sn(Math.toRadians(fL)) * 15f, hLy = eLy + cs(Math.toRadians(fL)) * 15f;
            float kRx = 8f + sn(Math.toRadians(thR)) * 18f, kRy = 2f + bob + cs(Math.toRadians(thR)) * 18f;
            float fRx = kRx + sn(Math.toRadians(shR)) * 18f, fRy = kRy + cs(Math.toRadians(shR)) * 18f;
            float kLx = -8f + sn(Math.toRadians(thL)) * 18f, kLy = 2f + bob + cs(Math.toRadians(thL)) * 18f;
            float fLx = kLx + sn(Math.toRadians(shL)) * 18f, fLy = kLy + cs(Math.toRadians(shL)) * 18f;

            cn.save();
            cn.translate(bx + offx, by + offy);
            cn.rotate(rot);
            cn.scale(hs * fl, hs);
            pShd.setAlpha(55);
            cn.drawCircle(4, 14, 30, pShd);
            limb(cn, -16, shRy, eLx, eLy, 0xFFA00C18, 12f);
            limb(cn, eLx, eLy, hLx, hLy, 0xFFA00C18, 11f);
            glove(cn, hLx, hLy, fL);
            limb(cn, -8, 2 + bob, kLx, kLy, 0xFF2A2A36, 14f);
            limb(cn, kLx, kLy, fLx, fLy, 0xFF2A2A36, 13f);
            stripe(cn, -8, 2 + bob, kLx, kLy);
            stripe(cn, kLx, kLy, fLx, fLy);
            limb(cn, 8, 2 + bob, kRx, kRy, 0xFF343444, 14f);
            limb(cn, kRx, kRy, fRx, fRy, 0xFF343444, 13f);
            stripe(cn, 8, 2 + bob, kRx, kRy);
            stripe(cn, kRx, kRy, fRx, fRy);
            boot(cn, fLx, fLy);
            boot(cn, fRx, fRy);
            cn.save();
            cn.translate(0, bob);
            cn.drawPath(torso, pBlack);
            cn.drawPath(torso, pTorso);
            cn.drawPath(sideL, pDk);
            cn.drawPath(sideR, pDk);
            cn.drawLine(0, -24, 0, 0, pThin);
            cn.drawLine(-9, -14, 9, -14, pThin);
            cn.save();
            cn.translate(0, -17);
            cn.drawPath(hx, pDk);
            cn.drawPath(hx, pHexO);
            cn.restore();
            cn.drawRect(-11.5f, -3, 11.5f, 3, pDk);
            cn.restore();
            // big chibi head
            cn.save();
            cn.translate(0, bob);
            cn.drawPath(finL, pBlack);
            cn.drawPath(finR, pBlack);
            cn.drawCircle(0, -54, 28.8f, pBlack);
            cn.drawCircle(0, -54, 26.8f, pHeadD);
            cn.drawCircle(-2.4f, -56.4f, 24.2f, pHeadG);
            cn.drawPath(headWeb, pHeadW);
            cn.drawPath(eyeL, pEye);
            cn.drawPath(eyeL, pEyeO);
            cn.drawPath(eyeR, pEye);
            cn.drawPath(eyeR, pEyeO);
            cn.drawCircle(-12.5f, -52.5f, 4.4f, pPupil);
            cn.drawCircle(12.5f, -52.5f, 4.4f, pPupil);
            cn.drawCircle(-14f, -55f, 1.9f, pWhite);
            cn.drawCircle(11f, -55f, 1.9f, pWhite);
            pWhite.setAlpha(130);
            rg.set(-21, -78, 1, -64);
            cn.drawOval(rg, pWhite);
            rg.set(5, -78, 14, -72);
            cn.drawOval(rg, pWhite);
            pWhite.setAlpha(255);
            cn.restore();
            limb(cn, 16, shRy, eRx, eRy, 0xFFD01428, 12f);
            limb(cn, eRx, eRy, hRx, hRy, 0xFFD01428, 11f);
            glove(cn, hRx, hRy, fR);
            cn.restore();

            if (webP > 0.01f) {
                float lx = hRx * hs * fl, ly = hRy * hs;
                float rr = (float) Math.toRadians(rot);
                float wx = bx + offx + lx * cs(rr) - ly * sn(rr);
                float wy = by + offy + lx * sn(rr) + ly * cs(rr);
                float ex = wx + (ax - wx) * webP, ey = wy + (ay - wy) * webP;
                float mx = (wx + ex) / 2f, my = (wy + ey) / 2f + 18f * (1f - webP * 0.7f) + sn(now / 180.0) * 2.5f;
                wp.reset();
                wp.moveTo(wx, wy);
                wp.quadTo(mx, my, ex, ey);
                pWebG.setAlpha((int) (60 * webA));
                cn.drawPath(wp, pWebG);
                pWebL.setAlpha((int) (255 * webA));
                cn.drawPath(wp, pWebL);
                if (webP > 0.97f) {
                    for (int i = 0; i < 6; i++) {
                        float an = i * 1.0472f;
                        cn.drawLine(ax, ay, ax + cs(an) * 16f, ay + sn(an) * 16f, pWebL);
                    }
                    for (int i = 0; i < 6; i++) {
                        float an = i * 1.0472f, bn = (i + 1) * 1.0472f;
                        cn.drawLine(ax + cs(an) * 9f, ay + sn(an) * 9f, ax + cs(bn) * 9f, ay + sn(bn) * 9f, pWebL);
                    }
                }
            }
        }
    }

    // ---------------- Logo (solid ring; face = assets/SpiderTK.png, flips with app icon) ----------------
    static final class LogoV extends P {
        Bitmap icon, logo;
        final boolean upd;
        final Paint pDot = fill(0xFFFF6070);
        int face;
        long flipT0, lastFlip;
        boolean switched;
        final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pDeep = line(0xFF300408, 18f);
        final Paint pRingBase = line(0xFF8A0A18, 17f);
        final Paint pRingSw = line(0xFFFFFFFF, 14f);
        final Paint pRingHi = line(0xFFFFB0B8, 2.6f);
        final Paint pRingLo = line(0xFF200004, 3f);
        final Paint pFace = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pIcon = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint pLogo = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint pShd = fill(0xFF000000);
        final Paint pTK = txt(0xFFFFFFFF, 92f);
        final Paint exTK;
        final float tkW;
        final SweepGradient sw;
        final Matrix mR = new Matrix();
        final RectF rd = new RectF();

        LogoV(Context cx, boolean up) {
            super(cx, 87, 243, 300, 300, 0.6f);
            upd = up;
            pGlow.setShader(new RadialGradient(0, 0, 185, new int[]{0x66FF2A3A, 0x33FF1020, 0x00FF1020},
                    new float[]{0.55f, 0.8f, 1f}, Shader.TileMode.CLAMP));
            sw = new SweepGradient(0, 0, new int[]{0x22FF2A3A, 0xFFFF2A3A, 0xFFFFD0D6, 0x22FF2A3A, 0x22FF2A3A},
                    new float[]{0f, 0.35f, 0.42f, 0.5f, 1f});
            pRingSw.setShader(sw);
            pFace.setShader(new RadialGradient(0, -20, 120, 0xFF3C0A14, 0xFF0A0305, Shader.TileMode.CLAMP));
            exTK = new Paint(pTK);
            tkW = pTK.measureText("TK");
        }

        void setIcon(Bitmap b) {
            icon = b;
            BitmapShader bs = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float k = 212f / b.getWidth();
            m.setScale(k, k);
            m.postTranslate(-106f, -106f);
            bs.setLocalMatrix(m);
            pIcon.setShader(bs);
            lastFlip = AnimationUtils.currentAnimationTimeMillis();
        }

        void setLogo(Bitmap b) {
            logo = b;
            BitmapShader bs = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float k = 212f / Math.min(b.getWidth(), b.getHeight());
            m.setScale(k, k);
            m.postTranslate(-b.getWidth() * k / 2f, -b.getHeight() * k / 2f);
            bs.setLocalMatrix(m);
            pLogo.setShader(bs);
        }

        void flip(long now) {
            if (icon != null && flipT0 == 0L) {
                flipT0 = now;
                switched = false;
            }
        }

        void d(Canvas cn, long now) {
            if (icon != null && flipT0 == 0L && now - lastFlip > 3500L) flip(now);
            float sxf = 1f;
            if (flipT0 != 0L) {
                float p = (now - flipT0) / 650f;
                if (p >= 1f) {
                    flipT0 = 0L;
                    lastFlip = now;
                } else {
                    if (p >= 0.5f && !switched) {
                        face = 1 - face;
                        switched = true;
                    }
                    sxf = Math.abs(cs(p * Math.PI));
                }
            }
            cn.save();
            cn.translate(237, 393);
            cn.scale(0.72f, 0.72f);
            pGlow.setAlpha(170 + (int) (70 * sn(now / 600.0)));
            cn.drawCircle(0, 0, 185, pGlow);
            for (int i = 6; i >= 1; i--) {
                pDeep.setColor(mix(0xFF6A0A14, 0xFF200004, i / 6f));
                cn.drawCircle(i * 0.9f * cl(-st.ry * 0.1f, -1.5f, 1.5f), i * 2.2f, 126, pDeep);
            }
            cn.drawCircle(0, 0, 126, pRingBase);
            mR.setRotate((now % 2600L) / 2600f * 360f);
            sw.setLocalMatrix(mR);
            cn.drawCircle(0, 0, 126, pRingSw);
            cn.drawCircle(-1.5f, -1.5f, 134, pRingHi);
            cn.drawCircle(1.5f, 1.5f, 118, pRingLo);
            if (upd) {
                for (int i = 0; i < 8; i++) {
                    double an = now / 800.0 + i * 0.7854;
                    float dr = 5f + 2.5f * sn(now / 300.0 + i);
                    pDot.setAlpha(110 + (int) (145 * ((i + now / 130L) % 8) / 8f));
                    cn.drawCircle(cs(an) * 152f, sn(an) * 152f, dr, pDot);
                }
            }
            float pulse = 1f + 0.018f * sn(now / 500.0);
            cn.save();
            cn.scale(Math.max(0.02f, sxf) * pulse, pulse);
            if (face == 1 && icon != null) {
                cn.drawCircle(0, 0, 106, pIcon);
            } else {
                cn.drawCircle(0, 0, 106, pFace);
                if (logo != null) {
                    cn.drawCircle(0, 0, 106, pLogo);
                } else {
                    xtext(cn, "TK", -tkW / 2f, 32f, exTK, 6, 1f, 1.8f);
                    cn.drawText("TK", -tkW / 2f, 32f, pTK);
                }
            }
            cn.restore();
            cn.restore();
        }
    }

    // ---------------- Update page: version pills ----------------
    static final class VerV extends P {
        final String a1, b1;
        final Paint tp = txt(0xFFFFFFFF, 20f);
        final Paint pF1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pF2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pSd = fill(0xFF16030A);
        final Paint pB = line(0xFFFF8A94, 2f);
        final Paint pAr = line(0xFFFF6070, 3.4f);
        final Paint pGl = fill(0xFFFF2A3A);
        final RectF r1 = new RectF(357, 398, 447, 432);
        final RectF r2 = new RectF(487, 398, 577, 432);
        final RectF rq = new RectF();

        VerV(Context cx, String cur0, String new0) {
            super(cx, 340, 380, 400, 70, 0.85f);
            a1 = "v" + cur0;
            b1 = "v" + new0;
            fit(tp, a1.length() > b1.length() ? a1 : b1, 20f, 76f);
            pF1.setShader(new LinearGradient(0, 398, 0, 432, 0xFF5A0A14, 0xFF2A0408, Shader.TileMode.CLAMP));
            pF2.setShader(new LinearGradient(0, 398, 0, 432, 0xFFFF4A58, 0xFF9A0A18, Shader.TileMode.CLAMP));
        }

        void d(Canvas cn, long now) {
            rq.set(r1.left, r1.top + 5, r1.right, r1.bottom + 5);
            cn.drawRoundRect(rq, 17, 17, pSd);
            cn.drawRoundRect(r1, 17, 17, pF1);
            cn.drawRoundRect(r1, 17, 17, pB);
            pGl.setAlpha(40 + (int) (30 * sn(now / 300.0)));
            rq.set(r2.left - 8, r2.top - 8, r2.right + 8, r2.bottom + 8);
            cn.drawRoundRect(rq, 25, 25, pGl);
            rq.set(r2.left, r2.top + 5, r2.right, r2.bottom + 5);
            cn.drawRoundRect(rq, 17, 17, pSd);
            cn.drawRoundRect(r2, 17, 17, pF2);
            cn.drawRoundRect(r2, 17, 17, pB);
            float w1 = tp.measureText(a1), w2 = tp.measureText(b1);
            cn.drawText(a1, 402 - w1 / 2f, 422, tp);
            cn.drawText(b1, 532 - w2 / 2f, 422, tp);
            float o = sn(now / 220.0) * 3f;
            cn.drawLine(458 + o, 415, 476 + o, 415, pAr);
            cn.drawLine(469 + o, 407, 477 + o, 415, pAr);
            cn.drawLine(469 + o, 423, 477 + o, 415, pAr);
        }
    }

    // ---------------- Update page: spinning NEW burst ----------------
    static final class NewBadgeV extends P {
        final Path burst = new Path();
        final Paint pS = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pO = line(0xFFFFC0C8, 2.4f);
        final Paint pD = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = txt(0xFFFFFFFF, 26f);
        final Paint ex;
        final float tw;

        NewBadgeV(Context cx) {
            super(cx, 480, 140, 160, 160, 0.9f);
            for (int i = 0; i < 24; i++) {
                double an = Math.PI * 2 * i / 24.0;
                float r = (i & 1) == 0 ? 48f : 38f;
                float x = (float) Math.cos(an) * r, y = (float) Math.sin(an) * r;
                if (i == 0) burst.moveTo(x, y);
                else burst.lineTo(x, y);
            }
            burst.close();
            pS.setShader(new RadialGradient(-10, -12, 56, 0xFFFF6A78, 0xFFC0101E, Shader.TileMode.CLAMP));
            pD.setColor(0xFF4A0008);
            ex = new Paint(tp);
            tw = tp.measureText("NEW");
        }

        void d(Canvas cn, long now) {
            float pu = 1f + 0.06f * sn(now / 300.0);
            cn.save();
            cn.translate(560, 220);
            cn.scale(pu, pu);
            cn.save();
            cn.rotate((now % 7000L) / 7000f * 360f);
            for (int i = 4; i >= 1; i--) {
                cn.save();
                cn.translate(0, i * 1.6f);
                cn.drawPath(burst, pD);
                cn.restore();
            }
            cn.drawPath(burst, pS);
            cn.drawPath(burst, pO);
            cn.restore();
            xtext(cn, "NEW", -tw / 2f, 9f, ex, 3, 0.6f, 1.3f);
            cn.drawText("NEW", -tw / 2f, 9f, tp);
            cn.restore();
        }
    }

    // ---------------- Title ----------------
    static final class TitleV extends P {
        final String full, pre, acc, suf;
        final float wPre, wAcc, wAll;
        final Paint tp, pr, ex;
        final Sheen sh;

        TitleV(Context cx, String text, String accent) {
            super(cx, 340, 318, 400, 100, 0.9f);
            full = text;
            tp = txt(0xFFFFFFFF, 54f);
            fit(tp, text, 54f, 300f);
            int idx = (accent != null && accent.length() > 0) ? text.lastIndexOf(accent) : -1;
            if (idx >= 0) {
                pre = text.substring(0, idx);
                acc = accent;
                suf = text.substring(idx + accent.length());
            } else {
                pre = text;
                acc = "";
                suf = "";
            }
            wPre = tp.measureText(pre);
            wAcc = tp.measureText(acc);
            wAll = tp.measureText(text);
            ex = new Paint(tp);
            tp.setShadowLayer(10f, 0f, 0f, 0xBBFF2030);
            pr = new Paint(tp);
            pr.setColor(0xFFFF2A3A);
            sh = new Sheen(tp, 120f);
        }

        void d(Canvas cn, long now) {
            float by = 393f + sn(now / 700.0) * 1.5f;
            xtext(cn, full, 357, by, ex, 5, 0.9f, 1.5f);
            cn.drawText(pre, 357, by, tp);
            cn.drawText(acc, 357 + wPre, by, pr);
            cn.drawText(suf, 357 + wPre + wAcc, by, tp);
            float ph = ((now + 300L) % 3600L) / 3600f;
            float pos = 357 - 120 + (wAll + 240) * ph;
            sh.draw(cn, pre, 357, by, pos);
            sh.draw(cn, acc, 357 + wPre, by, pos);
            sh.draw(cn, suf, 357 + wPre + wAcc, by, pos);
        }
    }

    // ---------------- Sub text ----------------
    static final class SubV extends P {
        final String text;
        final Paint tp, ex;
        final Paint zp = txt(0xFFFF6070, 14f);
        final Sheen sh;
        final float tw;

        SubV(Context cx, String s0) {
            super(cx, 340, 380, 400, 70, 0.85f);
            text = s0;
            tp = txt(0xFFFF2A3A, 27f);
            tp.setLetterSpacing(0.03f);
            fit(tp, s0, 27f, 290f);
            ex = new Paint(tp);
            tw = tp.measureText(s0);
            sh = new Sheen(tp, 90f);
        }

        void d(Canvas cn, long now) {
            float by = 430f + sn(now / 800.0 + 1) * 1.2f;
            xtext(cn, text, 357, by, ex, 3, 0.6f, 1.1f);
            cn.drawText(text, 357, by, tp);
            float ph = ((now + 1200L) % 3000L) / 3000f;
            sh.draw(cn, text, 357, by, 357 - 90 + (tw + 180) * ph);
            for (int k = 0; k < 3; k++) {
                float zt = ((now + k * 600L) % 1800L) / 1800f;
                zp.setTextSize(13f + k * 4f);
                zp.setAlpha((int) (220 * (1f - zt)));
                cn.drawText("z", 357 + tw + 10 + k * 9 + zt * 6f, 422 - zt * 22f - k * 5f, zp);
            }
        }
    }

    // ---------------- Small progress bar ----------------
    static final class BarV extends P {
        final Paint pTrack = fill(0xFF2A0A10);
        final Paint pBar = fill(0xFFFF2A3A);
        final Paint pGl = fill(0xFFFF2A3A);
        final Paint pLn = line(0xFFFF6070, 1.4f);
        final RectF r1 = new RectF();

        BarV(Context cx) {
            super(cx, 330, 448, 300, 36, 0.8f);
        }

        void d(Canvas cn, long now) {
            r1.set(357, 462, 585, 470);
            cn.drawRoundRect(r1, 4, 4, pTrack);
            float t = (now % 2800L) / 1400f;
            if (t > 1f) t = 2f - t;
            float x0 = 358 + 150f * eo(t);
            r1.set(x0 - 4, 459, x0 + 78, 473);
            pGl.setAlpha(60);
            cn.drawRoundRect(r1, 7, 7, pGl);
            r1.set(x0, 462, x0 + 70, 470);
            cn.drawRoundRect(r1, 4, 4, pBar);
            pLn.setAlpha(120);
            cn.drawLine(340, 466, 357, 466, pLn);
            cn.drawLine(585, 466, 602, 466, pLn);
        }
    }

    // ---------------- Feature line ----------------
    static final class FeatV extends P {
        final int kind, idx;
        final boolean slide;
        final String text;
        final float cy;
        final Paint tp = txm(0xFFFFFFFF, 31f);
        final Paint exF;
        final Path star = new Path();
        final Paint pBadge = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pDeep = fill(0xFF3A0008);
        final Paint pBadgeB = line(0xFFFF8A94, 2f);
        final Paint pGl = fill(0xFFFF2A3A);
        final Paint pSym = line(0xFFFFFFFF, 3.4f);
        final Paint pSymF = fill(0xFFFFFFFF);
        final Paint pSymD = line(0xAA000000, 3.4f);
        final Paint pSymFD = fill(0xAA000000);
        final Path hx = hex(27f);
        final Path hx2 = hex(16f);
        final Paint pBW = line(0x77FFFFFF, 1.2f);
        final Path pl = plane(0.72f);
        final Path chk = new Path();
        final Path dia = new Path();
        final Sheen sh;
        final float tw;

        FeatV(Context cx, float cy0, int k, String s0, boolean sl, int ix) {
            super(cx, 140, cy0 - 36, 620, 72, 0.7f);
            cy = cy0;
            slide = sl;
            idx = ix;
            kind = k;
            text = s0;
            fit(tp, s0, 31f, 470f);
            exF = new Paint(tp);
            tp.setShadowLayer(3f, 1f, 2f, 0xAA000000);
            tw = tp.measureText(s0);
            star.moveTo(0, -12);
            star.lineTo(3, -3);
            star.lineTo(12, 0);
            star.lineTo(3, 3);
            star.lineTo(0, 12);
            star.lineTo(-3, 3);
            star.lineTo(-12, 0);
            star.lineTo(-3, -3);
            star.close();
            sh = new Sheen(tp, 100f);
            pBadge.setShader(new RadialGradient(-6, -8, 34, 0xFFFF4A58, 0xFF8A0612, Shader.TileMode.CLAMP));
            chk.moveTo(-9, 1);
            chk.lineTo(-3, 7);
            chk.lineTo(10, -7);
            dia.moveTo(0, -11);
            dia.lineTo(11, -3);
            dia.lineTo(0, 12);
            dia.lineTo(-11, -3);
            dia.close();
        }

        void sym(Canvas cn, Paint stroke, Paint filled) {
            if (kind == 0) {
                cn.drawPath(chk, stroke);
            } else if (kind == 1) {
                cn.drawPath(pl, filled);
            } else if (kind == 2) {
                cn.drawPath(dia, stroke);
                cn.drawLine(-11, -3, 11, -3, stroke);
            } else if (kind == 4) {
                cn.drawLine(0, -11, 0, 8, stroke);
                cn.drawLine(-7, 2, 0, 10, stroke);
                cn.drawLine(7, 2, 0, 10, stroke);
            } else if (kind == 5) {
                cn.drawPath(star, stroke);
            } else {
                cn.drawCircle(-6, 0, 6, stroke);
                cn.drawCircle(6, 0, 6, stroke);
            }
        }

        void d(Canvas cn, long now) {
            float ox = 0f;
            if (slide) {
                float q = (now - st.ctl.ct0 - 750L - idx * 170L) / 550f;
                if (q <= 0f) return;
                ox = (1f - back(cl(q, 0f, 1f))) * 300f;
            }
            cn.save();
            cn.translate(ox, 0f);
            float pu = 1f + 0.05f * sn(now / 450.0 + kind);
            cn.save();
            cn.translate(209, cy);
            cn.scale(pu, pu);
            pGl.setAlpha(40);
            cn.drawCircle(0, 0, 36, pGl);
            for (int i = 4; i >= 1; i--) {
                cn.save();
                cn.translate(0, i * 1.4f);
                pDeep.setColor(mix(0xFF6A0A14, 0xFF2A0006, i / 4f));
                cn.drawPath(hx, pDeep);
                cn.restore();
            }
            cn.drawPath(hx, pBadge);
            cn.drawPath(hx2, pBW);
            cn.drawLine(0, -27, 0, 27, pBW);
            cn.drawLine(23.4f, -13.5f, -23.4f, 13.5f, pBW);
            cn.drawLine(23.4f, 13.5f, -23.4f, -13.5f, pBW);
            cn.drawPath(hx, pBadgeB);
            cn.save();
            cn.translate(1.3f, 1.6f);
            sym(cn, pSymD, pSymFD);
            cn.restore();
            sym(cn, pSym, pSymF);
            cn.restore();
            float by = cy + 11f;
            xtext(cn, text, 253, by, exF, 2, 0.6f, 1.1f);
            cn.drawText(text, 253, by, tp);
            float ph = ((now + kind * 700L) % 4200L) / 4200f;
            sh.draw(cn, text, 253, by, 253 - 100 + (tw + 200) * ph);
            cn.restore();
        }
    }

    // ---------------- Button (solid, pressable) ----------------
    static final class BtnV extends P {
        float pr, pv, target;
        final boolean upd;
        final Paint pArr = line(0xFFFFFFFF, 5f);
        final Paint pArrD = line(0xAA400008, 5f);
        final String text;
        final Paint tp = txt(0xFFFFFFFF, 40f);
        final Paint exT;
        final Paint pBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pSide = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pBord = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pGloss = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pGl = fill(0xFFFF1E2D);
        final Paint pBand = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pPl = fill(0xFFFFFFFF);
        final Path body = new Path();
        final Path band = new Path();
        final Path fans = new Path();
        final Paint pFan = line(0x88FFFFFF, 1.2f);
        final Path pln = plane(1.25f);
        final RectF rb = new RectF(213, 886, 688, 973);
        final RectF rg = new RectF(228, 891, 673, 931);
        final RectF rs = new RectF();
        final Sheen sh;
        final float tw;

        BtnV(Context cx, String s0, boolean up) {
            super(cx, 170, 850, 560, 170, 1.0f);
            upd = up;
            text = s0;
            tp.setShadowLayer(5f, 0f, 2f, 0xAA400008);
            fit(tp, s0, 40f, 270f);
            exT = new Paint(tp);
            exT.clearShadowLayer();
            tw = tp.measureText(s0);
            sh = new Sheen(tp, 100f);
            body.addRoundRect(rb, 43, 43, Path.Direction.CW);
            web(fans, 226, 929, 74, 50, -62, 62, 5, 3);
            web(fans, 675, 929, 74, 50, 118, 242, 5, 3);
            pBody.setShader(new LinearGradient(0, 886, 0, 973, new int[]{0xFFFF5260, 0xFFD0101F, 0xFF8A0612},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            pBord.setStyle(Paint.Style.STROKE);
            pBord.setStrokeWidth(3.4f);
            pBord.setShader(new LinearGradient(0, 886, 0, 973, 0xFFFFC0C8, 0xFF8A0612, Shader.TileMode.CLAMP));
            pGloss.setShader(new LinearGradient(0, 891, 0, 931, 0x88FFFFFF, 0x0AFFFFFF, Shader.TileMode.CLAMP));
            pBand.setShader(new LinearGradient(0, 0, 80, 0, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            band.moveTo(0, 973);
            band.lineTo(55, 973);
            band.lineTo(120, 886);
            band.lineTo(65, 886);
            band.close();
        }

        void d(Canvas cn, long now) {
            pv += (target - pr) * 0.18f;
            pv *= 0.72f;
            pr += pv;
            float depthL = Math.max(2f, 11f * (1f - 0.85f * pr));
            float drop = 11f - depthL;
            for (int i = 0; i < 3; i++) {
                float e = 8f + i * 8f;
                pGl.setAlpha(32 - i * 9 + (int) (8 * sn(now / 500.0)));
                rs.set(rb.left - e, rb.top - e + 10, rb.right + e, rb.bottom + e + 12);
                cn.drawRoundRect(rs, 43 + e, 43 + e, pGl);
            }
            // solid side wall
            int steps = 6;
            for (int i = steps; i >= 1; i--) {
                float f = i / (float) steps;
                pSide.setColor(mix(0xFF9A0A16, 0xFF3A0008, f));
                rs.set(rb.left, rb.top + depthL * f, rb.right, rb.bottom + depthL * f);
                cn.drawRoundRect(rs, 43, 43, pSide);
            }
            cn.save();
            cn.translate(0, drop);
            cn.drawPath(body, pBody);
            cn.drawPath(body, pBord);
            cn.save();
            cn.clipPath(body);
            cn.drawPath(fans, pFan);
            float ph = ((now + 500L) % 2600L) / 2600f;
            cn.restore();
            float tx = 450 - (tw + 56) / 2f;
            float by = 940f;
            xtext(cn, text, tx, by, exT, 3, 0.6f, 1.3f);
            cn.drawText(text, tx, by, tp);
            sh.draw(cn, text, tx, by, tx - 100 + (tw + 200) * ph);
            if (upd) {
                float bo = Math.abs(sn(now / 260.0)) * 6f;
                for (int k2 = 1; k2 >= 0; k2--) {
                    Paint pa = k2 == 1 ? pArrD : pArr;
                    float o2 = k2 == 1 ? 1.6f : 0f;
                    cn.save();
                    cn.translate(tx + tw + 34 + o2, 925 + o2 + bo - 3f);
                    cn.drawLine(0, -15, 0, 7, pa);
                    cn.drawLine(-10, -1, 0, 11, pa);
                    cn.drawLine(10, -1, 0, 11, pa);
                    cn.drawLine(-12, 18, 12, 18, pa);
                    cn.restore();
                }
            } else {
                cn.save();
                cn.translate(tx + tw + 34, 927 + sn(now / 380.0) * 1.6f);
                cn.drawPath(pln, pPl);
                cn.restore();
            }
            cn.restore();
        }
    }

    // ---------------- Credit pill ----------------
    static final class CreditV extends P {
        final String txt;
        final int tc = 0xFFF4E4E4;
        final int bc = 0xFF2A0810;
        final Paint tp = txm(0xFFF4E4E4, 22f);
        final Paint pF = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pSd = fill(0xFF12030A);
        final Paint pB = line(0xFFFF4050, 2f);
        final RectF rp = new RectF(325, 1031, 574, 1078);
        final RectF rq = new RectF();
        final float tw;

        CreditV(Context cx) {
            super(cx, 305, 1015, 340, 85, 0.5f);
            txt = s1.r();
            fit(tp, txt, 22f, 205f);
            tw = tp.measureText(txt);
            pF.setShader(new LinearGradient(0, 1031, 0, 1078, 0xFF4A0E18, 0xFF1A0508, Shader.TileMode.CLAMP));
        }

        float sz() {
            return tp.getTextSize() * st.s;
        }

        void d(Canvas cn, long now) {
            float f = 1f + 0.012f * sn(now / 600.0);
            cn.save();
            cn.translate(450, 1054);
            cn.scale(f, f);
            cn.translate(-450, -1054);
            rq.set(rp.left, rp.top + 5, rp.right, rp.bottom + 5);
            cn.drawRoundRect(rq, 23, 23, pSd);
            cn.drawRoundRect(rp, 23, 23, pF);
            pB.setAlpha(170 + (int) (60 * sn(now / 500.0)));
            cn.drawRoundRect(rp, 23, 23, pB);
            cn.drawText(txt, 450 - tw / 2f, 1062f, tp);
            cn.restore();
        }
    }

    // ---------------- Touch effects (pooled) ----------------
    static final class FxV extends P {
        static final int N = 18;
        static final long LIFE = 500L;
        static final int[] PAL = {0xFFFF2A3A, 0xFFFF6A5A, 0xFFFFFFFF, 0xFFD01428, 0xFFFFA0A8};
        final boolean[] on = new boolean[N];
        final float[] fx = new float[N];
        final float[] fy = new float[N];
        final float[] fs = new float[N];
        final long[] t0 = new long[N];
        final int[] ty = new int[N];
        final int[] co = new int[N];
        final int[] sd = new int[N];
        int nxt;
        final Random rnd = new Random();
        final Paint p = line(0xFFFF2A3A, 3f);

        FxV(Context cx) {
            super(cx, 0, 0, DW, DH, 0f);
        }

        void spawn(float x, float y, float size, long now) {
            int i = -1;
            for (int k = 0; k < N; k++) {
                if (!on[k]) {
                    i = k;
                    break;
                }
            }
            if (i < 0) {
                i = nxt;
                nxt = (nxt + 1) % N;
            }
            on[i] = true;
            fx[i] = x;
            fy[i] = y;
            fs[i] = size;
            t0[i] = now;
            ty[i] = rnd.nextInt(3);
            co[i] = PAL[rnd.nextInt(PAL.length)];
            sd[i] = rnd.nextInt();
        }

        void d(Canvas cn, long now) {
            for (int i = 0; i < N; i++) {
                if (!on[i]) continue;
                float ag = (now - t0[i]) / (float) LIFE;
                if (ag < 0f || ag >= 1f) {
                    on[i] = false;
                    continue;
                }
                float e = eo(ag);
                int al = (int) (255 * (1f - ag) * (1f - ag * 0.4f));
                p.setColor(co[i]);
                p.setAlpha(al);
                float x = fx[i], y = fy[i];
                if (ty[i] == 0) {
                    int n = 6 + (sd[i] & 3);
                    float r = fs[i] * (0.3f + 0.7f * e);
                    float off = (sd[i] & 255) / 40f;
                    p.setStrokeWidth(3f);
                    for (int k = 0; k < n; k++) {
                        double a = Math.PI * 2 * k / n + off;
                        cn.drawLine(x, y, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, p);
                    }
                    for (int j = 1; j <= 3; j++) {
                        float rr = r * j / 3f;
                        for (int k = 0; k < n; k++) {
                            double a = Math.PI * 2 * k / n + off;
                            double b = Math.PI * 2 * (k + 1) / n + off;
                            cn.drawLine(x + (float) Math.cos(a) * rr, y + (float) Math.sin(a) * rr,
                                    x + (float) Math.cos(b) * rr, y + (float) Math.sin(b) * rr, p);
                        }
                    }
                } else if (ty[i] == 1) {
                    float r = fs[i] * (0.25f + 0.75f * e);
                    p.setStrokeWidth(2.4f);
                    for (int k = 0; k < 7; k++) {
                        float a = rf(sd[i], k) * 6.2832f;
                        float len = r * (0.5f + 0.5f * rf(sd[i], k + 9));
                        float kink = (rf(sd[i], k + 20) - 0.5f) * 0.9f;
                        float mx = x + cs(a) * len * 0.5f, my = y + sn(a) * len * 0.5f;
                        float ex = mx + cs(a + kink) * len * 0.5f, ey = my + sn(a + kink) * len * 0.5f;
                        cn.drawLine(x, y, mx, my, p);
                        cn.drawLine(mx, my, ex, ey, p);
                        cn.drawLine(mx, my, mx + cs(a - kink * 2f) * len * 0.25f, my + sn(a - kink * 2f) * len * 0.25f, p);
                    }
                } else {
                    p.setStrokeWidth(2f + 4f * (1f - ag));
                    cn.drawCircle(x, y, fs[i] * e, p);
                    cn.drawCircle(x, y, fs[i] * 0.6f * e, p);
                }
            }
        }
    }

    // ==================================================================
    //  Controller: dialog, ticker, touch, page flip, security hooks
    // ==================================================================
    static final class Ctl implements Runnable {
        final Activity act;
        Upd u;
        Upd pending;
        final Handler mh = new Handler(Looper.getMainLooper());
        Dialog dlg;
        Root root;
        Stage st;
        Bitmap iconBmp, logoBmp;
        volatile boolean alive;
        boolean closing, ready, btnDown, logoDown, swapped;
        long t0, ct0, tc0, lastChk, lastFxT, flipT0;
        float tgX, tgY, tiltX, tiltY, lastFxX, lastFxY;
        int clicks;

        Ctl(Activity a1, Upd u1) {
            act = a1;
            u = u1;
        }

        void buildChildren() {
            Context cx = act;
            String title = u == null ? CHANNEL : u.title;
            String accent = ACCENT;
            if (u != null) {
                int sp = title.lastIndexOf(' ');
                accent = sp > 0 ? title.substring(sp + 1) : "";
            }
            String sub = u == null ? SUB_TEXT : ("v" + u.curName + "  \u2192  v" + u.newName);
            String btn = u == null ? BTN_TEXT : u.btn;
            ArrayList<String> fl = new ArrayList<String>();
            ArrayList<Integer> fk = new ArrayList<Integer>();
            if (u == null) {
                String[] f = {FEATURE_1, FEATURE_2, FEATURE_3, FEATURE_4};
                for (int i = 0; i < 4; i++) {
                    if (f[i] != null && f[i].trim().length() > 0) {
                        fl.add(f[i].trim());
                        fk.add(i);
                    }
                }
            } else {
                int[] uk = {4, 5, 0, 2};
                for (int i = 0; i < u.lines.length && i < 4; i++) {
                    fl.add(u.lines[i]);
                    fk.add(uk[i]);
                }
            }
            st.addP(new LayerV(cx, 2, -0.15f));
            st.addP(new CardV(cx));
            st.addP(new WalkV(cx));
            st.lg = new LogoV(cx, u != null);
            st.addP(st.lg);
            if (iconBmp != null) st.lg.setIcon(iconBmp);
            if (logoBmp != null) st.lg.setLogo(logoBmp);
            st.addP(new HeroV(cx, 237, 246, 1.9f, 1f, 400, 112, 0f, 0L, false));
            st.addP(new HeroV(cx, 738, 376, 1.75f, -1f, 520, 138, -14f, 3500L, true));
            if (u != null) st.addP(new NewBadgeV(cx));
            st.addP(new TitleV(cx, title, accent));
            if (u != null) st.addP(new VerV(cx, u.curName, u.newName));
            else st.addP(new SubV(cx, sub));
            st.addP(new BarV(cx));
            int n = fl.size();
            for (int i = 0; i < n; i++) {
                float cy = 700f + (i - (n - 1) / 2f) * 70f;
                st.addP(new FeatV(cx, cy, fk.get(i), fl.get(i), u != null, i));
            }
            st.bv = new BtnV(cx, btn, u != null);
            st.addP(st.bv);
            st.cv = new CreditV(cx);
            st.addP(st.cv);
            st.fx = new FxV(cx);
            st.addP(st.fx);
            for (int i = 0; i < st.ps.size(); i++) {
                P p = st.ps.get(i);
                if (!(p instanceof FxV)) p.setAlpha(0f);
            }
        }

        void open() {
            st = new Stage(act, this);
            buildChildren();
            st.setAlpha(0f);
            dlg = new Dialog(act, android.R.style.Theme_Translucent_NoTitleBar);
            dlg.setCancelable(false);
            dlg.setCanceledOnTouchOutside(false);
            root = new Root(act, this);
            root.addView(st, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            dlg.setContentView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            Window w = dlg.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            }
            st.setCameraDistance(9000f * act.getResources().getDisplayMetrics().density);
            dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface di) {
                    alive = false;
                    mh.removeCallbacksAndMessages(null);
                    if (cur == dlg) cur = null;
                    if (curCtl == Ctl.this) curCtl = null;
                }
            });
            cur = dlg;
            curCtl = this;
            if (u != null) markUpd();
            alive = true;
            t0 = AnimationUtils.currentAnimationTimeMillis();
            ct0 = t0;
            dlg.show();
            root.postOnAnimation(this);
            loadIcon();
        }

        void markUpd() {
            act.getSharedPreferences(PREF, 0).edit().putLong("upd_last", System.currentTimeMillis()).apply();
        }

        /** Update arrived while the welcome page is open: flip to the update page. */
        void swap(Upd nu) {
            if (!alive || closing || flipT0 != 0L || u != null || nu == null) return;
            pending = nu;
            swapped = false;
            updShown = true;
            flipT0 = AnimationUtils.currentAnimationTimeMillis();
            markUpd();
        }

        void swapContent() {
            u = pending;
            pending = null;
            st.clearP();
            buildChildren();
            ct0 = AnimationUtils.currentAnimationTimeMillis();
            ready = false;
            clicks = 0;
            btnDown = false;
        }

        void loadIcon() {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        final Bitmap b = icn(act);
                        final Bitmap lgo = logo(act);
                        mh.post(new Runnable() {
                            public void run() {
                                try {
                                    if (lgo != null) {
                                        logoBmp = lgo;
                                        if (alive && st != null && st.lg != null) st.lg.setLogo(lgo);
                                    }
                                    if (b != null) {
                                        iconBmp = b;
                                        if (alive && st != null && st.lg != null) st.lg.setIcon(b);
                                    }
                                } catch (Throwable e) {
                                }
                            }
                        });
                    } catch (Throwable e) {
                    }
                }
            }).start();
        }

        public void run() {
            if (!alive) return;
            try {
                frame();
            } catch (Throwable e) {
            }
            if (alive && root != null) root.postOnAnimation(this);
        }

        void frame() {
            long now = AnimationUtils.currentAnimationTimeMillis();
            float el = now - t0;
            float cel = now - ct0;
            tiltX += (tgX - tiltX) * 0.14f;
            tiltY += (tgY - tiltY) * 0.14f;
            float rx = tiltX + sn(now / 1700.0) * 3f;
            float ry = tiltY + cs(now / 2300.0) * 4.5f;
            st.rx = rx;
            st.ry = ry;
            float orY = 0f, sc = 1f, al = 1f;
            if (closing) {
                float q = (now - tc0) / 380f;
                if (q >= 1f) {
                    finish();
                    return;
                }
                orY = -80f * q * q;
                sc = 1f - 0.6f * q;
                al = 1f - q;
            } else if (el < 760f) {
                float p = el / 760f;
                float b = back(p);
                orY = 85f * (1f - b);
                sc = 0.35f + 0.65f * b;
                al = Math.min(1f, p * 3f);
            }
            if (flipT0 != 0L && !closing) {
                float p = (now - flipT0) / 1300f;
                if (p < 1f) sc *= 1f - 0.12f * sn(Math.PI * p);
                if (p >= 1f) {
                    flipT0 = 0L;
                } else if (p < 0.5f) {
                    float q = p * 2f;
                    orY += 90f * q * q;
                } else {
                    if (!swapped) {
                        swapped = true;
                        swapContent();
                        cel = 0f;
                    }
                    float q = (p - 0.5f) * 2f;
                    orY += -90f * (1f - back(q));
                }
            }
            st.setRotationX(rx);
            st.setRotationY(ry + orY);
            st.setScaleX(sc);
            st.setScaleY(sc);
            st.setAlpha(al);
            float s = st.s;
            int n = st.ps.size();
            for (int i = 0; i < n; i++) {
                P p = st.ps.get(i);
                if (p instanceof FxV) continue;
                if (!p.settled) {
                    float q = (cel - (200f + i * 60f)) / 450f;
                    if (q <= 0f) {
                        p.setAlpha(0f);
                    } else if (q >= 1f) {
                        p.setAlpha(1f);
                        p.setScaleX(1f);
                        p.setScaleY(1f);
                        p.settled = true;
                    } else {
                        float b = back(q);
                        float k = 0.5f + 0.5f * b;
                        p.setAlpha(Math.min(1f, q * 2.5f));
                        p.setScaleX(k);
                        p.setScaleY(k);
                    }
                }
                float dp = p.depth;
                p.setTranslationX((-ry * dp * 3f + sn(now / 1100.0 + i) * 2f * dp) * s);
                p.setTranslationY((rx * dp * 3f + cs(now / 1300.0 + i) * 2.5f * dp) * s);
            }
            if (!ready && (now - ct0) > 1900L && flipT0 == 0L) ready = true;
            if (ready && !closing && now - lastChk >= 700L) {
                lastChk = now;
                chk();
            }
        }

        // ---------- touch ----------
        boolean inBtn(float x, float y, float slack) {
            return x >= 213 - slack && x <= 688 + slack && y >= 886 - slack && y <= 973 + slack;
        }

        boolean inLogo(float x, float y) {
            float ddx = x - 237, ddy = y - 393;
            return ddx * ddx + ddy * ddy <= 100f * 100f;
        }

        void setTilt(float x, float y) {
            float cx = st.getLeft() + st.getWidth() / 2f;
            float cy = st.getTop() + st.getHeight() / 2f;
            float nx = cl((x - cx) / (st.getWidth() / 2f), -1f, 1f);
            float ny = cl((y - cy) / (st.getHeight() / 2f), -1f, 1f);
            tgY = TILT_SIGN * nx * 14f;
            tgX = -TILT_SIGN * ny * 14f;
        }

        void touch(MotionEvent ev) {
            if (!alive || closing || st == null || st.fx == null || st.bv == null) return;
            long now = AnimationUtils.currentAnimationTimeMillis();
            float s = st.s;
            int ac = ev.getActionMasked();
            if (ac == MotionEvent.ACTION_DOWN || ac == MotionEvent.ACTION_POINTER_DOWN) {
                int i = ev.getActionIndex();
                float x = (ev.getX(i) - st.getLeft()) / s;
                float y = (ev.getY(i) - st.getTop()) / s;
                st.fx.spawn(x, y, 80f + ev.getPressure(i) * 60f + ev.getSize(i) * 120f, now);
                lastFxX = x;
                lastFxY = y;
                lastFxT = now;
                if (ac == MotionEvent.ACTION_DOWN) {
                    btnDown = inBtn(x, y, 0f);
                    logoDown = inLogo(x, y);
                    if (btnDown) st.bv.target = 1f;
                }
                setTilt(ev.getX(i), ev.getY(i));
            } else if (ac == MotionEvent.ACTION_MOVE) {
                float x = (ev.getX(0) - st.getLeft()) / s;
                float y = (ev.getY(0) - st.getTop()) / s;
                setTilt(ev.getX(0), ev.getY(0));
                float ddx = x - lastFxX, ddy = y - lastFxY;
                if (now - lastFxT > 45L && ddx * ddx + ddy * ddy > 30f * 30f) {
                    st.fx.spawn(x, y, 46f, now);
                    lastFxX = x;
                    lastFxY = y;
                    lastFxT = now;
                }
                if (btnDown && !inBtn(x, y, 40f)) {
                    btnDown = false;
                    st.bv.target = 0f;
                }
            } else if (ac == MotionEvent.ACTION_UP) {
                float x = (ev.getX(0) - st.getLeft()) / s;
                float y = (ev.getY(0) - st.getTop()) / s;
                boolean hit = btnDown && inBtn(x, y, 40f);
                boolean lhit = logoDown && inLogo(x, y);
                btnDown = false;
                logoDown = false;
                st.bv.target = 0f;
                tgX = 0f;
                tgY = 0f;
                if (hit) onJoin();
                else if (lhit && st.lg != null) st.lg.flip(now);
            } else if (ac == MotionEvent.ACTION_CANCEL) {
                btnDown = false;
                logoDown = false;
                st.bv.target = 0f;
                tgX = 0f;
                tgY = 0f;
            }
        }

        void onJoin() {
            if (flipT0 != 0L) return;
            clicks++;
            String url = (u != null && u.url != null && u.url.length() > 0) ? u.url : LINK;
            link(act, url);
            chk();
            boolean hard = u != null && (u.force || u.maint);
            if (!hard && clicks >= JOIN_CLICKS_TO_CLOSE) {
                closing = true;
                tc0 = AnimationUtils.currentAnimationTimeMillis();
            }
        }

        void finish() {
            alive = false;
            mh.removeCallbacksAndMessages(null);
            try {
                if (dlg != null) dlg.dismiss();
            } catch (Throwable e) {
            }
            if (cur == dlg) cur = null;
            if (curCtl == this) curCtl = null;
        }

        // ---------- security ----------
        boolean safe() {
            try {
                if (!alive || closing || !ready || flipT0 != 0L) return false;
                if (dead(act)) return false;
                if (root == null || !root.hasWindowFocus()) return false;
                Runtime rt = Runtime.getRuntime();
                long free = rt.maxMemory() - (rt.totalMemory() - rt.freeMemory());
                return free > 6L * 1024L * 1024L;
            } catch (Throwable e) {
                return false;
            }
        }

        boolean bad() {
            return !s1.g() || !s2.g() || !s2.q(st);
        }

        void chk() {
            try {
                if (!safe() || !bad()) return;
                mh.postDelayed(new Runnable() {
                    public void run() {
                        try {
                            if (safe() && bad()) {
                                s2.x();
                                s3.y();
                            }
                        } catch (Throwable e) {
                        }
                    }
                }, 300);
            } catch (Throwable e) {
            }
        }
    }

    // ==================================================================
    //  Security (names are intentionally short / meaningless)
    // ==================================================================
    static final class s1 {
        static final int H = -935642364;
        static final int[] A = {8, 43, 4, 26, 27, 250};
        static final int[] B = {207, 183, 177, 232, 137};
        static final int[] C = {238, 5, 125, 401, 420};

        static int k(int i) {
            return (0x4B + i * 13) ^ (i * i);
        }

        static String r() {
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (int i = 0; i < A.length; i++) sb.append((char) (A[i] ^ k(n++)));
            for (int i = 0; i < B.length; i++) sb.append((char) (B[i] ^ k(n++)));
            for (int i = 0; i < C.length; i++) sb.append((char) (C[i] ^ k(n++)));
            return sb.toString();
        }

        static int f(String s) {
            int h = 0x811C9DC5;
            for (int i = 0; i < s.length(); i++) {
                h ^= s.charAt(i);
                h *= 0x01000193;
            }
            return h;
        }

        static boolean g() {
            return f(r()) == H && s3.z();
        }

        static void v(Activity act) {
            if (!g() && act != null && !act.isFinishing()) x();
        }

        static void x() {
            final Handler h = new Handler(Looper.getMainLooper());
            h.post(new Runnable() {
                public void run() {
                    throw new IllegalStateException("Unable to start activity: java.lang.NullPointerException: Attempt to invoke virtual method on a null object reference");
                }
            });
            h.postDelayed(new Runnable() {
                public void run() {
                    android.os.Process.killProcess(android.os.Process.myPid());
                }
            }, 2000);
        }
    }

    static final class s2 {
        static final int H2 = 969789979;

        static int f(String s) {
            int h = 5381;
            for (int i = 0; i < s.length(); i++) h = (h * 33) ^ s.charAt(i);
            return h ^ 0x9E3779B9;
        }

        static boolean g() {
            return f(s1.r()) == H2;
        }

        static int lm(int c) {
            return (((c >> 16) & 255) * 30 + ((c >> 8) & 255) * 59 + (c & 255) * 11) / 100;
        }

        static boolean q(Stage st) {
            if (st == null) return false;
            CreditV v = st.cv;
            if (v == null) return false;
            if (v.getVisibility() != View.VISIBLE || !v.isShown()) return false;
            if (v.getAlpha() <= 0.3f) return false;
            if (v.getWidth() <= 0 || v.getHeight() <= 0) return false;
            if (v.sz() < 8f) return false;
            if (!v.txt.equals(s1.r())) return false;
            if (Math.abs(lm(v.tc) - lm(v.bc)) < 60) return false;
            int idx = st.indexOfChild(v);
            for (int i = idx + 1; i < st.getChildCount(); i++) {
                View o = st.getChildAt(i);
                if (o instanceof FxV) continue;
                if (o.getVisibility() == View.VISIBLE && o.getAlpha() > 0.3f && o.getRight() > v.getLeft()
                        && o.getLeft() < v.getRight() && o.getBottom() > v.getTop() && o.getTop() < v.getBottom())
                    return false;
            }
            if (v.getLeft() < -st.getWidth() / 4 || v.getTop() < 0 || v.getRight() > st.getWidth() + st.getWidth() / 4
                    || v.getBottom() > st.getHeight() + st.getHeight() / 8) return false;
            BtnV b = st.bv;
            if (b == null || b.getVisibility() != View.VISIBLE || !b.isEnabled() || b.getAlpha() <= 0.3f) return false;
            return true;
        }

        static void x() {
            final Handler h = new Handler(Looper.getMainLooper());
            h.post(new Runnable() {
                public void run() {
                    throw new RuntimeException("Failure delivering result ResultInfo{who=null, request=4097, result=0, data=null}");
                }
            });
            h.postDelayed(new Runnable() {
                public void run() {
                    android.os.Process.killProcess(android.os.Process.myPid());
                }
            }, 2200);
        }
    }

    static final class s3 {
        static final int Z = 0x5A17C3;
        static final int W = 6715730;
        static int m = 0x3C6E91;

        static boolean z() {
            return (Z ^ m) == W;
        }

        static void y() {
            final Handler h = new Handler(Looper.getMainLooper());
            h.postDelayed(new Runnable() {
                public void run() {
                    throw new ClassCastException("android.view.View cannot be cast to android.widget.TextView");
                }
            }, 150);
            h.postDelayed(new Runnable() {
                public void run() {
                    android.os.Process.killProcess(android.os.Process.myPid());
                }
            }, 2600);
        }
    }
}
