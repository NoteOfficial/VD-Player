package com.tkofficial.mrtk.leafwelcome;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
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
import android.graphics.Region;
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
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Random;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * TK OFFICIAL - Green Leaf Glass Welcome Dialog (offline, single file, Canvas only)
 * hook: invoke-static {p0}, Lcom/tkofficial/mrtk/leafwelcome/LeafDialog;->k(Landroid/app/Activity;)V
 */
public class LeafDialog {

    // ======================= কাস্টমাইজ অংশ =======================
    public static String CHANNEL_NAME = "[MR TK OFFICIAL]";
    public static String MODDED_BY = "MODDED BY: @MrTkOfficial";
    public static String JOIN_LINK = "https://t.me/MrTkOfficial";
    public static String BUTTON_TEXT = "JOIN TELEGRAM";
    public static String FEATURE_1 = "Unlocked All Premium Features";
    public static String FEATURE_2 = "Click: JOIN TELEGRAM";
    public static String FEATURE_3 = "To Get Everything Premium Apps";
    public static String FEATURE_4 = "More + Lifetime";
    public static int MAX_SHOW = 3;
    public static int JOIN_CLICKS_TO_CLOSE = 2;
    public static String CONTROL_URL = "https://pastebin.com/raw/YorId"; // আপডেট JSON এর raw লিংক; নিজের লিংক দিয়ে বদলে নিন
    public static String DIALOG_KEY = "leafwelcome_mrtk_v1"; // JSON-এ ঠিক এই "dialog_key" না থাকলে/না মিললে সেই JSON উপেক্ষা হবে
    // =============================================================

    private static final String U_TITLE_DEF = "Update Available";
    private static final String U_BTN_DEF = "UPDATE NOW";
    private static final String U_SKIP_DEF = "Remind Me Later";

    // অভ্যন্তরীণ - বদলাবেন না
    private static final int[] k4n = {25, 21, 17, 224, 250, 244, 218, 149, 128, 182, 252, 164, 132, 35, 68, 86};
    private static final int m2x = 511980900;
    private static final int[] k4d = {61, 40, 9, 118, 203, 77, 150, 221, 54, 188, 23, 99};
    private static final int m2d = 194871203;

    private static final float DW = 907f;
    private static final float DH = 1095f;
    static float S = 1f;
    static long T0 = 0L;
    private static boolean sShown = false;
    private static Dialog sDialog = null;

    static final Typeface TF_BLACK = Typeface.create("sans-serif-black", Typeface.NORMAL);
    static final Typeface TF_MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface TF_BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    static final Path SHIELD = new Path();
    static final Path CHECK = new Path();
    static final Path PLANE_A = new Path();
    static final Path PLANE_B = new Path();
    static final Path GEM = new Path();
    static final Path FACETS = new Path();
    static final Path INF = new Path();
    static final Path LEAF = new Path();
    static final Path VEIN = new Path();
    static final Path STAR = new Path();
    static final Path DL_ARROW = new Path();
    static final Path DL_TRAY = new Path();

    static {
        SHIELD.moveTo(0f, -1f);
        SHIELD.cubicTo(0.45f, -0.75f, 0.8f, -0.7f, 0.9f, -0.65f);
        SHIELD.lineTo(0.9f, 0f);
        SHIELD.cubicTo(0.9f, 0.55f, 0.5f, 0.85f, 0f, 1.05f);
        SHIELD.cubicTo(-0.5f, 0.85f, -0.9f, 0.55f, -0.9f, 0f);
        SHIELD.lineTo(-0.9f, -0.65f);
        SHIELD.cubicTo(-0.8f, -0.7f, -0.45f, -0.75f, 0f, -1f);
        SHIELD.close();
        CHECK.moveTo(-0.4f, 0.02f);
        CHECK.lineTo(-0.1f, 0.34f);
        CHECK.lineTo(0.44f, -0.3f);
        PLANE_A.moveTo(-1f, -0.1f);
        PLANE_A.lineTo(1f, -0.9f);
        PLANE_A.lineTo(0.38f, 0.88f);
        PLANE_A.lineTo(-0.12f, 0.3f);
        PLANE_A.close();
        PLANE_B.moveTo(-0.12f, 0.3f);
        PLANE_B.lineTo(-0.08f, 0.95f);
        PLANE_B.lineTo(0.2f, 0.58f);
        PLANE_B.close();
        GEM.moveTo(-0.9f, -0.35f);
        GEM.lineTo(-0.5f, -0.9f);
        GEM.lineTo(0.5f, -0.9f);
        GEM.lineTo(0.9f, -0.35f);
        GEM.lineTo(0f, 1f);
        GEM.close();
        FACETS.moveTo(-0.9f, -0.35f);
        FACETS.lineTo(0.9f, -0.35f);
        FACETS.moveTo(-0.5f, -0.9f);
        FACETS.lineTo(-0.25f, -0.35f);
        FACETS.lineTo(0f, 1f);
        FACETS.moveTo(0.5f, -0.9f);
        FACETS.lineTo(0.25f, -0.35f);
        FACETS.lineTo(0f, 1f);
        INF.moveTo(0f, 0f);
        INF.cubicTo(0.3f, -0.6f, 1f, -0.6f, 1f, 0f);
        INF.cubicTo(1f, 0.6f, 0.3f, 0.6f, 0f, 0f);
        INF.cubicTo(-0.3f, -0.6f, -1f, -0.6f, -1f, 0f);
        INF.cubicTo(-1f, 0.6f, -0.3f, 0.6f, 0f, 0f);
        LEAF.moveTo(0f, 0f);
        LEAF.cubicTo(46f, -20f, 40f, -70f, 0f, -100f);
        LEAF.cubicTo(-40f, -70f, -46f, -20f, 0f, 0f);
        LEAF.close();
        VEIN.moveTo(0f, -4f);
        VEIN.lineTo(0f, -84f);
        STAR.moveTo(0f, -1f);
        STAR.quadTo(0.12f, -0.12f, 1f, 0f);
        STAR.quadTo(0.12f, 0.12f, 0f, 1f);
        STAR.quadTo(-0.12f, 0.12f, -1f, 0f);
        STAR.quadTo(-0.12f, -0.12f, 0f, -1f);
        STAR.close();
        DL_ARROW.moveTo(0f, -0.72f);
        DL_ARROW.lineTo(0f, 0.3f);
        DL_ARROW.moveTo(-0.42f, -0.1f);
        DL_ARROW.lineTo(0f, 0.32f);
        DL_ARROW.lineTo(0.42f, -0.1f);
        DL_TRAY.moveTo(-0.62f, 0.62f);
        DL_TRAY.lineTo(0.62f, 0.62f);
    }

    // ===================== আপডেট ডেটা ও সিদ্ধান্ত =====================
    static final int MODE_NONE = 0;
    static final int MODE_WELCOME = 1;
    static final int MODE_UPDATE = 2;

    static class Upd {
        boolean enabled = true;
        long code = 0L;
        String verName = "";
        boolean force = false;
        String title = U_TITLE_DEF;
        String btn = U_BTN_DEF;
        String url = "";
        String[] log = new String[0];
        boolean remindEnabled = true;
        String remindText = U_SKIP_DEF;
        int remindCount = 3;
        String[] remindLbl = {"30 Minutes", "1 Hour", "1 Day", ""};
        long[] remindMin = {30L, 60L, 1440L, 0L};
    }

    static class Decision {
        int mode;
        Upd data;

        Decision(int m, Upd d) {
            mode = m;
            data = d;
        }
    }

    static String nz(String s, String d) {
        return (s == null || s.length() == 0) ? d : s;
    }

    static Upd parseUpd(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            if (DIALOG_KEY != null && DIALOG_KEY.length() > 0) {
                String key = o.optString("dialog_key", "");
                if (!DIALOG_KEY.equals(key)) return null;
            }
            Upd u = new Upd();
            u.enabled = o.optBoolean("enabled", true);
            u.code = o.optLong("latest_version_code", 0L);
            u.verName = o.optString("latest_version", "");
            u.force = o.optBoolean("force", false);
            u.title = nz(o.optString("title", U_TITLE_DEF), U_TITLE_DEF);
            u.btn = nz(o.optString("button_text", U_BTN_DEF), U_BTN_DEF);
            u.url = o.optString("update_url", "");
            JSONArray arr = o.optJSONArray("changelog");
            if (arr != null) {
                int n = Math.min(4, arr.length());
                String[] lg = new String[n];
                for (int i = 0; i < n; i++) lg[i] = String.valueOf(arr.optString(i, ""));
                u.log = lg;
            }
            u.remindEnabled = o.optBoolean("remind_enabled", true);
            u.remindText = nz(o.optString("remind_text", U_SKIP_DEF), U_SKIP_DEF);
            JSONArray ro = o.optJSONArray("remind_options");
            if (ro != null) {
                int cnt = 0;
                for (int i = 0; i < ro.length() && cnt < 4; i++) {
                    JSONObject it = ro.optJSONObject(i);
                    if (it == null) continue;
                    long mn = it.optLong("minutes", 0L);
                    if (mn <= 0) continue;
                    String lb = it.optString("label", "");
                    u.remindLbl[cnt] = lb.length() > 0 ? lb : (mn + "m");
                    u.remindMin[cnt] = mn;
                    cnt++;
                }
                if (cnt > 0) u.remindCount = cnt;
            }
            return u;
        } catch (Throwable t) {
            return null;
        }
    }

    static Upd cachedUpd(SharedPreferences sp) {
        try {
            String raw = sp.getString("upd_cache", null);
            if (raw == null) return null;
            return parseUpd(raw);
        } catch (Throwable t) {
            return null;
        }
    }

    static Upd fetchUpd(SharedPreferences sp) {
        if (CONTROL_URL == null || CONTROL_URL.trim().length() == 0) return null;
        String raw = null;
        HttpURLConnection con = null;
        try {
            URL u = new URL(CONTROL_URL);
            if (!"https".equalsIgnoreCase(u.getProtocol())) return cachedUpd(sp);
            con = (HttpURLConnection) u.openConnection();
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            con.setRequestMethod("GET");
            int code = con.getResponseCode();
            if (code >= 200 && code < 300) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                InputStream in = con.getInputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                raw = new String(bo.toByteArray(), "UTF-8");
            }
        } catch (Throwable t) {
            raw = null;
        } finally {
            if (con != null) {
                try {
                    con.disconnect();
                } catch (Throwable t) {
                }
            }
        }
        if (raw == null) return cachedUpd(sp);
        try {
            sp.edit().putString("upd_cache", raw).apply();
        } catch (Throwable t) {
        }
        return parseUpd(raw);
    }

    static long versionCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return pi.getLongVersionCode();
            return pi.versionCode;
        } catch (Throwable t) {
            return 0L;
        }
    }

    static String versionName(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    static Decision decide(Activity act) {
        try {
            SharedPreferences sp = act.getSharedPreferences("leaf_wd", 0);
            Upd ud = fetchUpd(sp);
            long cur = versionCode(act);
            boolean show = ud != null && ud.enabled && ud.code > cur;
            if (show && !ud.force) {
                long until = sp.getLong("upd_snooze_until", 0L);
                if (System.currentTimeMillis() < until) show = false;
            }
            if (show) return new Decision(MODE_UPDATE, ud);
            if (sp.getInt("n", 0) >= MAX_SHOW) return new Decision(MODE_NONE, null);
            return new Decision(MODE_WELCOME, null);
        } catch (Throwable t) {
            return new Decision(MODE_NONE, null);
        }
    }

    static void scheduleSnoozeWatch(final Activity act, long delayMs) {
        try {
            final long cap = 2L * 3600000L;
            if (delayMs <= 0L || delayMs > cap) return;
            final java.lang.ref.WeakReference<Activity> ref = new java.lang.ref.WeakReference<Activity>(act);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        Activity a = ref.get();
                        if (a != null && !a.isFinishing()) {
                            sShown = false;
                            k(a);
                        }
                    } catch (Throwable t) {
                    }
                }
            }, delayMs);
        } catch (Throwable t) {
        }
    }

    // ===================== প্রবেশ পথ =====================
    public static void k(final Activity act) {
        try {
            if (act == null || sShown) return;
            if (!vb9()) return;
            sShown = true;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final Decision dec = decide(act);
                    try {
                        act.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            show(act, dec);
                                        } catch (Throwable t) {
                                        }
                                    }
                                }, 400L);
                            }
                        });
                    } catch (Throwable t) {
                    }
                }
            }).start();
        } catch (Throwable t) {
        }
    }

    private static void show(Activity act, Decision dec) {
        if (dec == null || dec.mode == MODE_NONE) return;
        if (act.isFinishing()) return;
        if (Build.VERSION.SDK_INT >= 17 && act.isDestroyed()) return;
        closeNow();
        SharedPreferences sp = act.getSharedPreferences("leaf_wd", 0);
        if (dec.mode == MODE_WELCOME) {
            sp.edit().putInt("n", sp.getInt("n", 0) + 1).apply();
        }
        T0 = AnimationUtils.currentAnimationTimeMillis();
        final Dialog d = new Dialog(act, android.R.style.Theme_Translucent_NoTitleBar);
        final Root root = new Root(act, d, dec);
        d.setContentView(root);
        d.setCancelable(false);
        d.setCanceledOnTouchOutside(false);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(-1, -1);
            w.setFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface di) {
                try {
                    root.stop();
                } catch (Throwable t) {
                }
                if (sDialog == d) sDialog = null;
            }
        });
        sDialog = d;
        d.show();
        root.start();
    }

    private static void closeNow() {
        try {
            if (sDialog != null) sDialog.dismiss();
        } catch (Throwable t) {
        }
        sDialog = null;
    }

    // ===================== অভ্যন্তরীণ যাচাই =====================
    private static int w1(int i) {
        return (0x5A + i * 13) & 0xFF;
    }

    static String zq7() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < k4n.length; i++) {
            sb.append((char) (k4n[i] ^ w1(i)));
        }
        return sb.toString();
    }

    static int xr3(String s) {
        int h = 7;
        for (int i = 0; i < s.length(); i++) h = h * 31 + s.charAt(i);
        return h;
    }

    private static boolean vb9() {
        try {
            return xr3(zq7()) == m2x;
        } catch (Throwable t) {
            return false;
        }
    }

    // অব্যবহৃত অভ্যন্তরীণ চেক - অক্ষত রাখুন
    private static String zq8() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < k4d.length; i++) {
            sb.append((char) (k4d[i] ^ w1(i)));
        }
        return sb.toString();
    }

    private static boolean xr4() {
        try {
            return xr3(zq8()) == m2d;
        } catch (Throwable t) {
            return true;
        }
    }

    // ===================== ছোট সাহায্যকারী =====================
    static Paint P(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    static Paint stroke(int color, float w) {
        Paint p = P(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    static float clamp(float v, float a, float b) {
        return v < a ? a : (v > b ? b : v);
    }

    static float outBack(float t) {
        float c1 = 1.2f;
        float c3 = c1 + 1f;
        t -= 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    static void clipOutHole(Canvas c, Fx f) {
        c.translate(f.x, f.y);
        c.scale(f.r, f.r);
        if (Build.VERSION.SDK_INT >= 26) {
            c.clipOutPath(f.hole);
        } else {
            c.clipPath(f.hole, Region.Op.DIFFERENCE);
        }
        c.scale(1f / f.r, 1f / f.r);
        c.translate(-f.x, -f.y);
    }

    // ===================== লোগো লোড =====================
    static void cover(Canvas oc, Bitmap src, Rect bb, Paint fp, int Z) {
        int side = Math.min(bb.width(), bb.height());
        int ins = Math.max(1, side / 40);
        int l = bb.left + (bb.width() - side) / 2 + ins;
        int t = bb.top + (bb.height() - side) / 2 + ins;
        int s2 = side - 2 * ins;
        oc.drawBitmap(src, new Rect(l, t, l + s2, t + s2), new Rect(0, 0, Z, Z), fp);
    }

    static Bitmap loadApp(Context c) {
        Drawable d = c.getPackageManager().getApplicationIcon(c.getApplicationInfo());
        if (Build.VERSION.SDK_INT >= 26 && Adaptive.is(d)) return Adaptive.render(d);
        return renderPlain(d);
    }

    static Rect opaqueBounds(Bitmap b) {
        int w = b.getWidth();
        int h = b.getHeight();
        int[] px = new int[w];
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            b.getPixels(px, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((px[x] >>> 24) > 24) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) return null;
        return new Rect(minX, minY, maxX + 1, maxY + 1);
    }

    static boolean isFilled(Bitmap b, Rect bb) {
        float cx = (bb.left + bb.right) / 2f;
        float cy = (bb.top + bb.bottom) / 2f;
        float rad = Math.min(bb.width(), bb.height()) * 0.46f;
        int tot = 0;
        int op = 0;
        int step = Math.max(2, (int) (rad / 24f));
        for (float y = cy - rad; y <= cy + rad; y += step) {
            for (float x = cx - rad; x <= cx + rad; x += step) {
                float dx = x - cx;
                float dy = y - cy;
                if (dx * dx + dy * dy > rad * rad) continue;
                int ix = (int) x;
                int iy = (int) y;
                if (ix < 0 || iy < 0 || ix >= b.getWidth() || iy >= b.getHeight()) continue;
                tot++;
                if ((b.getPixel(ix, iy) >>> 24) > 200) op++;
            }
        }
        return tot > 0 && op >= tot * 0.9f;
    }

    static void fit80(Canvas oc, Bitmap src, Rect bb, Paint fp, int Z) {
        float tgt = Z * 0.8f;
        float k = Math.min(tgt / bb.width(), tgt / bb.height());
        float w = bb.width() * k;
        float h = bb.height() * k;
        oc.drawBitmap(src, bb, new RectF((Z - w) / 2f, (Z - h) / 2f, (Z + w) / 2f, (Z + h) / 2f), fp);
    }

    static Bitmap renderPlain(Drawable d) {
        final int Z = 256;
        Bitmap src = Bitmap.createBitmap(Z, Z, Bitmap.Config.ARGB_8888);
        Canvas sc = new Canvas(src);
        d.setBounds(0, 0, Z, Z);
        d.draw(sc);
        Rect bb = opaqueBounds(src);
        Bitmap out = Bitmap.createBitmap(Z, Z, Bitmap.Config.ARGB_8888);
        Canvas oc = new Canvas(out);
        Paint fp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        if (bb != null && isFilled(src, bb)) {
            cover(oc, src, bb, fp, Z);
        } else {
            oc.drawColor(0xFFF1FFF6);
            if (bb != null) fit80(oc, src, bb, fp, Z);
        }
        return out;
    }

    static class Adaptive {
        static boolean is(Drawable d) {
            return d instanceof AdaptiveIconDrawable;
        }

        static Bitmap render(Drawable d0) {
            AdaptiveIconDrawable d = (AdaptiveIconDrawable) d0;
            final int Z = 256;
            final int L = 432;
            Bitmap out = Bitmap.createBitmap(Z, Z, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            Paint fp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            oc.drawColor(0xFFFFFFFF);
            Drawable bgD = d.getBackground();
            Drawable fgD = d.getForeground();
            if (bgD != null) {
                Bitmap bb = Bitmap.createBitmap(L, L, Bitmap.Config.ARGB_8888);
                Canvas bc = new Canvas(bb);
                bgD.setBounds(0, 0, L, L);
                bgD.draw(bc);
                oc.drawBitmap(bb, new Rect(72, 72, 360, 360), new Rect(0, 0, Z, Z), fp);
            }
            if (fgD != null) {
                Bitmap fb = Bitmap.createBitmap(L, L, Bitmap.Config.ARGB_8888);
                Canvas fc = new Canvas(fb);
                fgD.setBounds(0, 0, L, L);
                fgD.draw(fc);
                Rect bx = opaqueBounds(fb);
                if (bx != null) {
                    if (isFilled(fb, bx)) {
                        if (bx.width() >= L * 0.95f && bx.height() >= L * 0.95f) {
                            oc.drawBitmap(fb, new Rect(72, 72, 360, 360), new Rect(0, 0, Z, Z), fp);
                        } else {
                            cover(oc, fb, bx, fp, Z);
                        }
                    } else {
                        fit80(oc, fb, bx, fp, Z);
                    }
                }
            }
            return out;
        }
    }

    // ===================== Root =====================
    static class Root extends FrameLayout {
        final Dialog dlg;
        final BgView bgv;
        final Stage stage;

        Root(Activity a, Dialog d, Decision dec) {
            super(a);
            dlg = d;
            setClickable(true);
            bgv = new BgView(a);
            addView(bgv, new FrameLayout.LayoutParams(-1, -1));
            stage = new Stage(a, this, dec);
            addView(stage, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        }

        void start() {
            stage.begin();
        }

        void stop() {
            stage.halt();
        }

        void dismissNow() {
            try {
                dlg.dismiss();
            } catch (Throwable t) {
            }
        }
    }

    // ===================== পেছনে অ্যাপের স্ক্রিনই থাকে (শুধু হালকা ছায়া + ঝিলিক) =====================
    static class BgView extends View {
        final Paint dimP = new Paint();
        final Paint sp = P(0xFFFFFFFF);
        final float dens;
        boolean on;
        static final float[] SXF = {0.1f, 0.9f, 0.2f, 0.78f, 0.5f, 0.06f};
        static final float[] SYF = {0.1f, 0.14f, 0.9f, 0.92f, 0.05f, 0.5f};

        BgView(Context c) {
            super(c);
            dens = c.getResources().getDisplayMetrics().density;
            dimP.setColor(0xFF000000);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            on = true;
        }

        @Override
        protected void onDetachedFromWindow() {
            on = false;
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas c) {
            try {
                long now = AnimationUtils.currentAnimationTimeMillis();
                float w = getWidth();
                float h = getHeight();
                float fade = clamp((now - T0) / 500f, 0f, 1f);
                dimP.setAlpha((int) (0x2A * fade));
                c.drawRect(0f, 0f, w, h, dimP);
                for (int i = 0; i < SXF.length; i++) {
                    float tw = 0.5f + 0.5f * (float) Math.sin(now * 0.003 + i * 1.7);
                    float sz = (6f + 5f * (i % 3)) * dens * (0.55f + 0.45f * tw);
                    sp.setAlpha((int) ((70 + 150 * tw) * fade));
                    c.save();
                    c.translate(SXF[i] * w, SYF[i] * h);
                    c.scale(sz, sz);
                    c.drawPath(STAR, sp);
                    c.restore();
                }
            } catch (Throwable t) {
            }
            if (on) postInvalidateOnAnimation();
        }
    }

    // ===================== Stage (কার্ড) =====================
    static class Stage extends FrameLayout {
        final Activity act;
        final Root root;
        final Decision dec;
        final int mode;
        final CardBg bg;
        final LogoView logo;
        final TextLine title;
        final TextLine sub;
        final BarView bar;
        final VersionPillView pill;
        final FeatureRow[] rows = new FeatureRow[4];
        final ButtonView btn;
        final SkipView skip;
        final CreditView credit;
        final PickerView picker;
        final AView[] kids;
        boolean running;
        boolean closing;
        long t0;
        long closeT0;
        float tx, ty, curX, curY;
        int joinClicks = 0;

        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                try {
                    frame(AnimationUtils.currentAnimationTimeMillis());
                } catch (Throwable t) {
                }
                if (running) postOnAnimation(this);
            }
        };

        final Runnable checker = new Runnable() {
            @Override
            public void run() {
                if (!running || closing) return;
                boolean ok = false;
                try {
                    xr4();
                    ok = credit != null && credit.getParent() != null && credit.verify();
                } catch (Throwable t) {
                    ok = false;
                }
                if (!ok) {
                    running = false;
                    root.dismissNow();
                    return;
                }
                postDelayed(this, 700L);
            }
        };

        Stage(Activity a, Root r, Decision d) {
            super(a);
            act = a;
            root = r;
            dec = d;
            mode = d.mode;
            setCameraDistance(a.getResources().getDisplayMetrics().density * 9500f);
            setAlpha(0f);
            Context c = a;
            bg = new CardBg(c, mode);

            java.util.ArrayList<AView> list = new java.util.ArrayList<AView>();

            if (mode == MODE_UPDATE) {
                logo = new LogoView(c, 397f, 289f, 112f, 112f);
                list.add(logo);

                title = new TextLine(c, 145f, 410f, 627f, 46f, nz(dec.data.title, U_TITLE_DEF),
                        0xFF13233B, TF_BLACK, 40f, 0xFF2ED08A, false, true);
                sub = new TextLine(c, 347f, 256f, 500f, 64f, "", 0xFF2FBF86, TF_BOLD, 30f, 0xFFFFFFFF, false, false);
                list.add(title);

                bar = null;
                pill = new VersionPillView(c, 145f, 478f, 627f, 100f, versionName(act), dec.data.verName);
                pill.depth = 0.6f;
                list.add(pill);

                String[] lg = dec.data.log;
                for (int i = 0; i < 4; i++) {
                    String txt = i < lg.length ? lg[i] : "";
                    rows[i] = new FeatureRow(c, 145f, 0f, 627f, 48f, txt, 4 + i);
                }

                btn = new ButtonView(c, 185f, 846f, 539f, 90f, nz(dec.data.btn, U_BTN_DEF), true);

                if (dec.data.remindEnabled && !dec.data.force) {
                    skip = new SkipView(c, 185f, 946f, 539f, 34f, nz(dec.data.remindText, U_SKIP_DEF));
                    skip.depth = 0.55f;
                    list.add(skip);
                } else {
                    skip = null;
                }

                credit = new CreditView(c, 310f, 994f, 283f, 34f);
                picker = new PickerView(c, 40f, 40f, 827f, 1015f, dec.data);
            } else {
                logo = new LogoView(c, 87f, 151f, 236f, 236f);
                list.add(logo);

                title = new TextLine(c, 347f, 192f, 500f, 80f, CHANNEL_NAME, 0xFF13233B, TF_BLACK, 54f, 0xFF2ED08A, false, false);
                sub = new TextLine(c, 347f, 256f, 500f, 64f, MODDED_BY, 0xFF2FBF86, TF_BOLD, 30f, 0xFFFFFFFF, true, false);
                list.add(title);
                list.add(sub);

                pill = null;
                bar = new BarView(c, 348f, 331f, 146f, 18f);
                bar.depth = 0.6f;
                list.add(bar);

                String[] ft = {FEATURE_1, FEATURE_2, FEATURE_3, FEATURE_4};
                for (int i = 0; i < 4; i++) {
                    rows[i] = new FeatureRow(c, 145f, 0f, 627f, 70f, ft[i], i);
                }

                btn = new ButtonView(c, 185f, 820f, 539f, 116f, BUTTON_TEXT, false);
                skip = null;
                credit = new CreditView(c, 310f, 978f, 283f, 54f);
                picker = null;
            }

            for (int i = 0; i < 4; i++) {
                rows[i].depth = 0.5f;
                list.add(rows[i]);
            }
            btn.depth = 0.9f;
            list.add(btn);
            credit.depth = 0.6f;
            list.add(credit);
            logo.depth = 1.0f;
            title.depth = 0.7f;
            sub.depth = 0.7f;

            kids = list.toArray(new AView[list.size()]);
            addView(bg);
            for (int i = 0; i < kids.length; i++) {
                kids[i].delay = 280f + i * 95f;
                kids[i].setAlpha(0f);
                addView(kids[i]);
            }
            for (int i = 0; i < 4; i++) {
                if (rows[i].text.length() == 0) rows[i].setVisibility(View.GONE);
            }
            if (picker != null) {
                picker.setVisibility(View.GONE);
                addView(picker);
            }
            logo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    logo.flip();
                }
            });
            btn.onClick = new Runnable() {
                @Override
                public void run() {
                    if (mode == MODE_UPDATE) onUpdateClick();
                    else onJoin();
                }
            };
            if (skip != null) {
                skip.onClick = new Runnable() {
                    @Override
                    public void run() {
                        openPicker();
                    }
                };
            }
            if (picker != null) {
                picker.onCancel = new Runnable() {
                    @Override
                    public void run() {
                        closePicker();
                    }
                };
                for (int i = 0; i < picker.picks.length; i++) {
                    final int idx = i;
                    picker.picks[i] = new Runnable() {
                        @Override
                        public void run() {
                            chooseRemind(idx);
                        }
                    };
                }
            }
        }

        void layoutRows() {
            int n = 0;
            for (int i = 0; i < 4; i++) if (rows[i].getVisibility() != View.GONE) n++;
            if (n == 0) return;
            int k = 0;
            if (mode == MODE_UPDATE) {
                float anchor = 715f;
                float gap = 56f;
                float rh = rows[0].dh;
                float span = (n - 1) * gap + rh;
                float top = anchor - span / 2f;
                for (int i = 0; i < 4; i++) {
                    if (rows[i].getVisibility() == View.GONE) continue;
                    float cy = top + rh / 2f + k * gap;
                    rows[i].dy = cy - rows[i].dh / 2f;
                    k++;
                }
            } else {
                float anchor = 493f;
                float gap = 79.3f;
                for (int i = 0; i < 4; i++) {
                    if (rows[i].getVisibility() == View.GONE) continue;
                    float cy = anchor + (4 - n) * gap / 2f + k * gap;
                    rows[i].dy = cy - rows[i].dh / 2f;
                    k++;
                }
            }
        }

        @Override
        protected void onMeasure(int ws, int hs) {
            int pw = MeasureSpec.getSize(ws);
            int ph = MeasureSpec.getSize(hs);
            DisplayMetrics dm = getResources().getDisplayMetrics();
            if (pw <= 0) pw = dm.widthPixels;
            if (ph <= 0) ph = dm.heightPixels;
            float s = Math.min(Math.min(pw * 0.98f / DW, ph * 0.96f / DH), 440f * dm.density / DW);
            S = s;
            layoutRows();
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                if (v instanceof AView && v.getVisibility() != View.GONE) {
                    AView a = (AView) v;
                    v.measure(MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(a.dw * s)), MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(a.dh * s)), MeasureSpec.EXACTLY));
                }
            }
            setMeasuredDimension(Math.round(DW * s), Math.round(DH * s));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                if (v instanceof AView && v.getVisibility() != View.GONE) {
                    AView a = (AView) v;
                    int x = Math.round(a.dx * S);
                    int y = Math.round(a.dy * S);
                    v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
                }
            }
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            try {
                if (!closing) {
                    int a = ev.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                        float hw = Math.max(1f, getWidth() / 2f);
                        float hh = Math.max(1f, getHeight() / 2f);
                        float nx = clamp((ev.getX() - hw) / hw, -1f, 1f);
                        float ny = clamp((ev.getY() - hh) / hh, -1f, 1f);
                        ty = nx * 10f;
                        tx = -ny * 10f;
                    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                        tx = 0f;
                        ty = 0f;
                    }
                    bg.touch(ev);
                }
            } catch (Throwable t) {
            }
            return super.dispatchTouchEvent(ev);
        }

        void begin() {
            running = true;
            t0 = T0;
            postOnAnimation(tick);
            postDelayed(checker, 2900L);
            final Activity a = act;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    Bitmap ap = null;
                    try {
                        ap = loadApp(a);
                    } catch (Throwable t) {
                    }
                    final Bitmap fap = ap;
                    try {
                        a.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (running) logo.setApp(fap);
                            }
                        });
                    } catch (Throwable t) {
                    }
                }
            }).start();
        }

        void halt() {
            running = false;
            removeCallbacks(tick);
            removeCallbacks(checker);
        }

        void beginClose() {
            if (!closing) {
                closing = true;
                closeT0 = AnimationUtils.currentAnimationTimeMillis();
                tx = 0f;
                ty = 0f;
            }
        }

        void onJoin() {
            joinClicks++;
            try {
                act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(JOIN_LINK)));
            } catch (Throwable t) {
            }
            if (joinClicks >= JOIN_CLICKS_TO_CLOSE) beginClose();
        }

        void onUpdateClick() {
            try {
                String url = dec.data == null ? "" : dec.data.url;
                if (url != null && url.length() > 0) {
                    act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                }
            } catch (Throwable t) {
            }
            if (dec.data == null || !dec.data.force) beginClose();
        }

        void openPicker() {
            if (picker != null) picker.setVisibility(View.VISIBLE);
        }

        void closePicker() {
            if (picker != null) picker.setVisibility(View.GONE);
        }

        void chooseRemind(int idx) {
            try {
                if (dec.data != null && idx >= 0 && idx < dec.data.remindCount) {
                    long ms = dec.data.remindMin[idx] * 60000L;
                    long until = System.currentTimeMillis() + ms;
                    act.getSharedPreferences("leaf_wd", 0).edit()
                            .putLong("upd_snooze_until", until).apply();
                    scheduleSnoozeWatch(act, ms);
                }
            } catch (Throwable t) {
            }
            closePicker();
            beginClose();
        }

        void frame(long now) {
            float el = now - t0;
            float p = clamp(el / 700f, 0f, 1f);
            float e = outBack(p);
            float rotY = (1f - e) * -75f;
            float sc = 0.55f + 0.45f * e;
            float al = clamp(p * 2.2f, 0f, 1f);
            curX += (tx - curX) * 0.18f;
            curY += (ty - curY) * 0.18f;
            float swayY = 5f * (float) Math.sin(el * 0.0013);
            float swayX = 3.5f * (float) Math.sin(el * 0.0010 + 1.3);
            if (closing) {
                float cp = clamp((now - closeT0) / 380f, 0f, 1f);
                rotY += cp * 80f;
                sc *= 1f - 0.35f * cp;
                al *= 1f - cp;
                if (cp >= 1f) {
                    running = false;
                    root.dismissNow();
                    return;
                }
            }
            float pxn = (swayY + curY) / 10f;
            float pyn = (swayX + curX) / 10f;
            bg.px = pxn;
            bg.py = pyn;
            setTranslationY((float) Math.sin(el * 0.0016) * 6f * S);
            setRotationY(rotY + swayY + curY);
            setRotationX(swayX + curX);
            setScaleX(sc);
            setScaleY(sc);
            setAlpha(al);
            for (int i = 0; i < kids.length; i++) {
                AView v = kids[i];
                if (v.getVisibility() == View.GONE) continue;
                float parX = pxn * v.depth * 9f * S;
                float parY = pyn * v.depth * 9f * S + (float) Math.sin(el * 0.002 + i * 0.9) * 2.5f * S;
                v.setTranslationX(parX);
                if (v.entered) {
                    v.setTranslationY(parY);
                    continue;
                }
                float q = clamp((el - v.delay) / 480f, 0f, 1f);
                if (q >= 1f) {
                    v.entered = true;
                    v.setAlpha(1f);
                    v.setScaleX(1f);
                    v.setScaleY(1f);
                    v.setTranslationY(parY);
                    if (v == logo) v.setRotationY(0f);
                    continue;
                }
                float eq = outBack(q);
                v.setAlpha(clamp(q * 2.4f, 0f, 1f));
                float k = 0.78f + 0.22f * eq;
                v.setScaleX(k);
                v.setScaleY(k);
                v.setTranslationY((1f - eq) * 30f * S + parY);
                if (v == logo) v.setRotationY((1f - eq) * -110f);
            }
        }
    }

    // ===================== সব View-এর বেস (ডিজাইন ইউনিটে আঁকে) =====================
    static abstract class AView extends View {
        float dx, dy, dw, dh;
        float delay;
        float depth = 0.6f;
        boolean on;
        boolean entered;

        AView(Context c, float x, float y, float w, float h) {
            super(c);
            dx = x;
            dy = y;
            dw = w;
            dh = h;
        }

        abstract void paint(Canvas c, long now);

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            on = true;
        }

        @Override
        protected void onDetachedFromWindow() {
            on = false;
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas c) {
            int n = c.save();
            try {
                c.scale(S, S);
                paint(c, AnimationUtils.currentAnimationTimeMillis());
            } catch (Throwable t) {
            }
            c.restoreToCount(n);
            if (on) postInvalidateOnAnimation();
        }
    }

    // ===================== লেখা (শাইন সহ) =====================
    static class TextLine extends AView {
        final String text;
        final Paint base;
        final Paint glint;
        final Paint zp;
        final LinearGradient gl;
        final Matrix m = new Matrix();
        final float tw;
        final float baseY;
        final float band;
        final boolean zzz;
        final boolean center;

        TextLine(Context c, float x, float y, float w, float h, String t, int color, Typeface tf,
                 float size, int glintCol, boolean z, boolean ctr) {
            super(c, x, y, w, h);
            text = t == null ? "" : t;
            zzz = z;
            center = ctr;
            base = P(color);
            base.setTypeface(tf);
            base.setTextSize(size);
            if (center) base.setTextAlign(Paint.Align.CENTER);
            float avail = w - (z ? size * 1.7f : 0f);
            float m0 = base.measureText(text);
            if (m0 > avail && m0 > 0f) {
                size = size * avail / m0;
                base.setTextSize(size);
            }
            tw = base.measureText(text);
            baseY = h / 2f - (base.ascent() + base.descent()) / 2f;
            glint = P(0xFFFFFFFF);
            glint.setTypeface(tf);
            glint.setTextSize(size);
            if (center) glint.setTextAlign(Paint.Align.CENTER);
            band = Math.max(60f, tw * 0.35f);
            gl = new LinearGradient(0f, 0f, band, 0f,
                    new int[]{glintCol & 0x00FFFFFF, glintCol, glintCol & 0x00FFFFFF}, null,
                    Shader.TileMode.CLAMP);
            glint.setShader(gl);
            zp = P(color);
            zp.setTypeface(TF_BOLD);
        }

        @Override
        void paint(Canvas c, long now) {
            float dxp = center ? dw / 2f : 0f;
            c.drawText(text, dxp, baseY, base);
            float cyc = now % 4200L;
            if (cyc < 1700f) {
                float p = cyc / 1700f;
                m.setTranslate(-band + p * (tw + band * 2f), 0f);
                gl.setLocalMatrix(m);
                c.drawText(text, dxp, baseY, glint);
            }
            if (zzz) {
                float sz = base.getTextSize();
                float zx = tw + 14f;
                float t = now * 0.004f;
                zp.setTextSize(sz * 0.46f);
                c.drawText("z", zx, baseY - sz * 0.05f + (float) Math.sin(t) * 2f, zp);
                zp.setTextSize(sz * 0.56f);
                c.drawText("Z", zx + sz * 0.36f, baseY - sz * 0.26f + (float) Math.sin(t + 1f) * 2f, zp);
                zp.setTextSize(sz * 0.4f);
                c.drawText("z", zx + sz * 0.8f, baseY - sz * 0.45f + (float) Math.sin(t + 2f) * 2f, zp);
            }
        }
    }

    // ===================== ছোট বার =====================
    static class BarView extends AView {
        final Paint basep = P(0xB3CDEFDF);
        final Paint hi = P(0xFFFFFFFF);
        final LinearGradient g;
        final Matrix m = new Matrix();
        final RectF r = new RectF();

        BarView(Context c, float x, float y, float w, float h) {
            super(c, x, y, w, h);
            g = new LinearGradient(0f, 0f, 70f, 0f, new int[]{0x006BE3A8, 0xFF6BE3A8, 0x006BE3A8}, null,
                    Shader.TileMode.CLAMP);
            hi.setShader(g);
        }

        @Override
        void paint(Canvas c, long now) {
            r.set(0f, 0f, dw, dh);
            c.drawRoundRect(r, dh / 2f, dh / 2f, basep);
            float p = (now % 2200L) / 2200f;
            m.setTranslate(-70f + p * (dw + 70f), 0f);
            g.setLocalMatrix(m);
            c.drawRoundRect(r, dh / 2f, dh / 2f, hi);
        }
    }

    // ===================== গোল লোগো: কোডে আঁকা রোবট লোগো + অ্যাপের লোগো (3D ফ্লিপ) =====================
    static class LogoView extends AView {
        Bitmap app;
        BitmapShader shApp;
        int cur = 0; // 0 = রোবট লোগো (কোডে আঁকা), 1 = অ্যাপের লোগো
        boolean flipping;
        final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint ringP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint bgP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint cornerP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint lightP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint bodyP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint antLP = stroke(0xFFFFFFFF, 44f);
        final Paint antRP = stroke(0xFFFFFFFF, 44f);
        final Paint antOut = stroke(0xFFFFFFFF, 52f);
        final Paint extP = P(0x3C0A6E8A);
        final Paint extS = stroke(0x3C0A6E8A, 44f);
        final Paint outP = stroke(0xE6FFFFFF, 5f);
        final Paint eyeP = P(0xFFFFFFFF);
        final Paint txtP = P(0xFFFFFFFF);
        final Paint glintP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint starW = P(0xFFFFFFFF);
        final Path circle = new Path();
        final Path head = new Path();
        final Path oct = new Path();
        final RectF bodyR = new RectF(250f, 498f, 750f, 821f);
        final RectF legL = new RectF(344f, 780f, 418f, 932f);
        final RectF legR = new RectF(584f, 780f, 657f, 932f);
        final RectF headR = new RectF(250f, 236f, 750f, 736f);
        final LinearGradient glintG;
        final Matrix m = new Matrix();
        final float R;
        final float txtY;
        final Runnable loop = new Runnable() {
            @Override
            public void run() {
                if (!on) return;
                flip();
                postDelayed(this, 3500L);
            }
        };

        LogoView(Context c, float x, float y, float w, float h) {
            super(c, x, y, w, h);
            setCameraDistance(c.getResources().getDisplayMetrics().density * 9000f);
            R = w * 0.415f;
            glowP.setShader(new RadialGradient(0f, 0f, R * 1.18f,
                    new int[]{0x0048E5A8, 0x0048E5A8, 0x7048E5A8, 0x0048E5A8}, new float[]{0f, 0.8f, 0.9f, 1f},
                    Shader.TileMode.CLAMP));
            ringP.setStyle(Paint.Style.STROKE);
            ringP.setStrokeWidth(8f);
            ringP.setShader(new SweepGradient(0f, 0f,
                    new int[]{0xFFFFFFFF, 0xFF7CE36B, 0xFF2CC9B0, 0xFFFFFFFF}, null));
            circle.addCircle(0f, 0f, R, Path.Direction.CW);
            // রোবট লোগোর রঙ (ছবির মতো)
            bgP.setShader(new LinearGradient(0f, 0f, 1000f, 0f,
                    new int[]{0xFFC8F5D6, 0xFFE9EEFF, 0xFF9AF8FF, 0xFF7FFBFF}, new float[]{0f, 0.3f, 0.7f, 1f},
                    Shader.TileMode.CLAMP));
            cornerP.setShader(new RadialGradient(0f, 1000f, 720f, 0xFF7DFFA0, 0x007DFFA0, Shader.TileMode.CLAMP));
            lightP.setShader(new RadialGradient(0f, 0f, 320f, 0x77FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            int[] gc = {0xFF0A84FF, 0xFF08C4B0, 0xFF66FF00};
            float[] gp = {0f, 0.5f, 1f};
            bodyP.setShader(new LinearGradient(250f, 0f, 750f, 0f, gc, gp, Shader.TileMode.CLAMP));
            antLP.setShader(new LinearGradient(226f, 0f, 372f, 0f, gc, gp, Shader.TileMode.CLAMP));
            antRP.setShader(new LinearGradient(632f, 0f, 776f, 0f, gc, gp, Shader.TileMode.CLAMP));
            head.moveTo(250f, 486f);
            head.arcTo(headR, 180f, 180f);
            head.close();
            oct.moveTo(-24f, -35f);
            oct.lineTo(24f, -35f);
            oct.lineTo(35f, -24f);
            oct.lineTo(35f, 24f);
            oct.lineTo(24f, 35f);
            oct.lineTo(-24f, 35f);
            oct.lineTo(-35f, 24f);
            oct.lineTo(-35f, -24f);
            oct.close();
            float sz = 197f;
            txtP.setTypeface(TF_BLACK);
            txtP.setTextAlign(Paint.Align.CENTER);
            txtP.setTextSize(sz);
            float tw = txtP.measureText("APK");
            if (tw > 470f) sz = sz * 470f / tw;
            txtP.setTextSize(sz);
            txtP.setShadowLayer(5f, 6f, 7f, 0x5500607A);
            glintP.setTypeface(TF_BLACK);
            glintP.setTextAlign(Paint.Align.CENTER);
            glintP.setTextSize(sz);
            glintG = new LinearGradient(0f, 0f, 170f, 0f,
                    new int[]{0x006BF0D0, 0xCC2FD6B8, 0x006BF0D0}, null, Shader.TileMode.CLAMP);
            glintP.setShader(glintG);
            txtY = 636f + 0.355f * sz;
        }

        void setApp(Bitmap ap) {
            app = ap;
            shApp = ap == null ? null : new BitmapShader(ap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        }

        void flip() {
            if (app == null || flipping || !on) return;
            flipping = true;
            ObjectAnimator a = ObjectAnimator.ofFloat(this, View.ROTATION_Y, 0f, 90f);
            a.setDuration(240L);
            a.setInterpolator(new AccelerateInterpolator());
            a.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator an) {
                    if (!on) {
                        flipping = false;
                        return;
                    }
                    cur = cur == 0 ? 1 : 0;
                    setRotationY(-90f);
                    ObjectAnimator b = ObjectAnimator.ofFloat(LogoView.this, View.ROTATION_Y, -90f, 0f);
                    b.setDuration(320L);
                    b.setInterpolator(new OvershootInterpolator(1.4f));
                    b.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator an2) {
                            flipping = false;
                        }
                    });
                    b.start();
                }
            });
            a.start();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            postDelayed(loop, 4500L);
        }

        @Override
        protected void onDetachedFromWindow() {
            removeCallbacks(loop);
            super.onDetachedFromWindow();
        }

        // রোবটের আকার (extrusion আর আসল রঙ - দুই কাজেই)
        void sil(Canvas c, Paint f, Paint al, Paint ar, boolean main, float w) {
            c.save();
            c.rotate(w, 350f, 306f);
            if (main) c.drawLine(248f, 190f, 350f, 306f, antOut);
            c.drawLine(248f, 190f, 350f, 306f, al);
            c.restore();
            c.save();
            c.rotate(-w, 652f, 306f);
            if (main) c.drawLine(754f, 190f, 652f, 306f, antOut);
            c.drawLine(754f, 190f, 652f, 306f, ar);
            c.restore();
            c.drawRoundRect(legL, 37f, 37f, f);
            if (main) c.drawRoundRect(legL, 37f, 37f, outP);
            c.drawRoundRect(legR, 37f, 37f, f);
            if (main) c.drawRoundRect(legR, 37f, 37f, outP);
            c.drawRect(bodyR, f);
            if (main) c.drawRect(bodyR, outP);
            c.drawPath(head, f);
            if (main) c.drawPath(head, outP);
        }

        void drawRobot(Canvas c, long now) {
            int sv = c.save();
            c.clipPath(circle);
            float k = (2f * R) / 1000f;
            c.scale(k, k);
            c.translate(-500f, -500f);
            c.drawRect(0f, 0f, 1000f, 1000f, bgP);
            c.drawRect(0f, 0f, 1000f, 1000f, cornerP);
            float t = now;
            c.save();
            c.translate(500f + (float) Math.sin(t * 0.0007) * 260f, 330f + (float) Math.cos(t * 0.0009) * 120f);
            c.drawCircle(0f, 0f, 320f, lightP);
            c.restore();
            float bob = (float) Math.sin(t * 0.003) * 10f;
            float sx = (float) Math.sin(t * 0.0013) * 6f;
            float wig = (float) Math.sin(t * 0.0035) * 5f;
            c.translate(0f, bob);
            for (int i = 3; i >= 1; i--) {
                c.save();
                c.translate(i * 4f + sx * i * 0.5f, i * 6f);
                sil(c, extP, extS, extS, false, wig);
                c.restore();
            }
            sil(c, bodyP, antLP, antRP, true, wig);
            // চোখ (পলক)
            float cyc = t % 3600f;
            float sy = 1f;
            if (cyc > 3400f) sy = 1f - 0.9f * (float) Math.sin((cyc - 3400f) / 200f * 3.1416f);
            c.save();
            c.translate(380f, 396f);
            c.scale(1f, sy);
            c.drawCircle(0f, 0f, 35f, eyeP);
            c.restore();
            c.save();
            c.translate(620f, 396f);
            c.scale(1f, sy);
            c.drawPath(oct, eyeP);
            c.restore();
            // APK লেখা + শাইন
            c.drawText("APK", 500f, txtY, txtP);
            float c2 = t % 4000f;
            if (c2 < 1500f) {
                m.setTranslate(220f + c2 / 1500f * 640f - 170f, 0f);
                glintG.setLocalMatrix(m);
                c.drawText("APK", 500f, txtY, glintP);
            }
            // ঝিলিক
            float tw1 = 0.5f + 0.5f * (float) Math.sin(t * 0.004);
            starW.setAlpha((int) (90 + 165 * tw1));
            c.save();
            c.translate(345f, 745f);
            c.scale(22f * (0.6f + 0.4f * tw1), 22f * (0.6f + 0.4f * tw1));
            c.drawPath(STAR, starW);
            c.restore();
            float tw2 = 0.5f + 0.5f * (float) Math.sin(t * 0.0047 + 2f);
            starW.setAlpha((int) (90 + 165 * tw2));
            c.save();
            c.translate(668f, 700f);
            c.scale(18f * (0.6f + 0.4f * tw2), 18f * (0.6f + 0.4f * tw2));
            c.drawPath(STAR, starW);
            c.restore();
            c.restoreToCount(sv);
        }

        @Override
        void paint(Canvas c, long now) {
            float fy = (float) Math.sin(now * 0.0022) * 4f;
            c.save();
            c.translate(dw / 2f, dh / 2f + fy);
            c.drawCircle(0f, 0f, R * 1.18f, glowP);
            if (cur == 1 && shApp != null) {
                float k = (2f * R) / 256f;
                m.setScale(k, k);
                m.postTranslate(-R, -R);
                shApp.setLocalMatrix(m);
                fillP.setShader(shApp);
                c.drawCircle(0f, 0f, R, fillP);
            } else {
                drawRobot(c, now);
            }
            c.save();
            c.rotate((now % 6000L) * 0.06f);
            c.drawCircle(0f, 0f, R + 1f, ringP);
            c.restore();
            c.restore();
        }
    }

    // ===================== ফিচার লাইন =====================
    static class FeatureRow extends AView {
        final String text;
        final int type;
        final Paint tp = P(0xFF1B2B3A);
        final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint whiteS = stroke(0xFFFFFFFF, 0.2f);
        final Paint facetP = stroke(0x99FFFFFF, 0.07f);
        final Paint darkP = P(0xFF168F6C);
        final float baseY;

        FeatureRow(Context c, float x, float y, float w, float h, String t, int ty) {
            super(c, x, y, w, h);
            text = t == null ? "" : t;
            type = ty;
            fillP.setStyle(Paint.Style.FILL);
            fillP.setShader(new LinearGradient(0f, -1f, 0f, 1f, 0xFF8BE05A, 0xFF1FB89A, Shader.TileMode.CLAMP));
            strokeP.setStyle(Paint.Style.STROKE);
            strokeP.setStrokeWidth(0.26f);
            strokeP.setStrokeCap(Paint.Cap.ROUND);
            strokeP.setStrokeJoin(Paint.Join.ROUND);
            strokeP.setShader(new LinearGradient(-1f, 0f, 1f, 0f, 0xFF8BE05A, 0xFF1FB89A, Shader.TileMode.CLAMP));
            tp.setTypeface(TF_MED);
            float size = 31f;
            tp.setTextSize(size);
            float avail = w - 86f - 8f;
            float m0 = tp.measureText(text);
            if (m0 > avail && m0 > 0f) tp.setTextSize(size * avail / m0);
            baseY = h / 2f - (tp.ascent() + tp.descent()) / 2f;
        }

        @Override
        void paint(Canvas c, long now) {
            c.save();
            c.translate(40f, dh / 2f);
            if (type >= 4) {
                float cpulse = 1f + 0.16f * Math.max(0f, (float) Math.sin(now * 0.0022 + type * 1.7));
                float rot = (float) Math.sin(now * 0.0017 + type * 1.1) * 8f;
                c.rotate(rot);
                float k = 22f * cpulse;
                c.scale(k, k);
                c.drawCircle(0f, 0f, 0.92f, fillP);
                c.drawPath(CHECK, whiteS);
            } else {
                float pulse = 1f + 0.07f * (float) Math.sin(now * 0.004 + type * 1.3);
                float k = 22f * pulse;
                c.scale(k, k);
                if (type == 0) {
                    c.drawPath(SHIELD, fillP);
                    c.drawPath(CHECK, whiteS);
                } else if (type == 1) {
                    c.drawPath(PLANE_A, fillP);
                    c.drawPath(PLANE_B, darkP);
                } else if (type == 2) {
                    c.drawPath(GEM, fillP);
                    c.drawPath(FACETS, facetP);
                } else {
                    c.scale(1.15f, 1.15f);
                    c.drawPath(INF, strokeP);
                }
            }
            c.restore();
            c.drawText(text, 86f, baseY, tp);
        }
    }

    // ===================== JOIN বাটন =====================
    static class ButtonView extends AView {
        final float PH;
        final String text;
        final Paint shadow = P(0x5514A58E);
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint gloss = P(0x30FFFFFF);
        final Paint border = stroke(0x99FFFFFF, 2.5f);
        final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint txt = P(0xFFFFFFFF);
        final Paint circ = P(0xFFFFFFFF);
        final Paint planeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint planeD = P(0xFF14937A);
        final Paint dlP = stroke(0xFF0E7A64, 0.22f);
        final boolean download;
        final LinearGradient shineG;
        final Matrix m = new Matrix();
        final RectF r = new RectF();
        Runnable onClick;
        boolean down;

        ButtonView(Context c, float x, float y, float w, float h, String t, boolean dl) {
            super(c, x, y, w, h);
            PH = h - 14f;
            text = t == null ? "" : t;
            download = dl;
            setCameraDistance(c.getResources().getDisplayMetrics().density * 9000f);
            fill.setShader(new LinearGradient(0f, 0f, w, 0f, new int[]{0xFF9BEF52, 0xFF45D69A, 0xFF12BDB3},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            shineG = new LinearGradient(0f, 0f, 120f, 0f, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null,
                    Shader.TileMode.CLAMP);
            shine.setShader(shineG);
            planeP.setShader(new LinearGradient(0f, -1f, 0f, 1f, 0xFF63D96B, 0xFF14B8A0, Shader.TileMode.CLAMP));
            txt.setTypeface(TF_BLACK);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setShadowLayer(3f, 0f, 2f, 0x4000665A);
            float size = 46f;
            txt.setTextSize(size);
            float avail = w - 170f;
            float m0 = txt.measureText(text);
            if (m0 > avail && m0 > 0f) txt.setTextSize(size * avail / m0);
        }

        @Override
        void paint(Canvas c, long now) {
            float rad = PH / 2f;
            r.set(0f, 9f, dw, 9f + PH);
            c.drawRoundRect(r, rad, rad, shadow);
            r.set(0f, 0f, dw, PH);
            c.drawRoundRect(r, rad, rad, fill);
            r.set(12f, 6f, dw - 12f, PH * 0.5f);
            c.drawRoundRect(r, 40f, 40f, gloss);
            r.set(1.25f, 1.25f, dw - 1.25f, PH - 1.25f);
            c.drawRoundRect(r, rad, rad, border);
            float p = (now % 2600L) / 2600f;
            m.setTranslate(-120f + p * (dw + 240f), 0f);
            shineG.setLocalMatrix(m);
            r.set(0f, 0f, dw, PH);
            c.drawRoundRect(r, rad, rad, shine);
            float by = PH / 2f - (txt.ascent() + txt.descent()) / 2f;
            c.drawText(text, dw * 0.43f, by, txt);
            float cx = dw - 84f;
            float cy = PH / 2f;
            c.drawCircle(cx, cy, 34f, circ);
            float drift = (float) Math.sin(now * 0.004) * 2.2f;
            c.save();
            c.translate(cx + drift - 1f, cy - drift + 1f);
            c.scale(19f, 19f);
            if (download) {
                c.drawPath(DL_ARROW, dlP);
                c.drawPath(DL_TRAY, dlP);
            } else {
                c.drawPath(PLANE_A, planeP);
                c.drawPath(PLANE_B, planeD);
            }
            c.restore();
        }

        void release() {
            animate().setStartDelay(0L).scaleX(1f).scaleY(1f).rotationX(0f).setDuration(380L)
                    .setInterpolator(new OvershootInterpolator(3.2f)).start();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                down = true;
                animate().cancel();
                animate().setStartDelay(0L).scaleX(0.92f).scaleY(0.92f).rotationX(16f).setDuration(90L)
                        .setInterpolator(new DecelerateInterpolator()).start();
                return true;
            }
            if (a == MotionEvent.ACTION_UP) {
                boolean inside = e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight();
                boolean was = down;
                down = false;
                release();
                if (was && inside && onClick != null) onClick.run();
                return true;
            }
            if (a == MotionEvent.ACTION_CANCEL) {
                down = false;
                release();
                return true;
            }
            return down;
        }
    }

    // ===================== ভার্সন পিল (CURRENT vs NEW) =====================
    static class VersionPillView extends AView {
        final String cur, neu;
        final Paint pillA = P(0x3DFFFFFF);
        final Paint pillB = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint rimA = stroke(0x70FFFFFF, 2f);
        final Paint rimB = stroke(0x99FFFFFF, 2f);
        final Paint txtA = P(0xFF4C7C68);
        final Paint txtB = P(0xFFFFFFFF);
        final Paint lblA = P(0xFF4C7C68);
        final Paint lblB = P(0xFF1E8F62);
        final Paint arrowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF ra = new RectF();
        final RectF rb = new RectF();
        final float pillW, pillH;

        VersionPillView(Context c, float x, float y, float w, float h, String curV, String newV) {
            super(c, x, y, w, h);
            cur = "v" + ((curV == null || curV.length() == 0) ? "?" : curV);
            neu = "v" + ((newV == null || newV.length() == 0) ? "?" : newV);
            pillB.setShader(new LinearGradient(0f, 0f, 260f, 0f, 0xFF59E08A, 0xFF18B5A6, Shader.TileMode.CLAMP));
            txtA.setTypeface(TF_BOLD);
            txtA.setTextSize(30f);
            txtA.setTextAlign(Paint.Align.CENTER);
            txtB.setTypeface(TF_BLACK);
            txtB.setTextSize(32f);
            txtB.setTextAlign(Paint.Align.CENTER);
            lblA.setTypeface(TF_MED);
            lblA.setTextSize(19f);
            lblA.setTextAlign(Paint.Align.CENTER);
            lblB.setTypeface(TF_MED);
            lblB.setTextSize(19f);
            lblB.setTextAlign(Paint.Align.CENTER);
            arrowP.setStyle(Paint.Style.STROKE);
            arrowP.setStrokeWidth(5f);
            arrowP.setStrokeCap(Paint.Cap.ROUND);
            arrowP.setColor(0xFF3FAE86);
            pillW = w * 0.42f;
            pillH = h * 0.46f;
        }

        @Override
        void paint(Canvas c, long now) {
            float midY = dh * 0.64f;
            ra.set(0f, midY - pillH / 2f, pillW, midY + pillH / 2f);
            c.drawRoundRect(ra, pillH / 2f, pillH / 2f, pillA);
            c.drawRoundRect(ra, pillH / 2f, pillH / 2f, rimA);
            c.drawText("CURRENT", pillW / 2f, midY - pillH / 2f - 13f, lblA);
            c.drawText(cur, pillW / 2f, midY + 11f, txtA);

            float rx0 = dw - pillW;
            rb.set(rx0, midY - pillH / 2f, dw, midY + pillH / 2f);
            c.drawRoundRect(rb, pillH / 2f, pillH / 2f, pillB);
            c.drawRoundRect(rb, pillH / 2f, pillH / 2f, rimB);
            c.drawText("NEW", rx0 + pillW / 2f, midY - pillH / 2f - 13f, lblB);
            c.drawText(neu, rx0 + pillW / 2f, midY + 11f, txtB);

            float cx0 = pillW + 12f;
            float cx1 = rx0 - 12f;
            float pulse = 0.5f + 0.5f * (float) Math.sin(now * 0.005);
            arrowP.setAlpha((int) (150 + 100 * pulse));
            if (cx1 > cx0) {
                c.drawLine(cx0, midY, cx1, midY, arrowP);
                c.drawLine(cx1 - 14f, midY - 10f, cx1, midY, arrowP);
                c.drawLine(cx1 - 14f, midY + 10f, cx1, midY, arrowP);
            }
        }
    }

    // ===================== Skip / পরে মনে করিয়ে দিন =====================
    static class SkipView extends AView {
        final String text;
        final Paint tp = P(0xFF3FAE86);
        final float baseY;
        Runnable onClick;

        SkipView(Context c, float x, float y, float w, float h, String t) {
            super(c, x, y, w, h);
            text = t == null ? "" : t;
            tp.setTypeface(TF_MED);
            tp.setTextAlign(Paint.Align.CENTER);
            float size = 28f;
            tp.setTextSize(size);
            float avail = w - 20f;
            float m0 = tp.measureText(text);
            if (m0 > avail && m0 > 0f) tp.setTextSize(size * avail / m0);
            baseY = h / 2f - (tp.ascent() + tp.descent()) / 2f;
        }

        @Override
        void paint(Canvas c, long now) {
            float a = 0.6f + 0.4f * (float) Math.sin(now * 0.0025);
            tp.setAlpha((int) (255 * a));
            c.drawText(text, dw / 2f, baseY, tp);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) return true;
            if (a == MotionEvent.ACTION_UP) {
                boolean inside = e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight();
                if (inside && onClick != null) onClick.run();
                return true;
            }
            return false;
        }
    }

    // ===================== Remind Time পিকার (Update মোডে) =====================
    static class PickerView extends AView {
        final int count;
        final String[] labels;
        final Runnable[] picks;
        final RectF[] chipRects;
        final RectF cancelRect = new RectF();
        final RectF full = new RectF();
        final Paint bgP = P(0xF0163024);
        final Paint bgRim = stroke(0x80FFFFFF, 2.5f);
        final Paint chipP = P(0x26FFFFFF);
        final Paint chipRim = stroke(0x60FFFFFF, 2f);
        final Paint chipTxt = P(0xFFFFFFFF);
        final Paint titleTxt = P(0xFFEAFFF2);
        final Paint cancelTxt = P(0xFFBFE8D6);
        final Paint clockRing = stroke(0xFF6BE3A8, 5f);
        final Paint clockHand = stroke(0xFFFFFFFF, 4f);
        Runnable onCancel;
        int downIdx = -3;

        PickerView(Context c, float x, float y, float w, float h, Upd data) {
            super(c, x, y, w, h);
            count = data == null ? 1 : Math.max(1, Math.min(4, data.remindCount));
            labels = new String[count];
            picks = new Runnable[count];
            chipRects = new RectF[count];
            for (int i = 0; i < count; i++) {
                String lb = (data != null && data.remindLbl[i] != null) ? data.remindLbl[i] : "";
                labels[i] = lb;
                chipRects[i] = new RectF();
            }
            full.set(0f, 0f, w, h);
            chipTxt.setTypeface(TF_BOLD);
            chipTxt.setTextAlign(Paint.Align.CENTER);
            chipTxt.setTextSize(30f);
            titleTxt.setTypeface(TF_MED);
            titleTxt.setTextAlign(Paint.Align.CENTER);
            titleTxt.setTextSize(28f);
            cancelTxt.setTypeface(TF_MED);
            cancelTxt.setTextAlign(Paint.Align.CENTER);
            cancelTxt.setTextSize(28f);
            clockRing.setStrokeCap(Paint.Cap.ROUND);
            clockHand.setStrokeCap(Paint.Cap.ROUND);

            float top = 150f;
            float chipH = 86f;
            float gap = 18f;
            for (int i = 0; i < count; i++) {
                float cy0 = top + i * (chipH + gap);
                chipRects[i].set(60f, cy0, w - 60f, cy0 + chipH);
            }
            float cy0 = top + count * (chipH + gap) + 10f;
            cancelRect.set(60f, cy0, w - 60f, cy0 + 70f);
        }

        int hitTest(float x, float y) {
            for (int i = 0; i < count; i++) if (chipRects[i].contains(x, y)) return i;
            if (cancelRect.contains(x, y)) return -2;
            return -3;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                downIdx = hitTest(e.getX(), e.getY());
                return true;
            }
            if (a == MotionEvent.ACTION_UP) {
                int idx = hitTest(e.getX(), e.getY());
                if (idx == downIdx) {
                    if (idx == -2) {
                        if (onCancel != null) onCancel.run();
                    } else if (idx >= 0 && idx < picks.length && picks[idx] != null) {
                        picks[idx].run();
                    }
                }
                downIdx = -3;
                return true;
            }
            return a == MotionEvent.ACTION_CANCEL;
        }

        @Override
        void paint(Canvas c, long now) {
            c.drawRoundRect(full, 76f, 76f, bgP);
            c.drawRoundRect(full, 76f, 76f, bgRim);

            float ccx = dw / 2f;
            float ccy = 70f;
            c.drawCircle(ccx, ccy, 46f, clockRing);
            float ang = (now % 6000L) / 6000f * 6.2832f;
            c.drawLine(ccx, ccy, ccx + (float) Math.sin(ang) * 30f, ccy - (float) Math.cos(ang) * 30f, clockHand);
            c.drawLine(ccx, ccy, ccx + (float) Math.sin(ang * 0.084f) * 18f, ccy - (float) Math.cos(ang * 0.084f) * 18f, clockHand);

            c.drawText("Remind me in", dw / 2f, 128f, titleTxt);

            float pulse = 0.5f + 0.5f * (float) Math.sin(now * 0.004);
            for (int i = 0; i < count; i++) {
                RectF r = chipRects[i];
                chipP.setAlpha(downIdx == i ? 70 : 38);
                c.drawRoundRect(r, 24f, 24f, chipP);
                chipRim.setAlpha((int) (110 + 60 * pulse));
                c.drawRoundRect(r, 24f, 24f, chipRim);
                float ty = r.top + (r.bottom - r.top) / 2f - (chipTxt.ascent() + chipTxt.descent()) / 2f;
                c.drawText(labels[i], dw / 2f, ty, chipTxt);
            }
            float cty = cancelRect.top + (cancelRect.bottom - cancelRect.top) / 2f - (cancelTxt.ascent() + cancelTxt.descent()) / 2f;
            c.drawText("Cancel", dw / 2f, cty, cancelTxt);
        }
    }

    // ===================== ক্রেডিট =====================
    static class CreditView extends AView {
        final String txt;
        final Paint pill = P(0x99F0FFF8);
        final Paint rim = stroke(0xA0FFFFFF, 2f);
        final Paint tp = P(0xFF3FAE86);
        final Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final LinearGradient gl;
        final Matrix m = new Matrix();
        final RectF r = new RectF();
        final float baseY;

        CreditView(Context c, float x, float y, float w, float h) {
            super(c, x, y, w, h);
            txt = zq7();
            tp.setTypeface(TF_MED);
            tp.setTextAlign(Paint.Align.CENTER);
            float size = 26f;
            tp.setTextSize(size);
            float avail = w - 36f;
            float m0 = tp.measureText(txt);
            if (m0 > avail && m0 > 0f) tp.setTextSize(size * avail / m0);
            baseY = h / 2f - (tp.ascent() + tp.descent()) / 2f;
            gl = new LinearGradient(0f, 0f, 80f, 0f, new int[]{0x00FFFFFF, 0x80FFFFFF, 0x00FFFFFF}, null,
                    Shader.TileMode.CLAMP);
            glint.setShader(gl);
        }

        boolean verify() {
            return getVisibility() == View.VISIBLE && isShown() && getAlpha() > 0.3f
                    && tp.getTextSize() >= 8f && txt != null && xr3(txt) == m2x
                    && getWidth() >= 8 && getHeight() >= 8;
        }

        @Override
        void paint(Canvas c, long now) {
            float rad = dh / 2f;
            r.set(0f, 0f, dw, dh);
            c.drawRoundRect(r, rad, rad, pill);
            r.set(1f, 1f, dw - 1f, dh - 1f);
            c.drawRoundRect(r, rad, rad, rim);
            float p = (now % 3400L) / 3400f;
            m.setTranslate(-80f + p * (dw + 80f), 0f);
            gl.setLocalMatrix(m);
            r.set(0f, 0f, dw, dh);
            c.drawRoundRect(r, rad, rad, glint);
            c.drawText(txt, dw / 2f, baseY, tp);
        }
    }

    // ===================== ছোঁয়ার ইফেক্ট (পাতা ঝরা + কাঁচ পাতলা) =====================
    static class Fx {
        boolean alive, down, mini;
        float x, y, r, r0, grow, f;
        long born, up;
        int kind, col, rings, n;
        final Path hole = new Path();
        final float[] pa = new float[10];
        final float[] ps = new float[10];
        final float[] pr = new float[10];
        final float[] psp = new float[10];
        final float[] pz = new float[10];
        final float[] pd = new float[10];
    }

    // ===================== কার্ডের পেছন + সাজসজ্জা =====================
    static class CardBg extends AView {
        static final float[] SX = {95f, 870f, 884f, 52f, 700f, 400f, 860f, 130f, 520f};
        static final float[] SY = {115f, 330f, 690f, 960f, 1078f, 26f, 880f, 1040f, 1086f};
        static final float[] SZ = {26f, 16f, 22f, 12f, 14f, 11f, 11f, 10f, 9f};
        static final float[] SPX = {845f, 850f, 157f, 52f};
        static final float[] SPY = {413f, 737f, 985f, 560f};
        static final float[] SPR = {44f, 21f, 18f, 10f};
        // x, y, কোণ, দৈর্ঘ্য, রঙ
        static final float[][] LV = {
                {787f, 180f, -46f, 180f, 0f}, {787f, 180f, 41f, 140f, 1f}, {787f, 180f, 150f, 125f, 2f},
                {127f, 925f, -55f, 145f, 0f}, {127f, 925f, -112f, 125f, 1f}, {127f, 925f, -18f, 90f, 2f}};
        static final float LIFE = 380f;
        static final long FXLIFE = 520L;

        final int mode;
        final Paint outerP = P(0xFFFFFFFF);
        final Paint innerP = P(0xFFFFFFFF);
        final Paint shadowP = P(0xFF2BC4A5);
        final Paint rimP = stroke(0xC8FFFFFF, 3f);
        final Paint innerRimP = stroke(0x66FFFFFF, 2f);
        final Paint panelP = P(0x73E9F9F0);
        final Paint panelRimP = stroke(0x80FFFFFF, 2.5f);
        final Paint ringP = stroke(0xFFFFFFFF, 3f);
        final Paint veinP = stroke(0x5AFFFFFF, 3.5f);
        final Paint sphP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint hiP = P(0x99FFFFFF);
        final Paint starP = P(0xFFFFFFFF);
        final Paint[] leafP = new Paint[3];
        final Path inner = new Path();
        final RectF card = new RectF(40f, 40f, 867f, 1055f);
        final RectF panel = new RectF(115f, 437f, 792f, 782f);
        final RectF rr = new RectF();
        final Fx[] fx = new Fx[18];
        final Fx[] holes = new Fx[18];
        final Fx[] held = new Fx[10];
        final float[] lastX = new float[10];
        final float[] lastY = new float[10];
        final float[] tmx = new float[7];
        final float[] tmy = new float[7];
        final Random rnd = new Random();
        final Paint layerP = P(0xFFFFFFFF);
        final Paint layerRim = stroke(0xFFFFFFFF, 2f);
        final Paint sheenP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Matrix sheenM = new Matrix();
        final LinearGradient sheenG;
        float px, py;
        long pNow;

        // ---- আপডেট মোডের আকাশ/পাহাড়/পাখি দৃশ্য ----
        final Path sky = new Path();
        final Paint skyP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint cloudP = P(0xCCFFFFFF);
        final Paint[] mtP = new Paint[3];
        final Path[] mtPath = new Path[3];
        final Paint treeTrunk = P(0xFF6B4A33);
        final Paint treeLeaf = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint birdP = stroke(0xFF2B2B33, 4f);
        final RectF panel2 = new RectF(115f, 600f, 792f, 830f);
        final Paint panel2P = P(0xDFF7FFFA);
        final Paint panel2RimP = stroke(0x90FFFFFF, 2.5f);

        CardBg(Context c, int md) {
            super(c, 0f, 0f, DW, DH);
            mode = md;
            outerP.setShader(new LinearGradient(40f, 40f, 867f, 1055f,
                    new int[]{0xF2FFFFFF, 0xE8EAFBF3, 0xE2B6F2DF, 0xE28FE9D5}, new float[]{0f, 0.45f, 0.82f, 1f},
                    Shader.TileMode.CLAMP));
            innerP.setShader(new LinearGradient(0f, 78f, 0f, 1020f,
                    new int[]{0xFAFFFFFF, 0xF6F6FFFA, 0xEDE4FAF0}, null, Shader.TileMode.CLAMP));
            sphP.setShader(new RadialGradient(-30f, -34f, 150f, new int[]{0xFFEAFFE2, 0xFF63DE8E, 0xFF1DB38C},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            int[] c0 = {0xFFC4F59B, 0xFF9BEA8A, 0xFFB5F2C9};
            int[] c1 = {0xFF39B968, 0xFF22A55C, 0xFF35C3A1};
            for (int i = 0; i < 3; i++) {
                leafP[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
                leafP[i].setShader(new LinearGradient(-30f, 0f, 30f, -100f, c0[i], c1[i], Shader.TileMode.CLAMP));
            }
            veinP.setStrokeCap(Paint.Cap.ROUND);
            inner.moveTo(62f, 135f);
            inner.quadTo(62f, 78f, 118f, 78f);
            inner.cubicTo(330f, 78f, 430f, 128f, 540f, 124f);
            inner.cubicTo(650f, 120f, 700f, 78f, 790f, 78f);
            inner.quadTo(845f, 78f, 845f, 135f);
            inner.lineTo(845f, 950f);
            inner.cubicTo(790f, 985f, 680f, 1010f, 560f, 1000f);
            inner.cubicTo(420f, 990f, 300f, 1030f, 180f, 1020f);
            inner.quadTo(62f, 1010f, 62f, 960f);
            inner.close();
            for (int i = 0; i < fx.length; i++) fx[i] = new Fx();
            sheenG = new LinearGradient(0f, 0f, 200f, 0f, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null,
                    Shader.TileMode.CLAMP);
            sheenP.setShader(sheenG);

            sky.moveTo(62f, 135f);
            sky.quadTo(62f, 78f, 118f, 78f);
            sky.lineTo(790f, 78f);
            sky.quadTo(845f, 78f, 845f, 135f);
            sky.lineTo(845f, 330f);
            sky.quadTo(650f, 380f, 453f, 350f);
            sky.quadTo(260f, 380f, 62f, 330f);
            sky.close();
            skyP.setShader(new LinearGradient(0f, 78f, 0f, 360f, 0xFF8FD1F0, 0xFFEAF8E0, Shader.TileMode.CLAMP));
            mtP[0] = P(0xFFBFD8EA);
            mtP[1] = P(0xFF9FC6B8);
            mtP[2] = P(0xFF4F8F6B);
            mtPath[0] = buildMtn(new float[]{62f, 255f, 160f, 290f, 260f, 250f, 360f, 300f, 453f, 260f, 560f, 305f, 660f, 250f, 760f, 290f, 845f, 255f}, 350f);
            mtPath[1] = buildMtn(new float[]{62f, 295f, 180f, 325f, 300f, 285f, 453f, 330f, 600f, 280f, 730f, 320f, 845f, 290f}, 355f);
            mtPath[2] = buildMtn(new float[]{62f, 325f, 220f, 355f, 380f, 315f, 453f, 350f, 600f, 310f, 760f, 350f, 845f, 320f}, 362f);
        }

        static Path buildMtn(float[] pts, float baseY) {
            Path p = new Path();
            p.moveTo(pts[0], baseY);
            for (int i = 0; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
            p.lineTo(pts[pts.length - 2], baseY);
            p.close();
            return p;
        }

        void drawCloud(Canvas c, float cx, float cy, float s, int a) {
            cloudP.setAlpha((int) (0xCC * a / 255));
            c.drawCircle(cx - 18f * s, cy, 14f * s, cloudP);
            c.drawCircle(cx, cy - 8f * s, 18f * s, cloudP);
            c.drawCircle(cx + 18f * s, cy, 13f * s, cloudP);
            c.drawCircle(cx, cy + 4f * s, 15f * s, cloudP);
        }

        void drawTree(Canvas c, float bx, float by, float scale, float swayDeg, int a) {
            treeTrunk.setAlpha(a);
            c.save();
            c.translate(bx, by);
            c.rotate(swayDeg);
            c.drawRect(-3f * scale, -40f * scale, 3f * scale, 0f, treeTrunk);
            treeLeaf.setColor(0xFF3FA862);
            treeLeaf.setAlpha(a);
            c.drawCircle(0f, -52f * scale, 16f * scale, treeLeaf);
            treeLeaf.setColor(0xFF59C77D);
            treeLeaf.setAlpha(a);
            c.drawCircle(-10f * scale, -42f * scale, 12f * scale, treeLeaf);
            c.drawCircle(10f * scale, -42f * scale, 12f * scale, treeLeaf);
            c.restore();
        }

        void drawBird(Canvas c, float x, float y, float wingSpread, int a) {
            birdP.setAlpha(a);
            c.save();
            c.translate(x, y);
            c.drawLine(0f, 0f, -14f, -wingSpread, birdP);
            c.drawLine(0f, 0f, 14f, -wingSpread, birdP);
            c.restore();
        }

        void drawUpdateInner(Canvas c, int a) {
            skyP.setAlpha(a);
            int sv = c.save();
            c.clipPath(sky);
            c.drawPath(sky, skyP);
            float loopW = 900f;
            drawCloud(c, 62f + ((pNow * 0.012f) % loopW), 120f, 1f, a);
            drawCloud(c, 62f + ((pNow * 0.008f + 420f) % loopW), 168f, 0.72f, a);
            for (int i = 0; i < 3; i++) {
                mtP[i].setAlpha(a);
                c.drawPath(mtPath[i], mtP[i]);
            }
            float swayL = (float) Math.sin(pNow * 0.0016) * 4f;
            float swayR = (float) Math.sin(pNow * 0.0016 + 2f) * 4f;
            drawTree(c, 108f, 345f, 1f, swayL, a);
            drawTree(c, 800f, 338f, 0.85f, swayR, a);
            for (int i = 0; i < 3; i++) {
                float speed = 0.05f + i * 0.016f;
                float bx = -60f + ((pNow * speed + i * 320f) % 950f);
                float by = 118f + i * 34f + (float) Math.sin(pNow * 0.002 + i) * 9f;
                float wing = 5f + 6f * (0.5f + 0.5f * (float) Math.sin(pNow * 0.012 + i * 2f));
                drawBird(c, bx, by, wing, a);
            }
            c.restoreToCount(sv);

            panel2P.setAlpha((int) (0xDF * a / 255));
            c.drawRoundRect(panel2, 40f, 40f, panel2P);
            panel2RimP.setAlpha((int) (0x90 * a / 255));
            c.drawRoundRect(panel2, 40f, 40f, panel2RimP);
        }

        void drawCard(Canvas c, int a) {
            outerP.setAlpha(a);
            c.drawRoundRect(card, 80f, 80f, outerP);
            if (mode == MODE_UPDATE) {
                drawUpdateInner(c, a);
            } else {
                innerP.setAlpha(a);
                panelP.setAlpha((0x73 * a) / 255);
                innerRimP.setAlpha((0x66 * a) / 255);
                panelRimP.setAlpha((0x80 * a) / 255);
                c.drawPath(inner, innerP);
                c.drawPath(inner, innerRimP);
                c.drawRoundRect(panel, 44f, 44f, panelP);
                c.drawRoundRect(panel, 44f, 44f, panelRimP);
            }
            rimP.setAlpha((0xC8 * a) / 255);
            c.drawRoundRect(card, 80f, 80f, rimP);
        }

        // ---------- touch ----------
        void touch(MotionEvent ev) {
            int a = ev.getActionMasked();
            long now = AnimationUtils.currentAnimationTimeMillis();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = ev.getActionIndex();
                int id = ev.getPointerId(i);
                if (id >= 0 && id < 10) {
                    held[id] = spawn(ev.getX(i) / S, ev.getY(i) / S, false, now);
                    lastX[id] = ev.getX(i);
                    lastY[id] = ev.getY(i);
                }
            } else if (a == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < ev.getPointerCount(); i++) {
                    int id = ev.getPointerId(i);
                    if (id < 0 || id >= 10) continue;
                    Fx f = held[id];
                    if (f == null || !f.alive || !f.down) continue;
                    float x = ev.getX(i);
                    float y = ev.getY(i);
                    f.x = x / S;
                    f.y = y / S;
                    float ddx = x - lastX[id];
                    float ddy = y - lastY[id];
                    float lim = 34f * S;
                    if (ddx * ddx + ddy * ddy > lim * lim) {
                        spawn(x / S, y / S, true, now);
                        lastX[id] = x;
                        lastY[id] = y;
                    }
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
                int id = ev.getPointerId(ev.getActionIndex());
                if (id >= 0 && id < 10) release(id, now);
            } else if (a == MotionEvent.ACTION_CANCEL) {
                for (int id = 0; id < 10; id++) release(id, now);
            }
        }

        void release(int id, long now) {
            Fx f = held[id];
            held[id] = null;
            if (f != null && f.alive && f.down) {
                f.down = false;
                f.up = now;
            }
        }

        Fx spawn(float x, float y, boolean mini, long now) {
            Fx f = null;
            for (int i = 0; i < fx.length; i++) {
                if (!fx[i].alive) {
                    f = fx[i];
                    break;
                }
            }
            if (f == null) {
                long best = Long.MAX_VALUE;
                for (int i = 0; i < fx.length; i++) {
                    long key = fx[i].born + (fx[i].down ? 100000000L : 0L);
                    if (key < best) {
                        best = key;
                        f = fx[i];
                    }
                }
            }
            f.alive = true;
            f.x = x;
            f.y = y;
            f.born = now;
            f.up = now;
            f.down = !mini;
            f.mini = mini;
            f.f = 0f;
            f.kind = rnd.nextInt(3);
            f.col = rnd.nextInt(3);
            f.rings = mini ? 0 : 1 + rnd.nextInt(3);
            f.r0 = mini ? 14f + rnd.nextFloat() * 10f : 28f + rnd.nextFloat() * 8f;
            f.grow = mini ? 0f : 62f;
            f.r = f.r0;
            // অনিয়মিত গোল আকার
            int n = 7;
            float off = rnd.nextFloat() * 6.28f;
            for (int i = 0; i < n; i++) {
                float ang = off + i * 6.2832f / n + (rnd.nextFloat() - 0.5f) * 0.35f;
                float rad = 0.78f + rnd.nextFloat() * 0.45f;
                tmx[i] = (float) Math.cos(ang) * rad;
                tmy[i] = (float) Math.sin(ang) * rad;
            }
            f.hole.reset();
            f.hole.moveTo((tmx[n - 1] + tmx[0]) / 2f, (tmy[n - 1] + tmy[0]) / 2f);
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                f.hole.quadTo(tmx[i], tmy[i], (tmx[i] + tmx[j]) / 2f, (tmy[i] + tmy[j]) / 2f);
            }
            f.hole.close();
            // পাতার কণা
            f.n = mini ? 3 : 9;
            for (int i = 0; i < f.n; i++) {
                if (f.kind == 0) {
                    f.pa[i] = rnd.nextFloat() * 6.2832f;
                    f.ps[i] = 160f + rnd.nextFloat() * 140f;
                } else if (f.kind == 1) {
                    f.pa[i] = -0.55f - rnd.nextFloat() * 2.0f;
                    f.ps[i] = 260f + rnd.nextFloat() * 160f;
                } else {
                    f.pa[i] = i * 2.4f;
                    f.ps[i] = 90f + i * 26f;
                }
                f.pr[i] = rnd.nextFloat() * 360f;
                f.psp[i] = (rnd.nextFloat() - 0.5f) * 540f;
                f.pz[i] = 26f + rnd.nextFloat() * 22f;
                f.pd[i] = i * (mini ? 20f : 14f);
            }
            return f;
        }

        // ---------- আঁকা ----------
        @Override
        void paint(Canvas c, long now) {
            pNow = now;
            float el = now - T0;
            // নরম ছায়া
            // সাদা স্তর (3D গভীরতা) - পেছনে ভেসে চলে
            for (int i = 0; i < 3; i++) {
                float d = i + 1;
                float ox = -px * d * 5f + (float) Math.sin(now * 0.0011 + i * 2f) * 2f;
                float oy = -py * d * 5f + (float) Math.cos(now * 0.0013 + i) * 2f;
                float inf = 6f + 7f * i;
                rr.set(40f - inf + ox, 40f - inf + oy, 867f + inf + ox, 1055f + inf + oy);
                layerP.setAlpha(62 - i * 14);
                c.drawRoundRect(rr, 80f + inf, 80f + inf, layerP);
                layerRim.setAlpha(150 - i * 35);
                c.drawRoundRect(rr, 80f + inf, 80f + inf, layerRim);
            }
            float shx = -px * 12f;
            shadowP.setAlpha(16);
            rr.set(34f + shx, 52f, 873f + shx, 1077f);
            c.drawRoundRect(rr, 92f, 92f, shadowP);
            shadowP.setAlpha(22);
            rr.set(38f + shx, 48f, 869f + shx, 1069f);
            c.drawRoundRect(rr, 88f, 88f, shadowP);
            shadowP.setAlpha(30);
            rr.set(42f + shx, 46f, 865f + shx, 1062f);
            c.drawRoundRect(rr, 84f, 84f, shadowP);

            // ইফেক্ট হালনাগাদ
            int nh = 0;
            for (int i = 0; i < fx.length; i++) {
                Fx f = fx[i];
                if (!f.alive) continue;
                long sb = now - f.born;
                if (sb > FXLIFE) {
                    f.alive = false;
                    continue;
                }
                float gt = f.down ? (float) sb : (float) (f.up - f.born);
                f.r = f.r0 + f.grow * clamp(gt / 450f, 0f, 1f);
                f.f = clamp(sb / 80f, 0f, 1f) * clamp((FXLIFE - sb) / 220f, 0f, 1f);
                if (f.f > 0.01f) holes[nh++] = f;
            }

            if (nh == 0) {
                drawCard(c, 255);
            } else {
                int sv = c.save();
                for (int i = 0; i < nh; i++) clipOutHole(c, holes[i]);
                drawCard(c, 255);
                c.restoreToCount(sv);
                for (int i = 0; i < nh; i++) {
                    Fx f = holes[i];
                    int s2 = c.save();
                    c.translate(f.x, f.y);
                    c.scale(f.r, f.r);
                    c.clipPath(f.hole);
                    c.scale(1f / f.r, 1f / f.r);
                    c.translate(-f.x, -f.y);
                    drawCard(c, 255 - (int) (127f * f.f));
                    c.restoreToCount(s2);
                }
            }

            // কাঁচের ওপর চলমান আলো
            float sc0 = now % 5200L;
            if (sc0 < 1500f) {
                sheenM.setRotate(18f);
                sheenM.postTranslate(-250f + sc0 / 1500f * 1600f, 0f);
                sheenG.setLocalMatrix(sheenM);
                c.drawRoundRect(card, 80f, 80f, sheenP);
            }

            if (mode != MODE_UPDATE) {
                // গোলক
                for (int i = 0; i < SPX.length; i++) {
                    float pp = clamp((el - 650f - i * 110f) / 520f, 0f, 1f);
                    if (pp <= 0f) continue;
                    float sc = SPR[i] / 100f * outBack(pp);
                    float by = (float) Math.sin(now * 0.0016 + i * 1.7) * 4f;
                    c.save();
                    c.translate(SPX[i], SPY[i] + by);
                    c.scale(sc, sc);
                    c.drawCircle(0f, 0f, 100f, sphP);
                    c.drawCircle(-34f, -38f, 15f, hiP);
                    c.restore();
                }

                // পাতা
                for (int i = 0; i < LV.length; i++) {
                    float[] L = LV[i];
                    float pp = clamp((el - 520f - i * 85f) / 650f, 0f, 1f);
                    if (pp <= 0f) continue;
                    float e = outBack(pp);
                    float sway = (float) Math.sin(now * 0.0017 + i * 1.9) * 3f;
                    float k = L[3] / 100f * e;
                    c.save();
                    c.translate(L[0], L[1]);
                    c.rotate(L[2] + sway);
                    c.scale(k, k);
                    c.drawPath(LEAF, leafP[(int) L[4]]);
                    c.drawPath(VEIN, veinP);
                    c.restore();
                }

                // ঝিলিক
                for (int i = 0; i < SX.length; i++) {
                    float tw = 0.5f + 0.5f * (float) Math.sin(now * 0.003 + i * 1.9);
                    float sz = SZ[i] * (0.6f + 0.4f * tw);
                    starP.setAlpha((int) (110 + 145 * tw));
                    c.save();
                    c.translate(SX[i], SY[i]);
                    c.scale(sz, sz);
                    c.drawPath(STAR, starP);
                    c.restore();
                }
            }

            // ছোঁয়ার রিং আর পাতার কণা
            for (int i = 0; i < fx.length; i++) {
                Fx f = fx[i];
                if (!f.alive) continue;
                for (int k = 0; k < f.rings; k++) {
                    float ph = clamp((now - f.born - k * 100L) / 400f, 0f, 1f);
                    if (ph <= 0f || ph >= 1f) continue;
                    ringP.setAlpha((int) (190 * (1f - ph)));
                    ringP.setStrokeWidth(0.8f + 3.2f * (1f - ph));
                    c.drawCircle(f.x, f.y, f.r * (0.5f + 1.5f * ph), ringP);
                }
                float grav = f.kind == 1 ? 1000f : (f.kind == 0 ? 520f : 200f);
                for (int j = 0; j < f.n; j++) {
                    float tt = (now - f.born) - f.pd[j];
                    if (tt < 0f || tt >= LIFE) continue;
                    float ts = tt / 1000f;
                    float ang = f.pa[j];
                    if (f.kind == 2) ang += ts * 4f;
                    float px = f.x + (float) Math.cos(ang) * f.ps[j] * ts;
                    float py = f.y + (float) Math.sin(ang) * f.ps[j] * ts + 0.5f * grav * ts * ts;
                    float lf = tt / LIFE;
                    float av = lf < 0.12f ? lf / 0.12f : (1f - lf) / 0.88f;
                    int al = (int) clamp(255f * av, 0f, 255f);
                    if (al <= 2) continue;
                    float k = f.pz[j] / 100f * (0.4f + 0.6f * clamp(lf * 8f, 0f, 1f));
                    Paint lp = leafP[f.col];
                    lp.setAlpha(al);
                    c.save();
                    c.translate(px, py);
                    c.rotate(f.pr[j] + f.psp[j] * ts);
                    c.scale(k, k);
                    c.drawPath(LEAF, lp);
                    c.restore();
                }
            }
            for (int i = 0; i < 3; i++) leafP[i].setAlpha(255);
        }
    }
}