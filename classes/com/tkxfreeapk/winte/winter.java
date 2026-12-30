package com.tkxfreeapk.winte;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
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
import android.view.ViewPropertyAnimator;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Random;

/**
 * TKxFreeApk — অফলাইন ওয়েলকাম ডায়ালগ (বরফ/স্নো থিম, পেঙ্গুইন)
 * একটামাত্র ক্লাস, কোনো XML/resource নেই, সব Canvas দিয়ে আঁকা।
 * ব্যবহার: com.tkxfreeapk.winte.winter.winter(activity);
 */
public final class winter {

    // ================= কাস্টমাইজ অংশ (এখানে বদলান) =================
    public static String CHANNEL_NAME = "TKxFreeApk";
    public static String SUBTITLE = "MODDED BY: TK OFFICIAL";
    public static String JOIN_LINK = "https://t.me/TKxFreeApk";
    public static String BUTTON_TEXT = "Join My Channel";
    public static String FEATURE_1 = "Unlocked All Premium Features";
    public static String FEATURE_2 = "Click: JOIN TELEGRAM";
    public static String FEATURE_3 = "To Get Everything Premium Apps";
    public static String FEATURE_4 = "More + Lifetime...";
    public static String CREDIT_TEXT = "Creator By Mr TK";
    public static int MAX_SHOW = 3;
    public static int JOIN_CLICKS_TO_CLOSE = 2;
    // =================================================================

    private static final String PREFS_NAME = "tkxfreeapk_winter_prefs";
    private static final String KEY_SHOW_COUNT = "show_count";
    private static volatile boolean shownThisProcess = false;

    private winter() { }

    public static void winter(final Activity act) {
        if (act == null) return;
        try {
            if (shownThisProcess) return;
            if (act.isFinishing()) return;
            if (Build.VERSION.SDK_INT >= 17 && act.isDestroyed()) return;

            final SharedPreferences sp = act.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            final int already = sp.getInt(KEY_SHOW_COUNT, 0);
            if (already >= MAX_SHOW) return;

            final WeakReference<Activity> actRef = new WeakReference<Activity>(act);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        Activity a = actRef.get();
                        if (a == null || a.isFinishing()) return;
                        if (Build.VERSION.SDK_INT >= 17 && a.isDestroyed()) return;
                        shownThisProcess = true;
                        sp.edit().putInt(KEY_SHOW_COUNT, already + 1).apply();
                        new Env(a).dialog.show();
                    } catch (Throwable ignored) {
                    }
                }
            }, 400);
        } catch (Throwable ignored) {
        }
    }

    // ===================================================================================
    // Env: সবগুলো View একসাথে শেয়ার করা অবস্থা ও টাইমিং
    // ===================================================================================
    private static final class Env {
        final WeakReference<Activity> actRef;
        final Random rnd = new Random();
        final long startTime = AnimationUtils.currentAnimationTimeMillis();
        float scale = 1f;
        Bitmap appIcon = null;
        volatile boolean appIconReady = false;
        volatile boolean appIconUsable = false;
        int joinClicks = 0;
        boolean closing = false;

        Stage stage;
        CardFrame card;
        LogoCircle logo;
        TitleText title;
        FeatureList features;
        PenguinView penguin;
        JoinButton button;
        CreditView credit;
        TouchFxView touchFx;
        final WinterDialog dialog;

        Env(Activity act) {
            this.actRef = new WeakReference<Activity>(act);
            this.dialog = new WinterDialog(act, this);
            loadAppIconAsync(act);
        }

        long elapsed() {
            return AnimationUtils.currentAnimationTimeMillis() - startTime;
        }

        void openLinkAndClose() {
            closing = true;
            card.animateClose(new Runnable() {
                @Override
                public void run() {
                    try {
                        Activity a = actRef.get();
                        if (a != null && !a.isFinishing()) {
                            try {
                                dialog.dismiss();
                            } catch (Throwable ignored) {
                            }
                            try {
                                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(JOIN_LINK));
                                a.startActivity(i);
                            } catch (Throwable ignored) {
                            }
                        } else {
                            try {
                                dialog.dismiss();
                            } catch (Throwable ignored) {
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        }

        private void loadAppIconAsync(final Activity act) {
            final Handler ui = new Handler(Looper.getMainLooper());
            new Thread(new Runnable() {
                @Override
                public void run() {
                    Bitmap result = null;
                    boolean usable = false;
                    try {
                        PackageManager pm = act.getPackageManager();
                        Drawable d = pm.getApplicationIcon(act.getPackageName());
                        result = IconUtil.drawableToCircleBitmap(d, 256);
                        usable = result != null;
                    } catch (Throwable ignored) {
                    }
                    final Bitmap finalResult = result;
                    final boolean finalUsable = usable;
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            appIcon = finalResult;
                            appIconUsable = finalUsable;
                            appIconReady = true;
                        }
                    });
                }
            }).start();
        }
    }

    // ===================================================================================
    // Dialog
    // ===================================================================================
    private static final class WinterDialog extends Dialog {
        private final Env env;

        WinterDialog(Activity act, Env env) {
            super(act, android.R.style.Theme_Translucent_NoTitleBar);
            this.env = env;
            setCancelable(false);
            setCanceledOnTouchOutside(false);
        }

        @Override
        protected void onCreate(android.os.Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            Window w = getWindow();
            if (w != null) {
                w.requestFeature(Window.FEATURE_NO_TITLE);
                w.setBackgroundDrawable(new ColorDrawable(0));
                w.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                if (Build.VERSION.SDK_INT >= 20) {
                    try {
                        w.setDimAmount(0f);
                    } catch (Throwable ignored) {
                    }
                }
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            }
            Stage stage = new Stage(getContext(), env);
            env.stage = stage;
            setContentView(stage);
        }
    }

    // ===================================================================================
    // Stage — পুরো ডায়ালগের মূল কন্টেইনার, টাচ-তিল্ট ও সেন্ট্রাল টিকার চালায়
    // ===================================================================================
    private static final class Stage extends FrameLayout {
        private final Env env;
        private final Runnable ticker;
        private boolean running = true;

        private float dragStartX, dragStartY;
        private boolean dragging = false;

        static final float DESIGN_W = 900f;
        static final float DESIGN_H = 1100f;

        private int baseLeft, baseTop;

        Stage(Context ctx, final Env env) {
            super(ctx);
            this.env = env;
            setBackgroundColor(Color.TRANSPARENT);

            env.card = new CardFrame(ctx, env);
            env.logo = new LogoCircle(ctx, env);
            env.title = new TitleText(ctx, env);
            env.features = new FeatureList(ctx, env);
            env.penguin = new PenguinView(ctx, env);
            env.button = new JoinButton(ctx, env);
            env.credit = new CreditView(ctx, env);
            env.touchFx = new TouchFxView(ctx, env);

            // গুরুত্বপূর্ণ ফিক্স: addView(view) খালি দিলে FrameLayout সেই ভিউকে ডিফল্ট
            // MATCH_PARENT x MATCH_PARENT (পুরো স্ক্রিন সমান) বানিয়ে দেয়, আর পরে
            // onSizeChanged এ সাইজ ঠিক করার চেষ্টা বাস্তবে দৃশ্যমানভাবে কাজ করেনি —
            // এই কারণেই সব জিনিস পর্দাজোড়া বিশাল দেখাচ্ছিল। তাই এখন স্ক্রিনের আসল
            // মাপ (DisplayMetrics) থেকে প্রতিটা ভিউর সঠিক ছোট মাপ আগে থেকেই হিসাব
            // করে, addView() এর সময়েই সেই চূড়ান্ত LayoutParams দিয়ে দেওয়া হচ্ছে।
            android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
            computeLayout(dm.widthPixels, dm.heightPixels);

            addView(env.card, makeLp(0, 0, DESIGN_W, DESIGN_H));
            addView(env.logo, makeLp(300, 40, 300, 300));
            addView(env.title, makeLp(40, 350, 820, 130));
            addView(env.features, makeLp(90, 550, 720, 230));
            addView(env.penguin, makeLp(620, 230, 260, 300));
            addView(env.button, makeLp(150, 800, 600, 165));
            addView(env.credit, makeLp(150, 985, 600, 60));
            addView(env.touchFx, makeLp(0, 0, DESIGN_W, DESIGN_H));

            env.card.setCameraDistance(14000 * dm.density);

            ticker = new Runnable() {
                @Override
                public void run() {
                    if (!running) return;
                    invalidateAll();
                    postOnAnimation(this);
                }
            };
        }

        private void computeLayout(int screenW, int screenH) {
            float pad = 0.06f;
            float availW = screenW * (1f - pad * 2f);
            float availH = screenH * (1f - pad * 2f);
            float scale = Math.min(availW / DESIGN_W, availH / DESIGN_H);
            if (scale <= 0f) scale = 1f;
            env.scale = scale;
            int cardW = Math.round(DESIGN_W * scale);
            int cardH = Math.round(DESIGN_H * scale);
            baseLeft = (screenW - cardW) / 2;
            baseTop = (screenH - cardH) / 2;
        }

        private LayoutParams makeLp(float dx, float dy, float dw, float dh) {
            int x = baseLeft + Math.round(dx * env.scale);
            int y = baseTop + Math.round(dy * env.scale);
            int w = Math.max(1, Math.round(dw * env.scale));
            int h = Math.max(1, Math.round(dh * env.scale));
            LayoutParams lp = new LayoutParams(w, h);
            lp.leftMargin = x;
            lp.topMargin = y;
            lp.gravity = Gravity.TOP | Gravity.START;
            return lp;
        }

        private void invalidateAll() {
            env.card.invalidate();
            env.logo.invalidate();
            env.title.invalidate();
            env.features.invalidate();
            env.penguin.invalidate();
            env.button.invalidate();
            env.touchFx.invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            running = true;
            postOnAnimation(ticker);
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            running = false;
        }

        // শুধু পরে সত্যিকারের সাইজ-পরিবর্তন হলে (যেমন স্ক্রিন রোটেট) পুনরায় বসানোর জন্য।
        // প্রথমবারের সঠিক মাপ কনস্ট্রাক্টরেই (makeLp দিয়ে) বসানো হয়ে গেছে।
        private boolean firstSizePass = true;

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0 || h <= 0) return;
            if (firstSizePass) {
                // কনস্ট্রাক্টরে DisplayMetrics দিয়ে আগেই সঠিকভাবে বসানো হয়েছে, এখানে আর
                // নতুন করে বসালে পরিমাপ-রেস (race) ফিরে আসার ঝুঁকি থাকে, তাই স্কিপ করা হলো।
                firstSizePass = false;
                return;
            }
            computeLayout(w, h);
            relayout(env.card, 0, 0, DESIGN_W, DESIGN_H);
            relayout(env.logo, 300, 40, 300, 300);
            relayout(env.title, 40, 350, 820, 130);
            relayout(env.features, 90, 550, 720, 230);
            relayout(env.penguin, 620, 230, 260, 300);
            relayout(env.button, 150, 800, 600, 165);
            relayout(env.credit, 150, 985, 600, 60);
            relayout(env.touchFx, 0, 0, DESIGN_W, DESIGN_H);
            env.card.setCameraDistance(14000 * getResources().getDisplayMetrics().density);
        }

        private void relayout(View v, float dx, float dy, float dw, float dh) {
            LayoutParams lp = (LayoutParams) v.getLayoutParams();
            if (lp == null) {
                v.setLayoutParams(makeLp(dx, dy, dw, dh));
                return;
            }
            int x = baseLeft + Math.round(dx * env.scale);
            int y = baseTop + Math.round(dy * env.scale);
            lp.width = Math.max(1, Math.round(dw * env.scale));
            lp.height = Math.max(1, Math.round(dh * env.scale));
            lp.leftMargin = x;
            lp.topMargin = y;
            lp.gravity = Gravity.TOP | Gravity.START;
            v.setLayoutParams(lp);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            try {
                handleTilt(ev);
                env.touchFx.spawnOnEvent(ev);
            } catch (Throwable ignored) {
            }
            return super.dispatchTouchEvent(ev);
        }

        private void handleTilt(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragStartX = ev.getX();
                    dragStartY = ev.getY();
                    dragging = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) {
                        float dx = ev.getX() - dragStartX;
                        float dy = ev.getY() - dragStartY;
                        float maxTilt = 10f;
                        float ry = clamp(dx / 18f, -maxTilt, maxTilt);
                        float rx = clamp(-dy / 18f, -maxTilt, maxTilt);
                        env.card.setTargetTilt(rx, ry);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_POINTER_UP:
                    dragging = false;
                    env.card.setTargetTilt(0f, 0f);
                    break;
                default:
                    break;
            }
        }

        private float clamp(float v, float lo, float hi) {
            return v < lo ? lo : (v > hi ? hi : v);
        }
    }

    // ===================================================================================
    // CardFrame — কার্ডের কাঁচ/বরফ ব্যাকগ্রাউন্ড, নিজের 3D টিল্ট, খোলার অ্যানিমেশন, স্নো
    // ===================================================================================
    private static final class CardFrame extends View {
        private final Env env;
        private final Paint glass1, glass2, glass3, border, icicle, moon, star, snow, shadowP;
        private final Path icicleRow = new Path();
        private final RectF cardRect = new RectF();
        private float targetRx = 0f, targetRy = 0f, curRx = 0f, curRy = 0f;
        private final float[] snowX = new float[26];
        private final float[] snowY = new float[26];
        private final float[] snowR = new float[26];
        private final float[] snowSpeed = new float[26];
        private boolean closing = false;
        private Runnable onClosed;
        private long closeStart = 0;

        CardFrame(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            setLayerType(View.LAYER_TYPE_HARDWARE, null);

            glass1 = new Paint(Paint.ANTI_ALIAS_FLAG);
            glass1.setColor(Color.argb(40, 255, 255, 255));
            glass2 = new Paint(Paint.ANTI_ALIAS_FLAG);
            glass2.setColor(Color.argb(60, 210, 225, 255));
            glass3 = new Paint(Paint.ANTI_ALIAS_FLAG);
            glass3.setColor(Color.argb(232, 17, 24, 45));
            border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(3f);
            border.setColor(Color.argb(150, 255, 255, 255));
            icicle = new Paint(Paint.ANTI_ALIAS_FLAG);
            icicle.setColor(Color.argb(230, 235, 245, 255));
            moon = new Paint(Paint.ANTI_ALIAS_FLAG);
            moon.setColor(Color.parseColor("#F5D98B"));
            star = new Paint(Paint.ANTI_ALIAS_FLAG);
            star.setColor(Color.WHITE);
            snow = new Paint(Paint.ANTI_ALIAS_FLAG);
            snow.setColor(Color.argb(220, 255, 255, 255));
            shadowP = new Paint(Paint.ANTI_ALIAS_FLAG);
            shadowP.setColor(Color.argb(90, 0, 0, 0));

            Random r = env.rnd;
            for (int i = 0; i < snowX.length; i++) {
                snowX[i] = r.nextFloat();
                snowY[i] = r.nextFloat();
                snowR[i] = 2f + r.nextFloat() * 4f;
                snowSpeed[i] = 0.02f + r.nextFloat() * 0.05f;
            }
        }

        void setTargetTilt(float rx, float ry) {
            targetRx = rx;
            targetRy = ry;
        }

        void animateClose(Runnable onClosedCb) {
            closing = true;
            onClosed = onClosedCb;
            closeStart = env.elapsed();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            long t = env.elapsed();
            float openProg = clamp01(t / 650f);
            float openEase = overshoot(openProg);

            curRx += (targetRx - curRx) * 0.18f;
            curRy += (targetRy - curRy) * 0.18f;
            float idleSway = (float) Math.sin(t / 1400.0) * 1.6f;

            setRotationX(curRx);
            setRotationY(curRy + idleSway);
            float s = 0.85f + 0.15f * openEase;
            if (closing) {
                float cp = clamp01((t - closeStart) / 320f);
                s = s * (1f - 0.25f * cp);
                setAlpha(1f - cp);
                if (cp >= 1f && onClosed != null) {
                    Runnable r = onClosed;
                    onClosed = null;
                    r.run();
                }
            } else {
                setAlpha(openEase);
            }
            setScaleX(s);
            setScaleY(s);
            setTranslationY((float) Math.sin(t / 2600.0) * 4f);

            cardRect.set(0, 0, w, h);
            float radius = w * 0.07f;

            c.drawRoundRect(cardRect, radius, radius, shadowP);
            RectF inner = new RectF(2, 2, w - 2, h - 2);
            c.drawRoundRect(inner, radius, radius, glass3);
            c.drawRoundRect(inner, radius, radius, glass1);

            float layerOff = idleSway * 0.6f;
            RectF l2 = new RectF(inner.left + layerOff, inner.top, inner.right + layerOff, inner.bottom);
            c.drawRoundRect(l2, radius, radius, glass2);

            c.drawRoundRect(inner, radius, radius, border);

            drawMoonAndStars(c, w, h, t);
            drawSnow(c, w, h);
            drawIcicles(c, w, radius);
        }

        private void drawMoonAndStars(Canvas c, int w, int h, long t) {
            c.drawCircle(w * 0.16f, h * 0.17f, w * 0.045f, moon);
            float tw = 0.6f + 0.4f * (float) Math.sin(t / 500.0);
            star.setAlpha((int) (150 + 100 * tw));
            drawStar(c, w * 0.28f, h * 0.1f, w * 0.012f);
            drawStar(c, w * 0.62f, h * 0.06f, w * 0.01f);
            drawStar(c, w * 0.85f, h * 0.15f, w * 0.014f);
            star.setAlpha(255);
        }

        private void drawStar(Canvas c, float cx, float cy, float r) {
            Path p = new Path();
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i;
                p.moveTo(cx, cy);
                p.lineTo((float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r));
            }
            c.drawPath(p, star);
        }

        private void drawSnow(Canvas c, int w, int h) {
            for (int i = 0; i < snowX.length; i++) {
                snowY[i] += snowSpeed[i] / 60f;
                if (snowY[i] > 1.05f) snowY[i] = -0.05f;
                float x = snowX[i] * w;
                float y = snowY[i] * h;
                c.drawCircle(x, y, snowR[i] * env.scale, snow);
            }
        }

        private void drawIcicles(Canvas c, int w, float radius) {
            icicleRow.reset();
            int count = 9;
            float step = w / (float) count;
            icicleRow.moveTo(0, 0);
            for (int i = 0; i <= count; i++) {
                float x = i * step;
                float drip = (float) (6 + 10 * Math.abs(Math.sin((env.elapsed() / 900.0) + i)));
                icicleRow.lineTo(x, 0);
                if (i < count) {
                    icicleRow.lineTo(x + step / 2f, drip + step * 0.35f);
                    icicleRow.lineTo(x + step, 0);
                }
            }
            icicleRow.lineTo(w, 0);
            icicleRow.close();
            c.drawPath(icicleRow, icicle);
        }

        private float clamp01(float v) {
            return v < 0 ? 0 : (v > 1 ? 1 : v);
        }

        private float overshoot(float t) {
            if (t <= 0f) return 0f;
            if (t >= 1f) return 1f;
            float s = 1.4f;
            float x = t - 1f;
            return x * x * ((s + 1f) * x + s) + 1f;
        }
    }

    // ===================================================================================
    // LogoCircle — গোল রিং, অ্যাপ আইকন <-> কোড-আঁকা রকেট লোগো ফ্লিপ (মাঝ-ফ্লিপে বদলায়)
    // ===================================================================================
    private static final class LogoCircle extends View {
        private final Env env;
        private final Paint ring, glow, bg, body, shine;
        private long lastFlip;
        private boolean showApp = false;
        private boolean displayApp = false;
        private boolean flipSwapped = true;
        private static final float FLIP_DURATION = 260f;

        LogoCircle(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
            ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(5f);
            glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(Color.parseColor("#1D2A4A"));
            body = new Paint(Paint.ANTI_ALIAS_FLAG);
            body.setColor(Color.parseColor("#8EC7FF"));
            shine = new Paint(Paint.ANTI_ALIAS_FLAG);
            shine.setColor(Color.argb(160, 255, 255, 255));
            lastFlip = env.elapsed();
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    lastFlip = env.elapsed() - (long) FLIP_DURATION * 2;
                }
            });
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            long t = env.elapsed();
            float cx = w / 2f, cy = h / 2f;
            float r = Math.min(w, h) / 2f - 8f;

            if (t - lastFlip > 3500) {
                lastFlip = t;
                if (env.appIconUsable) {
                    showApp = !showApp;
                    flipSwapped = false;
                }
            }
            float sinceFlip = t - lastFlip;
            float flipProg = Math.min(1f, sinceFlip / FLIP_DURATION);
            if (!flipSwapped && flipProg >= 0.5f) {
                displayApp = showApp;
                flipSwapped = true;
            }
            float flipScaleX = (float) Math.abs(Math.cos(flipProg * Math.PI));

            float angle = (t / 12.0f) % 360f;
            int[] colors = {Color.parseColor("#7C4DFF"), Color.parseColor("#B388FF"),
                    Color.parseColor("#00E5FF"), Color.parseColor("#7C4DFF")};
            SweepGradient sg = new SweepGradient(cx, cy, colors, null);
            Matrix m = new Matrix();
            m.postRotate(angle, cx, cy);
            sg.setLocalMatrix(m);
            ring.setShader(sg);
            c.drawCircle(cx, cy, r, ring);

            RadialGradient rg = new RadialGradient(cx, cy, r * 1.3f,
                    Color.argb(90, 150, 180, 255), Color.argb(0, 150, 180, 255), Shader.TileMode.CLAMP);
            glow.setShader(rg);
            c.drawCircle(cx, cy, r * 1.3f, glow);

            c.save();
            c.scale(flipScaleX < 0.05f ? 0.05f : flipScaleX, 1f, cx, cy);
            c.clipPath(circlePath(cx, cy, r - 6f));
            c.drawCircle(cx, cy, r - 6f, bg);
            if (displayApp && env.appIconReady && env.appIconUsable && env.appIcon != null) {
                RectF dst = new RectF(cx - r + 6f, cy - r + 6f, cx + r - 6f, cy + r - 6f);
                c.drawBitmap(env.appIcon, null, dst, null);
            } else {
                drawRocket(c, cx, cy, r - 10f, t);
            }
            c.restore();

            float sheenX = cx - r + ((t % 1600L) / 1600f) * (r * 2f);
            c.save();
            c.clipPath(circlePath(cx, cy, r - 6f));
            c.drawCircle(sheenX, cy - r * 0.3f, r * 0.35f, shine);
            c.restore();
        }

        private Path circlePath(float cx, float cy, float r) {
            Path p = new Path();
            p.addCircle(cx, cy, r, Path.Direction.CW);
            return p;
        }

        private void drawRocket(Canvas c, float cx, float cy, float r, long t) {
            float bob = (float) Math.sin(t / 500.0) * r * 0.04f;
            Path rocket = new Path();
            rocket.moveTo(cx, cy - r * 0.55f + bob);
            rocket.quadTo(cx + r * 0.32f, cy - r * 0.05f + bob, cx + r * 0.18f, cy + r * 0.4f + bob);
            rocket.lineTo(cx - r * 0.18f, cy + r * 0.4f + bob);
            rocket.quadTo(cx - r * 0.32f, cy - r * 0.05f + bob, cx, cy - r * 0.55f + bob);
            rocket.close();
            c.drawPath(rocket, body);
            Paint win = new Paint(Paint.ANTI_ALIAS_FLAG);
            win.setColor(Color.parseColor("#1D2A4A"));
            c.drawCircle(cx, cy - r * 0.05f + bob, r * 0.14f, win);
        }
    }

    // ===================================================================================
    // TitleText — CHANNEL_NAME + SUBTITLE, শাইন সুইপ, auto-fit
    // ===================================================================================
    private static final class TitleText extends View {
        private final Env env;
        private final Paint title, sub, shineText;
        private float titleSize = 64f, subSize = 28f;
        private boolean measured = false;

        TitleText(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            title = new Paint(Paint.ANTI_ALIAS_FLAG);
            title.setColor(Color.WHITE);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextAlign(Paint.Align.CENTER);
            title.setShadowLayer(8f, 0, 3f, Color.argb(160, 0, 0, 0));

            sub = new Paint(Paint.ANTI_ALIAS_FLAG);
            sub.setColor(Color.argb(220, 210, 225, 255));
            sub.setTextAlign(Paint.Align.CENTER);

            shineText = new Paint(Paint.ANTI_ALIAS_FLAG);
            shineText.setTextAlign(Paint.Align.CENTER);
            shineText.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0) return;
            titleSize = w * 0.11f;
            title.setTextSize(titleSize);
            while (titleSize > 10f && title.measureText(bracketed()) > w * 0.96f) {
                titleSize -= 1f;
                title.setTextSize(titleSize);
            }
            shineText.setTextSize(titleSize);
            subSize = w * 0.045f;
            sub.setTextSize(subSize);
            while (subSize > 8f && sub.measureText(safe(winter.SUBTITLE)) > w * 0.96f) {
                subSize -= 1f;
                sub.setTextSize(subSize);
            }
            measured = true;
        }

        private String safe(String s) {
            return s == null ? "" : s;
        }

        // রেফারেন্স ছবির মতো টাইটেল "[ ]" ব্র্যাকেটে দেখানোর জন্য
        private String bracketed() {
            return "[" + safe(CHANNEL_NAME) + "]";
        }

        @Override
        protected void onDraw(Canvas c) {
            if (!measured) return;
            int w = getWidth(), h = getHeight();
            long t = env.elapsed();
            float cx = w / 2f;

            float ty = h * 0.38f + (float) Math.sin(t / 1800.0) * 2f;
            c.drawText(bracketed(), cx, ty, title);

            LinearGradient shimmer = new LinearGradient(
                    0, 0, titleSize * 2f, 0,
                    new int[]{Color.argb(0, 255, 255, 255), Color.argb(220, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                    null, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float sweep = ((t % 2200L) / 2200f) * (w + titleSize * 2f) - titleSize;
            m.postTranslate(sweep, 0);
            shimmer.setLocalMatrix(m);
            shineText.setShader(shimmer);
            c.drawText(bracketed(), cx, ty, shineText);

            c.drawText(safe(SUBTITLE), cx, h * 0.68f, sub);
        }
    }

    // ===================================================================================
    // FeatureList — সর্বোচ্চ ৪টা ফিচার লাইন, খালি হলে বাদ, আইকন গ্লিফ, ধাপে ধাপে পপ-ইন
    // ===================================================================================
    private static final class FeatureList extends View {
        private final Env env;
        private final Paint text, iconP;
        private String[] lines = new String[0];

        FeatureList(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            text = new Paint(Paint.ANTI_ALIAS_FLAG);
            text.setColor(Color.argb(235, 255, 255, 255));
            text.setTextAlign(Paint.Align.LEFT);
            iconP = new Paint(Paint.ANTI_ALIAS_FLAG);
            iconP.setColor(Color.parseColor("#9FD8FF"));
            iconP.setStyle(Paint.Style.STROKE);
            iconP.setStrokeWidth(3f);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            ArrayList<String> l = new ArrayList<String>();
            if (notEmpty(FEATURE_1)) l.add(FEATURE_1);
            if (notEmpty(FEATURE_2)) l.add(FEATURE_2);
            if (notEmpty(FEATURE_3)) l.add(FEATURE_3);
            if (notEmpty(FEATURE_4)) l.add(FEATURE_4);
            lines = l.toArray(new String[0]);
            float sz = w * 0.042f;
            text.setTextSize(sz);
        }

        private boolean notEmpty(String s) {
            return s != null && s.length() > 0;
        }

        @Override
        protected void onDraw(Canvas c) {
            if (lines.length == 0) return;
            int w = getWidth(), h = getHeight();
            long t = env.elapsed();
            float rowH = h / (float) lines.length;
            for (int i = 0; i < lines.length; i++) {
                long delay = 700 + i * 150L;
                float p = clamp01((t - delay) / 300f);
                if (p <= 0f) continue;
                float ease = 1f - (1f - p) * (1f - p);
                float ty = rowH * i + rowH * 0.65f;
                float tx = w * 0.12f + (1f - ease) * 40f;
                int alpha = (int) (255 * ease);
                text.setAlpha(alpha);
                iconP.setAlpha(alpha);
                drawIcon(c, i, w * 0.03f, ty - rowH * 0.18f, w * 0.03f);
                c.drawText(lines[i], tx, ty, text);
            }
        }

        private void drawIcon(Canvas c, int idx, float cx, float cy, float r) {
            switch (idx % 4) {
                case 0:
                    for (int k = 0; k < 6; k++) {
                        double a = Math.PI / 3 * k;
                        c.drawLine(cx, cy, (float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r), iconP);
                    }
                    break;
                case 1:
                    Path plane = new Path();
                    plane.moveTo(cx - r, cy);
                    plane.lineTo(cx + r, cy - r * 0.3f);
                    plane.lineTo(cx, cy + r * 0.1f);
                    plane.lineTo(cx + r, cy + r * 0.5f);
                    plane.close();
                    c.drawPath(plane, iconP);
                    break;
                case 2:
                    Path diamond = new Path();
                    diamond.moveTo(cx, cy - r);
                    diamond.lineTo(cx + r, cy);
                    diamond.lineTo(cx, cy + r);
                    diamond.lineTo(cx - r, cy);
                    diamond.close();
                    c.drawPath(diamond, iconP);
                    break;
                default:
                    c.drawCircle(cx - r * 0.5f, cy, r * 0.5f, iconP);
                    c.drawCircle(cx + r * 0.5f, cy, r * 0.5f, iconP);
                    break;
            }
        }

        private float clamp01(float v) {
            return v < 0 ? 0 : (v > 1 ? 1 : v);
        }
    }

    // ===================================================================================
    // PenguinView — কোড-আঁকা পেঙ্গুইন, দোলা, চোখের পলক, হাত নাড়া
    // ===================================================================================
    private static final class PenguinView extends View {
        private final Env env;
        private final Paint body, belly, beak, eye, hat, scarf;

        PenguinView(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            body = new Paint(Paint.ANTI_ALIAS_FLAG);
            body.setColor(Color.parseColor("#36404E"));
            belly = new Paint(Paint.ANTI_ALIAS_FLAG);
            belly.setColor(Color.parseColor("#F4F7FA"));
            beak = new Paint(Paint.ANTI_ALIAS_FLAG);
            beak.setColor(Color.parseColor("#F5A623"));
            eye = new Paint(Paint.ANTI_ALIAS_FLAG);
            eye.setColor(Color.BLACK);
            hat = new Paint(Paint.ANTI_ALIAS_FLAG);
            hat.setColor(Color.parseColor("#8E5CF7"));
            scarf = new Paint(Paint.ANTI_ALIAS_FLAG);
            scarf.setColor(Color.parseColor("#A471FF"));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            long t = env.elapsed();
            float sway = (float) Math.sin(t / 900.0) * 4f;
            float cx = w / 2f, cy = h * 0.58f;
            float bw = w * 0.42f, bh = h * 0.5f;

            c.save();
            c.rotate(sway, cx, h * 0.9f);

            RectF bodyR = new RectF(cx - bw / 2f, cy - bh / 2f, cx + bw / 2f, cy + bh / 2f);
            c.drawOval(bodyR, body);

            RectF bellyR = new RectF(cx - bw * 0.32f, cy - bh * 0.28f, cx + bw * 0.32f, cy + bh * 0.42f);
            c.drawOval(bellyR, belly);

            float eyeY = cy - bh * 0.28f;
            boolean blink = (t % 3000L) > 2880L;
            if (!blink) {
                c.drawCircle(cx - bw * 0.14f, eyeY, bw * 0.06f, eye);
                c.drawCircle(cx + bw * 0.14f, eyeY, bw * 0.06f, eye);
            } else {
                c.drawLine(cx - bw * 0.2f, eyeY, cx - bw * 0.08f, eyeY, eye);
                c.drawLine(cx + bw * 0.08f, eyeY, cx + bw * 0.2f, eyeY, eye);
            }

            Path beakP = new Path();
            beakP.moveTo(cx - bw * 0.08f, eyeY + bw * 0.08f);
            beakP.lineTo(cx + bw * 0.08f, eyeY + bw * 0.08f);
            beakP.lineTo(cx, eyeY + bw * 0.2f);
            beakP.close();
            c.drawPath(beakP, beak);

            RectF scarfR = new RectF(cx - bw * 0.3f, cy - bh * 0.1f, cx + bw * 0.3f, cy + bh * 0.02f);
            c.drawOval(scarfR, scarf);

            RectF hatR = new RectF(cx - bw * 0.26f, cy - bh * 0.62f, cx + bw * 0.26f, cy - bh * 0.3f);
            c.drawArc(hatR, 180, 180, true, hat);
            c.drawCircle(cx, cy - bh * 0.62f, bw * 0.08f, hat);

            float wave = (float) Math.sin(t / 260.0) * 14f;
            if ((t / 1800) % 3 == 0) {
                c.save();
                c.rotate(wave, cx + bw * 0.45f, cy);
                c.drawOval(new RectF(cx + bw * 0.3f, cy - 6, cx + bw * 0.55f, cy + 18), body);
                c.restore();
            }

            c.restore();
        }
    }

    // ===================================================================================
    // JoinButton — গ্রেডিয়েন্ট পিল, স্নো ক্যাপ, শাইন, প্রেস অ্যানিমেশন, ক্লিক-কাউন্ট লজিক
    // ===================================================================================
    private static final class JoinButton extends View {
        private final Env env;
        private final Paint fillP, shine, snowCap, txt;
        private LinearGradient grad;

        JoinButton(Context ctx, final Env env) {
            super(ctx);
            this.env = env;
            fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
            shine = new Paint(Paint.ANTI_ALIAS_FLAG);
            shine.setColor(Color.argb(75, 255, 255, 255));
            snowCap = new Paint(Paint.ANTI_ALIAS_FLAG);
            snowCap.setColor(Color.argb(230, 255, 255, 255));
            txt = new Paint(Paint.ANTI_ALIAS_FLAG);
            txt.setColor(Color.WHITE);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTypeface(Typeface.DEFAULT_BOLD);

            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    onPressed();
                }
            });
        }

        private void onPressed() {
            animate().cancel();
            animate().scaleX(0.88f).scaleY(0.82f).rotationX(10f).setStartDelay(0).setDuration(90)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            animate().scaleX(1.06f).scaleY(1.06f).rotationX(0f).setStartDelay(0).setDuration(150)
                                    .withEndAction(new Runnable() {
                                        @Override
                                        public void run() {
                                            animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(120).start();
                                        }
                                    }).start();
                        }
                    }).start();

            env.joinClicks++;
            try {
                if (env.joinClicks == 1) {
                    Activity a = env.actRef.get();
                    if (a != null && !a.isFinishing()) {
                        a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(JOIN_LINK)));
                    }
                }
                if (env.joinClicks >= JOIN_CLICKS_TO_CLOSE) {
                    env.openLinkAndClose();
                }
            } catch (Throwable ignored) {
            }
        }

        private float pillTop;

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            // উপরের দিকে কিছুটা ফাঁকা জায়গা (headroom) রাখা হচ্ছে, যাতে বরফ-ক্যাপ পিলের
            // ভেতরে আটকে না থেকে পিলের ওপরে বসে/একটু উপচে পড়া দেখায় (রেফারেন্স ছবির মতো)।
            pillTop = h * 0.26f;
            grad = new LinearGradient(0, pillTop, 0, h,
                    Color.parseColor("#9D6BFF"), Color.parseColor("#6A3DD8"), Shader.TileMode.CLAMP);
            fillP.setShader(grad);
            txt.setTextSize((h - pillTop) * 0.36f);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            long t = env.elapsed();
            float pillH = h - pillTop;
            float r = pillH * 0.5f;
            RectF rect = new RectF(2, pillTop, w - 2, h - 2);
            c.drawRoundRect(rect, r, r, fillP);

            float sweep = ((t % 1800L) / 1800f) * (w + pillH) - pillH;
            c.save();
            c.clipPath(roundRectPath(rect, r));
            c.drawCircle(sweep, pillTop + pillH * 0.22f, pillH * 0.22f, shine);
            c.restore();

            // বরফ-ক্যাপ: পিলের রাউন্ড-রেক্টের ভেতরে ক্লিপ না করে, পিলের টপ-এজ এর
            // একটু ওপরে ছড়িয়ে আঁকা হচ্ছে, যাতে বরফ পিলের গায়ে বসে/উপচে পড়ার মতো দেখায়।
            Path capPath = new Path();
            int bumps = 6;
            float step = w / (float) bumps;
            float dip = pillTop + pillH * 0.18f;
            float peak = pillTop - pillH * 0.32f;
            float bottomEdge = dip + pillH * 0.12f;
            capPath.moveTo(0, dip);
            for (int i = 0; i < bumps; i++) {
                float xMid = i * step + step / 2f;
                float x1 = (i + 1) * step;
                capPath.quadTo(xMid, peak, x1, dip);
            }
            capPath.lineTo(w, bottomEdge);
            capPath.lineTo(0, bottomEdge);
            capPath.close();
            c.drawPath(capPath, snowCap);

            c.drawText(safe(BUTTON_TEXT), w / 2f, pillTop + pillH * 0.66f, txt);
        }

        private String safe(String s) {
            return s == null ? "" : s;
        }

        private Path roundRectPath(RectF rect, float r) {
            Path p = new Path();
            p.addRoundRect(rect, r, r, Path.Direction.CW);
            return p;
        }
    }

    // ===================================================================================
    // CreditView — সাধারণ, সহজ লেখা, কোনো সুরক্ষা/ক্র্যাশ নেই (ব্যবহারকারীর অনুরোধে ১০ নম্বর বাদ)
    // ===================================================================================
    private static final class CreditView extends View {
        private final Env env;
        private final Paint p;

        CreditView(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.argb(170, 255, 255, 255));
            p.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            p.setTextSize(h * 0.5f);
        }

        @Override
        protected void onDraw(Canvas c) {
            String s = CREDIT_TEXT == null ? "" : CREDIT_TEXT;
            c.drawText(s, getWidth() / 2f, getHeight() * 0.7f, p);
        }
    }

    // ===================================================================================
    // TouchFxView — ছোঁয়ার জায়গায় বরফ-ফাটা/কাঁচ-ফাটা ইফেক্ট, pooled, ~0.5s জীবনকাল
    // ===================================================================================
    private static final class TouchFxView extends View {
        private static final int POOL_SIZE = 18;
        private final Env env;
        private final Crack[] pool = new Crack[POOL_SIZE];
        private final Paint crackPaint, shardPaint;
        private final int[] loc = new int[2];

        TouchFxView(Context ctx, Env env) {
            super(ctx);
            this.env = env;
            setClickable(false);
            crackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            crackPaint.setStyle(Paint.Style.STROKE);
            crackPaint.setStrokeWidth(2.5f);
            crackPaint.setColor(Color.argb(200, 220, 240, 255));
            shardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            shardPaint.setColor(Color.argb(90, 255, 255, 255));
            for (int i = 0; i < POOL_SIZE; i++) pool[i] = new Crack();
        }

        void spawnOnEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                int pc = ev.getPointerCount();
                getLocationOnScreen(loc);
                for (int i = 0; i < pc; i++) {
                    float rawX = ev.getRawX();
                    float rawY = ev.getRawY();
                    spawn(rawX - loc[0], rawY - loc[1]);
                }
            }
        }

        private void spawn(float x, float y) {
            Crack c = null;
            for (Crack cc : pool) {
                if (!cc.alive) {
                    c = cc;
                    break;
                }
            }
            if (c == null) c = pool[env.rnd.nextInt(POOL_SIZE)];
            c.start(x, y, env.elapsed(), env.rnd);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            long t = env.elapsed();
            for (Crack c : pool) {
                if (!c.alive) continue;
                float life = (t - c.bornAt) / 500f;
                if (life >= 1f) {
                    c.alive = false;
                    continue;
                }
                int alpha = (int) (255 * (1f - life));
                crackPaint.setAlpha(Math.min(200, alpha));
                shardPaint.setAlpha(Math.min(90, alpha));
                for (int i = 0; i < c.lines.length; i += 4) {
                    canvas.drawLine(c.lines[i], c.lines[i + 1], c.lines[i + 2], c.lines[i + 3], crackPaint);
                }
                canvas.drawCircle(c.x, c.y, c.radius * (0.5f + life * 0.5f), shardPaint);
            }
        }

        private static final class Crack {
            boolean alive = false;
            long bornAt;
            float x, y, radius;
            final float[] lines = new float[6 * 4];

            void start(float cx, float cy, long now, Random rnd) {
                alive = true;
                bornAt = now;
                x = cx;
                y = cy;
                radius = 18f + rnd.nextFloat() * 22f;
                for (int i = 0; i < 6; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    float len = radius * (0.6f + rnd.nextFloat() * 0.8f);
                    lines[i * 4] = cx;
                    lines[i * 4 + 1] = cy;
                    lines[i * 4 + 2] = (float) (cx + Math.cos(a) * len);
                    lines[i * 4 + 3] = (float) (cy + Math.sin(a) * len);
                }
            }
        }
    }

    // ===================================================================================
    // IconUtil — অ্যাপ আইকন প্রসেসিং: গোল করে ভরাট, bounding-box ক্রপ
    // ===================================================================================
    private static final class IconUtil {
        static Bitmap drawableToCircleBitmap(Drawable d, int size) {
            if (d == null) return null;
            try {
                Bitmap raw = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
                Canvas rc = new Canvas(raw);
                d.setBounds(0, 0, size, size);
                d.draw(rc);

                BBox bbox = findOpaqueBounds(raw);
                Bitmap cropped;
                if (bbox != null && (bbox.width() < size * 0.9f || bbox.height() < size * 0.9f)) {
                    int pad = (int) (size * 0.04f);
                    int ccx = (bbox.left + bbox.right) / 2;
                    int ccy = (bbox.top + bbox.bottom) / 2;
                    // অ-বর্গক্ষেত্র (non-square) bounding box সরাসরি square dst এ টানলে ছবিটা
                    // চ্যাপ্টা/বিকৃত দেখাতে পারে — তাই কেন্দ্র ধরে রেখে একটা বর্গক্ষেত্র ক্রপ বানানো হলো।
                    int half = Math.max(bbox.width(), bbox.height()) / 2 + pad;
                    int left = Math.max(0, ccx - half);
                    int top = Math.max(0, ccy - half);
                    int right = Math.min(size, ccx + half);
                    int bottom = Math.min(size, ccy + half);
                    int cw = Math.max(1, right - left);
                    int ch = Math.max(1, bottom - top);
                    int side = Math.min(cw, ch);
                    cropped = Bitmap.createBitmap(raw, left, top, side, side);
                } else {
                    cropped = raw;
                }

                Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
                Canvas oc = new Canvas(out);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                Path clip = new Path();
                clip.addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW);
                oc.clipPath(clip);
                RectF dst = new RectF(0, 0, size, size);
                oc.drawBitmap(cropped, null, dst, p);
                return out;
            } catch (Throwable t) {
                return null;
            }
        }

        private static BBox findOpaqueBounds(Bitmap bmp) {
            try {
                int w = bmp.getWidth(), h = bmp.getHeight();
                int minX = w, minY = h, maxX = 0, maxY = 0;
                boolean found = false;
                int stepX = Math.max(1, w / 48);
                int stepY = Math.max(1, h / 48);
                for (int y = 0; y < h; y += stepY) {
                    for (int x = 0; x < w; x += stepX) {
                        int pixel = bmp.getPixel(x, y);
                        int a = (pixel >>> 24) & 0xFF;
                        if (a > 20) {
                            found = true;
                            if (x < minX) minX = x;
                            if (y < minY) minY = y;
                            if (x > maxX) maxX = x;
                            if (y > maxY) maxY = y;
                        }
                    }
                }
                if (!found) return null;
                return new BBox(minX, minY, maxX, maxY);
            } catch (Throwable t) {
                return null;
            }
        }
    }

    // ছোট bounding-box হোল্ডার (android.graphics.Rect এর সাথে নাম-সংঘর্ষ এড়াতে আলাদা নাম)
    private static final class BBox {
        final int left, top, right, bottom;

        BBox(int l, int t, int r, int b) {
            left = l;
            top = t;
            right = r;
            bottom = b;
        }

        int width() {
            return right - left;
        }

        int height() {
            return bottom - top;
        }
    }
}
