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
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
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
import java.util.Random;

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
        col.setPadding((int) (18 * den), (int) (36 * den), (int) (18 * den), (int) (20 * den));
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

    // assets থেকে চ্যানেল লোগো (MrtkLogo.png)
    static Bitmap loadAsset(Context c) {
        String[] names = {LOGO_FILE, "access/" + LOGO_FILE};
        for (String n : names) {
            InputStream in = null;
            try {
                in = c.getAssets().open(n);
                Bitmap bm = BitmapFactory.decodeStream(in);
                if (bm != null) {
                    int mx = Math.max(bm.getWidth(), bm.getHeight());
                    if (mx > 320) {
                        float sc = 320f / mx;
                        bm = Bitmap.createScaledBitmap(bm, Math.max(1, (int) (bm.getWidth() * sc)),
                                Math.max(1, (int) (bm.getHeight() * sc)), true);
                    }
                    return bm;
                }
            } catch (Throwable t) {
            } finally {
                if (in != null) { try { in.close(); } catch (Throwable t2) { } }
            }
        }
        return null;
    }

    // অ্যাপের নিজের আইকন
    static Bitmap appIcon(Context c) {
        try {
            PackageManager pm = c.getPackageManager();
            Drawable dr = c.getApplicationInfo().loadIcon(pm);
            int s = 192;
            Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            dr.setBounds(0, 0, s, s);
            dr.draw(cv);
            return b;
        } catch (Throwable t) {
            return null;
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
            f = new float[46 * 4];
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

    // ============================ বরফ ফাটার ইফেক্ট ============================
    static final class Crack {
        final float x, y, born;
        final float[][] br;
        final float[] sh;

        Crack(float x, float y, float born, float d, Random r) {
            this.x = x;
            this.y = y;
            this.born = born;
            int n = 7;
            br = new float[n][];
            for (int i = 0; i < n; i++) {
                float ang = (float) (i * Math.PI * 2 / n + r.nextFloat() * 0.6f);
                int segs = 3;
                float[] pts = new float[(segs + 1) * 2];
                float px = x, py = y;
                pts[0] = px;
                pts[1] = py;
                for (int s = 1; s <= segs; s++) {
                    float len = (10 + r.nextFloat() * 14) * d;
                    ang += (r.nextFloat() - 0.5f) * 0.9f;
                    px += C(ang) * len;
                    py += S(ang) * len;
                    pts[s * 2] = px;
                    pts[s * 2 + 1] = py;
                }
                br[i] = pts;
            }
            sh = new float[10 * 4];
            for (int i = 0; i < sh.length; i += 4) {
                sh[i] = (float) (r.nextFloat() * Math.PI * 2);
                sh[i + 1] = (60 + r.nextFloat() * 140) * d;
                sh[i + 2] = (2 + r.nextFloat() * 3) * d;
                sh[i + 3] = r.nextFloat() * 360f;
            }
        }

        boolean draw(Canvas c, float t, Paint p, Paint st, float d) {
            float a = t - born;
            if (a > 0.9f) return false;
            float g = Math.min(1f, a / 0.16f);
            float al = a < 0.3f ? 1f : Math.max(0f, 1f - (a - 0.3f) / 0.6f);
            st.setStrokeCap(Paint.Cap.ROUND);
            for (float[] pts : br) {
                for (int s = 0; s + 3 < pts.length; s += 2) {
                    float x1 = x + (pts[s] - x) * g, y1 = y + (pts[s + 1] - y) * g;
                    float x2 = x + (pts[s + 2] - x) * g, y2 = y + (pts[s + 3] - y) * g;
                    st.setStrokeWidth(2.4f * d);
                    st.setColor(Color.argb((int) (220 * al), 255, 255, 255));
                    c.drawLine(x1, y1, x2, y2, st);
                    st.setStrokeWidth(1f * d);
                    st.setColor(Color.argb((int) (200 * al), 110, 170, 225));
                    c.drawLine(x1, y1, x2, y2, st);
                }
            }
            st.setStrokeWidth(2f * d);
            st.setColor(Color.argb((int) (170 * al), 255, 255, 255));
            c.drawCircle(x, y, (8 + a * 70) * d, st);
            p.setColor(Color.argb((int) (230 * al), 225, 242, 255));
            for (int i = 0; i < sh.length; i += 4) {
                float dist = sh[i + 1] * a;
                float sx = x + C(sh[i]) * dist;
                float sy = y + S(sh[i]) * dist + 260 * d * a * a;
                float z = sh[i + 2];
                c.save();
                c.rotate(sh[i + 3] + a * 400f, sx, sy);
                c.drawRect(sx - z, sy - z * 0.6f, sx + z, sy + z * 0.6f, p);
                c.restore();
            }
            return true;
        }
    }

    // ============================ বরফের কার্ড ============================
    static final class IceCard extends FrameLayout {
        static final float TOP = 10f;
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Random rnd = new Random(11);
        final Path body = new Path(), cap = new Path(), tmp = new Path(), bottom = new Path(), frostP = new Path();
        final RectF rf = new RectF();
        final Matrix mx = new Matrix();
        LinearGradient bodyG, shineG, capG, iceG;
        float[] icX, icL, icW, frost, flakes, spark;
        final ArrayList<float[]> drops = new ArrayList<float[]>();
        final ArrayList<Crack> cracks = new ArrayList<Crack>();
        final long t0 = SystemClock.uptimeMillis();
        float lastD, nextDrip = 0.6f, capBot;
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
            setElevation(14 * d);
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
            bodyG = new LinearGradient(0, top, 0, h, new int[]{0xFFF1F9FF, 0xFFD6ECFC, 0xFFB9DBF5}, null, Shader.TileMode.CLAMP);
            shineG = new LinearGradient(0, 0, w * 0.45f, h * 0.35f, new int[]{0x00FFFFFF, 0x70FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);

            // উপরের জমাট তুষার
            cap.reset();
            capBot = top + 20 * d;
            cap.moveTo(-3 * d, capBot);
            cap.quadTo(-6 * d, top - 2 * d, 16 * d, top - 5 * d);
            int n = 7;
            float seg = (w - 32 * d) / n;
            for (int i = 0; i < n; i++) {
                float x0 = 16 * d + seg * i;
                cap.quadTo(x0 + seg / 2f, top - (9 + r.nextFloat() * 7) * d, x0 + seg, top - (3 + r.nextFloat() * 3) * d);
            }
            cap.quadTo(w + 6 * d, top - 2 * d, w + 3 * d, capBot);
            int m = 9;
            float seg2 = (w + 6 * d) / m;
            for (int i = 0; i < m; i++) {
                float x1 = w + 3 * d - seg2 * (i + 1);
                cap.quadTo(x1 + seg2 / 2f, capBot + (6 + r.nextFloat() * 10) * d, x1, capBot - r.nextFloat() * 3 * d);
            }
            cap.close();
            capG = new LinearGradient(0, top - 12 * d, 0, capBot + 14 * d,
                    new int[]{0xFFFFFFFF, 0xFFF4FAFF, 0xFFDCEEFB}, null, Shader.TileMode.CLAMP);
            iceG = new LinearGradient(0, capBot - 2 * d, 0, capBot + 36 * d, 0xFFFFFFFF, 0x88A9D6F5, Shader.TileMode.CLAMP);

            // বরফের ঝুলন্ত দণ্ড (icicle)
            int k = 7;
            icX = new float[k];
            icL = new float[k];
            icW = new float[k];
            for (int i = 0; i < k; i++) {
                icX[i] = w * (0.07f + 0.86f * (i + 0.2f + r.nextFloat() * 0.6f) / k);
                icL[i] = (12 + r.nextFloat() * 22) * d;
                icW[i] = (3.5f + r.nextFloat() * 3f) * d;
            }

            // নিচের তুষার
            bottom.reset();
            bottom.moveTo(0, h);
            bottom.lineTo(0, h - 12 * d);
            int b = 8;
            float seg3 = w / (float) b;
            for (int i = 0; i < b; i++) {
                float x0 = seg3 * i;
                bottom.quadTo(x0 + seg3 / 2f, h - (18 + r.nextFloat() * 8) * d, x0 + seg3, h - (10 + r.nextFloat() * 4) * d);
            }
            bottom.lineTo(w, h);
            bottom.close();

            frost = new float[70 * 3];
            for (int i = 0; i < frost.length; i += 3) {
                frost[i] = r.nextFloat() * w;
                frost[i + 1] = top + r.nextFloat() * (h - top);
                frost[i + 2] = (0.6f + r.nextFloat() * 1.8f) * d;
            }
            frostP.reset();
            for (int i = 0; i < 6; i++) {
                float px = r.nextFloat() * w, py = top + r.nextFloat() * (h - top);
                frostP.moveTo(px, py);
                for (int s = 0; s < 4; s++) {
                    px += (r.nextFloat() - 0.5f) * 40 * d;
                    py += (r.nextFloat() - 0.5f) * 40 * d;
                    frostP.lineTo(px, py);
                }
            }
            flakes = new float[16 * 4];
            for (int i = 0; i < flakes.length; i += 4) {
                flakes[i] = r.nextFloat() * w;
                flakes[i + 1] = top + r.nextFloat() * (h - top);
                flakes[i + 2] = (12 + r.nextFloat() * 30) * d;
                flakes[i + 3] = (1f + r.nextFloat() * 2.2f) * d;
            }
            spark = new float[8 * 3];
            for (int i = 0; i < spark.length; i += 3) {
                spark[i] = r.nextFloat() * w;
                spark[i + 1] = top + r.nextFloat() * (h - top);
                spark[i + 2] = r.nextFloat() * 6.28f;
            }
        }

        float melt(int i, float t) { return icL[i] * (0.8f + 0.2f * (0.5f + 0.5f * S(t * 1.4f + i * 1.9f))); }

        @Override protected void onDraw(Canvas c) {
            if (bodyG == null) return;
            float t = now();
            p.setShader(bodyG);
            c.drawPath(body, p);
            p.setShader(null);

            c.save();
            c.clipPath(body);
            p.setColor(0x80FFFFFF);
            for (int i = 0; i < frost.length; i += 3) c.drawCircle(frost[i], frost[i + 1], frost[i + 2], p);
            st.setStrokeWidth(1f * d);
            st.setColor(0x45FFFFFF);
            c.drawPath(frostP, st);
            float sx = ((t % 3.8f) / 3.8f) * W * 2.0f - W * 0.7f;
            mx.setTranslate(sx, 0);
            shineG.setLocalMatrix(mx);
            p.setShader(shineG);
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
            p.setColor(0xEEFFFFFF);
            c.drawPath(bottom, p);
            c.restore();

            st.setStrokeWidth(3.2f * d);
            st.setColor(0xD9FFFFFF);
            rf.set(2.6f * d, TOP * d + 2.6f * d, W - 2.6f * d, H - 2.6f * d);
            c.drawRoundRect(rf, 24 * d, 24 * d, st);
            st.setStrokeWidth(1.4f * d);
            st.setColor(0xFF7DB4E0);
            rf.set(0.7f * d, TOP * d + 0.7f * d, W - 0.7f * d, H - 0.7f * d);
            c.drawRoundRect(rf, 26 * d, 26 * d, st);

            // গলতে থাকা icicle
            for (int i = 0; i < icX.length; i++) {
                float len = melt(i, t);
                float x = icX[i], y0 = capBot - 2 * d, wob = S(t * 2f + i) * 0.8f * d;
                tmp.reset();
                tmp.moveTo(x - icW[i], y0);
                tmp.quadTo(x - icW[i] * 0.4f, y0 + len * 0.6f, x + wob, y0 + len);
                tmp.quadTo(x + icW[i] * 0.4f, y0 + len * 0.6f, x + icW[i], y0);
                tmp.close();
                p.setShader(iceG);
                c.drawPath(tmp, p);
                p.setShader(null);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(x + wob, y0 + len - 1.5f * d, 1.1f * d, p);
            }
            p.setShader(capG);
            c.drawPath(cap, p);
            p.setShader(null);
            st.setStrokeWidth(1f * d);
            st.setColor(0x66A8CBE8);
            c.drawPath(cap, st);

            if (t > nextDrip && icX.length > 0) {
                int i = rnd.nextInt(icX.length);
                drops.add(new float[]{icX[i], capBot - 2 * d + melt(i, t), 0f, 0f, 0f});
                nextDrip = t + 0.35f + rnd.nextFloat() * 0.9f;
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
                if (flakes[i + 1] > H) { flakes[i + 1] = TOP * d; flakes[i] = rnd.nextFloat() * W; }
                c.drawCircle(flakes[i], flakes[i + 1], flakes[i + 3], p);
            }

            // গলে পড়া পানির ফোঁটা
            for (int i = drops.size() - 1; i >= 0; i--) {
                float[] q = drops.get(i);
                q[3] += dt;
                if (q[4] == 0f) {
                    float rr = 2.6f * d;
                    boolean fall = q[3] >= 0.35f;
                    if (!fall) rr = 2.6f * d * (q[3] / 0.35f);
                    else { q[2] += 1100 * d * dt; q[1] += q[2] * dt; }
                    if (q[1] > H - 8 * d) { q[4] = 1f; q[3] = 0f; continue; }
                    if (fall) {
                        p.setColor(0x559ACFF3);
                        c.drawOval(q[0] - rr * 0.6f, q[1] - rr * 3.2f, q[0] + rr * 0.6f, q[1], p);
                    }
                    p.setColor(0xCC9ACFF3);
                    c.drawCircle(q[0], q[1], rr, p);
                    p.setColor(0xFFFFFFFF);
                    c.drawCircle(q[0] - rr * 0.3f, q[1] - rr * 0.3f, rr * 0.35f, p);
                } else {
                    float a = q[3] / 0.4f;
                    if (a >= 1f) { drops.remove(i); continue; }
                    st.setStrokeWidth(1.2f * d);
                    st.setColor(Color.argb((int) (200 * (1 - a)), 154, 207, 243));
                    c.drawOval(q[0] - (4 + 14 * a) * d, q[1] - (1.5f + 3 * a) * d,
                            q[0] + (4 + 14 * a) * d, q[1] + (1.5f + 3 * a) * d, st);
                }
            }

            // ঝিকিমিকি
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

            for (int i = cracks.size() - 1; i >= 0; i--) {
                if (!cracks.get(i).draw(c, t, p, st, d)) cracks.remove(i);
            }
            if (live) postInvalidateOnAnimation();
        }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            try {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    if (cracks.size() > 6) cracks.remove(0);
                    cracks.add(new Crack(e.getX(), e.getY(), now(), d, rnd));
                }
            } catch (Throwable t) { }
            return super.dispatchTouchEvent(e);
        }
    }

    // ============================ ফিচার বক্স ============================
    static final class FeatureBox extends FrameLayout {
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path body = new Path(), cap = new Path(), tmp = new Path();
        final RectF rf = new RectF();
        final Matrix mx = new Matrix();
        final Random rnd = new Random(3);
        final ArrayList<float[]> drops = new ArrayList<float[]>();
        LinearGradient fill, shine, iceG;
        float[] icX, icL;
        final long t0 = SystemClock.uptimeMillis();
        float last, next = 1.2f, top, capB;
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
            fill = new LinearGradient(0, top, 0, h, new int[]{0xF7FFFFFF, 0xE6EEF7FE, 0xD9E1F0FC}, null, Shader.TileMode.CLAMP);
            shine = new LinearGradient(0, 0, w * 0.3f, h * 0.6f, new int[]{0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            capB = top + 8 * d;
            cap.reset();
            cap.moveTo(4 * d, capB);
            cap.quadTo(2 * d, top - 3 * d, 14 * d, top - 4 * d);
            int n = 6;
            float seg = (w - 28 * d) / n;
            for (int i = 0; i < n; i++) {
                float x0 = 14 * d + seg * i;
                cap.quadTo(x0 + seg / 2f, top - (5 + r.nextFloat() * 4) * d, x0 + seg, top - (2 + r.nextFloat() * 2) * d);
            }
            cap.quadTo(w - 2 * d, top - 3 * d, w - 4 * d, capB);
            int m = 7;
            float seg2 = (w - 8 * d) / m;
            for (int i = 0; i < m; i++) {
                float x1 = w - 4 * d - seg2 * (i + 1);
                cap.quadTo(x1 + seg2 / 2f, capB + (4 + r.nextFloat() * 6) * d, x1, capB - r.nextFloat() * 2 * d);
            }
            cap.close();
            icX = new float[]{w * 0.10f, w * 0.74f, w * 0.83f, w * 0.91f};
            icL = new float[]{9 * d, 14 * d, 21 * d, 12 * d};
            iceG = new LinearGradient(0, capB - 2 * d, 0, capB + 24 * d, 0xFFFFFFFF, 0x88A9D6F5, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            if (fill == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float dt = Math.min(0.05f, Math.max(0f, t - last));
            last = t;

            p.setColor(0x262D6A9E);
            rf.set(1 * d, top + 3 * d, W - 1 * d, H + 3 * d);
            c.drawRoundRect(rf, 18 * d, 18 * d, p);
            p.setShader(fill);
            c.drawPath(body, p);
            p.setShader(null);
            c.save();
            c.clipPath(body);
            mx.setTranslate(((t % 5f) / 5f) * W * 2f - W * 0.6f, 0);
            shine.setLocalMatrix(mx);
            p.setShader(shine);
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
            c.restore();
            st.setStrokeWidth(2.2f * d);
            st.setColor(0xE6FFFFFF);
            rf.set(1.1f * d, top + 1.1f * d, W - 1.1f * d, H - 1.1f * d);
            c.drawRoundRect(rf, 17 * d, 17 * d, st);
            st.setStrokeWidth(1f * d);
            st.setColor(0x8877AEDB);
            rf.set(0, top, W, H);
            c.drawRoundRect(rf, 18 * d, 18 * d, st);

            for (int i = 0; i < icX.length; i++) {
                float len = icL[i] * (0.78f + 0.22f * (0.5f + 0.5f * S(t * 1.6f + i * 2.1f)));
                float x = icX[i], y0 = capB - 2 * d, wd = 3.2f * d;
                tmp.reset();
                tmp.moveTo(x - wd, y0);
                tmp.quadTo(x - wd * 0.3f, y0 + len * 0.6f, x, y0 + len);
                tmp.quadTo(x + wd * 0.3f, y0 + len * 0.6f, x + wd, y0);
                tmp.close();
                p.setShader(iceG);
                c.drawPath(tmp, p);
                p.setShader(null);
            }
            p.setColor(0xFFFFFFFF);
            c.drawPath(cap, p);
            st.setColor(0x55A8CBE8);
            c.drawPath(cap, st);

            if (t > next) {
                int i = rnd.nextInt(icX.length);
                drops.add(new float[]{icX[i], capB - 2 * d + icL[i] * 0.9f, 0f});
                next = t + 1.4f + rnd.nextFloat() * 1.2f;
            }
            for (int i = drops.size() - 1; i >= 0; i--) {
                float[] q = drops.get(i);
                q[2] += 900 * d * dt;
                q[1] += q[2] * dt;
                if (q[1] > H - 5 * d) { drops.remove(i); continue; }
                p.setColor(0xAA9ACFF3);
                c.drawCircle(q[0], q[1], 2.2f * d, p);
            }
            if (live) postInvalidateOnAnimation();
        }
    }

    // ============================ লোগো (চ্যানেল ⇄ অ্যাপ, 3D ফ্লিপ) ============================
    static final class LogoView extends View {
        final float d;
        final Bitmap a, b;
        int idx = 0;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Path clip = new Path(), tmp = new Path();
        final RectF rf = new RectF();
        final Rect src = new Rect();
        final Matrix mx = new Matrix();
        final Handler h = new Handler(Looper.getMainLooper());
        SweepGradient ring;
        RadialGradient glow;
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
                animate().rotationY(90f).setStartDelay(0).setDuration(200).setInterpolator(new AccelerateInterpolator())
                        .withEndAction(new Runnable() {
                            @Override public void run() {
                                idx ^= 1;
                                setRotationY(-90f);
                                invalidate();
                                animate().rotationY(0f).setStartDelay(0).setDuration(340)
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

        @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
            super.onSizeChanged(w, hh, ow, oh);
            cx = w / 2f;
            cy = hh / 2f;
            R = Math.min(w, hh) / 2f - 5 * d;
            if (R <= 0) return;
            clip.reset();
            clip.addCircle(cx, cy, R - 3 * d, Path.Direction.CW);
            ring = new SweepGradient(cx, cy, new int[]{0xFFFFFFFF, 0xFF8CCBFA, 0xFF3E8FD6, 0xFFBFE6FF, 0xFFFFFFFF}, null);
            glow = new RadialGradient(cx, cy, R + 5 * d, new int[]{0x99CFEFFF, 0x00CFEFFF}, new float[]{0.7f, 1f}, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            if (ring == null) return;
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            c.save();
            c.translate(0, S(t * 2.2f) * 2.2f * d);

            p.setShader(glow);
            p.setAlpha((int) (255 * (0.7f + 0.3f * S(t * 3f))));
            c.drawCircle(cx, cy, R + 5 * d, p);
            p.setShader(null);
            p.setAlpha(255);

            Bitmap bm = idx == 0 ? (a != null ? a : b) : (b != null ? b : a);
            c.save();
            c.clipPath(clip);
            p.setColor(0xFFDDEFFD);
            c.drawCircle(cx, cy, R, p);
            if (bm != null) {
                int s = Math.min(bm.getWidth(), bm.getHeight());
                src.set((bm.getWidth() - s) / 2, (bm.getHeight() - s) / 2, (bm.getWidth() + s) / 2, (bm.getHeight() + s) / 2);
                rf.set(cx - R + 3 * d, cy - R + 3 * d, cx + R - 3 * d, cy + R - 3 * d);
                c.drawBitmap(bm, src, rf, bp);
            } else {
                p.setColor(0xFF3E8FD6);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(R * 0.7f);
                p.setFakeBoldText(true);
                c.drawText("TK", cx, cy + R * 0.25f, p);
            }
            p.setColor(0x40FFFFFF);
            c.drawOval(cx - R * 0.8f, cy - R * 0.95f, cx + R * 0.8f, cy - R * 0.1f, p);
            c.restore();

            mx.setRotate(t * 120f, cx, cy);
            ring.setLocalMatrix(mx);
            st.setShader(ring);
            st.setStrokeWidth(4.5f * d);
            c.drawCircle(cx, cy, R - 1 * d, st);
            st.setShader(null);
            st.setStrokeWidth(1.2f * d);
            st.setColor(0xFF6FA8D8);
            c.drawCircle(cx, cy, R + 1.5f * d, st);

            // লোগোর মাথায় তুষার + ছোট icicle
            st.setStrokeWidth(5f * d);
            st.setColor(0xFFFFFFFF);
            rf.set(cx - R - 0.5f * d, cy - R - 2 * d, cx + R + 0.5f * d, cy + R);
            c.drawArc(rf, 205, 130, false, st);
            p.setColor(0xFFFFFFFF);
            float[] angs = {215f, 240f, 270f, 300f, 325f};
            for (int i = 0; i < angs.length; i++) {
                double ar = Math.toRadians(angs[i]);
                c.drawCircle(cx + C(ar) * (R + 0.5f * d), cy + S(ar) * (R + 0.5f * d) - 1 * d,
                        (2.4f + (i % 2)) * d, p);
            }
            for (int i = 0; i < 2; i++) {
                double ar = Math.toRadians(i == 0 ? 232 : 308);
                float x = cx + C(ar) * R, y = cy + S(ar) * R;
                float len = (5 + 3 * (0.5f + 0.5f * S(t * 1.7f + i * 2))) * d;
                tmp.reset();
                tmp.moveTo(x - 2.2f * d, y);
                tmp.lineTo(x, y + len);
                tmp.lineTo(x + 2.2f * d, y);
                tmp.close();
                p.setColor(0xEEFFFFFF);
                c.drawPath(tmp, p);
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
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tsh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path pill = new Path(), cap = new Path(), tmp = new Path();
        final RectF r = new RectF(), rf = new RectF();
        final Matrix mx = new Matrix();
        LinearGradient fill, shine, txtG, iceG;
        float rad;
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

            float cb = r.top + 7 * d;
            cap.reset();
            cap.moveTo(r.left + rad * 0.5f, cb);
            cap.quadTo(r.left + rad * 0.4f, r.top - 6 * d, r.left + rad * 0.9f, r.top - 5 * d);
            int n = 8;
            float x0 = r.left + rad * 0.9f, x1 = r.right - rad * 0.9f, seg = (x1 - x0) / n;
            for (int i = 0; i < n; i++) {
                cap.quadTo(x0 + seg * i + seg / 2f, r.top - (6 + rr.nextFloat() * 4) * d, x0 + seg * (i + 1), r.top - (2 + rr.nextFloat() * 2) * d);
            }
            cap.quadTo(r.right - rad * 0.4f, r.top - 6 * d, r.right - rad * 0.5f, cb);
            float a0 = r.right - rad * 0.5f, a1 = r.left + rad * 0.5f;
            int m = 9;
            float seg2 = (a0 - a1) / m;
            for (int i = 0; i < m; i++) {
                float xe = a0 - seg2 * (i + 1);
                cap.quadTo(xe + seg2 / 2f, cb + (3 + rr.nextFloat() * 6) * d, xe, cb - rr.nextFloat() * 2 * d);
            }
            cap.close();
            icX = new float[]{r.left + r.width() * 0.22f, r.left + r.width() * 0.58f, r.left + r.width() * 0.84f};
            iceG = new LinearGradient(0, cb - 2 * d, 0, cb + 16 * d, 0xFFFFFFFF, 0x88A9D6F5, Shader.TileMode.CLAMP);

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
            float pulse = 1f + 0.022f * S(t * 3.2f);
            c.save();
            c.scale(pulse, pulse, W / 2f, H / 2f);

            p.setColor(0x402A6496);
            rf.set(r.left + 4 * d, r.top + 5 * d, r.right - 4 * d, r.bottom + 5 * d);
            c.drawRoundRect(rf, rad, rad, p);
            p.setShader(fill);
            c.drawPath(pill, p);
            p.setShader(null);

            c.save();
            c.clipPath(pill);
            p.setColor(0x66FFFFFF);
            rf.set(r.left + 10 * d, r.top + 3 * d, r.right - 10 * d, r.centerY());
            c.drawRoundRect(rf, rad * 0.8f, rad * 0.5f, p);
            float sx = ((t % 2.4f) / 2.4f) * (r.width() * 1.8f) - r.width() * 0.4f;
            mx.setTranslate(r.left + sx, 0);
            shine.setLocalMatrix(mx);
            p.setShader(shine);
            c.drawRect(r, p);
            p.setShader(null);
            c.restore();

            st.setStrokeWidth(2.6f * d);
            st.setColor(0xE6FFFFFF);
            rf.set(r.left + 1.3f * d, r.top + 1.3f * d, r.right - 1.3f * d, r.bottom - 1.3f * d);
            c.drawRoundRect(rf, rad, rad, st);
            st.setStrokeWidth(1.3f * d);
            st.setColor(0xFF5A98CC);
            c.drawRoundRect(r, rad, rad, st);

            float cb = r.top + 7 * d;
            for (int i = 0; i < icX.length; i++) {
                float len = (6 + 6 * (0.5f + 0.5f * S(t * 1.5f + i * 2.3f))) * d;
                tmp.reset();
                tmp.moveTo(icX[i] - 2.6f * d, cb - 2 * d);
                tmp.quadTo(icX[i] - 0.8f * d, cb + len * 0.6f, icX[i], cb + len);
                tmp.quadTo(icX[i] + 0.8f * d, cb + len * 0.6f, icX[i] + 2.6f * d, cb - 2 * d);
                tmp.close();
                p.setShader(iceG);
                c.drawPath(tmp, p);
                p.setShader(null);
            }
            p.setColor(0xFFFFFFFF);
            c.drawPath(cap, p);
            st.setStrokeWidth(1f * d);
            st.setColor(0x55A8CBE8);
            c.drawPath(cap, st);

            float ty = r.centerY() + 3 * d - (tp.descent() + tp.ascent()) / 2f;
            c.drawText(text, W / 2f, ty + 2.6f * d, tsh);
            c.drawText(text, W / 2f, ty, tp);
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
