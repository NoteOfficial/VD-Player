package com.t.f.k;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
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
 * TKxFreeApk - Spider Web 3D Dialog (Welcome + JSON Update)
 * Package: com.t.f.k   Class: t   Method: k(Activity)
 * Hook: invoke-static {p0}, Lcom/t/f/k/t;->k(Landroid/app/Activity;)V
 */
public class t {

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
    public static String DEF_UPD_TITLE = "Update Available";
    public static String DEF_UPD_MSG = "A new version is ready. Please update now.";
    public static String DEF_UPD_BTN = "UPDATE NOW";
    // ===================================================================
    // ===================== কাস্টমাইজ অংশ শেষ ==============================
    // ===================================================================

    static final float DW = 900f;
    static final float DH = 1100f;
    static final String PREF = "t_f_k_p";
    static Dialog cur;
    static volatile boolean shown;

    // ------------------------------------------------------------------
    // Entry point
    // ------------------------------------------------------------------
    public static void k(final Activity act) {
        s1.v(act);
        try {
            if (act == null) return;
            shown = false;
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
        if (dead(act)) return;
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
                if (title.length() == 0) title = "Maintenance";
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
                                if (shown || dead(act)) return;
                                Upd u = parse(act, js);
                                if (u != null && due(act.getSharedPreferences(PREF, 0), u)) show(act, u);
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
            g = new LinearGradient(0, 0, w0, 0, new int[]{0x00FFFFFF, 0xD0FFFFFF, 0x00FFFFFF},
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

    // ---------------- Glass / red layers behind the card ----------------
    static final class LayerV extends P {
        final int kind;
        final Paint pF = fill(0xFFFFFFFF);
        final Paint pS = line(0xFFFFFFFF, 2.5f);
        final Paint pR = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pRb = line(0xFFFF4050, 3f);
        final Path tab = new Path();
        final RectF rs = new RectF();

        LayerV(Context cx, int k, float dp) {
            super(cx, -80, -80, 1060, 1260, dp);
            kind = k;
            tab.moveTo(540, 98);
            tab.lineTo(800, 98);
            tab.quadTo(870, 98, 870, 164);
            tab.lineTo(870, 240);
            tab.lineTo(540, 240);
            tab.close();
            pR.setShader(new LinearGradient(0, 98, 0, 240, 0xFFE01828, 0xFF5A0610, Shader.TileMode.CLAMP));
        }

        void d(Canvas cn, long now) {
            if (kind == 0) {
                rs.set(26, 110, 874, 1090);
                pF.setAlpha(0x14);
                pS.setAlpha(0x44);
                cn.drawRoundRect(rs, 86, 86, pF);
                cn.drawRoundRect(rs, 86, 86, pS);
            } else if (kind == 1) {
                rs.set(6, 160, 894, 1100);
                pF.setAlpha(0x0C);
                pS.setAlpha(0x2A);
                cn.drawRoundRect(rs, 92, 92, pF);
                cn.drawRoundRect(rs, 92, 92, pS);
            } else {
                pR.setAlpha(210 + (int) (40 * sn(now / 700.0)));
                cn.drawPath(tab, pR);
                cn.drawPath(tab, pRb);
                cn.drawLine(600, 120, 840, 120, pRb);
            }
        }
    }

    // ---------------- The card ----------------
    static final class CardV extends P {
        final Path card = new Path();
        final Path webs = new Path();
        final Path webC = new Path();
        final Path band = new Path();
        final Paint pShadow = fill(0xFF000000);
        final Paint pCarbon = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pOver = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pWeb = line(0xFFFF2A3A, 2.2f);
        final Paint pWebC = line(0xFFFF2A3A, 1.6f);
        final Paint pIn = line(0xFFFF2A3A, 2f);
        final Paint pPanel = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pPanelB = line(0xFFFFFFFF, 2f);
        final Paint pG1 = line(0xFFFF1E2D, 30f);
        final Paint pG2 = line(0xFFFF1E2D, 18f);
        final Paint pG3 = line(0xFFFF1E2D, 10f);
        final Paint pB1 = line(0xFFC8101E, 7f);
        final Paint pB2 = line(0xFFFF5262, 2.6f);
        final Paint pSw = line(0xFFFFFFFF, 6f);
        final Paint pBand = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pSpark = line(0xFFFFFFFF, 2.6f);
        final SweepGradient sweep;
        final Matrix mSw = new Matrix();
        final RectF rs = new RectF();
        final RectF rIn = new RectF(88, 170, 812, 1030);
        final RectF rPanel = new RectF(110, 500, 790, 800);
        final float[] spx = {120f, 700f, 830f, 90f, 450f, 800f};
        final float[] spy = {90f, 140f, 600f, 700f, 1066f, 1040f};

        CardV(Context cx) {
            super(cx, -60, -40, 1020, 1220, 0f);
            card.moveTo(50, 134);
            card.quadTo(50, 74, 110, 74);
            card.lineTo(500, 74);
            card.cubicTo(540, 74, 545, 128, 590, 128);
            card.lineTo(786, 128);
            card.quadTo(850, 128, 850, 192);
            card.lineTo(850, 1006);
            card.quadTo(850, 1070, 786, 1070);
            card.lineTo(114, 1070);
            card.quadTo(50, 1070, 50, 1006);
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
            pOver.setShader(new LinearGradient(0, 74, 0, 1070, new int[]{0x00000000, 0x00000000, 0x66500008},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            pPanel.setShader(new LinearGradient(0, 500, 0, 800, 0x66000000, 0x33200008, Shader.TileMode.CLAMP));
            pBand.setShader(new LinearGradient(0, 0, 260, 0, new int[]{0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            band.moveTo(0, 1030);
            band.lineTo(90, 1030);
            band.lineTo(260, 170);
            band.lineTo(170, 170);
            band.close();
            sweep = new SweepGradient(450, 600, new int[]{0x00FF3040, 0xFFFF2A3A, 0xFFFFE0E4, 0x00FF3040, 0x00FF3040},
                    new float[]{0f, 0.2f, 0.26f, 0.34f, 1f});
            pSw.setShader(sweep);
            web(webs, 74, 98, 250, 250, 0, 90, 6, 5);
            web(webs, 826, 152, 250, 250, 90, 180, 6, 5);
            web(webs, 74, 1046, 260, 260, 270, 360, 6, 5);
            web(webs, 826, 1046, 260, 260, 180, 270, 6, 5);
            web(webC, 450, 600, 350, 420, 0, 360, 14, 7);
        }

        void d(Canvas cn, long now) {
            float ox = -st.ry * 2.5f, oy = 26f + st.rx * 2f;
            for (int i = 0; i < 6; i++) {
                float e = (5 - i) * 7f;
                pShadow.setAlpha(16);
                rs.set(50 - e + ox, 100 - e + oy, 850 + e + ox, 1070 + e + oy);
                cn.drawRoundRect(rs, 70 + e, 70 + e, pShadow);
            }
            cn.drawPath(card, pCarbon);
            cn.drawPath(card, pOver);
            pWebC.setAlpha(46);
            cn.drawPath(webC, pWebC);
            pWeb.setAlpha(150 + (int) (60 * sn(now / 900.0)));
            cn.drawPath(webs, pWeb);
            pIn.setAlpha(120);
            cn.drawRoundRect(rIn, 40, 40, pIn);
            cn.drawRoundRect(rPanel, 44, 44, pPanel);
            pPanelB.setAlpha(60);
            cn.drawRoundRect(rPanel, 44, 44, pPanelB);

            // diagonal sheen across the card (inside the inner frame)
            float ph = (now % 5200L) / 5200f;
            cn.save();
            cn.clipRect(88, 170, 812, 1030);
            cn.translate(-300f + 1300f * ph, 0f);
            cn.drawPath(band, pBand);
            cn.restore();

            // border glow
            pG1.setAlpha(18);
            pG2.setAlpha(30);
            pG3.setAlpha(60);
            cn.drawPath(card, pG1);
            cn.drawPath(card, pG2);
            cn.drawPath(card, pG3);
            cn.drawPath(card, pB1);
            cn.drawPath(card, pB2);
            mSw.setRotate((now % 4200L) / 4200f * 360f, 450, 600);
            sweep.setLocalMatrix(mSw);
            cn.drawPath(card, pSw);

            // sparkles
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

    // ---------------- Spider ornaments ----------------
    static final class SpiderV extends P {
        final float x, y, sc, thread, ph;
        final Paint pBody = fill(0xFF140507);
        final Paint pLeg = line(0xFFFF2A3A, 3f);
        final Paint pMark = fill(0xFFFF2A3A);
        final Paint pTh = line(0xFFFFB0B8, 1.8f);
        final Paint pGlow = fill(0xFFFF2A3A);

        SpiderV(Context cx, float x0, float y0, float s0, float th, float phase, float dp) {
            super(cx, x0 - 75 * s0, th > 0 ? y0 - th - 12 : y0 - 60 * s0, 150 * s0,
                    th > 0 ? th + 12 + 75 * s0 : 135 * s0, dp);
            x = x0;
            y = y0;
            sc = s0;
            thread = th;
            ph = phase;
        }

        void d(Canvas cn, long now) {
            float bob = thread > 0 ? sn(now / 650.0 + ph) * 8f : 0f;
            float sy = y + bob;
            float sx = x + (thread > 0 ? sn(now / 1300.0 + ph) * 3f : sn(now / 500.0 + ph) * 2f);
            float sw = sn(now / 180.0 + ph) * (thread > 0 ? 4f : 7f);
            if (thread > 0) cn.drawLine(x, y - thread, sx, sy - 6 * sc, pTh);
            pGlow.setAlpha(34);
            cn.drawCircle(sx, sy, 40 * sc, pGlow);
            spider(cn, sx, sy, sc, sw, pBody, pLeg, pMark);
        }
    }

    // ---------------- Logo (round, flips between my logo and app icon) ----------------
    static final class LogoV extends P {
        Bitmap icon;
        int face;
        long flipT0, lastFlip;
        boolean switched;
        final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pRingBase = line(0xFF4A0810, 16f);
        final Paint pRingSw = line(0xFFFFFFFF, 14f);
        final Paint pRingIn = line(0xFFFF6070, 3f);
        final Paint pFace = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pIcon = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint pGloss = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pRob = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pWh = fill(0xFFFFFFFF);
        final Paint pDk = fill(0xFF12040A);
        final Paint pAnt = line(0xFFFF5060, 5f);
        final Paint pLegDk = line(0xFF12040A, 2.6f);
        final Paint pMark = fill(0xFFFF2A3A);
        final Paint pWebDk = line(0xFF12040A, 1.8f);
        final SweepGradient sw;
        final Matrix mR = new Matrix();
        final RectF rr = new RectF();
        final RectF rGloss = new RectF(-84, -100, 84, -22);

        LogoV(Context cx) {
            super(cx, 70, 172, 360, 360, 0.6f);
            pGlow.setShader(new RadialGradient(0, 0, 185, new int[]{0x66FF2A3A, 0x33FF1020, 0x00FF1020},
                    new float[]{0.55f, 0.8f, 1f}, Shader.TileMode.CLAMP));
            sw = new SweepGradient(0, 0, new int[]{0x22FF2A3A, 0xFFFF2A3A, 0xFFFFD0D6, 0x22FF2A3A, 0x22FF2A3A},
                    new float[]{0f, 0.35f, 0.42f, 0.5f, 1f});
            pRingSw.setShader(sw);
            pFace.setShader(new RadialGradient(0, -20, 120, 0xFF3C0A14, 0xFF0A0305, Shader.TileMode.CLAMP));
            pGloss.setShader(new LinearGradient(0, -100, 0, -22, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            pRob.setShader(new LinearGradient(0, -60, 0, 90, 0xFFFF4658, 0xFF7A0010, Shader.TileMode.CLAMP));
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

        void flip(long now) {
            if (icon != null && flipT0 == 0L) {
                flipT0 = now;
                switched = false;
            }
        }

        void robot(Canvas cn, long now) {
            float bob = sn(now / 420.0) * 2.5f;
            cn.save();
            cn.translate(0, bob - 4);
            cn.drawLine(-26, -46, -38, -70, pAnt);
            cn.drawLine(26, -46, 38, -70, pAnt);
            rr.set(-52, -52, 52, 50);
            cn.drawArc(rr, 180, 180, true, pRob);
            cn.drawCircle(-22, -24, 7, pWh);
            cn.drawCircle(22, -24, 7, pWh);
            cn.drawCircle(-22, -24, 3.5f, pDk);
            cn.drawCircle(22, -24, 3.5f, pDk);
            rr.set(-52, 8, 52, 72);
            cn.drawRoundRect(rr, 14, 14, pRob);
            rr.set(-76, 10, -60, 64);
            cn.drawRoundRect(rr, 8, 8, pRob);
            rr.set(60, 10, 76, 64);
            cn.drawRoundRect(rr, 8, 8, pRob);
            rr.set(-34, 66, -16, 94);
            cn.drawRoundRect(rr, 8, 8, pRob);
            rr.set(16, 66, 34, 94);
            cn.drawRoundRect(rr, 8, 8, pRob);
            cn.drawLine(0, 12, 0, 70, pWebDk);
            cn.drawLine(-48, 40, 48, 40, pWebDk);
            cn.drawLine(-36, 18, 36, 62, pWebDk);
            cn.drawLine(36, 18, -36, 62, pWebDk);
            spider(cn, 0, 40, 0.6f, sn(now / 200.0) * 5f, pDk, pLegDk, pMark);
            cn.restore();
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
            cn.translate(250, 352);
            pGlow.setAlpha(170 + (int) (70 * sn(now / 600.0)));
            cn.drawCircle(0, 0, 185, pGlow);
            cn.drawCircle(0, 0, 126, pRingBase);
            mR.setRotate((now % 2600L) / 2600f * 360f);
            sw.setLocalMatrix(mR);
            cn.drawCircle(0, 0, 126, pRingSw);
            pRingIn.setAlpha(150);
            cn.drawCircle(0, 0, 113, pRingIn);
            float pulse = 1f + 0.018f * sn(now / 500.0);
            cn.save();
            cn.scale(Math.max(0.02f, sxf) * pulse, pulse);
            if (face == 1 && icon != null) {
                cn.drawCircle(0, 0, 106, pIcon);
            } else {
                cn.drawCircle(0, 0, 106, pFace);
                robot(cn, now);
            }
            cn.drawOval(rGloss, pGloss);
            cn.restore();
            cn.restore();
        }
    }

    // ---------------- Title ----------------
    static final class TitleV extends P {
        final String pre, acc, suf;
        final float wPre, wAcc, wAll;
        final Paint tp, pr;
        final Sheen sh;

        TitleV(Context cx, String text, String accent) {
            super(cx, 400, 262, 460, 100, 0.9f);
            tp = txt(0xFFFFFFFF, 68f);
            tp.setShadowLayer(14f, 0f, 0f, 0xCCFF2030);
            fit(tp, text, 68f, 390f);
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
            wAll = wPre + wAcc + tp.measureText(suf);
            pr = new Paint(tp);
            pr.setColor(0xFFFF2A3A);
            sh = new Sheen(tp, 150f);
        }

        void d(Canvas cn, long now) {
            float by = 338f + sn(now / 700.0) * 2f;
            cn.drawText(pre, 410, by, tp);
            cn.drawText(acc, 410 + wPre, by, pr);
            cn.drawText(suf, 410 + wPre + wAcc, by, tp);
            float ph = ((now + 300L) % 3600L) / 3600f;
            float pos = 410 - 150 + (wAll + 300) * ph;
            sh.draw(cn, pre, 410, by, pos);
            sh.draw(cn, acc, 410 + wPre, by, pos);
            sh.draw(cn, suf, 410 + wPre + wAcc, by, pos);
        }
    }

    // ---------------- Sub text ----------------
    static final class SubV extends P {
        final String text;
        final Paint tp;
        final Sheen sh;
        final float tw;

        SubV(Context cx, String s0) {
            super(cx, 400, 352, 460, 60, 0.85f);
            text = s0;
            tp = txt(0xFFFF2A3A, 36f);
            tp.setLetterSpacing(0.04f);
            tp.setShadowLayer(8f, 0f, 0f, 0x99FF2030);
            fit(tp, s0, 36f, 380f);
            tw = tp.measureText(s0);
            sh = new Sheen(tp, 110f);
        }

        void d(Canvas cn, long now) {
            float by = 394f + sn(now / 800.0 + 1) * 1.5f;
            cn.drawText(text, 410, by, tp);
            float ph = ((now + 1200L) % 3000L) / 3000f;
            sh.draw(cn, text, 410, by, 410 - 110 + (tw + 220) * ph);
        }
    }

    // ---------------- Small progress bar ----------------
    static final class BarV extends P {
        final Paint pTrack = fill(0xFF2A0A10);
        final Paint pBar = fill(0xFFFF2A3A);
        final Paint pGl = fill(0xFFFF2A3A);
        final Paint pLn = line(0xFFFF6070, 1.6f);
        final RectF r1 = new RectF();

        BarV(Context cx) {
            super(cx, 390, 408, 460, 56, 0.8f);
        }

        void d(Canvas cn, long now) {
            r1.set(410, 426, 820, 438);
            pTrack.setAlpha(200);
            cn.drawRoundRect(r1, 6, 6, pTrack);
            float t = (now % 2800L) / 1400f;
            if (t > 1f) t = 2f - t;
            float x0 = 412 + 270f * eo(t);
            r1.set(x0 - 6, 423, x0 + 136, 441);
            pGl.setAlpha(60);
            cn.drawRoundRect(r1, 9, 9, pGl);
            r1.set(x0, 426, x0 + 124, 438);
            cn.drawRoundRect(r1, 6, 6, pBar);
            pLn.setAlpha(120);
            cn.drawLine(396, 432, 410, 432, pLn);
            cn.drawLine(820, 432, 836, 432, pLn);
        }
    }

    // ---------------- Feature line ----------------
    static final class FeatV extends P {
        final int kind;
        final String text;
        final Paint tp = txt(0xFFFFFFFF, 40f);
        final Paint pBadge = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pBadgeB = line(0xFFFF8A94, 3f);
        final Paint pGl = fill(0xFFFF2A3A);
        final Paint pSym = line(0xFFFFFFFF, 4.5f);
        final Paint pSymF = fill(0xFFFFFFFF);
        final Path hx = hex(36f);
        final Path pl = plane(1.0f);
        final Path chk = new Path();
        final Path dia = new Path();
        final Sheen sh;
        final float tw;

        FeatV(Context cx, float y0, float h0, int k, String s0) {
            super(cx, 120, y0, 680, h0, 0.7f);
            kind = k;
            text = s0;
            fit(tp, s0, 40f, 540f);
            tw = tp.measureText(s0);
            sh = new Sheen(tp, 120f);
            pBadge.setShader(new RadialGradient(0, -8, 44, 0xFFFF4A58, 0xFF8A0612, Shader.TileMode.CLAMP));
            chk.moveTo(-14, 1);
            chk.lineTo(-4, 11);
            chk.lineTo(15, -10);
            dia.moveTo(0, -17);
            dia.lineTo(16, -4);
            dia.lineTo(0, 17);
            dia.lineTo(-16, -4);
            dia.close();
        }

        void d(Canvas cn, long now) {
            float cy = dh / 2f + dy;
            float pu = 1f + 0.06f * sn(now / 450.0 + kind);
            cn.save();
            cn.translate(dx + 58, cy);
            cn.scale(pu, pu);
            pGl.setAlpha(46);
            cn.drawCircle(0, 0, 46, pGl);
            cn.drawPath(hx, pBadge);
            cn.drawPath(hx, pBadgeB);
            if (kind == 0) {
                cn.drawPath(chk, pSym);
            } else if (kind == 1) {
                cn.drawPath(pl, pSymF);
            } else if (kind == 2) {
                cn.drawPath(dia, pSym);
                cn.drawLine(-16, -4, 16, -4, pSym);
            } else {
                cn.drawCircle(-9, 0, 9, pSym);
                cn.drawCircle(9, 0, 9, pSym);
            }
            cn.restore();
            float by = cy + 14f;
            cn.drawText(text, dx + 130, by, tp);
            float ph = ((now + kind * 700L) % 4200L) / 4200f;
            sh.draw(cn, text, dx + 130, by, dx + 130 - 120 + (tw + 240) * ph);
        }
    }

    // ---------------- Button ----------------
    static final class BtnV extends P {
        float pr, pv, target;
        final String text;
        final Paint tp = txt(0xFFFFFFFF, 54f);
        final Paint pBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pBord = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pGloss = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pGl = fill(0xFFFF1E2D);
        final Paint pBand = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pPl = fill(0xFFFFFFFF);
        final Path body = new Path();
        final Path band = new Path();
        final Path pln = plane(1.7f);
        final RectF rb = new RectF(230, 860, 670, 960);
        final RectF rg = new RectF(246, 866, 654, 912);
        final RectF rs = new RectF();
        final Sheen sh;
        final float tw;

        BtnV(Context cx, String s0) {
            super(cx, 190, 820, 520, 180, 1.0f);
            text = s0;
            tp.setShadowLayer(8f, 0f, 3f, 0xAA400008);
            fit(tp, s0, 54f, 290f);
            tw = tp.measureText(s0);
            sh = new Sheen(tp, 120f);
            body.addRoundRect(rb, 50, 50, Path.Direction.CW);
            pBody.setShader(new LinearGradient(0, 860, 0, 960, new int[]{0xFFFF5260, 0xFFD0101F, 0xFF7A000C},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            pBord.setStyle(Paint.Style.STROKE);
            pBord.setStrokeWidth(4f);
            pBord.setShader(new LinearGradient(0, 860, 0, 960, 0xFFFFB8C0, 0xFF8A0612, Shader.TileMode.CLAMP));
            pGloss.setShader(new LinearGradient(0, 866, 0, 912, 0x88FFFFFF, 0x0AFFFFFF, Shader.TileMode.CLAMP));
            pBand.setShader(new LinearGradient(0, 0, 90, 0, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            band.moveTo(0, 960);
            band.lineTo(60, 960);
            band.lineTo(130, 860);
            band.lineTo(70, 860);
            band.close();
        }

        void d(Canvas cn, long now) {
            pv += (target - pr) * 0.18f;
            pv *= 0.72f;
            pr += pv;
            float sc = 1f - 0.07f * pr;
            cn.save();
            cn.translate(450, 910 + 5f * pr);
            cn.scale(sc, sc);
            cn.translate(-450, -910);
            for (int i = 0; i < 3; i++) {
                float e = 8f + i * 8f;
                pGl.setAlpha(34 - i * 9 + (int) (8 * sn(now / 500.0)));
                rs.set(rb.left - e, rb.top - e + 8, rb.right + e, rb.bottom + e + 8);
                cn.drawRoundRect(rs, 50 + e, 50 + e, pGl);
            }
            cn.drawPath(body, pBody);
            cn.drawRoundRect(rg, 40, 40, pGloss);
            cn.drawPath(body, pBord);
            cn.save();
            cn.clipPath(body);
            float ph = ((now + 500L) % 2600L) / 2600f;
            cn.translate(200f + 520f * ph - 130f, 0f);
            cn.drawPath(band, pBand);
            cn.restore();
            float tx = 450 - (tw + 70) / 2f;
            float by = 925f;
            cn.drawText(text, tx, by, tp);
            sh.draw(cn, text, tx, by, tx - 120 + (tw + 240) * ph);
            cn.save();
            cn.translate(tx + tw + 44, 908 + sn(now / 380.0) * 2f);
            cn.drawPath(pln, pPl);
            cn.restore();
            cn.restore();
        }
    }

    // ---------------- Credit pill ----------------
    static final class CreditV extends P {
        final String txt;
        final int tc = 0xFFF4E4E4;
        final int bc = 0xFF2A0810;
        final Paint tp = txt(0xFFF4E4E4, 30f);
        final Paint pF = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint pB = line(0xFFFF4050, 2.4f);
        final RectF rp = new RectF(330, 990, 570, 1040);
        final float tw;

        CreditV(Context cx) {
            super(cx, 300, 975, 300, 80, 0.5f);
            txt = s1.r();
            fit(tp, txt, 30f, 200f);
            tw = tp.measureText(txt);
            pF.setShader(new LinearGradient(0, 990, 0, 1040, 0xFF3A0A12, 0xFF1A0508, Shader.TileMode.CLAMP));
        }

        float sz() {
            return tp.getTextSize() * st.s;
        }

        void d(Canvas cn, long now) {
            float f = 1f + 0.015f * sn(now / 600.0);
            cn.save();
            cn.translate(450, 1015);
            cn.scale(f, f);
            cn.translate(-450, -1015);
            cn.drawRoundRect(rp, 25, 25, pF);
            pB.setAlpha(170 + (int) (60 * sn(now / 500.0)));
            cn.drawRoundRect(rp, 25, 25, pB);
            cn.drawText(txt, 450 - tw / 2f, 1026f, tp);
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
    //  Controller: dialog, ticker, touch, security hooks
    // ==================================================================
    static final class Ctl implements Runnable {
        final Activity act;
        final Upd u;
        final Handler mh = new Handler(Looper.getMainLooper());
        Dialog dlg;
        Root root;
        Stage st;
        volatile boolean alive;
        boolean closing, ready, btnDown, logoDown;
        long t0, tc0, lastChk, lastFxT;
        float tgX, tgY, tiltX, tiltY, lastFxX, lastFxY;
        int clicks;

        Ctl(Activity a1, Upd u1) {
            act = a1;
            u = u1;
        }

        void build() {
            Context cx = act;
            String title = u == null ? CHANNEL : u.title;
            String accent = u == null ? ACCENT : "";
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
                for (int i = 0; i < u.lines.length && i < 4; i++) {
                    fl.add(u.lines[i]);
                    fk.add(i);
                }
            }
            st = new Stage(cx, this);
            st.addP(new LayerV(cx, 0, -0.55f));
            st.addP(new LayerV(cx, 1, -0.3f));
            st.addP(new LayerV(cx, 2, -0.15f));
            st.addP(new CardV(cx));
            st.addP(new SpiderV(cx, 520, 232, 1.2f, 100f, 0.2f, 0.4f));
            st.addP(new SpiderV(cx, 660, 200, 0.9f, 0f, 1.7f, 0.4f));
            st.addP(new SpiderV(cx, 150, 190, 1.0f, 0f, 3.1f, 0.5f));
            st.addP(new SpiderV(cx, 70, 600, 0.8f, 0f, 2.2f, 0.3f));
            st.addP(new SpiderV(cx, 830, 600, 0.8f, 0f, 0.9f, 0.3f));
            st.addP(new SpiderV(cx, 835, 830, 0.8f, 0f, 4.0f, 0.3f));
            st.addP(new SpiderV(cx, 790, 1020, 0.9f, 0f, 5.2f, 0.4f));
            st.addP(new SpiderV(cx, 100, 995, 0.8f, 0f, 2.9f, 0.4f));
            st.lg = new LogoV(cx);
            st.addP(st.lg);
            st.addP(new TitleV(cx, title, accent));
            st.addP(new SubV(cx, sub));
            st.addP(new BarV(cx));
            int n = fl.size();
            if (n > 0) {
                float rowH = Math.min(80f, 300f / n);
                float top = 500f + (300f - rowH * n) / 2f;
                for (int i = 0; i < n; i++) {
                    st.addP(new FeatV(cx, top + i * rowH, rowH, fk.get(i) % 4, fl.get(i)));
                }
            }
            st.bv = new BtnV(cx, btn);
            st.addP(st.bv);
            st.cv = new CreditV(cx);
            st.addP(st.cv);
            st.fx = new FxV(cx);
            st.addP(st.fx);
            for (int i = 0; i < st.ps.size(); i++) {
                P p = st.ps.get(i);
                if (!(p instanceof FxV)) p.setAlpha(0f);
            }
            st.setAlpha(0f);
        }

        void open() {
            build();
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
                }
            });
            cur = dlg;
            if (u != null) {
                act.getSharedPreferences(PREF, 0).edit().putLong("upd_last", System.currentTimeMillis()).apply();
            }
            alive = true;
            t0 = AnimationUtils.currentAnimationTimeMillis();
            dlg.show();
            root.postOnAnimation(this);
            loadIcon();
        }

        void loadIcon() {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        final Bitmap b = icn(act);
                        if (b == null) return;
                        mh.post(new Runnable() {
                            public void run() {
                                try {
                                    if (alive && st != null && st.lg != null) st.lg.setIcon(b);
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
                    float q = (el - (260f + i * 70f)) / 450f;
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
            if (!ready && el > 1800f) ready = true;
            if (ready && !closing && now - lastChk >= 700L) {
                lastChk = now;
                chk();
            }
        }

        // ---------- touch ----------
        boolean inBtn(float x, float y, float slack) {
            return x >= 230 - slack && x <= 670 + slack && y >= 860 - slack && y <= 960 + slack;
        }

        boolean inLogo(float x, float y) {
            float ddx = x - 250, ddy = y - 352;
            return ddx * ddx + ddy * ddy <= 135f * 135f;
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
            if (!alive || closing || st == null) return;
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
        }

        // ---------- security ----------
        boolean safe() {
            try {
                if (!alive || closing || !ready) return false;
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
