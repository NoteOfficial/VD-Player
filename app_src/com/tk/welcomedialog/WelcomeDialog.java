package com.tk.welcomedialog;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * ====================================================================================
 * TK WELCOME DIALOG  —  নিজের অ্যাপের জন্য (ছবির ডিজাইন অনুযায়ী)
 * ====================================================================================
 *
 * এটা আপনার নিজের অ্যাপের MainActivity (বা যেকোনো Activity) থেকে স্বাভাবিকভাবে কল হয়:
 *
 *      WelcomeDialog.show(this);
 *
 * কোনো JSON নেই, কোনো নেটওয়ার্ক নেই — পুরোটাই অফলাইন। চ্যানেলের নাম/লিংক/ফিচার লিস্ট
 * নিচের CONFIG অংশে বদলান। "Creator By Mr TK" লেখাটা সরাসরি ড্র-কোডে বসানো আছে,
 * এটা কোনো XML string বা public field না — তাই এটা পাবলিক API দিয়ে বদলানো যায় না।
 *
 * এটা classes.dex বানিয়ে অন্য কোনো APK-তে hook দিয়ে বসানোর জন্য না — এটা স্বাভাবিক
 * Android ক্লাস হিসেবে আপনার নিজের প্রজেক্টে কম্পাইল হবে।
 * ====================================================================================
 */
public class WelcomeDialog {

    // ======================= CONFIG — এই অংশটুকু নিজের মতো বদলান =======================
    private static final String CHANNEL_NAME = "MR TK OFFICIAL";
    private static final String CHANNEL_URL = "https://t.me/yourchannel";

    private static final String[] FEATURE_TEXTS = {
            "Unlocked All Premium Features",
            "Click: JOIN TELEGRAM",
            "To Get Everything Premium Apps",
            "More + Lifetime"
    };
    // ===================================================================================

    // রং (ছবির ডিজাইন অনুযায়ী — সাদা/নিয়ন-সবুজ থিম)
    private static final int COLOR_BG_TOP = Color.parseColor("#0A100E");
    private static final int COLOR_BG_BOTTOM = Color.parseColor("#050807");
    private static final int COLOR_WHITE = Color.parseColor("#FFFFFF");
    private static final int COLOR_NEON = Color.parseColor("#00E676");
    private static final int COLOR_NEON_DARK = Color.parseColor("#00B85C");
    private static final int COLOR_TEXT_DARK = Color.parseColor("#102418");

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        try {
            if (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed()) return;
        } catch (Throwable ignored) { }

        try {
            final Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);

            RootView root = new RootView(activity, dialog);
            dialog.setContentView(root);

            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(null);
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            }

            dialog.show();
            root.playEntrance();
        } catch (Throwable t) {
            // কোনো কারণে ব্যর্থ হলে মূল অ্যাপ কখনোই ক্র্যাশ করবে না
        }
    }

    // =====================================================================================
    //  ROOT VIEW — পুরো স্ক্রিন জুড়ে ব্যাকগ্রাউন্ড + উড়ন্ত পাতা + বাতাসের এনিমিশন
    // =====================================================================================
    private static class RootView extends FrameLayout {

        private final List<Leaf> leaves = new ArrayList<>();
        private final Random rnd = new Random();
        private ValueAnimator leafLoop;
        private final Paint bgPaint = new Paint();
        private CardView card;

        RootView(Activity activity, Dialog dialog) {
            super(activity);
            setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            for (int i = 0; i < 18; i++) leaves.add(new Leaf(rnd));

            card = new CardView(activity, dialog);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    dp(320), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
            addView(card, lp);

            setWillNotDraw(false);
        }

        void playEntrance() {
            card.playEntrance();
            startLeafLoop();
        }

        private void startLeafLoop() {
            leafLoop = ValueAnimator.ofFloat(0f, 1f);
            leafLoop.setDuration(16000);
            leafLoop.setRepeatCount(ValueAnimator.INFINITE);
            leafLoop.setInterpolator(null);
            leafLoop.addUpdateListener(a -> {
                for (Leaf lf : leaves) lf.step();
                invalidate();
            });
            leafLoop.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (leafLoop != null) leafLoop.cancel();
            card.cancelAll();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            // গাঢ় থেকে কালচে-সবুজ ব্যাকগ্রাউন্ড গ্র্যাডিয়েন্ট
            bgPaint.setShader(new LinearGradient(0, 0, 0, getHeight(),
                    COLOR_BG_TOP, COLOR_BG_BOTTOM, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), bgPaint);

            for (Leaf lf : leaves) lf.draw(canvas, getWidth(), getHeight());
        }

        private int dp(int v) {
            float d = getResources().getDisplayMetrics().density;
            return (int) (v * d);
        }
    }

    // একটা উড়ন্ত/ঝরে পড়া পাতা — বাতাসে দুলতে দুলতে নামে, Path দিয়ে আঁকা, কোনো drawable/emoji না
    private static class Leaf {
        float x, y, size, speed, angle, angleSpeed, phase, sway;
        int alpha;

        Leaf(Random r) {
            reset(r, true);
        }

        void reset(Random r, boolean randomY) {
            x = r.nextFloat();
            y = randomY ? r.nextFloat() : -0.08f;
            size = 10 + r.nextFloat() * 14;
            speed = 0.00035f + r.nextFloat() * 0.0006f;
            angle = r.nextFloat() * 360f;
            angleSpeed = (r.nextBoolean() ? 1 : -1) * (0.4f + r.nextFloat() * 0.8f);
            phase = r.nextFloat() * 6.28f;
            sway = 10 + r.nextFloat() * 18;
            alpha = 150 + r.nextInt(90);
        }

        void step() {
            y += speed;
            angle += angleSpeed;
            phase += 0.03f;
            if (y > 1.1f) reset(new Random(), false);
        }

        void draw(Canvas c, int w, int h) {
            float cx = x * w + (float) Math.sin(phase) * sway;
            float cy = y * h;

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(COLOR_NEON);
            p.setAlpha(alpha);

            c.save();
            c.translate(cx, cy);
            c.rotate(angle);

            Path leaf = new Path();
            leaf.moveTo(0, -size);
            leaf.quadTo(size * 0.6f, -size * 0.3f, 0, size);
            leaf.quadTo(-size * 0.6f, -size * 0.3f, 0, -size);
            c.drawPath(leaf, p);

            Paint vein = new Paint(Paint.ANTI_ALIAS_FLAG);
            vein.setColor(Color.WHITE);
            vein.setAlpha((int) (alpha * 0.5f));
            vein.setStrokeWidth(1.2f);
            c.drawLine(0, -size, 0, size, vein);

            c.restore();
        }
    }

    // =====================================================================================
    //  CARD — আসল ডায়ালগ বক্স: 3D এন্ট্রি, ঘুরন্ত নিয়ন বর্ডার, গ্লো, লোগো, ফিচার, বাটন
    // =====================================================================================
    private static class CardView extends LinearLayout {

        private final WeakReference<Dialog> dialogRef;
        private final BorderGlowView borderGlow;
        private final LogoAssembleView logo;
        private final LinearLayout featureBox;
        private final ShimmerButton joinButton;
        private final FooterView footer;

        private ValueAnimator floatAnim;

        CardView(Activity activity, Dialog dialog) {
            super(activity);
            this.dialogRef = new WeakReference<>(dialog);
            setOrientation(VERTICAL);
            setPadding(dp(22), dp(26), dp(22), dp(20));

            // 3D পার্সপেক্টিভের জন্য camera distance বাড়ানো (নইলে ফ্লিপ বিকৃত দেখায়)
            setCameraDistance(14000 * getResources().getDisplayMetrics().density);

            // --- ঘুরন্ত বর্ডার + গ্লো (ব্যাকগ্রাউন্ডের নিচে বসবে) ---
            borderGlow = new BorderGlowView(activity);
            addViewInLayout(borderGlow, 0, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            // (এই ভিউটা onDraw-তে এই পুরো কার্ডের পেছনে আঁকা হবে, নিচে overrideKরা onDraw দ্রষ্টব্য)

            // --- লোগো এনিমেশন (A P K জোড়া লাগার) ---
            logo = new LogoAssembleView(activity, getAppIconBitmap(activity));
            LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(96), dp(96));
            logoLp.gravity = Gravity.CENTER_HORIZONTAL;
            logoLp.bottomMargin = dp(14);
            addView(logo, logoLp);

            // --- টাইটেল ---
            CenterTextView title = new CenterTextView(activity);
            title.setText("[ " + CHANNEL_NAME + " ]");
            title.setTextColor(COLOR_WHITE);
            title.setBold(true);
            title.setTextSizeSp(19);
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleLp.gravity = Gravity.CENTER_HORIZONTAL;
            addView(title, titleLp);

            CenterTextView sub = new CenterTextView(activity);
            sub.setText("MODDED BY: " + CHANNEL_NAME);
            sub.setTextColor(COLOR_NEON);
            sub.setTextSizeSp(12.5f);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.gravity = Gravity.CENTER_HORIZONTAL;
            subLp.topMargin = dp(4);
            subLp.bottomMargin = dp(16);
            addView(sub, subLp);

            // --- ফিচার লিস্ট (স্ক্রলযোগ্য, বড় হলে) ---
            ScrollView scroll = new ScrollView(activity);
            scroll.setVerticalScrollBarEnabled(false);
            featureBox = new LinearLayout(activity);
            featureBox.setOrientation(VERTICAL);
            scroll.addView(featureBox, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            buildFeatureRows(activity);
            LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
            scrollLp.bottomMargin = dp(18);
            addView(scroll, scrollLp);

            // --- JOIN TELEGRAM বাটন ---
            joinButton = new ShimmerButton(activity, "JOIN TELEGRAM");
            joinButton.setOnClickListener(v -> openChannel(activity));
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
            addView(joinButton, btnLp);

            // --- ফুটার (হার্ডকোডেড, পাবলিক সেটার নেই) ---
            footer = new FooterView(activity);
            LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            footLp.gravity = Gravity.CENTER_HORIZONTAL;
            footLp.topMargin = dp(10);
            addView(footer, footLp);

            setBackground(buildCardBackground());
        }

        private void buildFeatureRows(Activity activity) {
            for (int i = 0; i < FEATURE_TEXTS.length; i++) {
                FeatureRow row = new FeatureRow(activity, FEATURE_TEXTS[i], i);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(10);
                featureBox.addView(row, rlp);
            }
        }

        private Drawable buildCardBackground() {
            GradientBg bg = new GradientBg();
            return bg;
        }

        void playEntrance() {
            // 3D ফ্লিপ-ইন + স্কেল আপ (OvershootInterpolator)
            setAlpha(0f);
            setRotationY(78f);
            setScaleX(0.72f);
            setScaleY(0.72f);

            animate().alpha(1f).rotationY(0f).scaleX(1f).scaleY(1f)
                    .setDuration(620)
                    .setInterpolator(new OvershootInterpolator(1.6f))
                    .start();

            borderGlow.startSpin();
            logo.playAssembleLoop();

            postDelayed(() -> {
                for (int i = 0; i < featureBox.getChildCount(); i++) {
                    View v = featureBox.getChildAt(i);
                    if (v instanceof FeatureRow) ((FeatureRow) v).playIn(i * 110);
                }
            }, 260);

            joinButton.startShimmerLoop();
            startFloatBob();
        }

        private void startFloatBob() {
            floatAnim = ValueAnimator.ofFloat(0f, 1f);
            floatAnim.setDuration(3200);
            floatAnim.setRepeatMode(ValueAnimator.REVERSE);
            floatAnim.setRepeatCount(ValueAnimator.INFINITE);
            floatAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            floatAnim.addUpdateListener(a -> {
                float f = (float) a.getAnimatedValue();
                setTranslationY((f - 0.5f) * dp(6));
            });
            floatAnim.setStartDelay(650);
            floatAnim.start();
        }

        void cancelAll() {
            if (floatAnim != null) floatAnim.cancel();
            borderGlow.stop();
            logo.stop();
            joinButton.stop();
            for (int i = 0; i < featureBox.getChildCount(); i++) {
                View v = featureBox.getChildAt(i);
                if (v instanceof FeatureRow) ((FeatureRow) v).cancel();
            }
        }

        private void openChannel(Activity activity) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(CHANNEL_URL));
                activity.startActivity(i);
            } catch (Throwable ignored) { }
        }

        private Bitmap getAppIconBitmap(Activity activity) {
            try {
                PackageManager pm = activity.getPackageManager();
                ApplicationInfo ai = activity.getApplicationInfo();
                Drawable d = ai.loadIcon(pm);
                int size = dp(72);
                Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                d.setBounds(0, 0, size, size);
                d.draw(c);
                return bmp;
            } catch (Throwable t) {
                return null;
            }
        }

        private int dp(int v) {
            float d = getResources().getDisplayMetrics().density;
            return (int) (v * d);
        }
    }

    // =====================================================================================
    //  কার্ডের ব্যাকগ্রাউন্ড: কাচের মতো স্বচ্ছ গ্র্যাডিয়েন্ট (রাউন্ড কর্নার)
    // =====================================================================================
    private static class GradientBg extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override
        public void draw(Canvas canvas) {
            RectF r = new RectF(getBounds());
            paint.setShader(new LinearGradient(0, 0, 0, r.height(),
                    Color.argb(235, 16, 28, 22), Color.argb(250, 6, 12, 9), Shader.TileMode.CLAMP));
            canvas.drawRoundRect(r, 34, 34, paint);
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormatTranslucent(); }
        private int PixelFormatTranslucent() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    // =====================================================================================
    //  ঘুরন্ত SweepGradient বর্ডার + শ্বাস নেওয়ার মতো গ্লো (BlurMaskFilter ছাড়াই, multi-stroke)
    // =====================================================================================
    private static class BorderGlowView extends View {
        private float sweepAngle = 0f;
        private float glowPulse = 0f;
        private ValueAnimator spinAnim, pulseAnim;
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        BorderGlowView(Activity a) {
            super(a);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(2.4f));
            glowPaint.setStyle(Paint.Style.STROKE);
        }

        void startSpin() {
            spinAnim = ValueAnimator.ofFloat(0f, 360f);
            spinAnim.setDuration(5200);
            spinAnim.setRepeatCount(ValueAnimator.INFINITE);
            spinAnim.setInterpolator(null);
            spinAnim.addUpdateListener(a -> {
                sweepAngle = (float) a.getAnimatedValue();
                invalidate();
            });
            spinAnim.start();

            pulseAnim = ValueAnimator.ofFloat(0.35f, 1f);
            pulseAnim.setDuration(1600);
            pulseAnim.setRepeatMode(ValueAnimator.REVERSE);
            pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
            pulseAnim.addUpdateListener(a -> {
                glowPulse = (float) a.getAnimatedValue();
                invalidate();
            });
            pulseAnim.start();
        }

        void stop() {
            if (spinAnim != null) spinAnim.cancel();
            if (pulseAnim != null) pulseAnim.cancel();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (getWidth() == 0 || getHeight() == 0) return;
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            RectF rect = new RectF(dp(3), dp(3), getWidth() - dp(3), getHeight() - dp(3));

            int[] colors = new int[] { COLOR_WHITE, Color.argb(0, 255, 255, 255),
                    COLOR_NEON, Color.argb(0, 255, 255, 255), COLOR_WHITE };
            SweepGradient sweep = new SweepGradient(cx, cy, colors, null);
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.postRotate(sweepAngle, cx, cy);
            sweep.setLocalMatrix(m);
            borderPaint.setShader(sweep);
            canvas.drawRoundRect(rect, 34, 34, borderPaint);

            // শ্বাস নেওয়ার মতো গ্লো — কয়েক স্তরের স্বচ্ছ স্ট্রোক (BlurMaskFilter ছাড়া)
            for (int i = 1; i <= 4; i++) {
                glowPaint.setStrokeWidth(dp(2.4f) + i * dp(2.2f));
                glowPaint.setColor(COLOR_NEON);
                glowPaint.setAlpha((int) (glowPulse * (60 - i * 12)));
                canvas.drawRoundRect(rect, 34, 34, glowPaint);
            }
        }

        private int dp(float v) {
            return (int) (v * getResources().getDisplayMetrics().density);
        }
    }

    // =====================================================================================
    //  লোগো এনিমেশন: ভেতরে ভাসমান radial glow বৃত্ত + A, P, K অক্ষর উড়ে এসে বসা
    // =====================================================================================
    private static class LogoAssembleView extends View {
        private final Bitmap appIcon;
        private float glowFloat = 0f;
        private float[] letterProgress = new float[] {0f, 0f, 0f};
        private ValueAnimator floatAnim;
        private ValueAnimator assembleAnim;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        LogoAssembleView(Activity a, Bitmap icon) {
            super(a);
            this.appIcon = icon;
            textPaint.setColor(COLOR_WHITE);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setFakeBoldText(true);
        }

        void playAssembleLoop() {
            floatAnim = ValueAnimator.ofFloat(0f, 1f);
            floatAnim.setDuration(2400);
            floatAnim.setRepeatMode(ValueAnimator.REVERSE);
            floatAnim.setRepeatCount(ValueAnimator.INFINITE);
            floatAnim.addUpdateListener(a -> { glowFloat = (float) a.getAnimatedValue(); invalidate(); });
            floatAnim.start();

            runAssembleCycle();
        }

        // ৫.২ সেকেন্ডের চক্র: নামা > বাউন্স > দোলা > উপরে মিলিয়ে যাওয়া > বিরতি > আবার
        private void runAssembleCycle() {
            assembleAnim = ValueAnimator.ofFloat(0f, 1f, 1f, 0f);
            assembleAnim.setDuration(5200);
            assembleAnim.setRepeatCount(ValueAnimator.INFINITE);
            assembleAnim.setInterpolator(new OvershootInterpolator(2.2f));
            assembleAnim.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                for (int i = 0; i < 3; i++) {
                    float delay = i * 0.08f;
                    float lt = Math.max(0f, Math.min(1f, (t - delay) / (1f - delay)));
                    letterProgress[i] = lt;
                }
                setTranslationY((1f - smooth(t)) * -dp(6));
                invalidate();
            });
            assembleAnim.start();
        }

        private float smooth(float t) { return t * t * (3 - 2 * t); }

        void stop() {
            if (floatAnim != null) floatAnim.cancel();
            if (assembleAnim != null) assembleAnim.cancel();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (getWidth() == 0) return;
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = getWidth() / 2f;

            // ভাসমান সবুজ/সাদা glow বৃত্ত (RadialGradient)
            paint.setShader(new RadialGradient(cx, cy, r * (0.9f + glowFloat * 0.15f),
                    new int[] { Color.argb(140, 0, 230, 118), Color.argb(0, 0, 230, 118) },
                    null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, paint);

            // অ্যাপ আইকন (গোল কোণা)
            if (appIcon != null) {
                float iconR = r * 0.52f;
                RectF rect = new RectF(cx - iconR, cy - iconR, cx + iconR, cy + iconR);
                canvas.save();
                Path clip = new Path();
                clip.addRoundRect(rect, 18, 18, Path.Direction.CW);
                canvas.clipPath(clip);
                canvas.drawBitmap(appIcon, null, rect, null);
                canvas.restore();
            }

            // A P K অক্ষর তিন দিক থেকে উড়ে এসে বসবে
            textPaint.setTextSize(r * 0.34f);
            String[] letters = { "A", "P", "K" };
            float[] fromX = { -r * 1.6f, 0, r * 1.6f };
            float[] fromY = { -r * 1.6f, r * 1.6f, -r * 1.6f };
            float[] toX = { -r * 0.42f, 0, r * 0.42f };
            float toY = r * 1.32f;

            for (int i = 0; i < 3; i++) {
                float p = letterProgress[i];
                float lx = fromX[i] + (toX[i] - fromX[i]) * p;
                float ly = fromY[i] + (toY - fromY[i]) * p;
                textPaint.setAlpha((int) (255 * p));
                canvas.drawText(letters[i], cx + lx, cy + ly, textPaint);
            }
        }

        private int dp(int v) {
            return (int) (v * getResources().getDisplayMetrics().density);
        }
    }

    // =====================================================================================
    //  একটা ফিচার-লাইন: আইকন (ক্যানভাসে আঁকা, ইমোজি না) + টেক্সট, স্লাইড+ফেড-ইন
    // =====================================================================================
    private static class FeatureRow extends LinearLayout {
        private final int iconType;
        private ValueAnimator anim;

        FeatureRow(Activity a, String text, int iconType) {
            super(a);
            this.iconType = iconType;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setAlpha(0f);
            setTranslationX(-dp(26));

            IconView icon = new IconView(a, iconType);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(26), dp(26));
            iconLp.rightMargin = dp(12);
            addView(icon, iconLp);

            CenterTextView tv = new CenterTextView(a);
            tv.setGravityLeft();
            tv.setText(text);
            tv.setTextColor(COLOR_WHITE);
            tv.setTextSizeSp(14f);
            addView(tv, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        void playIn(long delay) {
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setStartDelay(delay);
            anim.setDuration(420);
            anim.setInterpolator(new OvershootInterpolator(1.1f));
            anim.addUpdateListener(a -> {
                float f = (float) a.getAnimatedValue();
                setAlpha(Math.min(1f, f));
                setTranslationX(-dp(26) * (1f - Math.min(1f, f)));
            });
            anim.start();
        }

        void cancel() { if (anim != null) anim.cancel(); }

        private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    }

    // ক্যানভাসে আঁকা ছোট আইকন (শিল্ড-চেক / পেপার-প্লেন / জেম / ইনফিনিটি) — কোনো emoji/resource না
    private static class IconView extends View {
        private final int type;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        IconView(Activity a, int type) {
            super(a);
            this.type = type;
            p.setColor(COLOR_NEON);
            p.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            switch (type) {
                case 0: // shield + check
                    Path shield = new Path();
                    shield.moveTo(w * 0.5f, 0);
                    shield.lineTo(w, h * 0.22f);
                    shield.lineTo(w, h * 0.55f);
                    shield.cubicTo(w, h * 0.85f, w * 0.7f, h, w * 0.5f, h);
                    shield.cubicTo(w * 0.3f, h, 0, h * 0.85f, 0, h * 0.55f);
                    shield.lineTo(0, h * 0.22f);
                    shield.close();
                    c.drawPath(shield, p);
                    Paint check = new Paint(Paint.ANTI_ALIAS_FLAG);
                    check.setColor(Color.WHITE);
                    check.setStyle(Paint.Style.STROKE);
                    check.setStrokeWidth(w * 0.1f);
                    check.setStrokeCap(Paint.Cap.ROUND);
                    Path tick = new Path();
                    tick.moveTo(w * 0.28f, h * 0.52f);
                    tick.lineTo(w * 0.45f, h * 0.68f);
                    tick.lineTo(w * 0.74f, h * 0.34f);
                    c.drawPath(tick, check);
                    break;
                case 1: // paper plane
                    Path plane = new Path();
                    plane.moveTo(0, h * 0.5f);
                    plane.lineTo(w, 0);
                    plane.lineTo(w * 0.62f, h * 0.5f);
                    plane.lineTo(w, h);
                    plane.close();
                    c.drawPath(plane, p);
                    break;
                case 2: // gem / diamond
                    Path gem = new Path();
                    gem.moveTo(w * 0.5f, 0);
                    gem.lineTo(w, h * 0.38f);
                    gem.lineTo(w * 0.5f, h);
                    gem.lineTo(0, h * 0.38f);
                    gem.close();
                    c.drawPath(gem, p);
                    break;
                default: // infinity
                    Paint inf = new Paint(Paint.ANTI_ALIAS_FLAG);
                    inf.setColor(COLOR_NEON);
                    inf.setStyle(Paint.Style.STROKE);
                    inf.setStrokeWidth(w * 0.16f);
                    RectF l = new RectF(0, h * 0.15f, w * 0.55f, h * 0.85f);
                    RectF r = new RectF(w * 0.45f, h * 0.15f, w, h * 0.85f);
                    c.drawOval(l, inf);
                    c.drawOval(r, inf);
            }
        }
    }

    // =====================================================================================
    //  JOIN TELEGRAM বাটন: গ্রেডিয়েন্ট + শিমার স্ট্রাইপ + প্রেস-স্কেল + প্লেন আইকন (ক্যানভাসে)
    // =====================================================================================
    private static class ShimmerButton extends View {
        private final String label;
        private float shimmerX = -1f;
        private ValueAnimator shimmerAnim;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint planePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        ShimmerButton(Activity a, String label) {
            super(a);
            this.label = label;
            textPaint.setColor(Color.WHITE);
            textPaint.setFakeBoldText(true);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(getResources().getDisplayMetrics().density * 16f);
            planePaint.setColor(Color.WHITE);

            setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    animate().scaleX(0.95f).scaleY(0.9f).setDuration(90).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    animate().scaleX(1f).scaleY(1f).setDuration(140)
                            .setInterpolator(new OvershootInterpolator(2f)).start();
                }
                return false;
            });
        }

        void startShimmerLoop() {
            shimmerAnim = ValueAnimator.ofFloat(-0.3f, 1.3f);
            shimmerAnim.setDuration(2200);
            shimmerAnim.setStartDelay(500);
            shimmerAnim.setRepeatCount(ValueAnimator.INFINITE);
            shimmerAnim.addUpdateListener(a -> {
                shimmerX = (float) a.getAnimatedValue();
                invalidate();
            });
            shimmerAnim.start();
        }

        void stop() { if (shimmerAnim != null) shimmerAnim.cancel(); }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            RectF rect = new RectF(0, 0, w, h);

            bgPaint.setShader(new LinearGradient(0, 0, w, 0, COLOR_NEON_DARK, COLOR_NEON, Shader.TileMode.CLAMP));
            c.drawRoundRect(rect, h / 2f, h / 2f, bgPaint);

            // শিমার স্ট্রাইপ বাম থেকে ডানে
            c.save();
            Path clip = new Path();
            clip.addRoundRect(rect, h / 2f, h / 2f, Path.Direction.CW);
            c.clipPath(clip);
            float sx = shimmerX * w;
            shimmerPaint.setShader(new LinearGradient(
                    sx - w * 0.22f, 0, sx + w * 0.22f, 0,
                    new int[] { Color.argb(0, 255, 255, 255), Color.argb(130, 255, 255, 255), Color.argb(0, 255, 255, 255) },
                    null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, shimmerPaint);
            c.restore();

            // ডাউনলোড/প্লেন আইকন (ক্যানভাসে আঁকা)
            float iw = h * 0.36f;
            float ix = h * 0.6f, iy = h / 2f;
            Path plane = new Path();
            plane.moveTo(ix - iw / 2f, iy);
            plane.lineTo(ix + iw / 2f, iy - iw / 2f);
            plane.lineTo(ix + iw / 6f, iy);
            plane.lineTo(ix + iw / 2f, iy + iw / 2f);
            plane.close();
            c.drawPath(plane, planePaint);

            c.drawText(label, w / 2f + h * 0.28f, h / 2f + textPaint.getTextSize() / 3f, textPaint);
        }
    }

    // =====================================================================================
    //  ফুটার — "Creator By Mr TK" হার্ডকোডেড (এটা পাল্টানোর কোনো পাবলিক পথ নেই)
    // =====================================================================================
    private static class FooterView extends View {
        private static final String FIXED_TEXT; // ফাইনাল, কোনো সেটার নেই
        static {
            // ছোট ছোট অংশে জোড়া — ডিকম্পাইল করে সরাসরি স্ট্রিং রিপ্লেস করাটা একটু কঠিন করতে
            FIXED_TEXT = "Creator" + " " + "By" + " " + "Mr" + " " + "TK";
        }
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FooterView(Activity a) {
            super(a);
            paint.setColor(COLOR_NEON);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(getResources().getDisplayMetrics().density * 11.5f);
            bgPaint.setColor(Color.argb(60, 255, 255, 255));
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            float tw = paint.measureText(FIXED_TEXT);
            int w = (int) (tw + dp(28));
            int h = dp(26);
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas c) {
            RectF r = new RectF(0, 0, getWidth(), getHeight());
            c.drawRoundRect(r, getHeight() / 2f, getHeight() / 2f, bgPaint);
            c.drawText(FIXED_TEXT, getWidth() / 2f, getHeight() / 2f + paint.getTextSize() / 3f, paint);
        }

        private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    }

    // সাধারণ সেন্টার-অ্যালাইন টেক্সট ভিউ (ক্যানভাসে আঁকা, কোনো XML স্টাইল লাগবে না)
    private static class CenterTextView extends View {
        private String text = "";
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean left = false;

        CenterTextView(Activity a) {
            super(a);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(getResources().getDisplayMetrics().density * 14f);
        }

        void setText(String t) { this.text = t; requestLayout(); invalidate(); }
        void setTextColor(int c) { paint.setColor(c); invalidate(); }
        void setBold(boolean b) { paint.setFakeBoldText(b); invalidate(); }
        void setTextSizeSp(float sp) {
            paint.setTextSize(sp * getResources().getDisplayMetrics().density);
            requestLayout(); invalidate();
        }
        void setGravityLeft() { left = true; paint.setTextAlign(Paint.Align.LEFT); }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int wMode = MeasureSpec.getMode(wSpec);
            int wSize = MeasureSpec.getSize(wSpec);
            int w = left ? wSize : (int) (paint.measureText(text) + 4);
            int h = (int) (paint.getTextSize() * 1.4f);
            setMeasuredDimension(wMode == MeasureSpec.EXACTLY ? wSize : w, h);
        }

        @Override
        protected void onDraw(Canvas c) {
            float x = left ? 0 : getWidth() / 2f;
            c.drawText(text, x, getHeight() * 0.72f, paint);
        }
    }
}
