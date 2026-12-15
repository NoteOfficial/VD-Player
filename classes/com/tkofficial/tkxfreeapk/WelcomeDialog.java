package com.tkofficial.tkxfreeapk;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Camera;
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
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import java.util.Random;

/**
 * WelcomeDialog
 * -------------
 * A self-contained "icy glass" welcome dialog for your OWN app.
 * Lives entirely inside your app's own source (no dex injection,
 * no hook into a separate compiled APK, no forced-crash logic).
 *
 * Call it once from your launcher Activity, AFTER super.onCreate(...):
 *
 *      WelcomeDialog.show(this);
 *
 * Everything you are likely to want to change lives in the
 * CUSTOMIZE SECTION right below.
 */
public class WelcomeDialog {

    // ===================== CUSTOMIZE SECTION =====================
    public static String APP_NAME     = "[TKxFreeApk]";
    public static String SUBTITLE     = "MODDED BY: Mr TK";
    public static String JOIN_LINK    = "https://t.me/your_channel"; // put your real link here
    public static String BUTTON_TEXT  = "Join My Channel";

    // Leave any FEATURE_x as "" (empty) to hide that line.
    // Icons are fixed per slot (snowflake / paper-plane / diamond / infinity)
    // to match the reference layout - only the text is customizable here.
    public static String FEATURE_1 = "Fast & Lightweight";
    public static String FEATURE_2 = "Join Our Telegram";
    public static String FEATURE_3 = "Latest Updates";
    public static String FEATURE_4 = "Friendly Community";

    public static String CREDIT_TEXT = "Design by Mr TK";

    // How many times (per device) this dialog is allowed to appear, ever.
    public static int MAX_SHOW = 3;
    // How many taps on the button before it closes the dialog and opens the link.
    public static int JOIN_CLICKS_TO_CLOSE = 2;
    // ================================================================

    private static final String PREFS_NAME = "tk_welcome_dialog_prefs";
    private static final String KEY_SHOW_COUNT = "show_count";

    // Only ever show once per app process / session, even if show() is called again.
    private static boolean sShownThisSession = false;

    private WelcomeDialog() {
    }

    /**
     * Call this from Activity#onCreate, after super.onCreate().
     * Safe to call even if the activity is finishing/destroyed -
     * it simply does nothing in that case.
     */
    public static void show(final Activity activity) {
        try {
            if (activity == null) return;
            if (activity.isFinishing()) return;
            if (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed()) return;
            if (sShownThisSession) return;

            final SharedPreferences prefs =
                    activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            int count = prefs.getInt(KEY_SHOW_COUNT, 0);
            if (count >= MAX_SHOW) return;

            prefs.edit().putInt(KEY_SHOW_COUNT, count + 1).apply();
            sShownThisSession = true;

            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (activity.isFinishing()) return;
                        if (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed()) return;
                        buildAndShow(activity);
                    } catch (Throwable ignored) {
                        // Never let the host app crash because of this dialog.
                    }
                }
            }, 400);
        } catch (Throwable ignored) {
            // Never let the host app crash because of this dialog.
        }
    }

    private static void buildAndShow(Activity activity) {
        final Dialog dialog = new Dialog(activity);
        try {
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        } catch (Throwable ignored) {
        }
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        final CardView card = new CardView(activity, dialog);

        FrameLayout root = new FrameLayout(activity);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        dialog.setContentView(root);

        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            try {
                w.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
            } catch (Throwable ignored) {
            }
        }

        try {
            dialog.show();
        } catch (Throwable ignored) {
        }
    }

    // =====================================================================
    //  CardView - the whole dialog is drawn here, in one design-unit canvas
    // =====================================================================
    private static class CardView extends View {

        // ---- design space ----
        private static final float DESIGN_W = 900f;
        private static final float DESIGN_H = 1100f;

        private final RectF cardRect = new RectF(50, 60, 850, 1040);
        private final RectF backLayer1 = new RectF(30, 90, 870, 1070);
        private final RectF backLayer2 = new RectF(70, 40, 830, 1010);

        private final RectF logoRect = new RectF(340, 110, 560, 330);
        private final float logoCx = 450, logoCy = 220, logoR = 110;

        private final RectF buttonRect = new RectF(150, 880, 750, 985);

        // ---- reference-image decoration: moon, stars, snow caps, penguin ----
        private final float moonCx = 190, moonCy = 190, moonR = 56;
        private final float[][] starPositions = new float[][]{
                {330, 160, 16f}, {420, 120, 11f}, {560, 150, 13f},
                {660, 210, 10f}, {770, 170, 15f}, {250, 260, 9f},
                {600, 95, 9f}, {700, 300, 11f}
        };
        private final float penguinCx = 745, penguinCy = 650;

        private final Dialog hostDialog;
        private final Activity activity;

        // ---- paints (ALL created once, never per-frame) ----
        private Paint pBackLayer1, pBackLayer2;
        private Paint pCardFill, pCardBorder, pCardInnerGlow;
        private Paint pShadow1, pShadow2, pShadow3;
        private Paint pSheen;
        private Paint pLogoGlow, pLogoFill, pLogoRing, pLogoIcon;
        private Paint pTitle, pTitleShine, pSubtitle;
        private Paint pFeatureText, pFeatureIcon;
        private Paint pButtonFill, pButtonGlow, pButtonText, pButtonSheen;
        private Paint pCredit;
        private Paint pSnow;
        private Paint pMoon, pStar;
        private Paint pSnowCap, pIcicle;
        private Paint pPenguinBody, pPenguinBelly, pPenguinHat, pPenguinHatPom,
                pPenguinScarf, pPenguinScarfStripe, pPenguinBeak, pPenguinCheek,
                pPenguinEye, pPenguinWing, pPenguinFoot;

        private final Path moonPath = new Path();
        private final Path snowCapTopPath = new Path();
        private final Path snowCapButtonPath = new Path();
        private final Path icicleTopPath = new Path();
        private final Path penguinBeakPath = new Path();
        private final Path penguinHatPath = new Path();

        private Shader sheenShader;
        private Matrix sheenMatrix = new Matrix();
        private Shader titleShineShader;
        private Matrix titleShineMatrix = new Matrix();
        private Shader logoRingShader;
        private Shader buttonSheenShader;
        private Matrix buttonSheenMatrix = new Matrix();

        private final Path starPath = new Path();

        // ---- animation state ----
        private long startTime = -1L;
        private boolean attached = false;
        private final Runnable ticker = new Runnable() {
            @Override
            public void run() {
                if (!attached) return;
                postInvalidateOnAnimation();
                postOnAnimation(this);
            }
        };

        private float scale = 1f;
        private float offsetX = 0f, offsetY = 0f;

        // touch-driven tilt
        private float tiltTargetX = 0f, tiltTargetY = 0f;
        private float tiltX = 0f, tiltY = 0f;

        private boolean buttonPressed = false;
        private float buttonPressAnim = 0f; // 0 = normal, 1 = fully pressed
        private int joinClicks = 0;

        private final Camera camera = new Camera();
        private final Matrix camMatrix = new Matrix();

        // ---- snow / sparkle touch effect pool ----
        private static final int POOL_SIZE = 18;
        private final Snow[] pool = new Snow[POOL_SIZE];
        private final Random random = new Random();

        private static class Snow {
            boolean active;
            float x, y;
            float vx, vy;
            float size;
            long bornAt;
            long life; // ms
            int colorA, colorR, colorG, colorB;
            float rotation, rotSpeed;
        }

        CardView(Activity activity, Dialog dialog) {
            super(activity);
            this.activity = activity;
            this.hostDialog = dialog;
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
            initPaints();
            for (int i = 0; i < POOL_SIZE; i++) pool[i] = new Snow();
        }

        private void initPaints() {
            pBackLayer1 = new Paint(Paint.ANTI_ALIAS_FLAG);
            pBackLayer1.setColor(Color.argb(40, 255, 255, 255));

            pBackLayer2 = new Paint(Paint.ANTI_ALIAS_FLAG);
            pBackLayer2.setColor(Color.argb(28, 200, 220, 255));

            pCardFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            pCardFill.setShader(new LinearGradient(
                    cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                    Color.argb(235, 18, 28, 48),
                    Color.argb(235, 10, 16, 32),
                    Shader.TileMode.CLAMP));

            pCardBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            pCardBorder.setStyle(Paint.Style.STROKE);
            pCardBorder.setStrokeWidth(3f);
            pCardBorder.setColor(Color.argb(140, 200, 225, 255));

            pCardInnerGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
            pCardInnerGlow.setStyle(Paint.Style.STROKE);
            pCardInnerGlow.setStrokeWidth(10f);
            pCardInnerGlow.setColor(Color.argb(30, 255, 255, 255));

            // layered transparent shapes standing in for a soft drop shadow
            pShadow1 = new Paint(Paint.ANTI_ALIAS_FLAG);
            pShadow1.setColor(Color.argb(28, 0, 0, 0));
            pShadow2 = new Paint(Paint.ANTI_ALIAS_FLAG);
            pShadow2.setColor(Color.argb(20, 0, 0, 0));
            pShadow3 = new Paint(Paint.ANTI_ALIAS_FLAG);
            pShadow3.setColor(Color.argb(14, 0, 0, 0));

            pSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            sheenShader = new LinearGradient(
                    0, 0, 260, 0,
                    new int[]{Color.argb(0, 255, 255, 255),
                            Color.argb(70, 255, 255, 255),
                            Color.argb(0, 255, 255, 255)},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP);
            pSheen.setShader(sheenShader);

            pLogoGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
            pLogoGlow.setShader(new RadialGradient(
                    logoCx, logoCy, logoR * 1.6f,
                    Color.argb(90, 150, 200, 255),
                    Color.argb(0, 150, 200, 255),
                    Shader.TileMode.CLAMP));

            pLogoFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            pLogoFill.setShader(new RadialGradient(
                    logoCx - logoR * 0.3f, logoCy - logoR * 0.3f, logoR * 1.4f,
                    Color.argb(255, 60, 110, 180),
                    Color.argb(255, 14, 22, 44),
                    Shader.TileMode.CLAMP));

            logoRingShader = new SweepGradient(logoCx, logoCy,
                    new int[]{
                            Color.argb(255, 140, 200, 255),
                            Color.argb(40, 140, 200, 255),
                            Color.argb(255, 140, 200, 255)
                    }, null);
            pLogoRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            pLogoRing.setStyle(Paint.Style.STROKE);
            pLogoRing.setStrokeWidth(6f);
            pLogoRing.setShader(logoRingShader);

            pLogoIcon = new Paint(Paint.ANTI_ALIAS_FLAG);
            pLogoIcon.setColor(Color.WHITE);
            pLogoIcon.setTextAlign(Paint.Align.CENTER);
            pLogoIcon.setTextSize(72f);

            pTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
            pTitle.setColor(Color.WHITE);
            pTitle.setTextAlign(Paint.Align.CENTER);
            pTitle.setTextSize(56f);
            pTitle.setTypeface(Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD));
            pTitle.setShadowLayer(10f, 0, 2f, Color.argb(140, 90, 160, 255));

            pTitleShine = new Paint(Paint.ANTI_ALIAS_FLAG);
            pTitleShine.setTextAlign(Paint.Align.CENTER);
            pTitleShine.setTextSize(56f);
            pTitleShine.setTypeface(Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD));
            titleShineShader = new LinearGradient(
                    0, 0, 180, 0,
                    new int[]{Color.argb(0, 255, 255, 255),
                            Color.argb(200, 255, 255, 255),
                            Color.argb(0, 255, 255, 255)},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP);
            pTitleShine.setShader(titleShineShader);

            pSubtitle = new Paint(Paint.ANTI_ALIAS_FLAG);
            pSubtitle.setColor(Color.argb(210, 190, 205, 230));
            pSubtitle.setTextAlign(Paint.Align.CENTER);
            pSubtitle.setTextSize(28f);

            pFeatureText = new Paint(Paint.ANTI_ALIAS_FLAG);
            pFeatureText.setColor(Color.argb(240, 235, 240, 255));
            pFeatureText.setTextAlign(Paint.Align.LEFT);
            pFeatureText.setTextSize(32f);

            pFeatureIcon = new Paint(Paint.ANTI_ALIAS_FLAG);
            pFeatureIcon.setColor(Color.argb(255, 150, 210, 255));
            pFeatureIcon.setTextAlign(Paint.Align.LEFT);
            pFeatureIcon.setTextSize(32f);

            pButtonFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            pButtonFill.setShader(new LinearGradient(
                    buttonRect.left, buttonRect.top, buttonRect.left, buttonRect.bottom,
                    Color.rgb(150, 110, 255),
                    Color.rgb(100, 60, 220),
                    Shader.TileMode.CLAMP));

            pButtonGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
            pButtonGlow.setColor(Color.argb(90, 150, 110, 255));

            pButtonText = new Paint(Paint.ANTI_ALIAS_FLAG);
            pButtonText.setColor(Color.WHITE);
            pButtonText.setTextAlign(Paint.Align.CENTER);
            pButtonText.setTextSize(36f);
            pButtonText.setTypeface(Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD));

            pButtonSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            buttonSheenShader = new LinearGradient(
                    0, 0, 160, 0,
                    new int[]{Color.argb(0, 255, 255, 255),
                            Color.argb(90, 255, 255, 255),
                            Color.argb(0, 255, 255, 255)},
                    new float[]{0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP);
            pButtonSheen.setShader(buttonSheenShader);

            pCredit = new Paint(Paint.ANTI_ALIAS_FLAG);
            pCredit.setColor(Color.argb(170, 200, 210, 230));
            pCredit.setTextAlign(Paint.Align.CENTER);
            pCredit.setTextSize(24f);

            pSnow = new Paint(Paint.ANTI_ALIAS_FLAG);

            // simple 4-point star/sparkle path used by the touch effect
            starPath.moveTo(0, -14);
            starPath.lineTo(4, -4);
            starPath.lineTo(14, 0);
            starPath.lineTo(4, 4);
            starPath.lineTo(0, 14);
            starPath.lineTo(-4, 4);
            starPath.lineTo(-14, 0);
            starPath.lineTo(-4, -4);
            starPath.close();

            initReferenceDecor();
        }

        /**
         * Builds the moon / stars / snow-cap / penguin paints and the moon's
         * crescent Path, all ONCE here - never recomputed inside onDraw.
         */
        private void initReferenceDecor() {
            pMoon = new Paint(Paint.ANTI_ALIAS_FLAG);
            pMoon.setColor(Color.rgb(250, 222, 150));

            pStar = new Paint(Paint.ANTI_ALIAS_FLAG);
            pStar.setColor(Color.argb(230, 255, 255, 255));

            pSnowCap = new Paint(Paint.ANTI_ALIAS_FLAG);
            pSnowCap.setShader(new LinearGradient(
                    0, 0, 0, 90,
                    Color.rgb(255, 255, 255), Color.rgb(205, 222, 240),
                    Shader.TileMode.CLAMP));

            pIcicle = new Paint(Paint.ANTI_ALIAS_FLAG);
            pIcicle.setShader(new LinearGradient(
                    0, 0, 0, 60,
                    Color.argb(235, 235, 245, 255), Color.argb(80, 200, 220, 245),
                    Shader.TileMode.CLAMP));

            pPenguinBody = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinBody.setColor(Color.rgb(60, 68, 82));
            pPenguinBelly = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinBelly.setColor(Color.rgb(246, 248, 252));
            pPenguinHat = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinHat.setColor(Color.rgb(142, 96, 232));
            pPenguinHatPom = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinHatPom.setColor(Color.rgb(176, 140, 240));
            pPenguinScarf = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinScarf.setColor(Color.rgb(150, 100, 235));
            pPenguinScarfStripe = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinScarfStripe.setColor(Color.argb(160, 255, 255, 255));
            pPenguinBeak = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinBeak.setColor(Color.rgb(240, 160, 60));
            pPenguinCheek = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinCheek.setColor(Color.argb(140, 255, 150, 160));
            pPenguinEye = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinEye.setStyle(Paint.Style.STROKE);
            pPenguinEye.setStrokeWidth(4f);
            pPenguinEye.setStrokeCap(Paint.Cap.ROUND);
            pPenguinEye.setColor(Color.rgb(30, 30, 35));
            pPenguinWing = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinWing.setColor(Color.rgb(55, 62, 76));
            pPenguinFoot = new Paint(Paint.ANTI_ALIAS_FLAG);
            pPenguinFoot.setColor(Color.rgb(240, 160, 60));

            // crescent moon = big disk minus an offset disk (built once, API 19+)
            Path big = new Path();
            big.addCircle(moonCx, moonCy, moonR, Path.Direction.CW);
            Path cut = new Path();
            cut.addCircle(moonCx + moonR * 0.55f, moonCy - moonR * 0.25f, moonR * 0.92f, Path.Direction.CW);
            try {
                big.op(cut, Path.Op.DIFFERENCE);
            } catch (Throwable ignored) {
                // extremely old devices without Path.op: fall back to a plain disk
            }
            moonPath.set(big);

            // wavy "melting snow" cap that overlaps the top edge of the card
            buildSnowCapPath(snowCapTopPath, cardRect.left - 10, cardRect.right + 10, cardRect.top, 70f, 6);
            // smaller snow cap sitting on top of the join button
            buildSnowCapPath(snowCapButtonPath, buttonRect.left - 6, buttonRect.right + 6, buttonRect.top, 34f, 4);
            // icicle drips under the top snow cap - built once, never per-frame
            buildIciclesPath(icicleTopPath, cardRect.left + 30, cardRect.right - 30, cardRect.top + 6, 5, 34f);

            // penguin's beak and hat, in the penguin's own local coordinates
            // (origin at its head center) - built once, drawn every frame
            penguinBeakPath.moveTo(-10, -44);
            penguinBeakPath.lineTo(10, -44);
            penguinBeakPath.lineTo(0, -30);
            penguinBeakPath.close();

            penguinHatPath.moveTo(-42, -70);
            penguinHatPath.quadTo(0, -148, 42, -70);
            penguinHatPath.quadTo(0, -92, -42, -70);
            penguinHatPath.close();
        }

        /** Merges a row of little triangular icicle drips into one reusable Path. */
        private void buildIciclesPath(Path out, float left, float right, float y, int count, float maxLen) {
            out.reset();
            float step = (right - left) / (count - 1);
            for (int i = 0; i < count; i++) {
                float x = left + step * i;
                float len = maxLen * (0.5f + 0.5f * ((i % 2 == 0) ? 1f : 0.6f));
                Path tri = new Path();
                tri.moveTo(x - 9, y);
                tri.lineTo(x + 9, y);
                tri.lineTo(x, y + len);
                tri.close();
                out.addPath(tri);
            }
        }

        /**
         * Builds a wavy snow-cap blob (flat on top, scalloped on the bottom
         * edge) spanning [left,right] with its lowest point at baselineY,
         * made of `humps` rounded bumps - used for the top-of-card and
         * top-of-button "melting snow" decoration in the reference image.
         */
        private void buildSnowCapPath(Path out, float left, float right, float baselineY, float depth, int humps) {
            out.reset();
            float width = right - left;
            float step = width / humps;
            out.moveTo(left, baselineY - depth);
            out.lineTo(right, baselineY - depth);
            out.lineTo(right, baselineY);
            for (int i = humps; i >= 1; i--) {
                float x1 = left + step * i;
                float x0 = left + step * (i - 1);
                float midX = (x0 + x1) / 2f;
                float bumpDepth = (i % 2 == 0) ? depth * 0.28f : depth * 0.42f;
                out.quadTo(midX, baselineY + bumpDepth, x0, baselineY);
            }
            out.lineTo(left, baselineY);
            out.close();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            attached = true;
            startTime = AnimationUtils.currentAnimationTimeMillis();
            postOnAnimation(ticker);
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            attached = false;
            removeCallbacks(ticker);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            scale = Math.min(w / DESIGN_W, h / DESIGN_H);
            offsetX = (w - DESIGN_W * scale) / 2f;
            offsetY = (h - DESIGN_H * scale) / 2f;
        }

        // ---------------------------------------------------------------
        //  Touch handling: card tilt + snow/sparkle pool + button presses
        // ---------------------------------------------------------------
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            float dx = (event.getX() - offsetX) / Math.max(scale, 0.0001f);
            float dy = (event.getY() - offsetY) / Math.max(scale, 0.0001f);

            int action = event.getActionMasked();
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    float nx = (dx - (cardRect.left + cardRect.right) / 2f) / (cardRect.width() / 2f);
                    float ny = (dy - (cardRect.top + cardRect.bottom) / 2f) / (cardRect.height() / 2f);
                    tiltTargetY = clamp(nx, -1f, 1f) * 10f;
                    tiltTargetX = -clamp(ny, -1f, 1f) * 10f;
                    spawnBurst(dx, dy, 5);

                    if (buttonRect.contains(dx, dy)) {
                        buttonPressed = true;
                    }
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    float nx = (dx - (cardRect.left + cardRect.right) / 2f) / (cardRect.width() / 2f);
                    float ny = (dy - (cardRect.top + cardRect.bottom) / 2f) / (cardRect.height() / 2f);
                    tiltTargetY = clamp(nx, -1f, 1f) * 10f;
                    tiltTargetX = -clamp(ny, -1f, 1f) * 10f;
                    if (random.nextFloat() < 0.5f) spawnBurst(dx, dy, 1);
                    break;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_CANCEL: {
                    tiltTargetX = 0f;
                    tiltTargetY = 0f;
                    if (buttonPressed && buttonRect.contains(dx, dy) && action == MotionEvent.ACTION_UP) {
                        onButtonClicked();
                    }
                    buttonPressed = false;
                    break;
                }
            }
            return true;
        }

        private void spawnBurst(float x, float y, int count) {
            for (int i = 0; i < count; i++) {
                Snow s = findFreeSlot();
                if (s == null) return;
                s.active = true;
                s.x = x + (random.nextFloat() - 0.5f) * 10f;
                s.y = y + (random.nextFloat() - 0.5f) * 10f;
                float angle = (float) (random.nextFloat() * Math.PI * 2);
                float speed = 60f + random.nextFloat() * 120f;
                s.vx = (float) Math.cos(angle) * speed;
                s.vy = (float) Math.sin(angle) * speed - 40f;
                s.size = 6f + random.nextFloat() * 10f;
                s.bornAt = AnimationUtils.currentAnimationTimeMillis();
                s.life = 350 + random.nextInt(150); // finishes within ~0.5s
                s.rotation = random.nextFloat() * 360f;
                s.rotSpeed = (random.nextFloat() - 0.5f) * 240f;

                // random cool-toned sparkle colors (icy white / blue / purple)
                int pick = random.nextInt(3);
                if (pick == 0) {
                    s.colorR = 255; s.colorG = 255; s.colorB = 255;
                } else if (pick == 1) {
                    s.colorR = 160; s.colorG = 210; s.colorB = 255;
                } else {
                    s.colorR = 190; s.colorG = 150; s.colorB = 255;
                }
            }
        }

        private Snow findFreeSlot() {
            for (int i = 0; i < POOL_SIZE; i++) {
                if (!pool[i].active) return pool[i];
            }
            return null; // pool full: simply skip, never allocate new objects
        }

        private void onButtonClicked() {
            joinClicks++;
            openLinkSafely();
            if (joinClicks >= JOIN_CLICKS_TO_CLOSE) {
                closeWithAnimation();
            }
        }

        private void openLinkSafely() {
            try {
                if (TextUtils.isEmpty(JOIN_LINK)) return;
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(JOIN_LINK));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(intent);
            } catch (Throwable ignored) {
            }
        }

        private boolean closing = false;
        private long closeStart = -1L;

        private void closeWithAnimation() {
            if (closing) return;
            closing = true;
            closeStart = AnimationUtils.currentAnimationTimeMillis();
        }

        private static float clamp(float v, float min, float max) {
            return v < min ? min : (v > max ? max : v);
        }

        // ---------------------------------------------------------------
        //  Drawing
        // ---------------------------------------------------------------
        @Override
        protected void onDraw(Canvas canvas) {
            long now = AnimationUtils.currentAnimationTimeMillis();
            if (startTime < 0) startTime = now;
            long elapsed = now - startTime;

            // smooth tilt follow (simple lerp, no per-frame allocation)
            tiltX += (tiltTargetX - tiltX) * 0.18f;
            tiltY += (tiltTargetY - tiltY) * 0.18f;

            updateSnow(now);

            if (closing) {
                long ce = now - closeStart;
                float t = Math.min(ce / 250f, 1f);
                canvas.save();
                canvas.translate(offsetX, offsetY);
                canvas.scale(scale, scale);
                float s = 1f - 0.3f * t;
                canvas.scale(s, s, DESIGN_W / 2f, DESIGN_H / 2f);
                canvas.saveLayerAlpha(0, 0, DESIGN_W, DESIGN_H, (int) (255 * (1f - t)));
                drawCardContents(canvas, elapsed);
                canvas.restore();
                canvas.restore();
                if (t >= 1f) {
                    try {
                        if (hostDialog.isShowing()) hostDialog.dismiss();
                    } catch (Throwable ignored) {
                    }
                }
                return;
            }

            canvas.save();
            canvas.translate(offsetX, offsetY);
            canvas.scale(scale, scale);
            drawCardContents(canvas, elapsed);
            canvas.restore();
        }

        private void drawCardContents(Canvas canvas, long elapsed) {
            float entrance = clampf(elapsed / 480f, 0f, 1f);
            float entranceOvershoot = new OvershootInterpolator(2.2f).getInterpolation(entrance);

            float idleSway = (float) Math.sin(elapsed / 900.0) * 2.5f;
            float idleFloat = (float) Math.sin(elapsed / 1300.0) * 6f;

            float rotY = tiltY + idleSway * 0.3f + (1f - entranceOvershoot) * -70f;
            float rotX = tiltX;

            // ---- background floating glass layers (parallax) ----
            canvas.save();
            canvas.translate(idleFloat * 0.6f + tiltY * 1.4f, idleFloat * 0.4f + tiltX * -1.2f);
            drawRound(canvas, backLayer2, 54f, pBackLayer2);
            canvas.restore();

            canvas.save();
            canvas.translate(idleFloat * 0.3f + tiltY * 0.8f, idleFloat * 0.2f + tiltX * -0.7f);
            drawRound(canvas, backLayer1, 50f, pBackLayer1);
            canvas.restore();

            // ---- soft layered shadow beneath the card, follows tilt ----
            float shadowShiftX = tiltY * 1.6f;
            float shadowShiftY = 18f + tiltX * -1.2f;
            canvas.save();
            canvas.translate(shadowShiftX, shadowShiftY + 14f);
            drawRound(canvas, cardRect, 46f, pShadow3);
            canvas.restore();
            canvas.save();
            canvas.translate(shadowShiftX * 0.7f, shadowShiftY + 8f);
            drawRound(canvas, cardRect, 46f, pShadow2);
            canvas.restore();
            canvas.save();
            canvas.translate(shadowShiftX * 0.4f, shadowShiftY + 3f);
            drawRound(canvas, cardRect, 46f, pShadow1);
            canvas.restore();

            // ---- main card, pseudo-3D tilt via Camera matrix ----
            canvas.save();
            camera.save();
            camera.rotateX(rotX);
            camera.rotateY(rotY);
            camera.getMatrix(camMatrix);
            camMatrix.preTranslate(-(cardRect.centerX()), -(cardRect.centerY()));
            camMatrix.postTranslate(cardRect.centerX(), cardRect.centerY());
            camera.restore();
            canvas.concat(camMatrix);

            float cardScale = 0.7f + 0.3f * entranceOvershoot;
            canvas.scale(cardScale, cardScale, cardRect.centerX(), cardRect.centerY());
            canvas.saveLayerAlpha(0, 0, DESIGN_W, DESIGN_H, (int) (255 * clampf(entrance * 1.6f, 0f, 1f)));

            drawRound(canvas, cardRect, 46f, pCardFill);
            drawRoundStroke(canvas, cardRect, 46f, pCardBorder);
            RectF innerGlowRect = new RectF(cardRect);
            innerGlowRect.inset(6f, 6f);
            drawRoundStroke(canvas, innerGlowRect, 42f, pCardInnerGlow);

            // melting snow cap + icicles over the top edge (reference-image look)
            drawSnowCapTop(canvas);
            // crescent moon + twinkling stars in the "night sky" area
            drawMoonAndStars(canvas, elapsed);

            // moving diagonal sheen across the card
            canvas.save();
            canvas.clipRect(cardRect);
            float sheenPos = (elapsed % 3200L) / 3200f;
            float sheenX = cardRect.left - 260 + sheenPos * (cardRect.width() + 520);
            sheenMatrix.reset();
            sheenMatrix.setRotate(20f, sheenX, cardRect.centerY());
            sheenMatrix.postTranslate(sheenX, 0);
            sheenShader.setLocalMatrix(sheenMatrix);
            canvas.drawRect(cardRect, pSheen);
            canvas.restore();

            // decorative stars/snowflake glyphs
            drawDecor(canvas, elapsed);

            // ---- logo ----
            drawLogo(canvas, elapsed, entranceOvershoot);

            // ---- title / subtitle ----
            float titleAlpha = clampf((entrance - 0.15f) / 0.4f, 0f, 1f);
            float titleY = 420f + (1f - titleAlpha) * 20f;
            pTitle.setAlpha((int) (255 * titleAlpha));
            if (!TextUtils.isEmpty(APP_NAME)) {
                float titleFit = fitScale(pTitle, APP_NAME, cardRect.width() - 80);
                canvas.save();
                canvas.scale(titleFit, titleFit, cardRect.centerX(), titleY);
                canvas.drawText(APP_NAME, cardRect.centerX(), titleY, pTitle);
                canvas.restore();

                canvas.save();
                canvas.clipRect(cardRect.left + 40, titleY - 50, cardRect.right - 40, titleY + 14);
                canvas.scale(titleFit, titleFit, cardRect.centerX(), titleY);
                float shineX = cardRect.left - 180 + ((elapsed % 2600L) / 2600f) * (cardRect.width() + 360);
                titleShineMatrix.reset();
                titleShineMatrix.postTranslate(shineX, 0);
                titleShineShader.setLocalMatrix(titleShineMatrix);
                pTitleShine.setAlpha((int) (255 * titleAlpha));
                canvas.drawText(APP_NAME, cardRect.centerX(), titleY, pTitleShine);
                canvas.restore();
            }
            if (!TextUtils.isEmpty(SUBTITLE)) {
                pSubtitle.setAlpha((int) (255 * titleAlpha));
                canvas.drawText(SUBTITLE, cardRect.centerX(), 462f, pSubtitle);
            }

            // ---- feature lines (staggered pop-in) ----
            drawFeatures(canvas, entrance);

            // ---- penguin character, standing beside the feature list ----
            float penguinEntrance = clampf((entrance - 0.3f) / 0.4f, 0f, 1f);
            drawPenguin(canvas, elapsed, new OvershootInterpolator(2f).getInterpolation(penguinEntrance));

            // ---- button (with its own little snow cap on top) ----
            drawButton(canvas, elapsed, entrance);
            float capAlpha = clampf((entrance - 0.65f) / 0.3f, 0f, 1f);
            if (capAlpha > 0f) {
                canvas.saveLayerAlpha(buttonRect.left - 40, buttonRect.top - 60,
                        buttonRect.right + 40, buttonRect.top + 10, (int) (255 * capAlpha));
                drawSnowCapOverButton(canvas);
                canvas.restore();
            }

            // ---- credit ----
            float creditAlpha = clampf((entrance - 0.5f) / 0.4f, 0f, 1f);
            if (!TextUtils.isEmpty(CREDIT_TEXT)) {
                pCredit.setAlpha((int) (255 * creditAlpha));
                canvas.drawText(CREDIT_TEXT, cardRect.centerX(), 1015f, pCredit);
            }

            // ---- touch sparkle particles drawn on top, clipped to card ----
            canvas.save();
            canvas.clipRect(cardRect);
            drawSnow(canvas, now);
            canvas.restore();

            canvas.restore(); // saveLayerAlpha
            canvas.restore(); // camera matrix
        }

        private void drawDecor(Canvas canvas, long elapsed) {
            canvas.save();
            canvas.translate(720, 190);
            float tw2 = (float) (0.6f + 0.4f * Math.sin(elapsed / 650.0 + 1.4));
            canvas.scale(tw2, tw2);
            canvas.drawText("\u2744", 0, 0, pLogoIcon); // snowflake glyph
            canvas.restore();
        }

        /** Crescent moon + a handful of twinkling stars, like the top of the reference art. */
        private void drawMoonAndStars(Canvas canvas, long elapsed) {
            canvas.save();
            canvas.drawPath(moonPath, pMoon);
            canvas.restore();

            for (int i = 0; i < starPositions.length; i++) {
                float sx = starPositions[i][0];
                float sy = starPositions[i][1];
                float baseSize = starPositions[i][2];
                float twinkle = (float) (0.55f + 0.45f * Math.sin(elapsed / 420.0 + i * 1.7));

                canvas.save();
                canvas.translate(sx, sy);
                canvas.scale(baseSize / 14f * twinkle, baseSize / 14f * twinkle);
                pStar.setAlpha((int) (180 + 70 * twinkle));
                canvas.drawPath(starPath, pStar);
                canvas.restore();
            }
        }

        /** The scalloped "melting snow" cap drawn over the card's top edge. */
        private void drawSnowCapTop(Canvas canvas) {
            canvas.drawPath(snowCapTopPath, pSnowCap);
            canvas.drawPath(icicleTopPath, pIcicle);
        }

        /** Matching little snow cap sitting on top of the join button. */
        private void drawSnowCapOverButton(Canvas canvas) {
            canvas.drawPath(snowCapButtonPath, pSnowCap);
        }

        /**
         * Cute chibi penguin in a purple beanie + scarf, matching the
         * reference image's character. Pure Canvas/Path, no image assets.
         */
        private void drawPenguin(Canvas canvas, long elapsed, float entranceOvershoot) {
            float sway = (float) Math.sin(elapsed / 1400.0) * 3f;
            float bob = (float) Math.sin(elapsed / 1100.0) * 5f;

            canvas.save();
            canvas.translate(penguinCx + sway, penguinCy + bob);
            canvas.scale(entranceOvershoot, entranceOvershoot, 0, 60);

            // wings
            canvas.save();
            canvas.rotate(-18f + sway);
            canvas.drawOval(-96, 10, -58, 90, pPenguinWing);
            canvas.restore();
            canvas.save();
            canvas.rotate(18f - sway);
            canvas.drawOval(58, 10, 96, 90, pPenguinWing);
            canvas.restore();

            // feet
            canvas.drawOval(-34, 118, -6, 136, pPenguinFoot);
            canvas.drawOval(6, 118, 34, 136, pPenguinFoot);

            // body + belly
            canvas.drawOval(-66, -10, 66, 130, pPenguinBody);
            canvas.drawOval(-42, 28, 42, 122, pPenguinBelly);

            // scarf
            RectF scarf = new RectF(-54, -4, 54, 34);
            canvas.drawRoundRect(scarf, 18f, 18f, pPenguinScarf);
            canvas.drawRect(-54, 8, 54, 16, pPenguinScarfStripe);
            // scarf tail
            canvas.save();
            canvas.rotate(14f);
            canvas.drawRoundRect(new RectF(30, 10, 54, 70), 10f, 10f, pPenguinScarf);
            canvas.restore();

            // head
            canvas.drawCircle(0, -48, 50, pPenguinBody);
            // face (lighter front patch, like the white/light face in the art)
            canvas.drawOval(-34, -76, 34, -14, pPenguinBelly);

            // cheeks
            canvas.drawCircle(-24, -40, 9, pPenguinCheek);
            canvas.drawCircle(24, -40, 9, pPenguinCheek);

            // closed, happy eyes (simple curved arcs)
            canvas.drawArc(new RectF(-26, -62, -8, -46), 10, 160, false, pPenguinEye);
            canvas.drawArc(new RectF(8, -62, 26, -46), 10, 160, false, pPenguinEye);

            // beak
            canvas.drawPath(penguinBeakPath, pPenguinBeak);

            // beanie hat
            canvas.drawPath(penguinHatPath, pPenguinHat);
            canvas.drawRoundRect(new RectF(-44, -78, 44, -64), 8f, 8f, pPenguinHat);
            canvas.drawCircle(0, -148, 11, pPenguinHatPom);

            canvas.restore();
        }

        private void drawLogo(Canvas canvas, long elapsed, float entranceOvershoot) {
            float logoFloat = (float) Math.sin(elapsed / 1100.0) * 4f;
            float logoDepth = tiltY * 1.8f;

            canvas.save();
            canvas.translate(logoDepth, logoFloat - tiltX * 1.4f);
            canvas.scale(entranceOvershoot, entranceOvershoot, logoCx, logoCy);

            canvas.drawCircle(logoCx, logoCy, logoR * 1.5f, pLogoGlow);
            canvas.drawCircle(logoCx, logoCy, logoR, pLogoFill);

            canvas.save();
            canvas.rotate((elapsed / 18f) % 360f, logoCx, logoCy);
            RectF ringRect = new RectF(logoCx - logoR - 6, logoCy - logoR - 6, logoCx + logoR + 6, logoCy + logoR + 6);
            canvas.drawOval(ringRect, pLogoRing);
            canvas.restore();

            float blink = (float) (0.5f + 0.5f * Math.sin(elapsed / 2600.0));
            pLogoIcon.setAlpha((int) (200 + 55 * blink));
            canvas.drawText("\uD83D\uDE80", logoCx, logoCy + 26, pLogoIcon); // rocket emoji icon

            canvas.restore();
        }

        // one glyph per feature slot, matching the reference image's icon row
        private static final String[] FEATURE_ICONS = {"\u2744", "\u2708", "\u25C6", "\u221E"};

        private void drawFeatures(Canvas canvas, float entrance) {
            String[] features = new String[]{FEATURE_1, FEATURE_2, FEATURE_3, FEATURE_4};
            float y = 560f;
            int shown = 0;
            for (int i = 0; i < features.length; i++) {
                if (TextUtils.isEmpty(features[i])) continue;

                float lineStart = 0.35f + shown * 0.08f;
                float lineT = clampf((entrance - lineStart) / 0.3f, 0f, 1f);
                float slide = (1f - lineT) * 40f;
                int alpha = (int) (255 * lineT);

                canvas.save();
                canvas.translate(slide, 0);
                pFeatureIcon.setAlpha(alpha);
                pFeatureText.setAlpha(alpha);
                canvas.drawText(FEATURE_ICONS[i % FEATURE_ICONS.length], 140f, y, pFeatureIcon);

                float lineFit = fitScale(pFeatureText, features[i], cardRect.width() - 340);
                canvas.save();
                canvas.scale(lineFit, lineFit, 200f, y);
                canvas.drawText(features[i], 200f, y, pFeatureText);
                canvas.restore();

                canvas.restore();

                y += 68f;
                shown++;
            }
        }

        private void drawButton(Canvas canvas, long elapsed, float entrance) {
            buttonPressAnim += ((buttonPressed ? 1f : 0f) - buttonPressAnim) * 0.35f;

            float btnAlpha = clampf((entrance - 0.65f) / 0.3f, 0f, 1f);
            if (btnAlpha <= 0f) return;

            canvas.save();
            float bScale = 1f - buttonPressAnim * 0.06f;
            canvas.scale(bScale, bScale, buttonRect.centerX(), buttonRect.centerY());
            canvas.translate(0, buttonPressAnim * 6f);

            canvas.saveLayerAlpha(buttonRect.left - 40, buttonRect.top - 40,
                    buttonRect.right + 40, buttonRect.bottom + 40, (int) (255 * btnAlpha));

            RectF glowRect = new RectF(buttonRect);
            glowRect.inset(-14f, -14f);
            drawRound(canvas, glowRect, 40f, pButtonGlow);

            drawRound(canvas, buttonRect, 32f, pButtonFill);

            // glossy top highlight
            Paint glossPaint = pButtonText; // reuse alpha-safe paint settings below instead
            RectF glossRect = new RectF(buttonRect.left + 10, buttonRect.top + 6,
                    buttonRect.right - 10, buttonRect.top + buttonRect.height() * 0.45f);
            canvas.save();
            canvas.clipRect(glossRect);
            canvas.drawColor(Color.argb(30, 255, 255, 255));
            canvas.restore();

            // moving light sweep
            canvas.save();
            canvas.clipRect(buttonRect);
            float sweepX = buttonRect.left - 160 + ((elapsed % 2200L) / 2200f) * (buttonRect.width() + 320);
            buttonSheenMatrix.reset();
            buttonSheenMatrix.postTranslate(sweepX, 0);
            buttonSheenShader.setLocalMatrix(buttonSheenMatrix);
            canvas.drawRect(buttonRect, pButtonSheen);
            canvas.restore();

            canvas.drawText(BUTTON_TEXT == null ? "" : BUTTON_TEXT,
                    buttonRect.centerX(), buttonRect.centerY() + 12f, pButtonText);

            canvas.restore(); // saveLayerAlpha
            canvas.restore();
        }

        private void updateSnow(long now) {
            for (int i = 0; i < POOL_SIZE; i++) {
                Snow s = pool[i];
                if (!s.active) continue;
                long age = now - s.bornAt;
                if (age >= s.life) {
                    s.active = false;
                    continue;
                }
                float dt = 1f / 60f;
                s.x += s.vx * dt;
                s.y += s.vy * dt;
                s.vy += 160f * dt; // gentle gravity so it settles like falling snow
                s.rotation += s.rotSpeed * dt;
            }
        }

        private void drawSnow(Canvas canvas, long now) {
            for (int i = 0; i < POOL_SIZE; i++) {
                Snow s = pool[i];
                if (!s.active) continue;
                long age = now - s.bornAt;
                float t = clampf(age / (float) s.life, 0f, 1f);
                int alpha = (int) (255 * (1f - t));
                pSnow.setColor(Color.argb(alpha, s.colorR, s.colorG, s.colorB));

                canvas.save();
                canvas.translate(s.x, s.y);
                canvas.rotate(s.rotation);
                float sc = s.size / 14f * (1f - t * 0.3f);
                canvas.scale(sc, sc);
                canvas.drawPath(starPath, pSnow);
                canvas.restore();
            }
        }

        // ---------------------------------------------------------------
        //  small drawing helpers
        // ---------------------------------------------------------------
        private void drawRound(Canvas canvas, RectF r, float radius, Paint p) {
            canvas.drawRoundRect(r, radius, radius, p);
        }

        private void drawRoundStroke(Canvas canvas, RectF r, float radius, Paint p) {
            canvas.drawRoundRect(r, radius, radius, p);
        }

        private static float clampf(float v, float min, float max) {
            return v < min ? min : (v > max ? max : v);
        }

        /**
         * Returns a <=1 scale factor (never below 0.5) so the given text,
         * drawn with this paint's current size, fits inside maxWidth. The
         * paint's text size itself is never mutated - callers apply the
         * scale with canvas.save()/scale()/restore() around drawText, which
         * keeps each text element independent (no shared-Paint side effects
         * between, say, two different feature lines).
         */
        private float fitScale(Paint paint, String text, float maxWidth) {
            if (TextUtils.isEmpty(text)) return 1f;
            float w = paint.measureText(text);
            if (w <= maxWidth) return 1f;
            return Math.max(maxWidth / w, 0.5f);
        }
    }
}
