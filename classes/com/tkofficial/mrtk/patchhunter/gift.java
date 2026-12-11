package com.tkofficial.mrtk.patchhunter;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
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
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/*
 * ❄ TK GIFT — বরফের 3D ওয়েলকাম ডায়ালগ (অফলাইন, কোনো JSON নেই)
 * hook: invoke-static {p0}, Lcom/tkofficial/mrtk/patchhunter/gift;->show(Landroid/app/Activity;)V
 */
public final class gift {

    // ======================= কাস্টমাইজ অংশ (এগুলো বদলাবেন) =======================
    public static String CHANNEL_NAME = "[MR TK OFFICIAL]";          // চ্যানেলের নাম
    public static String MODDED_BY    = "MODDED BY: @MrTkOfficial 💤"; // নামের নিচের লেখা
    public static String JOIN_LINK    = "https://t.me/your_channel";   // জয়েন লিংক
    public static String BUTTON_TEXT  = "JOIN TELEGRAM";               // বাটনের লেখা
    public static String FEATURE_1    = "🌀 Unlocked All Premium Features"; // ফিচার লাইন (ফাঁকা "" দিলে লাইন বাদ)
    public static String FEATURE_2    = "✨ Click: JOIN TELEGRAM";
    public static String FEATURE_3    = "🔮 To Get Everything Premium Apps";
    public static String FEATURE_4    = "More + Lifetime";
    public static String HI_TEXT      = "Hi!";                          // পেঙ্গুইনের লেখা
    public static String LOGO_FILE    = "MrtkLogo.png";                 // assets ফোল্ডারের চ্যানেল লোগো
    public static int MAX_SHOW = 3;              // প্রথম কতবার অ্যাপ খুললে ডায়ালগ দেখাবে
    public static int JOIN_CLICKS_TO_CLOSE = 2;  // JOIN কতবার চাপলে ডায়ালগ বন্ধ হবে
    // ==========================================================================

    // ক্রেডিট লেখা লুকানো অবস্থায় আছে (বদলালে ডায়ালগ কাজ করবে না)
    private static final int[] CR = {4, 22, 228, 255, 207, 183, 135, 50, 109, 53, 73, 203, 209, 224, 137, 177};
    private static final int CRX = -1525660943;

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static boolean sDone = false;
    private static WeakReference<Dialog> sDlg;

    private gift() { }

    static float S(double x) { return (float) Math.sin(x); }
    static float C(double x) { return (float) Math.cos(x); }

    static String cr() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CR.length; i++) sb.append((char) (CR[i] ^ ((i * 29 + 0x47) & 0xFF)));
        return sb.toString();
    }

    static boolean ok(String s) {
        if (s == null || s.length() != CR.length) return false;
        int h = 0x811C9DC5;
        for (int i = 0; i < s.length(); i++) { h ^= s.charAt(i); h *= 16777619; }
        return (h ^ 0x6D2B79F5) == CRX;
    }

    // ========================== মূল মেথড (hook এটাকে ডাকে) ==========================
    public static void show(final Activity act) {
        try {
            if (act == null || sDone) return;
            final String credit = cr();
            if (!ok(credit)) return;
            final SharedPreferences sp = act.getSharedPreferences("tk_gift_mrtk", Context.MODE_PRIVATE);
            if (sp.getInt("n", 0) >= MAX_SHOW) return;
            sDone = true;
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override public void run() {
                    try {
                        if (act.isFinishing() || act.isDestroyed()) { sDone = false; return; }
                        build(act, credit);
                        sp.edit().putInt("n", sp.getInt("n", 0) + 1).apply();
                    } catch (Throwable t) { }
                }
            }, 400);
        } catch (Throwable t) { }
    }

    private static void build(final Activity act, final String credit) {
        Dialog old = sDlg != null ? sDlg.get() : null;
        if (old != null) safeDismiss(old);

        final Dialog dlg = new Dialog(act);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setCancelable(false);
        dlg.setCanceledOnTouchOutside(false);
        Window hw = dlg.getWindow();
        if (hw != null) hw.setFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);

        DisplayMetrics dm = act.getResources().getDisplayMetrics();
        final float den = dm.density;
        final ArrayList<Animator> anims = new ArrayList<Animator>();
        int cardW = (int) Math.min(dm.widthPixels * 0.88f, 370 * den);

        // ---------- রুট (3D টিল্ট + পুরো স্ক্রিনে তুষার) ----------
        final TiltRoot root = new TiltRoot(act);
        root.setClickable(true);
        root.setClipChildren(false);
        root.addView(new SnowField(act), new FrameLayout.LayoutParams(MATCH, MATCH));

        final FrameLayout stage = new FrameLayout(act);
        stage.setClipChildren(false);
        stage.setClipToPadding(false);
        stage.setCameraDistance(9000 * den);
        root.addView(stage, new FrameLayout.LayoutParams(cardW, WRAP, Gravity.CENTER));
        root.target = stage;

        // ---------- বরফের কার্ড ----------
        final IceCard card = new IceCard(act);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(MATCH, WRAP);
        clp.topMargin = (int) (96 * den);
        stage.addView(card, clp);

        final LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setClipChildren(false);
        col.setClipToPadding(false);
        col.setPadding((int) (18 * den), (int) (36 * den), (int) (18 * den), (int) (34 * den));
        card.addView(col, new FrameLayout.LayoutParams(MATCH, WRAP));

        // ---------- হেডার: লোগো + নাম ----------
        LinearLayout head = new LinearLayout(act);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setClipChildren(false);
        head.setClipToPadding(false);
        col.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        final LogoView logo = new LogoView(act, loadAsset(act), appIcon(act));
        int ls = (int) (78 * den);
        head.addView(logo, new LinearLayout.LayoutParams(ls, ls));

        LinearLayout tcol = new LinearLayout(act);
        tcol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        tlp.leftMargin = (int) (14 * den);
        head.addView(tcol, tlp);

        final TextView title = tv(act, CHANNEL_NAME, 20, 0xFF1D3557, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        title.setMaxLines(2);
        title.setShadowLayer(2 * den, 0, 1.5f * den, 0xCCFFFFFF);
        tcol.addView(title);
        final TextView mod = tv(act, MODDED_BY, 12.5f, 0xFF45698C, Typeface.DEFAULT);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(WRAP, WRAP);
        mlp.topMargin = (int) (3 * den);
        tcol.addView(mod, mlp);

        // ---------- ফিচার বক্স ----------
        final FeatureBox box = new FeatureBox(act);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(MATCH, WRAP);
        blp.topMargin = (int) (16 * den);
        col.addView(box, blp);

        LinearLayout fl = new LinearLayout(act);
        fl.setOrientation(LinearLayout.VERTICAL);
        fl.setPadding((int) (16 * den), (int) (26 * den), (int) (16 * den), (int) (18 * den));
        box.addView(fl, new FrameLayout.LayoutParams(MATCH, WRAP));

        final ArrayList<TextView> lines = new ArrayList<TextView>();
        String[] fs = {FEATURE_1, FEATURE_2, FEATURE_3, FEATURE_4};
        for (String s : fs) {
            if (s == null || s.trim().length() == 0) continue;
            TextView t = tv(act, s, 15, 0xFF1C2F4A, Typeface.create(Typeface.SERIF, Typeface.BOLD));
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(MATCH, WRAP);
            llp.topMargin = lines.isEmpty() ? 0 : (int) (10 * den);
            fl.addView(t, llp);
            t.setCameraDistance(6000 * den);
            lines.add(t);
        }

        // ---------- JOIN বাটন ----------
        final IceButton btn = new IceButton(act, BUTTON_TEXT);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(MATCH, (int) (72 * den));
        bp.topMargin = (int) (16 * den);
        col.addView(btn, bp);

        // ---------- ক্রেডিট ----------
        final TextView cv = tv(act, credit, 11, 0xFF4F7DA8, Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        cv.setGravity(Gravity.CENTER);
        cv.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(MATCH, WRAP);
        cp.topMargin = (int) (8 * den);
        col.addView(cv, cp);

        // ---------- পেঙ্গুইন ----------
        final PenguinView peng = new PenguinView(act);
        int ps = (int) (124 * den);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(ps, ps, Gravity.TOP | Gravity.END);
        pp.rightMargin = (int) (-4 * den);
        stage.addView(peng, pp);
        peng.setElevation(30 * den);

        // ---------- ডায়ালগ সেটআপ ----------
        dlg.setContentView(root);
        final Handler gh = new Handler(Looper.getMainLooper());
        final Runnable guard = new Runnable() {
            @Override public void run() {
                try {
                    boolean good = ok(credit)
                            && cv.getParent() == col && col.getParent() == card
                            && cv.getVisibility() == View.VISIBLE && col.getVisibility() == View.VISIBLE
                            && card.getVisibility() == View.VISIBLE && stage.getVisibility() == View.VISIBLE
                            && credit.equals(cv.getText().toString())
                            && cv.getAlpha() > 0.3f && cv.getTextSize() >= 8 * den
                            && Color.alpha(cv.getCurrentTextColor()) > 120
                            && cv.getWidth() > 0 && cv.getHeight() > 0;
                    if (!good) { safeDismiss(dlg); return; }
                    gh.postDelayed(this, 700);
                } catch (Throwable t) { safeDismiss(dlg); }
            }
        };
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface di) {
                gh.removeCallbacks(guard);
                for (Animator a : anims) { try { a.cancel(); } catch (Throwable t) { } }
            }
        });

        final int[] clicks = {0};
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    if (!ok(credit) || !credit.equals(cv.getText().toString())) { safeDismiss(dlg); return; }
                    clicks[0]++;
                    if (clicks[0] >= JOIN_CLICKS_TO_CLOSE) {
                        exit(dlg, root, stage, anims, new Runnable() {
                            @Override public void run() { openLink(act, JOIN_LINK); }
                        });
                    } else {
                        openLink(act, JOIN_LINK);
                    }
                } catch (Throwable t) { }
            }
        });

        dlg.show();
        sDlg = new WeakReference<Dialog>(dlg);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(MATCH, MATCH);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.6f);
        }

        // ---------- লুপ অ্যানিমেশন ----------
        final float[] cur = {0f, 0f};
        final ValueAnimator tilt = ValueAnimator.ofFloat(0f, 1f);
        tilt.setDuration(4000);
        tilt.setRepeatCount(ValueAnimator.INFINITE);
        tilt.setInterpolator(new LinearInterpolator());
        tilt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                float t = SystemClock.uptimeMillis() / 1000f;
                cur[0] += (root.tx - cur[0]) * 0.16f;
                cur[1] += (root.ty - cur[1]) * 0.16f;
                stage.setRotationX(cur[0] + S(t * 0.9f) * 2.5f);
                stage.setRotationY(cur[1] + S(t * 0.7f) * 3.5f);
            }
        });
        anims.add(tilt);

        final Matrix tm = new Matrix();
        final LinearGradient[] tg = {null};
        ValueAnimator shim = ValueAnimator.ofFloat(0f, 1f);
        shim.setDuration(2600);
        shim.setStartDelay(1200);
        shim.setRepeatCount(ValueAnimator.INFINITE);
        shim.setInterpolator(new LinearInterpolator());
        shim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                int tw = title.getWidth();
                if (tw <= 0) return;
                if (tg[0] == null) {
                    tg[0] = new LinearGradient(0, 0, tw * 0.5f, 0,
                            new int[]{0xFF1D3557, 0xFF4FA8E8, 0xFF1D3557}, null, Shader.TileMode.CLAMP);
                    title.getPaint().setShader(tg[0]);
                }
                float f = (Float) va.getAnimatedValue();
                tm.setTranslate(-tw * 0.5f + f * tw * 2f, 0);
                tg[0].setLocalMatrix(tm);
                title.invalidate();
            }
        });
        shim.start();
        anims.add(shim);

        ValueAnimator flo = ValueAnimator.ofFloat(0f, 1f);
        flo.setDuration(3000);
        flo.setStartDelay(1300);
        flo.setRepeatCount(ValueAnimator.INFINITE);
        flo.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                float t = SystemClock.uptimeMillis() / 1000f;
                for (int i = 0; i < lines.size(); i++) lines.get(i).setTranslationY(S(t * 2.2f + i * 0.9f) * 1.6f * den);
                mod.setTranslationY(S(t * 1.8f) * 1.2f * den);
            }
        });
        flo.start();
        anims.add(flo);

        ObjectAnimator cg = ObjectAnimator.ofFloat(cv, "alpha", 0.65f, 1f);
        cg.setDuration(1100);
        cg.setStartDelay(1400);
        cg.setRepeatCount(ValueAnimator.INFINITE);
        cg.setRepeatMode(ValueAnimator.REVERSE);
        cg.start();
        anims.add(cg);

        // ---------- এন্ট্রি অ্যানিমেশন (3D) ----------
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(220).start();
        stage.setAlpha(0f);
        stage.setScaleX(0.6f);
        stage.setScaleY(0.6f);
        stage.setRotationX(-55f);
        stage.setTranslationY(80 * den);
        stage.animate().alpha(1f).scaleX(1f).scaleY(1f).rotationX(0f).translationY(0f)
                .setStartDelay(0).setDuration(620).setInterpolator(new OvershootInterpolator(1.15f))
                .withEndAction(new Runnable() {
                    @Override public void run() { if (dlg.isShowing()) tilt.start(); }
                }).start();

        enter(peng, 0, -90 * den, 0.6f, 0, 0, 480, 760, new BounceInterpolator());
        enter(logo, 0, 0, 0.2f, 0, 180f, 330, 620, new OvershootInterpolator(1.4f));
        enter(title, -40 * den, 0, 1f, 0, 0, 430, 420, new DecelerateInterpolator());
        enter(mod, -40 * den, 0, 1f, 0, 0, 520, 420, new DecelerateInterpolator());
        enter(box, 0, 20 * den, 0.85f, -40f, 0, 560, 520, new OvershootInterpolator(1.2f));
        for (int i = 0; i < lines.size(); i++) {
            enter(lines.get(i), -30 * den, 0, 1f, -75f, 0, 700 + i * 90L, 420, new DecelerateInterpolator());
        }
        enter(btn, 0, 40 * den, 0.8f, 50f, 0, 860, 560, new OvershootInterpolator(1.6f));
        enter(cv, 0, 10 * den, 1f, 0, 0, 1050, 320, new DecelerateInterpolator());

        gh.postDelayed(guard, 1800);
    }

    private static void enter(View v, float fx, float fy, float fs, float frx, float fry,
                              long delay, long dur, TimeInterpolator ip) {
        v.setAlpha(0f);
        v.setTranslationX(fx);
        v.setTranslationY(fy);
        v.setScaleX(fs);
        v.setScaleY(fs);
        v.setRotationX(frx);
        v.setRotationY(fry);
        v.animate().alpha(1f).translationX(0f).translationY(0f).scaleX(1f).scaleY(1f)
                .rotationX(0f).rotationY(0f).setStartDelay(delay).setDuration(dur).setInterpolator(ip).start();
    }

    private static void exit(final Dialog dlg, View root, View stage, ArrayList<Animator> anims, final Runnable after) {
        for (Animator a : anims) { try { a.cancel(); } catch (Throwable t) { } }
        stage.animate().cancel();
        stage.animate().scaleX(0.7f).scaleY(0.7f).rotationX(45f).translationY(stage.getHeight() * 0.3f).alpha(0f)
                .setStartDelay(0).setDuration(380).setInterpolator(new AccelerateInterpolator(1.4f)).start();
        root.animate().alpha(0f).setStartDelay(0).setDuration(380).start();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                try { if (after != null) after.run(); } catch (Throwable t) { }
                safeDismiss(dlg);
            }
        }, 400);
    }

    static void safeDismiss(Dialog d) {
        try { if (d != null && d.isShowing()) d.dismiss(); } catch (Throwable t) { }
    }

    static void openLink(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable t) { }
    }

    static TextView tv(Context c, String s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        return t;
    }

    // চ্যানেল লোগো খোঁজা: assets → APK এর যেকোনো জায়গা (MrtkLogo.png)
    static Bitmap loadAsset(Context c) {
        String[] names = {LOGO_FILE, "access/" + LOGO_FILE, "assets/" + LOGO_FILE};
        for (String n : names) {
            Bitmap b = dec(openAsset(c, n));
            if (b != null) return trim(b);
        }
        ZipFile z = null;
        try {
            z = new ZipFile(c.getApplicationInfo().sourceDir);
            String want = LOGO_FILE.toLowerCase();
            Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String nm = e.getName().toLowerCase();
                if (!e.isDirectory() && (nm.equals(want) || nm.endsWith("/" + want))) {
                    Bitmap b = dec(z.getInputStream(e));
                    if (b != null) return trim(b);
                }
            }
        } catch (Throwable t) {
        } finally {
            if (z != null) { try { z.close(); } catch (Throwable t2) { } }
        }
        return null;
    }

    static InputStream openAsset(Context c, String n) {
        try { return c.getAssets().open(n); } catch (Throwable t) { return null; }
    }

    static Bitmap dec(InputStream in) {
        if (in == null) return null;
        try {
            Bitmap bm = BitmapFactory.decodeStream(in);
            if (bm == null) return null;
            int mx = Math.max(bm.getWidth(), bm.getHeight());
            if (mx > 360) {
                float sc = 360f / mx;
                bm = Bitmap.createScaledBitmap(bm, Math.max(1, (int) (bm.getWidth() * sc)),
                        Math.max(1, (int) (bm.getHeight() * sc)), true);
            }
            return bm;
        } catch (Throwable t) {
            return null;
        } finally {
            try { in.close(); } catch (Throwable t2) { }
        }
    }

    // চারপাশের ফাঁকা (স্বচ্ছ) অংশ কেটে লোগো মাঝখানে বড় করে বসানো
    static Bitmap trim(Bitmap b) {
        try {
            int w = b.getWidth(), h = b.getHeight();
            int[] px = new int[w * h];
            b.getPixels(px, 0, w, 0, 0, w, h);
            int l = w, t = h, r = -1, bt = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if ((px[y * w + x] >>> 24) > 24) {
                        if (x < l) l = x;
                        if (x > r) r = x;
                        if (y < t) t = y;
                        if (y > bt) bt = y;
                    }
                }
            }
            if (r < l || bt < t) return b;
            int cw = r - l + 1, ch = bt - t + 1;
            if (cw > w * 0.94f && ch > h * 0.94f) return b;
            int s = Math.max(cw, ch);
            Bitmap o = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(o);
            cv.drawBitmap(b, s / 2f - (l + r) / 2f, s / 2f - (t + bt) / 2f, null);
            return o;
        } catch (Throwable e) {
            return b;
        }
    }

    // অ্যাপের নিজের আইকন — গোল ঘর পুরো ভরাট, সঠিক সাইজে
    static Bitmap appIcon(Context c) {
        try {
            PackageManager pm = c.getPackageManager();
            Drawable dr = c.getApplicationInfo().loadIcon(pm);
            int s = 512;
            Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            if (Build.VERSION.SDK_INT >= 26 && dr instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) dr;
                Drawable bg = ad.getBackground(), fg = ad.getForeground();
                int ex = s / 4;
                if (bg != null) { bg.setBounds(-ex, -ex, s + ex, s + ex); bg.draw(cv); }
                else cv.drawColor(Color.WHITE);
                if (fg != null) {
                    int L = s + 2 * ex;
                    Bitmap fb = Bitmap.createBitmap(L, L, Bitmap.Config.ARGB_8888);
                    fg.setBounds(0, 0, L, L);
                    fg.draw(new Canvas(fb));
                    Bitmap tf = trim(fb);
                    if (tf != fb) fitArt(cv, tf, s);
                    else { fg.setBounds(-ex, -ex, s + ex, s + ex); fg.draw(cv); }
                }
                return out;
            }
            Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            dr.setBounds(0, 0, s, s);
            dr.draw(new Canvas(b));
            Bitmap tb = trim(b);
            if (opaque(tb) < 0.72f) cv.drawColor(Color.WHITE);
            fitArt(cv, tb, s);
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    // ভরাট ছবির মতো লোগো হলে পুরো গোল ঢেকে দেয়, চিহ্ন/অক্ষর হলে ৮০% জায়গায় বসায়
    static void fitArt(Canvas cv, Bitmap art, int s) {
        int w = art.getWidth(), h = art.getHeight();
        float sc = opaque(art) >= 0.72f ? (float) s / Math.min(w, h) : s * 0.80f / Math.max(w, h);
        float dw = w * sc, dh = h * sc;
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cv.drawBitmap(art, null, new RectF(s / 2f - dw / 2f, s / 2f - dh / 2f, s / 2f + dw / 2f, s / 2f + dh / 2f), bp);
    }

    static float opaque(Bitmap b) {
        try {
            int w = b.getWidth(), h = b.getHeight(), tot = 0, op = 0;
            int[] row = new int[w];
            for (int y = 0; y < h; y += 4) {
                b.getPixels(row, 0, w, 0, y, w, 1);
                for (int x = 0; x < w; x += 4) { tot++; if ((row[x] >>> 24) > 200) op++; }
            }
            return tot == 0 ? 0f : op / (float) tot;
        } catch (Throwable t) {
            return 1f;
        }
    }

    // গলন্ত তুষারের টুপি (প্রতি ফ্রেমে নতুন করে আঁকা হয়, তাই নড়ে-গলে)
    static void meltCap(Path path, float l, float r, float topY, float baseY, float[] bump, float[] dep, float[] ph,
                        float t, float d, float[] tipX, float[] tipY) {
        path.reset();
        path.moveTo(l, baseY);
        float cw = Math.min(14 * d, (r - l) * 0.1f);
        path.quadTo(l - 3 * d, topY + 1 * d, l + cw, topY);
        int n = bump.length;
        float seg = (r - l - 2 * cw) / n;
        for (int i = 0; i < n; i++) {
            float x0 = l + cw + seg * i;
            path.quadTo(x0 + seg / 2f, topY - bump[i] - S(t * 0.9f + i * 1.3f) * 0.8f * d, x0 + seg, topY);
        }
        path.quadTo(r + 3 * d, topY + 1 * d, r, baseY);
        int m = dep.length;
        float s2 = (r - l) / m;
        for (int i = 0; i < m; i++) {
            float xe = r - s2 * (i + 1);
            float dd = dep[i] * (0.65f + 0.5f * (0.5f + 0.5f * S(t * (0.8f + (i % 3) * 0.35f) + ph[i])));
            path.quadTo(xe + s2 / 2f, baseY + dd, xe, baseY - (i % 2) * 1.2f * d);
            tipX[i] = xe + s2 / 2f;
            tipY[i] = baseY + dd * 0.5f;
        }
        path.close();
    }

    // পানির ফোঁটা: প্রথমে ঝুলে বড় হয়, তারপর পড়ে, নিচে ছিটকে মিলিয়ে যায়
    // q = {x, y, গতি, বয়স, অবস্থা}
    static void drops(Canvas c, ArrayList<float[]> list, float dt, float floor, Paint p, Paint st, float d, float size) {
        for (int i = list.size() - 1; i >= 0; i--) {
            float[] q = list.get(i);
            q[3] += dt;
            if (q[4] == 0f) {
                boolean fall = q[3] >= 0.45f;
                float rr = size * d * (fall ? 1f : Math.max(0.2f, q[3] / 0.45f));
                if (fall) { q[2] += 1000 * d * dt; q[1] += q[2] * dt; }
                if (q[1] > floor) { q[4] = 1f; q[3] = 0f; q[1] = floor; continue; }
                p.setColor(fall ? 0x559ACFF3 : 0x889ACFF3);
                if (fall) c.drawOval(q[0] - rr * 0.55f, q[1] - rr * 3.4f, q[0] + rr * 0.55f, q[1], p);
                else c.drawOval(q[0] - rr * 0.7f, q[1] - rr * 1.9f, q[0] + rr * 0.7f, q[1], p);
                p.setColor(0xCC9ACFF3);
                c.drawCircle(q[0], q[1], rr, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(q[0] - rr * 0.3f, q[1] - rr * 0.3f, rr * 0.35f, p);
            } else {
                float a = q[3] / 0.35f;
                if (a >= 1f) { list.remove(i); continue; }
                st.setStrokeWidth(1.1f * d);
                st.setColor(Color.argb((int) (190 * (1 - a)), 154, 207, 243));
                float k = size / 2.6f;
                float sx = (3 + 10 * a) * k * d, sy = (1.2f + 2.5f * a) * k * d;
                c.drawOval(q[0] - sx, q[1] - sy, q[0] + sx, q[1] + sy, st);
            }
        }
    }

    // ============================ 3D টিল্ট রুট ============================
    static final class TiltRoot extends FrameLayout {
        View target;
        float tx, ty;

        TiltRoot(Context c) { super(c); }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            try {
                int a = e.getActionMasked();
                if (target != null && target.getWidth() > 0) {
                    if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                        float nx = (e.getX() - (target.getLeft() + target.getWidth() / 2f)) / (target.getWidth() / 2f);
                        float ny = (e.getY() - (target.getTop() + target.getHeight() / 2f)) / (target.getHeight() / 2f);
                        nx = Math.max(-1f, Math.min(1f, nx));
                        ny = Math.max(-1f, Math.min(1f, ny));
                        ty = nx * 10f;
                        tx = -ny * 8f;
                    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                        tx = 0f;
                        ty = 0f;
                    }
                }
            } catch (Throwable t) { }
            return super.dispatchTouchEvent(e);
        }
    }

    // ============================ পুরো স্ক্রিনে তুষার ============================
    static final class SnowField extends View {
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Random r = new Random();
        float[] f;
        final long t0 = SystemClock.uptimeMillis();
        float last;
        boolean live;

        SnowField(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            f = new float[36 * 4];
            for (int i = 0; i < f.length; i += 4) {
                f[i] = r.nextFloat() * w;
                f[i + 1] = r.nextFloat() * h;
                f[i + 2] = (20 + r.nextFloat() * 55) * d;
                f[i + 3] = (1.2f + r.nextFloat() * 3f) * d;
            }
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }

        @Override protected void onDraw(Canvas c) {
            if (f != null) {
                float t = (SystemClock.uptimeMillis() - t0) / 1000f;
                float dt = Math.min(0.05f, Math.max(0f, t - last));
                last = t;
                int w = getWidth(), h = getHeight();
                for (int i = 0; i < f.length; i += 4) {
                    f[i + 1] += f[i + 2] * dt;
                    f[i] += S(t * 0.8f + i) * 14 * d * dt;
                    if (f[i + 1] > h + 5 * d) { f[i + 1] = -5 * d; f[i] = r.nextFloat() * w; }
                    p.setColor(Color.argb((int) (90 + 40 * f[i + 3] / d), 255, 255, 255));
                    c.drawCircle(f[i], f[i + 1], f[i + 3], p);
                }
            }
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ কাঁচের মতো বরফ ভাঙা (ছোঁয়া অনুযায়ী, প্রতিবার আলাদা) ============================
    static final class Hole {
        static final float HOLD = 0.9f, MELT = 0.45f;
        final float x, y, born, d;
        final Random r;
        float rel = -1f, k = 0.55f, lastT;
        final Path poly = new Path();
        final float[][] rays;
        final float[] web;
        int wn = 0;
        final float[] shd;
        final Path[] shp;
        final float[] trail = new float[40 * 4];
        int tn = 0;

        Hole(float x, float y, float born, float d, Random r, float pressure) {
            this.x = x;
            this.y = y;
            this.born = born;
            this.d = d;
            this.r = r;
            lastT = born;
            float pr = Math.max(0f, Math.min(1f, pressure));
            float base = (24 + r.nextFloat() * 14 + pr * 12) * d;
            float a0 = r.nextFloat() * 6.28f;
            int n = 6 + r.nextInt(7);
            for (int i = 0; i < n; i++) {
                float ang = a0 + (float) (i * Math.PI * 2 / n) + (r.nextFloat() - 0.5f) * (float) (Math.PI / n);
                float rr = base * (0.35f + r.nextFloat() * 0.75f);
                if (i == 0) poly.moveTo(C(ang) * rr, S(ang) * rr); else poly.lineTo(C(ang) * rr, S(ang) * rr);
            }
            poly.close();

            int m = 5 + r.nextInt(7);
            rays = new float[m][];
            for (int i = 0; i < m; i++) {
                float ang = a0 + (float) (i * Math.PI * 2 / m) + (r.nextFloat() - 0.5f) * 0.9f;
                int segs = 2 + r.nextInt(4);
                float[] pts = new float[(segs + 1) * 2];
                float px = 0, py = 0;
                for (int s = 1; s <= segs; s++) {
                    float len = (8 + r.nextFloat() * 16) * d * (0.7f + r.nextFloat() * 0.8f);
                    ang += (r.nextFloat() - 0.5f) * 0.7f;
                    px += C(ang) * len;
                    py += S(ang) * len;
                    pts[s * 2] = px;
                    pts[s * 2 + 1] = py;
                }
                rays[i] = pts;
            }
            web = new float[m * 3 * 4];
            int rings = 1 + r.nextInt(3);
            for (int kk = 1; kk <= rings; kk++) {
                for (int i = 0; i < m; i++) {
                    if (r.nextFloat() > 0.75f) continue;
                    float[] A = rays[i], B = rays[(i + 1) % m];
                    int ka = Math.min(kk, A.length / 2 - 1), kb = Math.min(kk, B.length / 2 - 1);
                    web[wn++] = A[ka * 2];
                    web[wn++] = A[ka * 2 + 1];
                    web[wn++] = B[kb * 2];
                    web[wn++] = B[kb * 2 + 1];
                }
            }
            int sc = 8 + r.nextInt(8);
            shd = new float[sc * 6];
            shp = new Path[sc];
            for (int i = 0; i < sc; i++) {
                float ang = r.nextFloat() * 6.28f, dist = r.nextFloat() * base * 0.5f, sp = (50 + r.nextFloat() * 120) * d;
                shd[i * 6] = C(ang) * dist;
                shd[i * 6 + 1] = S(ang) * dist;
                shd[i * 6 + 2] = C(ang) * sp;
                shd[i * 6 + 3] = S(ang) * sp - 70 * d;
                shd[i * 6 + 4] = r.nextFloat() * 360f;
                shd[i * 6 + 5] = (r.nextFloat() - 0.5f) * 720f;
                float z = (3 + r.nextFloat() * 6) * d, b0 = r.nextFloat() * 6.28f;
                Path q = new Path();
                q.moveTo(C(b0) * z, S(b0) * z);
                q.lineTo(C(b0 + 1.7f + r.nextFloat()) * z * (0.6f + r.nextFloat() * 0.5f), S(b0 + 1.7f + r.nextFloat()) * z);
                q.lineTo(C(b0 + 3.8f + r.nextFloat()) * z, S(b0 + 3.8f + r.nextFloat()) * z * (0.6f + r.nextFloat() * 0.5f));
                q.close();
                shp[i] = q;
            }
        }

        // আঙুল টানলে ফাটল আঙুলের পথ ধরে চলে
        void addTrail(float px, float py) {
            if (tn >= 40) return;
            float jx = (r.nextFloat() - 0.5f) * 6 * d, jy = (r.nextFloat() - 0.5f) * 6 * d;
            float ba = r.nextFloat() * 6.28f, bl = (5 + r.nextFloat() * 9) * d;
            trail[tn * 4] = px + jx;
            trail[tn * 4 + 1] = py + jy;
            trail[tn * 4 + 2] = px + jx + C(ba) * bl;
            trail[tn * 4 + 3] = py + jy + S(ba) * bl;
            tn++;
        }

        void release(float t) { if (rel < 0) rel = t; }

        boolean done(float t) { return rel >= 0 && t >= rel + HOLD + MELT; }

        // যত বেশি চেপে ধরবেন, তত বড় ভাঙবে
        void update(float t) {
            if (rel < 0 && t - born > 5f) rel = t;
            float hold = (rel < 0 ? t : rel) - born;
            float target = 0.6f + 0.8f * Math.min(1f, hold / 0.7f);
            float dt = Math.min(0.05f, Math.max(0f, t - lastT));
            lastT = t;
            k += (target - k) * Math.min(1f, dt * 14f);
        }

        void shape(Path out, Matrix m) {
            m.setScale(k, k);
            m.postTranslate(x, y);
            poly.transform(m, out);
        }

        float skinA(float t) {
            float a = t - born;
            if (a < 0.08f) return 1f - 0.5f * (a / 0.08f);
            if (rel < 0 || t < rel + HOLD) return 0.5f;
            return Math.min(1f, 0.5f + 0.5f * (t - rel - HOLD) / MELT);
        }

        float lineA(float t) {
            if (rel < 0 || t < rel + HOLD) return 1f;
            return Math.max(0f, 1f - (t - rel - HOLD) / MELT);
        }

        void overlay(Canvas c, float t, Paint p, Paint st, Path edge) {
            float la = lineA(t), g = Math.min(1f, (t - born) / 0.1f) * k;
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeWidth(1.5f * d);
            st.setColor(Color.argb((int) (210 * la), 255, 255, 255));
            c.drawPath(edge, st);
            for (float[] pts : rays) {
                for (int s = 0; s + 3 < pts.length; s += 2) {
                    float x1 = x + pts[s] * g, y1 = y + pts[s + 1] * g, x2 = x + pts[s + 2] * g, y2 = y + pts[s + 3] * g;
                    st.setStrokeWidth(2f * d);
                    st.setColor(Color.argb((int) (215 * la), 255, 255, 255));
                    c.drawLine(x1, y1, x2, y2, st);
                    st.setStrokeWidth(0.9f * d);
                    st.setColor(Color.argb((int) (200 * la), 100, 165, 225));
                    c.drawLine(x1, y1, x2, y2, st);
                }
            }
            st.setStrokeWidth(1.1f * d);
            st.setColor(Color.argb((int) (150 * la), 255, 255, 255));
            for (int i = 0; i + 3 < wn; i += 4) {
                c.drawLine(x + web[i] * g, y + web[i + 1] * g, x + web[i + 2] * g, y + web[i + 3] * g, st);
            }
            float px = x, py = y;
            for (int i = 0; i < tn; i++) {
                float qx = trail[i * 4], qy = trail[i * 4 + 1];
                st.setStrokeWidth(1.8f * d);
                st.setColor(Color.argb((int) (215 * la), 255, 255, 255));
                c.drawLine(px, py, qx, qy, st);
                st.setStrokeWidth(0.8f * d);
                st.setColor(Color.argb((int) (200 * la), 100, 165, 225));
                c.drawLine(px, py, qx, qy, st);
                st.setColor(Color.argb((int) (170 * la), 255, 255, 255));
                c.drawLine(qx, qy, trail[i * 4 + 2], trail[i * 4 + 3], st);
                px = qx;
                py = qy;
            }
        }

        void shards(Canvas c, float t, Paint p, Paint st) {
            float a = t - born;
            if (a > 1.0f) return;
            float fade = 1f - a;
            p.setColor(Color.argb((int) (210 * fade), 227, 243, 255));
            st.setStrokeWidth(1f * d);
            st.setColor(Color.argb((int) (230 * fade), 255, 255, 255));
            for (int i = 0; i < shp.length; i++) {
                float sx = x + shd[i * 6] + shd[i * 6 + 2] * a, sy = y + shd[i * 6 + 1] + shd[i * 6 + 3] * a + 520 * d * a * a;
                c.save();
                c.translate(sx, sy);
                c.rotate(shd[i * 6 + 4] + shd[i * 6 + 5] * a);
                c.drawPath(shp[i], p);
                c.drawPath(shp[i], st);
                c.restore();
            }
        }
    }

    static void clipOut(Canvas c, Path p) {
        if (Build.VERSION.SDK_INT >= 26) c.clipOutPath(p);
        else c.clipPath(p, Region.Op.DIFFERENCE);
    }

    // ============================ বরফের কার্ড ============================
    static final class IceCard extends FrameLayout {
        static final float TOP = 10f;
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);   // শুধু রঙ
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);  // শুধু গ্রেডিয়েন্ট (সবসময় পুরো অস্বচ্ছ)
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);  // দাগ
        final Random rnd = new Random(11);
        final Path body = new Path(), cap = new Path(), tmp = new Path(), bottom = new Path(), frostP = new Path();
        final RectF rf = new RectF();
        final Matrix mx = new Matrix();
        LinearGradient bodyG, shineG, capG, iceG;
        float[] icX, icL, icW, frost, flakes, spark, run;
        final float[] bump = new float[7], dep = new float[10], ph = new float[10], tipX = new float[10], tipY = new float[10];
        final float[] botY = new float[8], botP = new float[8];
        final ArrayList<float[]> drops = new ArrayList<float[]>();
        final ArrayList<Hole> holes = new ArrayList<Hole>();
        final Path hp = new Path();
        final Matrix hm = new Matrix();
        Hole act;
        float lx, ly;
        final long t0 = SystemClock.uptimeMillis();
        float lastD, nextDrip = 0.5f, capBot;
        boolean live;
        int W, H;

        IceCard(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            setWillNotDraw(false);
            setClipChildren(false);
            setClipToPadding(false);
            st.setStyle(Paint.Style.STROKE);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, (int) (TOP * d), v.getWidth(), v.getHeight(), 26 * d);
                }
            });
            setElevation(12 * d);
        }

        float now() { return (SystemClock.uptimeMillis() - t0) / 1000f; }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            W = w;
            H = h;
            if (w <= 0 || h <= 0) return;
            Random r = new Random(5);
            float top = TOP * d;
            body.reset();
            rf.set(0, top, w, h);
            body.addRoundRect(rf, 26 * d, 26 * d, Path.Direction.CW);
            holes.clear();
            act = null;
            bodyG = new LinearGradient(0, top, 0, h, new int[]{0xFFF1F9FF, 0xFFD6ECFC, 0xFFB9DBF5}, null, Shader.TileMode.CLAMP);
            shineG = new LinearGradient(0, 0, w * 0.45f, h * 0.35f, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            capBot = top + 20 * d;
            capG = new LinearGradient(0, top - 12 * d, 0, capBot + 14 * d,
                    new int[]{0xFFFFFFFF, 0xFFF4FAFF, 0xFFDCEEFB}, null, Shader.TileMode.CLAMP);
            iceG = new LinearGradient(0, capBot - 2 * d, 0, capBot + 36 * d, 0xFFFFFFFF, 0xFFA9D6F5, Shader.TileMode.CLAMP);
            for (int i = 0; i < bump.length; i++) bump[i] = (4 + r.nextFloat() * 6) * d;
            for (int i = 0; i < dep.length; i++) { dep[i] = (8 + r.nextFloat() * 12) * d; ph[i] = r.nextFloat() * 6.28f; }
            for (int i = 0; i < botY.length; i++) { botY[i] = (31 + r.nextFloat() * 5) * d; botP[i] = r.nextFloat() * 6.28f; }

            int k = 6;
            icX = new float[k];
            icL = new float[k];
            icW = new float[k];
            for (int i = 0; i < k; i++) {
                icX[i] = w * (0.08f + 0.84f * (i + 0.2f + r.nextFloat() * 0.6f) / k);
                icL[i] = (12 + r.nextFloat() * 20) * d;
                icW[i] = (3.5f + r.nextFloat() * 3f) * d;
            }

            frost = new float[60 * 3];
            for (int i = 0; i < frost.length; i += 3) {
                frost[i] = 12 * d + r.nextFloat() * (w - 24 * d);
                frost[i + 1] = top + 12 * d + r.nextFloat() * (h - top - 24 * d);
                frost[i + 2] = (0.6f + r.nextFloat() * 1.6f) * d;
            }
            frostP.reset();
            for (int i = 0; i < 6; i++) {
                float px = 20 * d + r.nextFloat() * (w - 40 * d), py = top + 30 * d + r.nextFloat() * (h - top - 60 * d);
                frostP.moveTo(px, py);
                for (int s = 0; s < 4; s++) {
                    px = Math.max(12 * d, Math.min(w - 12 * d, px + (r.nextFloat() - 0.5f) * 36 * d));
                    py = Math.max(top + 12 * d, Math.min(h - 12 * d, py + (r.nextFloat() - 0.5f) * 36 * d));
                    frostP.lineTo(px, py);
                }
            }
            flakes = new float[14 * 4];
            for (int i = 0; i < flakes.length; i += 4) {
                flakes[i] = r.nextFloat() * w;
                flakes[i + 1] = top + r.nextFloat() * (h - top);
                flakes[i + 2] = (12 + r.nextFloat() * 30) * d;
                flakes[i + 3] = (1f + r.nextFloat() * 2f) * d;
            }
            spark = new float[8 * 3];
            for (int i = 0; i < spark.length; i += 3) {
                spark[i] = 16 * d + r.nextFloat() * (w - 32 * d);
                spark[i + 1] = top + 16 * d + r.nextFloat() * (h - top - 32 * d);
                spark[i + 2] = r.nextFloat() * 6.28f;
            }
            // বর্ডার বেয়ে গড়িয়ে পড়া পানি: পাশ, y, গতি, আকার
            run = new float[4 * 4];
            for (int i = 0; i < run.length; i += 4) {
                run[i] = (i / 4) % 2;
                run[i + 1] = capBot + r.nextFloat() * (h - capBot - 40 * d);
                run[i + 2] = (8 + r.nextFloat() * 16) * d;
                run[i + 3] = (1.6f + r.nextFloat() * 1.2f) * d;
            }
        }

        void buildBottom(float t) {
            float w = W, h = H, R = 26 * d;
            bottom.reset();
            bottom.moveTo(0, h - 28 * d);
            int b = botY.length;
            float seg = w / b;
            for (int i = 0; i < b; i++) {
                float x0 = seg * i;
                float yEnd = (i == b - 1) ? h - 28 * d : h - (28 + (i % 2) * 2) * d;
                bottom.quadTo(x0 + seg / 2f, h - botY[i] - S(t * 0.8f + botP[i]) * 1.6f * d, x0 + seg, yEnd);
            }
            bottom.lineTo(w, h - R);
            rf.set(w - 2 * R, h - 2 * R, w, h);
            bottom.arcTo(rf, 0, 90, false);
            bottom.lineTo(R, h);
            rf.set(0, h - 2 * R, 2 * R, h);
            bottom.arcTo(rf, 90, 90, false);
            bottom.close();
        }

        @Override protected void onDraw(Canvas c) {
            if (bodyG == null) return;
            float t = now();
            float top = TOP * d;

            // ভাঙা জায়গা বাদ দিয়ে বরফের বডি (ছোট clip, তাই দ্রুত)
            for (int i = holes.size() - 1; i >= 0; i--) {
                if (holes.get(i).done(t)) { if (holes.get(i) == act) act = null; holes.remove(i); }
            }
            boolean cut = !holes.isEmpty();
            if (cut) {
                c.save();
                for (int i = 0; i < holes.size(); i++) {
                    Hole hl = holes.get(i);
                    hl.update(t);
                    hl.shape(hp, hm);
                    clipOut(c, hp);
                }
            }
            rf.set(0, top, W, H);
            sh.setShader(bodyG);
            c.drawRoundRect(rf, 26 * d, 26 * d, sh);
            p.setColor(0x80FFFFFF);
            for (int i = 0; i < frost.length; i += 3) c.drawCircle(frost[i], frost[i + 1], frost[i + 2], p);
            st.setStrokeWidth(1f * d);
            st.setColor(0x45FFFFFF);
            c.drawPath(frostP, st);
            mx.setTranslate(((t % 3.8f) / 3.8f) * W * 2.0f - W * 0.7f, 0);
            shineG.setLocalMatrix(mx);
            sh.setShader(shineG);
            c.drawRoundRect(rf, 26 * d, 26 * d, sh);
            if (cut) {
                c.restore();
                // ভাঙা জায়গায় ৫০% স্বচ্ছ বরফ
                c.save();
                c.clipRect(0, top, W, H);
                sh.setShader(bodyG);
                for (int i = 0; i < holes.size(); i++) {
                    Hole hl = holes.get(i);
                    hl.shape(hp, hm);
                    sh.setAlpha((int) (255 * hl.skinA(t)));
                    c.drawPath(hp, sh);
                    p.setColor(Color.argb((int) (40 * hl.lineA(t)), 255, 255, 255));
                    c.drawPath(hp, p);
                }
                sh.setAlpha(255);
                c.restore();
            }

            buildBottom(t);
            p.setColor(0xF5FFFFFF);
            c.drawPath(bottom, p);
            st.setStrokeWidth(1f * d);
            st.setColor(0x55A8CBE8);
            c.drawPath(bottom, st);

            st.setStrokeWidth(3.2f * d);
            st.setColor(0xD9FFFFFF);
            rf.set(2.6f * d, top + 2.6f * d, W - 2.6f * d, H - 2.6f * d);
            c.drawRoundRect(rf, 24 * d, 24 * d, st);
            st.setStrokeWidth(1.4f * d);
            st.setColor(0xFF7DB4E0);
            rf.set(0.7f * d, top + 0.7f * d, W - 0.7f * d, H - 0.7f * d);
            c.drawRoundRect(rf, 26 * d, 26 * d, st);

            sh.setShader(iceG);
            for (int i = 0; i < icX.length; i++) {
                float len = icL[i] * (0.75f + 0.25f * (0.5f + 0.5f * S(t * 1.4f + i * 1.9f)));
                float x = icX[i], y0 = capBot - 2 * d, wob = S(t * 2f + i) * 0.8f * d;
                tmp.reset();
                tmp.moveTo(x - icW[i], y0);
                tmp.quadTo(x - icW[i] * 0.4f, y0 + len * 0.6f, x + wob, y0 + len);
                tmp.quadTo(x + icW[i] * 0.4f, y0 + len * 0.6f, x + icW[i], y0);
                tmp.close();
                c.drawPath(tmp, sh);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(x + wob, y0 + len - 1.5f * d, 1.1f * d, p);
            }
            meltCap(cap, -3 * d, W + 3 * d, top - 4 * d, capBot, bump, dep, ph, t, d, tipX, tipY);
            sh.setShader(capG);
            c.drawPath(cap, sh);
            st.setStrokeWidth(1f * d);
            st.setColor(0x66A8CBE8);
            c.drawPath(cap, st);

            if (t > nextDrip && drops.size() < 14) {
                if (rnd.nextBoolean()) {
                    int i = rnd.nextInt(icX.length);
                    float len = icL[i] * (0.75f + 0.25f * (0.5f + 0.5f * S(t * 1.4f + i * 1.9f)));
                    drops.add(new float[]{icX[i], capBot - 2 * d + len, 0f, 0f, 0f});
                } else {
                    int i = 1 + rnd.nextInt(dep.length - 2);
                    drops.add(new float[]{tipX[i], tipY[i], 0f, 0f, 0f});
                }
                nextDrip = t + 0.3f + rnd.nextFloat() * 0.7f;
            }
        }

        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            if (flakes == null) return;
            float t = now();
            float dt = Math.min(0.05f, Math.max(0f, t - lastD));
            lastD = t;

            p.setColor(0xCCFFFFFF);
            for (int i = 0; i < flakes.length; i += 4) {
                flakes[i + 1] += flakes[i + 2] * dt;
                flakes[i] += S(t * 1.2f + i) * 10 * d * dt;
                if (flakes[i + 1] > H - 24 * d) { flakes[i + 1] = TOP * d + 20 * d; flakes[i] = rnd.nextFloat() * W; }
                c.drawCircle(flakes[i], flakes[i + 1], flakes[i + 3], p);
            }

            // বর্ডার বেয়ে গলে পড়া পানি
            for (int i = 0; i < run.length; i += 4) {
                run[i + 1] += run[i + 2] * dt;
                if (run[i + 1] > H - 32 * d) {
                    float x0 = run[i] == 0f ? 2.6f * d : W - 2.6f * d;
                    if (drops.size() < 16) drops.add(new float[]{x0, run[i + 1], 120 * d, 1f, 0f});
                    run[i + 1] = capBot + rnd.nextFloat() * 30 * d;
                    run[i + 2] = (8 + rnd.nextFloat() * 16) * d;
                }
                float x = run[i] == 0f ? 2.6f * d : W - 2.6f * d, y = run[i + 1], rr = run[i + 3];
                st.setStrokeWidth(rr * 0.9f);
                st.setColor(0x449ACFF3);
                c.drawLine(x, y - 22 * d, x, y, st);
                p.setColor(0xCC9ACFF3);
                c.drawOval(x - rr, y - rr * 1.7f, x + rr, y + rr, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(x - rr * 0.3f, y - rr * 0.4f, rr * 0.35f, p);
            }

            drops(c, drops, dt, H - 30 * d, p, st, d, 2.6f);

            st.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < spark.length; i += 3) {
                float s = S(t * 2.3f + spark[i + 2]);
                if (s <= 0) continue;
                float L = 6 * d * s;
                st.setStrokeWidth(1.4f * d);
                st.setColor(Color.argb((int) (230 * s), 255, 255, 255));
                c.drawLine(spark[i] - L, spark[i + 1], spark[i] + L, spark[i + 1], st);
                c.drawLine(spark[i], spark[i + 1] - L, spark[i], spark[i + 1] + L, st);
            }

            if (!holes.isEmpty()) {
                c.save();
                c.clipRect(0, TOP * d, W, H);
                for (int i = 0; i < holes.size(); i++) {
                    Hole hl = holes.get(i);
                    hl.shape(hp, hm);
                    hl.overlay(c, t, p, st, hp);
                    hl.shards(c, t, p, st);
                }
                c.restore();
            }
            if (live) postInvalidateOnAnimation();
        }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            try {
                int a = e.getActionMasked();
                float t = now();
                if (a == MotionEvent.ACTION_DOWN) {
                    if (act != null) act.release(t);
                    if (holes.size() >= 3) holes.remove(0);
                    act = new Hole(e.getX(), e.getY(), t, d, rnd, e.getPressure());
                    holes.add(act);
                    lx = e.getX();
                    ly = e.getY();
                } else if (a == MotionEvent.ACTION_MOVE && act != null) {
                    float dx = e.getX() - lx, dy = e.getY() - ly;
                    if (dx * dx + dy * dy > 196 * d * d) {
                        act.addTrail(e.getX(), e.getY());
                        lx = e.getX();
                        ly = e.getY();
                    }
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    if (act != null) act.release(t);
                    act = null;
                }
            } catch (Throwable t) { }
            super.dispatchTouchEvent(e);
            return true;
        }
    }

    // ============================ ফিচার বক্স ============================
    static final class FeatureBox extends FrameLayout {
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path body = new Path(), cap = new Path(), tmp = new Path();
        final RectF rf = new RectF();
        final Matrix mx = new Matrix();
        final Random rnd = new Random(3);
        final ArrayList<float[]> drops = new ArrayList<float[]>();
        final float[] bump = new float[6], dep = new float[8], ph = new float[8], tipX = new float[8], tipY = new float[8];
        LinearGradient fill, shine, iceG;
        float[] icX, icL;
        final long t0 = SystemClock.uptimeMillis();
        float last, next = 1.0f, top, capB;
        boolean live;
        int W, H;

        FeatureBox(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            setWillNotDraw(false);
            setClipChildren(false);
            st.setStyle(Paint.Style.STROKE);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            W = w;
            H = h;
            if (w <= 0 || h <= 0) return;
            Random r = new Random(9);
            top = 6 * d;
            body.reset();
            rf.set(0, top, w, h);
            body.addRoundRect(rf, 18 * d, 18 * d, Path.Direction.CW);
            fill = new LinearGradient(0, top, 0, h, new int[]{0xFFFBFDFF, 0xFFEEF6FE, 0xFFE0EEFB}, null, Shader.TileMode.CLAMP);
            shine = new LinearGradient(0, 0, w * 0.3f, h * 0.6f, new int[]{0x00FFFFFF, 0x77FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            capB = top + 8 * d;
            for (int i = 0; i < bump.length; i++) bump[i] = (3 + r.nextFloat() * 4) * d;
            for (int i = 0; i < dep.length; i++) { dep[i] = (5 + r.nextFloat() * 8) * d; ph[i] = r.nextFloat() * 6.28f; }
            icX = new float[]{w * 0.10f, w * 0.74f, w * 0.83f, w * 0.91f};
            icL = new float[]{9 * d, 14 * d, 21 * d, 12 * d};
            iceG = new LinearGradient(0, capB - 2 * d, 0, capB + 24 * d, 0xFFFFFFFF, 0xFFA9D6F5, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            if (fill == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float dt = Math.min(0.05f, Math.max(0f, t - last));
            last = t;

            p.setColor(0x262D6A9E);
            rf.set(1 * d, top + 3 * d, W - 1 * d, H + 3 * d);
            c.drawRoundRect(rf, 18 * d, 18 * d, p);
            sh.setShader(fill);
            c.drawPath(body, sh);
            mx.setTranslate(((t % 5f) / 5f) * W * 2f - W * 0.6f, 0);
            shine.setLocalMatrix(mx);
            sh.setShader(shine);
            c.drawPath(body, sh);
            st.setStrokeWidth(2.2f * d);
            st.setColor(0xE6FFFFFF);
            rf.set(1.1f * d, top + 1.1f * d, W - 1.1f * d, H - 1.1f * d);
            c.drawRoundRect(rf, 17 * d, 17 * d, st);
            st.setStrokeWidth(1f * d);
            st.setColor(0x8877AEDB);
            rf.set(0, top, W, H);
            c.drawRoundRect(rf, 18 * d, 18 * d, st);

            sh.setShader(iceG);
            for (int i = 0; i < icX.length; i++) {
                float len = icL[i] * (0.75f + 0.25f * (0.5f + 0.5f * S(t * 1.6f + i * 2.1f)));
                float x = icX[i], y0 = capB - 2 * d, wd = 3.2f * d;
                tmp.reset();
                tmp.moveTo(x - wd, y0);
                tmp.quadTo(x - wd * 0.3f, y0 + len * 0.6f, x, y0 + len);
                tmp.quadTo(x + wd * 0.3f, y0 + len * 0.6f, x + wd, y0);
                tmp.close();
                c.drawPath(tmp, sh);
            }
            meltCap(cap, 4 * d, W - 4 * d, top - 2 * d, capB, bump, dep, ph, t, d, tipX, tipY);
            p.setColor(0xFFFFFFFF);
            c.drawPath(cap, p);
            st.setColor(0x55A8CBE8);
            c.drawPath(cap, st);

            if (t > next && drops.size() < 8) {
                if (rnd.nextBoolean()) {
                    int i = rnd.nextInt(icX.length);
                    drops.add(new float[]{icX[i], capB - 2 * d + icL[i] * 0.85f, 0f, 0f, 0f});
                } else {
                    int i = 1 + rnd.nextInt(dep.length - 2);
                    drops.add(new float[]{tipX[i], tipY[i], 0f, 0f, 0f});
                }
                next = t + 0.9f + rnd.nextFloat() * 1.1f;
            }
            drops(c, drops, dt, H - 6 * d, p, st, d, 2.1f);
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ লোগো (চ্যানেল ⇄ অ্যাপ, 3D ফ্লিপ) ============================
    static final class LogoView extends View {
        final float d;
        final Bitmap a, b;
        int idx = 0;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path tmp = new Path();
        final RectF rf = new RectF();
        final Matrix mx = new Matrix();
        final Handler h = new Handler(Looper.getMainLooper());
        SweepGradient ring;
        RadialGradient glow;
        BitmapShader sa, sb;
        float cx, cy, R;
        final long t0 = SystemClock.uptimeMillis();
        boolean live;
        final Runnable flip = new Runnable() {
            @Override public void run() {
                doFlip();
                h.postDelayed(this, 3400);
            }
        };

        LogoView(Context c, Bitmap a, Bitmap b) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            this.a = a;
            this.b = b;
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            setCameraDistance(6000 * d);
            setClickable(true);
            setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { doFlip(); }
            });
        }

        void doFlip() {
            try {
                animate().cancel();
                setRotationY(0f);
                if (a == null || b == null) {
                    animate().rotationY(360f).setStartDelay(0).setDuration(700)
                            .setInterpolator(new OvershootInterpolator(1.2f))
                            .withEndAction(new Runnable() {
                                @Override public void run() { setRotationY(0f); }
                            }).start();
                    return;
                }
                animate().rotationY(90f).setStartDelay(0).setDuration(180).setInterpolator(new AccelerateInterpolator())
                        .withEndAction(new Runnable() {
                            @Override public void run() {
                                idx ^= 1;
                                setRotationY(-90f);
                                invalidate();
                                animate().rotationY(0f).setStartDelay(0).setDuration(320)
                                        .setInterpolator(new OvershootInterpolator(1.8f)).start();
                            }
                        }).start();
            } catch (Throwable t) { }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            live = true;
            h.postDelayed(flip, 2800);
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            live = false;
            h.removeCallbacks(flip);
            animate().cancel();
            super.onDetachedFromWindow();
        }

        BitmapShader makeShader(Bitmap bm) {
            if (bm == null) return null;
            BitmapShader s = new BitmapShader(bm, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float inner = R - 3 * d;
            float sc = (2 * inner) / Math.min(bm.getWidth(), bm.getHeight());
            Matrix m = new Matrix();
            m.setScale(sc, sc);
            m.postTranslate(cx - bm.getWidth() * sc / 2f, cy - bm.getHeight() * sc / 2f);
            s.setLocalMatrix(m);
            return s;
        }

        @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
            super.onSizeChanged(w, hh, ow, oh);
            cx = w / 2f;
            cy = hh / 2f;
            R = Math.min(w, hh) / 2f - 5 * d;
            if (R <= 0) return;
            ring = new SweepGradient(cx, cy, new int[]{0xFFFFFFFF, 0xFF8CCBFA, 0xFF3E8FD6, 0xFFBFE6FF, 0xFFFFFFFF}, null);
            glow = new RadialGradient(cx, cy, R + 5 * d, new int[]{0x99CFEFFF, 0x00CFEFFF}, new float[]{0.7f, 1f}, Shader.TileMode.CLAMP);
            sa = makeShader(a);
            sb = makeShader(b);
        }

        @Override protected void onDraw(Canvas c) {
            if (ring == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float inner = R - 3 * d;
            c.save();
            c.translate(0, S(t * 2.2f) * 2.2f * d);

            sh.setShader(glow);
            sh.setAlpha((int) (255 * (0.7f + 0.3f * S(t * 3f))));
            c.drawCircle(cx, cy, R + 5 * d, sh);
            sh.setAlpha(255);

            BitmapShader cur = idx == 0 ? (sa != null ? sa : sb) : (sb != null ? sb : sa);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(cx, cy, inner, p);
            if (cur != null) {
                sh.setShader(cur);
                c.drawCircle(cx, cy, inner, sh);
            } else {
                p.setColor(0xFF3E8FD6);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(R * 0.7f);
                p.setFakeBoldText(true);
                c.drawText("TK", cx, cy + R * 0.25f, p);
            }
            p.setColor(0x33FFFFFF);
            c.drawOval(cx - inner * 0.7f, cy - inner * 0.9f, cx + inner * 0.7f, cy - inner * 0.25f, p);

            mx.setRotate(t * 120f, cx, cy);
            ring.setLocalMatrix(mx);
            st.setShader(ring);
            st.setStrokeWidth(4.5f * d);
            c.drawCircle(cx, cy, R - 1 * d, st);
            st.setShader(null);
            st.setStrokeWidth(1.2f * d);
            st.setColor(0xFF6FA8D8);
            c.drawCircle(cx, cy, R + 1.5f * d, st);

            // লোগোর মাথায় গলন্ত তুষার
            st.setStrokeWidth(5f * d);
            st.setColor(0xFFFFFFFF);
            rf.set(cx - R - 0.5f * d, cy - R - 2 * d, cx + R + 0.5f * d, cy + R);
            c.drawArc(rf, 205, 130, false, st);
            p.setColor(0xFFFFFFFF);
            float[] angs = {215f, 240f, 270f, 300f, 325f};
            for (int i = 0; i < angs.length; i++) {
                double ar = Math.toRadians(angs[i]);
                float rr = (2.4f + (i % 2) + 0.5f * S(t * 1.5f + i)) * d;
                c.drawCircle(cx + C(ar) * (R + 0.5f * d), cy + S(ar) * (R + 0.5f * d) - 1 * d, rr, p);
            }
            for (int i = 0; i < 2; i++) {
                double ar = Math.toRadians(i == 0 ? 232 : 308);
                float x = cx + C(ar) * R, y = cy + S(ar) * R;
                float len = (5 + 4 * (0.5f + 0.5f * S(t * 1.7f + i * 2))) * d;
                tmp.reset();
                tmp.moveTo(x - 2.2f * d, y);
                tmp.lineTo(x, y + len);
                tmp.lineTo(x + 2.2f * d, y);
                tmp.close();
                p.setColor(0xEEFFFFFF);
                c.drawPath(tmp, p);
                float dp = (t * 0.7f + i * 0.5f) % 1f;
                if (dp < 0.6f) {
                    p.setColor(0xAA9ACFF3);
                    c.drawCircle(x, y + len + dp * 10 * d, 1.4f * d, p);
                }
            }
            c.restore();
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ পেঙ্গুইন ============================
    static final class PenguinView extends View {
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path pth = new Path();
        final RectF rf = new RectF();
        final Typeface hiTf = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC);
        final long t0 = SystemClock.uptimeMillis();
        float jumpAt = -10f;
        boolean live;

        PenguinView(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            setCameraDistance(7000 * d);
            setClickable(true);
            setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { hop(); }
            });
        }

        float now() { return (SystemClock.uptimeMillis() - t0) / 1000f; }

        void hop() {
            try {
                jumpAt = now();
                animate().cancel();
                setRotationY(0f);
                animate().rotationY(360f).translationY(-26 * d).setStartDelay(0).setDuration(260)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(new Runnable() {
                            @Override public void run() {
                                animate().translationY(0f).setStartDelay(0).setDuration(560)
                                        .setInterpolator(new BounceInterpolator())
                                        .withEndAction(new Runnable() {
                                            @Override public void run() { setRotationY(0f); }
                                        }).start();
                            }
                        }).start();
            } catch (Throwable t) { }
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; animate().cancel(); super.onDetachedFromWindow(); }

        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            if (s <= 0) return;
            float t = now();
            float cx = s * 0.60f;
            float cyc = t % 2.8f;
            float k = cyc < 1.4f ? Math.min(1f, cyc / 0.2f) : Math.max(0f, 1f - (cyc - 1.4f) / 0.25f);
            boolean boost = (t - jumpAt) < 1.2f;
            if (boost) k = 1f;

            p.setColor(0x332B4C6E);
            c.drawOval(cx - 0.22f * s, 0.95f * s, cx + 0.22f * s, 0.995f * s, p);

            c.save();
            c.translate(0, S(t * 2.6f) * s * 0.015f);
            c.rotate(S(t * 1.8f) * 3.5f, cx, 0.97f * s);

            // পেছনের ডানা
            c.save();
            c.rotate(-14 - S(t * 3f) * 5, cx + 0.22f * s, 0.60f * s);
            p.setColor(0xFF1B2733);
            c.drawOval(cx + 0.16f * s, 0.58f * s, cx + 0.28f * s, 0.86f * s, p);
            c.restore();

            // পা
            p.setColor(0xFFFF9F1C);
            c.drawOval(cx - 0.17f * s, 0.92f * s, cx - 0.03f * s, 0.985f * s, p);
            c.drawOval(cx + 0.03f * s, 0.92f * s, cx + 0.17f * s, 0.985f * s, p);

            // শরীর + পেট
            p.setColor(0xFF22303D);
            c.drawOval(cx - 0.25f * s, 0.36f * s, cx + 0.25f * s, 0.97f * s, p);
            p.setColor(0xFFF9FBFD);
            c.drawOval(cx - 0.17f * s, 0.53f * s, cx + 0.17f * s, 0.95f * s, p);

            // মাথা + মুখ
            p.setColor(0xFF22303D);
            c.drawCircle(cx, 0.43f * s, 0.21f * s, p);
            p.setColor(0xFFF9FBFD);
            c.drawOval(cx - 0.165f * s, 0.36f * s, cx + 0.165f * s, 0.60f * s, p);

            // হাসি চোখ (পলক)
            float bl = (t % 3.6f) > 3.45f ? 0.25f : 1f;
            float eh = 0.06f * s * bl;
            st.setStrokeWidth(0.024f * s);
            st.setColor(0xFF1B2733);
            rf.set(cx - 0.12f * s, 0.45f * s - eh * 0.5f, cx - 0.04f * s, 0.45f * s + eh * 0.5f);
            c.drawArc(rf, 200, 140, false, st);
            rf.set(cx + 0.04f * s, 0.45f * s - eh * 0.5f, cx + 0.12f * s, 0.45f * s + eh * 0.5f);
            c.drawArc(rf, 200, 140, false, st);

            p.setColor(0x66FF7A8A);
            c.drawCircle(cx - 0.125f * s, 0.51f * s, 0.03f * s, p);
            c.drawCircle(cx + 0.125f * s, 0.51f * s, 0.03f * s, p);

            p.setColor(0xFFFFA62B);
            pth.reset();
            pth.moveTo(cx - 0.04f * s, 0.485f * s);
            pth.lineTo(cx + 0.04f * s, 0.485f * s);
            pth.lineTo(cx, 0.535f * s);
            pth.close();
            c.drawPath(pth, p);

            // মাফলারের লেজ (বাতাসে দোলে)
            c.save();
            c.rotate(-6 + S(t * 5f) * 9, cx + 0.11f * s, 0.62f * s);
            p.setColor(0xFFC62F35);
            rf.set(cx + 0.06f * s, 0.61f * s, cx + 0.16f * s, 0.84f * s);
            c.drawRoundRect(rf, 0.03f * s, 0.03f * s, p);
            st.setStrokeWidth(0.012f * s);
            st.setColor(0xCCFFFFFF);
            c.drawLine(cx + 0.07f * s, 0.70f * s, cx + 0.15f * s, 0.70f * s, st);
            c.drawLine(cx + 0.07f * s, 0.76f * s, cx + 0.15f * s, 0.76f * s, st);
            st.setColor(0xFFC62F35);
            for (int i = 0; i < 4; i++) {
                float x = cx + 0.075f * s + i * 0.027f * s;
                c.drawLine(x, 0.84f * s, x, 0.875f * s, st);
            }
            c.restore();

            // মাফলার
            p.setColor(0xFFD63B3B);
            rf.set(cx - 0.215f * s, 0.565f * s, cx + 0.215f * s, 0.655f * s);
            c.drawRoundRect(rf, 0.045f * s, 0.045f * s, p);
            st.setColor(0xCCFFFFFF);
            for (int i = 0; i < 5; i++) {
                float x = cx - 0.16f * s + i * 0.08f * s;
                c.drawLine(x, 0.578f * s, x + 0.02f * s, 0.642f * s, st);
            }

            // টুপি
            p.setColor(0xFFD9383E);
            pth.reset();
            pth.moveTo(cx - 0.215f * s, 0.37f * s);
            pth.cubicTo(cx - 0.22f * s, 0.13f * s, cx + 0.20f * s, 0.11f * s, cx + 0.215f * s, 0.37f * s);
            pth.close();
            c.drawPath(pth, p);
            p.setColor(0xCCFFFFFF);
            for (int i = 0; i < 5; i++) c.drawCircle(cx - 0.12f * s + i * 0.06f * s, 0.27f * s, 0.011f * s, p);
            p.setColor(0xFFF4E9DC);
            rf.set(cx - 0.235f * s, 0.325f * s, cx + 0.235f * s, 0.395f * s);
            c.drawRoundRect(rf, 0.035f * s, 0.035f * s, p);
            st.setColor(0xFFD9383E);
            st.setStrokeWidth(0.01f * s);
            pth.reset();
            pth.moveTo(cx - 0.21f * s, 0.36f * s);
            for (int i = 1; i <= 10; i++) {
                pth.lineTo(cx - 0.21f * s + i * 0.042f * s, (i % 2 == 1) ? 0.343f * s : 0.377f * s);
            }
            c.drawPath(pth, st);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(cx + 0.02f * s + S(t * 4f) * 0.012f * s, 0.135f * s + Math.abs(S(t * 4f)) * 0.01f * s, 0.06f * s, p);

            // হাত নাড়ানো ডানা (Hi!)
            float ang = 15f + (135f + S(t * 16f) * 24f - 15f) * k;
            c.save();
            c.rotate(ang, cx - 0.21f * s, 0.62f * s);
            p.setColor(0xFF1B2733);
            c.drawOval(cx - 0.26f * s, 0.60f * s, cx - 0.16f * s, 0.86f * s, p);
            c.restore();
            c.restore();

            // "Hi!" লেখা
            float pop = 1f + 0.18f * Math.max(0f, S(t * 3.4f)) + (boost ? 0.15f : 0f);
            int ha = (int) (255 * (0.45f + 0.55f * k));
            c.save();
            c.translate(0.17f * s, 0.27f * s);
            c.rotate(-14f);
            c.scale(pop, pop);
            p.setTypeface(hiTf);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(0.17f * s);
            st.setTypeface(hiTf);
            st.setTextAlign(Paint.Align.CENTER);
            st.setTextSize(0.17f * s);
            st.setStrokeWidth(0.03f * s);
            st.setColor(Color.argb(ha, 0x2B, 0x4C, 0x6E));
            c.drawText(HI_TEXT, 0, 0, st);
            p.setColor(Color.argb(ha, 255, 255, 255));
            c.drawText(HI_TEXT, 0, 0, p);
            c.restore();

            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ বরফের JOIN বাটন ============================
    static final class IceButton extends View {
        final float d;
        final String text;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tsh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path pill = new Path(), cap = new Path(), tmp = new Path();
        final RectF r = new RectF(), rf = new RectF();
        final Matrix mx = new Matrix();
        final Random rnd = new Random(8);
        final ArrayList<float[]> drops = new ArrayList<float[]>();
        final float[] bump = new float[8], dep = new float[9], ph = new float[9], tipX = new float[9], tipY = new float[9];
        LinearGradient fill, shine, txtG, iceG;
        float rad, last, next = 1.2f;
        float[] icX = new float[0];
        final long t0 = SystemClock.uptimeMillis();
        boolean live;
        int W, H;

        IceButton(Context c, String text) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            this.text = text == null ? "" : text;
            st.setStyle(Paint.Style.STROKE);
            Typeface tf = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
            tp.setTypeface(tf);
            tp.setTextAlign(Paint.Align.CENTER);
            tsh.setTypeface(tf);
            tsh.setTextAlign(Paint.Align.CENTER);
            tsh.setColor(0xFF3D74A6);
            setClickable(true);
            setCameraDistance(6000 * d);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); live = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { live = false; animate().cancel(); super.onDetachedFromWindow(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            W = w;
            H = h;
            if (w <= 0 || h <= 0) return;
            Random rr = new Random(4);
            r.set(6 * d, 12 * d, w - 6 * d, h - 8 * d);
            rad = r.height() / 2f;
            pill.reset();
            pill.addRoundRect(r, rad, rad, Path.Direction.CW);
            fill = new LinearGradient(0, r.top, 0, r.bottom, new int[]{0xFFD9EEFD, 0xFF9FCDF0, 0xFF6EA9DB},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            shine = new LinearGradient(0, 0, r.height() * 1.2f, r.height(), new int[]{0x00FFFFFF, 0x99FFFFFF, 0x00FFFFFF},
                    null, Shader.TileMode.CLAMP);
            for (int i = 0; i < bump.length; i++) bump[i] = (3 + rr.nextFloat() * 4) * d;
            for (int i = 0; i < dep.length; i++) { dep[i] = (4 + rr.nextFloat() * 7) * d; ph[i] = rr.nextFloat() * 6.28f; }
            icX = new float[]{r.left + r.width() * 0.22f, r.left + r.width() * 0.58f, r.left + r.width() * 0.84f};
            float cb = r.top + 7 * d;
            iceG = new LinearGradient(0, cb - 2 * d, 0, cb + 16 * d, 0xFFFFFFFF, 0xFFA9D6F5, Shader.TileMode.CLAMP);

            float ts = r.height() * 0.42f;
            tp.setTextSize(ts);
            float tw = tp.measureText(text);
            if (tw > r.width() * 0.8f && tw > 0) ts = ts * (r.width() * 0.8f) / tw;
            tp.setTextSize(ts);
            tsh.setTextSize(ts);
            txtG = new LinearGradient(0, r.centerY() - ts / 2f, 0, r.centerY() + ts / 2f, 0xFFFFFFFF, 0xFFDDEFFF, Shader.TileMode.CLAMP);
            tp.setShader(txtG);
        }

        @Override protected void onDraw(Canvas c) {
            if (fill == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float dt = Math.min(0.05f, Math.max(0f, t - last));
            last = t;
            float pulse = 1f + 0.022f * S(t * 3.2f);
            c.save();
            c.scale(pulse, pulse, W / 2f, H / 2f);

            p.setColor(0x402A6496);
            rf.set(r.left + 4 * d, r.top + 5 * d, r.right - 4 * d, r.bottom + 5 * d);
            c.drawRoundRect(rf, rad, rad, p);
            sh.setShader(fill);
            c.drawPath(pill, sh);
            p.setColor(0x66FFFFFF);
            rf.set(r.left + 10 * d, r.top + 3 * d, r.right - 10 * d, r.centerY());
            c.drawRoundRect(rf, rad * 0.8f, rad * 0.5f, p);
            mx.setTranslate(r.left + ((t % 2.4f) / 2.4f) * (r.width() * 1.8f) - r.width() * 0.4f, 0);
            shine.setLocalMatrix(mx);
            sh.setShader(shine);
            c.drawPath(pill, sh);

            st.setStrokeWidth(2.6f * d);
            st.setColor(0xE6FFFFFF);
            rf.set(r.left + 1.3f * d, r.top + 1.3f * d, r.right - 1.3f * d, r.bottom - 1.3f * d);
            c.drawRoundRect(rf, rad, rad, st);
            st.setStrokeWidth(1.3f * d);
            st.setColor(0xFF5A98CC);
            c.drawRoundRect(r, rad, rad, st);

            float cb = r.top + 7 * d;
            sh.setShader(iceG);
            for (int i = 0; i < icX.length; i++) {
                float len = (6 + 6 * (0.5f + 0.5f * S(t * 1.5f + i * 2.3f))) * d;
                tmp.reset();
                tmp.moveTo(icX[i] - 2.6f * d, cb - 2 * d);
                tmp.quadTo(icX[i] - 0.8f * d, cb + len * 0.6f, icX[i], cb + len);
                tmp.quadTo(icX[i] + 0.8f * d, cb + len * 0.6f, icX[i] + 2.6f * d, cb - 2 * d);
                tmp.close();
                c.drawPath(tmp, sh);
            }
            meltCap(cap, r.left + rad * 0.5f, r.right - rad * 0.5f, r.top - 3 * d, cb, bump, dep, ph, t, d, tipX, tipY);
            p.setColor(0xFFFFFFFF);
            c.drawPath(cap, p);
            st.setStrokeWidth(1f * d);
            st.setColor(0x55A8CBE8);
            c.drawPath(cap, st);

            float ty = r.centerY() + 3 * d - (tp.descent() + tp.ascent()) / 2f;
            c.drawText(text, W / 2f, ty + 2.6f * d, tsh);
            c.drawText(text, W / 2f, ty, tp);

            if (t > next && drops.size() < 6) {
                int i = 1 + rnd.nextInt(dep.length - 2);
                drops.add(new float[]{tipX[i], tipY[i], 0f, 0f, 0f});
                next = t + 1.0f + rnd.nextFloat() * 1.2f;
            }
            drops(c, drops, dt, r.bottom - 6 * d, p, st, d, 1.8f);
            c.restore();
            if (live) postInvalidateOnAnimation();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                animate().scaleX(0.93f).scaleY(0.93f).rotationX(14f).setStartDelay(0).setDuration(110)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                animate().scaleX(1f).scaleY(1f).rotationX(0f).setStartDelay(0).setDuration(420)
                        .setInterpolator(new OvershootInterpolator(3f)).start();
            }
            return super.onTouchEvent(e);
        }
    }
}
