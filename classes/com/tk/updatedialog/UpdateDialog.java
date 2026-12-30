package com.tk.updatedialog;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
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
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateDialog {

    // রিমোট JSON কন্ট্রোল লিংক (Pastebin raw / GitHub raw / Firebase)
    static final String CONTROL_URL = "https://pastebin.com/raw/আপনার_আইডি";

    // ডিফল্ট ব্র্যান্ড / ফুটার
    static final String DEFAULT_FOOTER = "TK OFFICIAL";

    // ডাবল ডায়ালগ আটকাতে বর্তমান রেফারেন্স
    private static WeakReference<Dialog> currentDialogRef = new WeakReference<Dialog>(null);

    public static void show(final Activity act) {
        if (act == null) return;
        try {
            if (isActivityDead(act)) return;

            new Thread(new Runnable() {
                @Override
                public void run() {
                    final UpdateConfig cfg = fetchConfig(CONTROL_URL);
                    if (cfg == null || !cfg.enabled) return;

                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isActivityDead(act)) return;
                            showInternal(act, cfg);
                        }
                    });
                }
            }, "TkUpdateFetcher").start();
        } catch (Throwable ignored) {
            // মূল অ্যাপ যেন কখনো ক্র্যাশ না করে
        }
    }

    private static boolean isActivityDead(Activity act) {
        if (act == null || act.isFinishing()) return true;
        if (Build.VERSION.SDK_INT >= 17 && act.isDestroyed()) return true;
        return false;
    }

    private static UpdateConfig fetchConfig(String rawUrl) {
        HttpURLConnection conn = null;
        try {
            if (TextUtils.isEmpty(rawUrl)) return null;
            URL url = new URL(rawUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setUseCaches(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; TK-UpdateDialog)");
            conn.setRequestProperty("Accept", "application/json,text/plain,*/*");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;

            InputStream in = conn.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();

            String jsonStr = sb.toString();
            if (jsonStr.startsWith("\uFEFF")) {
                jsonStr = jsonStr.substring(1);
            }
            jsonStr = jsonStr.trim();
            if (TextUtils.isEmpty(jsonStr)) return null;

            JSONObject obj = new JSONObject(jsonStr);
            return UpdateConfig.fromJson(obj);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static void showInternal(final Activity act, final UpdateConfig cfg) {
        try {
            Dialog prev = currentDialogRef.get();
            if (prev != null && prev.isShowing()) {
                try {
                    prev.dismiss();
                } catch (Throwable ignored) {
                }
            }

            AppMeta meta = readAppMeta(act);

            final Dialog dialog = new Dialog(act);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);

            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                window.setDimAmount(0.60f);
            }

            // সাদা-গ্লাস কার্ড (উপরে টিল-পার্পল হেডার, নিচে সাদা ব্যাকগ্রাউন্ড)
            final WhiteGlassCard root = new WhiteGlassCard(act);
            root.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            LinearLayout content = new LinearLayout(act);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            int padH = dp(act, 22);
            int padTop = dp(act, 26);
            int padBot = dp(act, 20);
            content.setPadding(padH, padTop, padH, padBot);

            // উপরের গোল অ্যাপ লোগো (৫.২ সেকেন্ডের বাউন্স/দোল/ফেইড লুপ + সোনালি রিং)
            final AnimatedLogoView logoView = new AnimatedLogoView(act, meta.icon);
            int logoSize = dp(act, 96);
            LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(logoSize, logoSize);
            logoLp.bottomMargin = dp(act, 4);
            content.addView(logoView, logoLp);

            // MOD APK / NEW সোনালি ব্যাজ
            TextView badgeTv = new TextView(act);
            badgeTv.setText(cfg.latestLabel);
            badgeTv.setTextColor(Color.parseColor("#3E2700"));
            badgeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            badgeTv.setTypeface(Typeface.DEFAULT_BOLD);
            badgeTv.setPadding(dp(act, 14), dp(act, 3), dp(act, 14), dp(act, 3));
            badgeTv.setBackground(makeGradientPill(
                    Color.parseColor("#FFE082"),
                    Color.parseColor("#FFCA28"),
                    Color.parseColor("#FFFFFF"),
                    dp(act, 999),
                    dp(act, 1.2f)
            ));
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLp.bottomMargin = dp(act, 14);
            content.addView(badgeTv, badgeLp);

            // শিরোনাম (সাদা/হালকা ছায়াসহ বড় অক্ষর)
            TextView titleTv = new TextView(act);
            titleTv.setText(cfg.title);
            titleTv.setTextColor(Color.WHITE);
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
            titleTv.setTypeface(Typeface.DEFAULT_BOLD);
            titleTv.setGravity(Gravity.CENTER);
            titleTv.setShadowLayer(dp(act, 4), 0, dp(act, 1.5f), Color.parseColor("#55304055"));
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleLp.bottomMargin = dp(act, 4);
            content.addView(titleTv, titleLp);

            // ভার্সন টেক্সট (v6.2.0 / CURRENT v1.0)
            LinearLayout pillsRow = new LinearLayout(act);
            pillsRow.setOrientation(LinearLayout.HORIZONTAL);
            pillsRow.setGravity(Gravity.CENTER);

            TextView verTv = new TextView(act);
            String verText;
            if (!TextUtils.isEmpty(cfg.latestVersion)) {
                verText = "v" + cfg.latestVersion;
            } else {
                verText = cfg.currentLabel + " v" + meta.versionName;
            }
            verTv.setText(verText);
            verTv.setTextColor(Color.parseColor("#1E293B"));
            verTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            verTv.setTypeface(Typeface.DEFAULT_BOLD);
            pillsRow.addView(verTv);

            LinearLayout.LayoutParams pillsLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pillsLp.bottomMargin = dp(act, 14);
            content.addView(pillsRow, pillsLp);

            // স্ক্রলযোগ্য মেসেজ বক্স (গাঢ় লেখা, সাদা ব্যাকগ্রাউন্ডে পরিষ্কার)
            ScrollView scrollView = new ScrollView(act) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    int maxH = dp(getContext(), 150);
                    int cappedSpec = MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST);
                    super.onMeasure(widthMeasureSpec, cappedSpec);
                }
            };
            scrollView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            scrollView.setVerticalScrollBarEnabled(false);

            TextView msgTv = new TextView(act);
            msgTv.setText(cfg.message);
            msgTv.setTextColor(Color.parseColor("#1E293B"));
            msgTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            msgTv.setLineSpacing(dp(act, 6), 1.15f);
            msgTv.setGravity(Gravity.LEFT);
            msgTv.setPadding(dp(act, 8), dp(act, 2), dp(act, 8), dp(act, 4));
            scrollView.addView(msgTv);

            LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            scrollLp.bottomMargin = dp(act, 18);
            content.addView(scrollView, scrollLp);

            // ছবির মতো সায়ান -> নীল গ্রেডিয়েন্ট পিল বাটন + সাদা চকচকে ফিতা + ডাউনলোড আইকন
            CyanBlueUpdateButton updateBtn = new CyanBlueUpdateButton(act, cfg.buttonText);
            updateBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openUpdateUrl(act, cfg.updateUrl);
                }
            });
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 52));
            btnLp.bottomMargin = dp(act, 10);
            content.addView(updateBtn, btnLp);

            // ফুটার
            TextView footerTv = new TextView(act);
            footerTv.setText(meta.appName + " • " + cfg.footer);
            footerTv.setTextColor(Color.parseColor("#64748B"));
            footerTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            footerTv.setGravity(Gravity.CENTER);
            content.addView(footerTv);

            root.addView(content);

            FrameLayout outer = new FrameLayout(act);
            int marginH = dp(act, 22);
            FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.leftMargin = marginH;
            cardLp.rightMargin = marginH;
            cardLp.gravity = Gravity.CENTER;
            outer.addView(root, cardLp);

            dialog.setContentView(outer);

            if (window != null) {
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }

            currentDialogRef = new WeakReference<Dialog>(dialog);
            dialog.show();

            root.setScaleX(0.75f);
            root.setScaleY(0.75f);
            root.setAlpha(0f);
            root.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(420)
                    .setInterpolator(new OvershootInterpolator(1.12f))
                    .start();
        } catch (Throwable ignored) {
        }
    }

    private static void openUpdateUrl(Activity act, String url) {
        if (TextUtils.isEmpty(url)) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    private static Drawable makeGradientPill(final int startColor, final int endColor,
                                             final int strokeColor, final float radius, final float strokeW) {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setColor(strokeColor);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(strokeW);

        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                RectF rect = new RectF(getBounds());
                rect.inset(strokeW / 2f, strokeW / 2f);
                fill.setShader(new LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        startColor, endColor, Shader.TileMode.CLAMP
                ));
                canvas.drawRoundRect(rect, radius, radius, fill);
                canvas.drawRoundRect(rect, radius, radius, stroke);
            }

            @Override
            public void setAlpha(int alpha) {
                fill.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(android.graphics.ColorFilter colorFilter) {
                fill.setColorFilter(colorFilter);
            }

            @Override
            public int getOpacity() {
                return android.graphics.PixelFormat.TRANSLUCENT;
            }
        };
    }

    private static AppMeta readAppMeta(Context ctx) {
        AppMeta meta = new AppMeta();
        meta.appName = ctx.getPackageName();
        meta.versionName = "1.0";
        try {
            PackageManager pm = ctx.getPackageManager();
            ApplicationInfo appInfo = pm.getApplicationInfo(ctx.getPackageName(), 0);
            CharSequence label = pm.getApplicationLabel(appInfo);
            if (!TextUtils.isEmpty(label)) {
                meta.appName = label.toString();
            }
            meta.icon = pm.getApplicationIcon(appInfo);

            PackageInfo pi = pm.getPackageInfo(ctx.getPackageName(), 0);
            if (pi != null && !TextUtils.isEmpty(pi.versionName)) {
                meta.versionName = pi.versionName;
            }
        } catch (Throwable ignored) {
        }
        return meta;
    }

    private static int dp(Context ctx, float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    private static final class AppMeta {
        String appName;
        String versionName;
        Drawable icon;
    }

    private static final class UpdateConfig {
        boolean enabled;
        String title;
        String message;
        String buttonText;
        String updateUrl;
        String latestVersion;
        String currentLabel;
        String latestLabel;
        String footer;

        static UpdateConfig fromJson(JSONObject obj) {
            UpdateConfig c = new UpdateConfig();
            Object rawEnabled = obj.opt("enabled");
            if (rawEnabled instanceof Boolean) {
                c.enabled = ((Boolean) rawEnabled).booleanValue();
            } else if (rawEnabled != null) {
                c.enabled = "true".equalsIgnoreCase(String.valueOf(rawEnabled).trim());
            }

            c.title = optString(obj, "title", "New Update Available");
            c.message = optString(obj, "message", "A new version is ready.\nPlease update to continue.");
            c.buttonText = optString(obj, "button_text", "UPDATE NOW");
            c.updateUrl = optString(obj, "update_url", "");
            c.latestVersion = optString(obj, "latest_version", "");
            c.currentLabel = optString(obj, "current_label", "CURRENT");
            c.latestLabel = optString(obj, "latest_label", "NEW");
            c.footer = optString(obj, "footer", DEFAULT_FOOTER);
            return c;
        }

        private static String optString(JSONObject obj, String key, String fallback) {
            if (obj == null || !obj.has(key) || obj.isNull(key)) return fallback;
            String v = obj.optString(key, fallback);
            if (v == null || "null".equalsIgnoreCase(v.trim())) return fallback;
            return v;
        }
    }

    /**
     * সাদা গ্লাস কার্ড ডিজাইন (ছবির মতো):
     * - উপরে টিল (#56BEB8) -> পার্পল (#8D7FD1) গ্রেডিয়েন্ট হেডার
     * - মাঝখান থেকে নিচে পুরোপুরি মসৃণ সাদা (#F8FAFC -> #FFFFFF)
     * - হালকা সায়ান-সাদা আউটার গ্লো ও ঘূর্ণায়মান সাদা বর্ডার
     */
    private static final class WhiteGlassCard extends FrameLayout {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF cardRect = new RectF();

        private float sweepAngle = 0f;
        private float glowPulse = 0.7f;
        private float wavePhase = 0f;

        private ValueAnimator sweepAnim;
        private ValueAnimator glowAnim;
        private ValueAnimator waveAnim;

        WhiteGlassCard(Context context) {
            super(context);
            setWillNotDraw(false);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(context, 1.8f));
            glowPaint.setStyle(Paint.Style.STROKE);

            wavePaint.setStyle(Paint.Style.STROKE);
            wavePaint.setStrokeWidth(dp(context, 2f));
            wavePaint.setStrokeCap(Paint.Cap.ROUND);
            wavePaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            startAnimations();
        }

        @Override
        protected void onDetachedFromWindow() {
            stopAnimations();
            super.onDetachedFromWindow();
        }

        private void startAnimations() {
            stopAnimations();

            sweepAnim = ValueAnimator.ofFloat(0f, 360f);
            sweepAnim.setDuration(4800L);
            sweepAnim.setRepeatCount(ValueAnimator.INFINITE);
            sweepAnim.setInterpolator(new LinearInterpolator());
            sweepAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    sweepAngle = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            sweepAnim.start();

            glowAnim = ValueAnimator.ofFloat(0.45f, 1.0f);
            glowAnim.setDuration(2600L);
            glowAnim.setRepeatMode(ValueAnimator.REVERSE);
            glowAnim.setRepeatCount(ValueAnimator.INFINITE);
            glowAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            glowAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    glowPulse = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            glowAnim.start();

            waveAnim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            waveAnim.setDuration(5000L);
            waveAnim.setRepeatCount(ValueAnimator.INFINITE);
            waveAnim.setInterpolator(new LinearInterpolator());
            waveAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    wavePhase = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            waveAnim.start();
        }

        private void stopAnimations() {
            if (sweepAnim != null) { sweepAnim.cancel(); sweepAnim = null; }
            if (glowAnim != null) { glowAnim.cancel(); glowAnim = null; }
            if (waveAnim != null) { waveAnim.cancel(); waveAnim = null; }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            float glowPad = dp(getContext(), 9);
            cardRect.set(glowPad, glowPad, w - glowPad, h - glowPad);
            float radius = dp(getContext(), 26);

            // হালকা সায়ান-সাদা আউটার গ্লো (BlurMaskFilter ছাড়া)
            for (int i = 3; i >= 1; i--) {
                float expand = i * dp(getContext(), 2.2f);
                int alpha = (int) (32f * glowPulse / i);
                glowPaint.setColor(Color.argb(alpha, 125, 225, 255));
                glowPaint.setStrokeWidth(expand * 1.3f);
                RectF gr = new RectF(
                        cardRect.left - expand * 0.45f,
                        cardRect.top - expand * 0.45f,
                        cardRect.right + expand * 0.45f,
                        cardRect.bottom + expand * 0.45f
                );
                canvas.drawRoundRect(gr, radius + expand * 0.35f, radius + expand * 0.35f, glowPaint);
            }

            // কার্ড ব্যাকগ্রাউন্ড ক্লিপ
            int saveBg = canvas.save();
            Path clipPath = new Path();
            clipPath.addRoundRect(cardRect, radius, radius, Path.Direction.CW);
            canvas.clipPath(clipPath);

            // নিচের মূল সাদা ব্যাকগ্রাউন্ড
            bgPaint.setShader(new LinearGradient(
                    0, cardRect.top, 0, cardRect.bottom,
                    new int[]{Color.parseColor("#EEF4F8"), Color.parseColor("#F8FAFC"), Color.parseColor("#FFFFFF")},
                    new float[]{0f, 0.48f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(cardRect, bgPaint);

            // উপরের টিল -> পার্পল রঙিন হেডার অংশ (নিচের দিকে স্মুথ ফেইড হয়ে সাদায় মিশে গেছে)
            float headerH = Math.min(cardRect.height() * 0.50f, dp(getContext(), 230));
            headerPaint.setShader(new LinearGradient(
                    cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH * 0.7f,
                    new int[]{
                            Color.parseColor("#61C7BE"),
                            Color.parseColor("#8FA9D9"),
                            Color.parseColor("#A58FD8")
                    },
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH, headerPaint);

            // হেডার থেকে সাদায় মসৃণ ফেইড ওভারলে
            Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fadePaint.setShader(new LinearGradient(
                    0, cardRect.top + headerH * 0.35f, 0, cardRect.top + headerH,
                    new int[]{Color.TRANSPARENT, Color.parseColor("#CCFFFFFF"), Color.parseColor("#F8FAFC")},
                    new float[]{0f, 0.65f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(cardRect.left, cardRect.top + headerH * 0.35f, cardRect.right, cardRect.top + headerH + 2, fadePaint);

            // হেডারের দুই পাশে হালকা পালস/ওয়েভ লাইন (ছবির মতো)
            wavePaint.setColor(Color.argb(120, 255, 255, 255));
            float midY = cardRect.top + dp(getContext(), 78);
            Path leftWave = new Path();
            for (int i = 0; i <= 40; i++) {
                float px = cardRect.left + (cardRect.width() * 0.28f) * (i / 40f);
                float py = midY + (float) Math.sin(i * 0.45f + wavePhase) * dp(getContext(), 8);
                if (i == 0) leftWave.moveTo(px, py);
                else leftWave.lineTo(px, py);
            }
            canvas.drawPath(leftWave, wavePaint);

            Path rightWave = new Path();
            for (int i = 0; i <= 40; i++) {
                float px = cardRect.right - (cardRect.width() * 0.28f) * (i / 40f);
                float py = midY + (float) Math.cos(i * 0.45f + wavePhase) * dp(getContext(), 8);
                if (i == 0) rightWave.moveTo(px, py);
                else rightWave.lineTo(px, py);
            }
            canvas.drawPath(rightWave, wavePaint);

            canvas.restoreToCount(saveBg);

            // ঘূর্ণায়মান সাদা-সায়ান বর্ডার
            SweepGradient sweep = new SweepGradient(
                    cardRect.centerX(), cardRect.centerY(),
                    new int[]{
                            Color.parseColor("#FFFFFF"),
                            Color.parseColor("#99FFFFFF"),
                            Color.parseColor("#7DD3FC"),
                            Color.parseColor("#99FFFFFF"),
                            Color.parseColor("#FFFFFF")
                    },
                    new float[]{0f, 0.25f, 0.5f, 0.75f, 1f}
            );
            Matrix m = new Matrix();
            m.postRotate(sweepAngle, cardRect.centerX(), cardRect.centerY());
            sweep.setLocalMatrix(m);
            borderPaint.setShader(sweep);
            canvas.drawRoundRect(cardRect, radius, radius, borderPaint);
        }
    }

    /**
     * অ্যাপের লোগো + সোনালি রিং + ৫.২ সেকেন্ডের বাউন্স/দোল/ফেইড লুপ
     */
    private static final class AnimatedLogoView extends View {
        private final Drawable icon;
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF iconRect = new RectF();

        private ValueAnimator loopAnim;
        private float dropOffset = 0f;
        private float swayAngle = 0f;
        private float alphaVal = 1f;

        AnimatedLogoView(Context context, Drawable icon) {
            super(context);
            this.icon = icon;
            setWillNotDraw(false);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(context, 3f));
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            startLoop();
        }

        @Override
        protected void onDetachedFromWindow() {
            stopLoop();
            super.onDetachedFromWindow();
        }

        private void startLoop() {
            stopLoop();
            final float dropDist = dp(getContext(), 28);
            final BounceInterpolator bounce = new BounceInterpolator();

            loopAnim = ValueAnimator.ofFloat(0f, 1f);
            loopAnim.setDuration(5200L);
            loopAnim.setRepeatCount(ValueAnimator.INFINITE);
            loopAnim.setInterpolator(new LinearInterpolator());
            loopAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    float t = ((Float) animation.getAnimatedValue()).floatValue();
                    if (t < 0.28f) {
                        float p = t / 0.28f;
                        dropOffset = -dropDist * (1f - bounce.getInterpolation(p));
                        swayAngle = 0f;
                        alphaVal = Math.min(1f, p * 2.2f);
                    } else if (t < 0.68f) {
                        float p = (t - 0.28f) / 0.40f;
                        dropOffset = 0f;
                        swayAngle = (float) Math.sin(p * Math.PI * 4) * 6f;
                        alphaVal = 1f;
                    } else if (t < 0.86f) {
                        float p = (t - 0.68f) / 0.18f;
                        dropOffset = -dropDist * p;
                        swayAngle = 0f;
                        alphaVal = 1f - p;
                    } else {
                        dropOffset = -dropDist;
                        swayAngle = 0f;
                        alphaVal = 0f;
                    }
                    invalidate();
                }
            });
            loopAnim.start();
        }

        private void stopLoop() {
            if (loopAnim != null) { loopAnim.cancel(); loopAnim = null; }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            float cx = w / 2f;
            float cy = h / 2f;
            float r = Math.min(w, h) * 0.38f;

            // পেছনে নরম সাদা-সোনালি গ্লো
            int glowAlpha = (int) (130 * alphaVal);
            glowPaint.setShader(new RadialGradient(
                    cx, cy + dropOffset, r * 1.45f,
                    new int[]{Color.argb(glowAlpha, 255, 238, 173), Color.argb(0, 255, 238, 173)},
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(cx, cy + dropOffset, r * 1.45f, glowPaint);

            // সোনালি বৃত্তাকার রিং
            ringPaint.setColor(Color.argb((int) (240 * alphaVal), 255, 213, 79));
            canvas.drawCircle(cx, cy + dropOffset, r + dp(getContext(), 3.5f), ringPaint);

            int save = canvas.save();
            canvas.translate(cx, cy + dropOffset);
            canvas.rotate(swayAngle);

            iconRect.set(-r, -r, r, r);
            Path path = new Path();
            path.addOval(iconRect, Path.Direction.CW);
            canvas.clipPath(path);

            if (icon != null) {
                icon.setBounds((int) iconRect.left, (int) iconRect.top, (int) iconRect.right, (int) iconRect.bottom);
                icon.setAlpha((int) (255 * alphaVal));
                icon.draw(canvas);
            } else {
                clipPaint.setColor(Color.argb((int) (255 * alphaVal), 34, 211, 238));
                canvas.drawOval(iconRect, clipPaint);
            }

            canvas.restoreToCount(save);
        }
    }

    /**
     * ছবির মতো সায়ান -> নীল পিল বাটন + সাদা চকচকে ফিতা + ডাউনলোড আইকন
     */
    private static final class CyanBlueUpdateButton extends View {
        private final String label;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        private float sheenPos = -0.3f;
        private float angle = 0f;
        private ValueAnimator sheenAnim;
        private ValueAnimator borderAnim;

        CyanBlueUpdateButton(Context context, String label) {
            super(context);
            this.label = label;
            setClickable(true);
            setFocusable(true);

            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(dp(context, 15.5f));
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextAlign(Paint.Align.LEFT);

            iconPaint.setColor(Color.WHITE);
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeWidth(dp(context, 2.2f));
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            iconPaint.setStrokeJoin(Paint.Join.ROUND);

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(context, 1.5f));
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            stopAnims();

            sheenAnim = ValueAnimator.ofFloat(-0.4f, 1.4f);
            sheenAnim.setDuration(2000L);
            sheenAnim.setRepeatCount(ValueAnimator.INFINITE);
            sheenAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            sheenAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    sheenPos = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            sheenAnim.start();

            borderAnim = ValueAnimator.ofFloat(0f, 360f);
            borderAnim.setDuration(3500L);
            borderAnim.setRepeatCount(ValueAnimator.INFINITE);
            borderAnim.setInterpolator(new LinearInterpolator());
            borderAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    angle = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            borderAnim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            stopAnims();
            super.onDetachedFromWindow();
        }

        private void stopAnims() {
            if (sheenAnim != null) { sheenAnim.cancel(); sheenAnim = null; }
            if (borderAnim != null) { borderAnim.cancel(); borderAnim = null; }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                animate().scaleX(0.96f).scaleY(0.96f).setDuration(110).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            rect.set(2f, 2f, w - 2f, h - 2f);
            float r = h / 2f;

            int save = canvas.save();
            Path clip = new Path();
            clip.addRoundRect(rect, r, r, Path.Direction.CW);
            canvas.clipPath(clip);

            // সায়ান (#26D0CE) -> রয়্যাল ব্লু (#4F6CF7) গ্রেডিয়েন্ট
            bgPaint.setShader(new LinearGradient(
                    0, 0, w, 0,
                    Color.parseColor("#26D0CE"),
                    Color.parseColor("#4F6CF7"),
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(rect, bgPaint);

            // সাদা চকচকে আলোর ফিতা
            float bandW = w * 0.28f;
            float startX = w * sheenPos;
            sheenPaint.setShader(new LinearGradient(
                    startX - bandW, 0, startX + bandW, h,
                    new int[]{Color.TRANSPARENT, Color.parseColor("#66FFFFFF"), Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawRect(rect, sheenPaint);

            // হালকা সাদা ঘূর্ণায়মান বর্ডার
            SweepGradient sweep = new SweepGradient(
                    w / 2f, h / 2f,
                    new int[]{Color.parseColor("#CCFFFFFF"), Color.parseColor("#22FFFFFF"),
                            Color.parseColor("#AA67E8F9"), Color.parseColor("#CCFFFFFF")},
                    null
            );
            Matrix m = new Matrix();
            m.postRotate(angle, w / 2f, h / 2f);
            sweep.setLocalMatrix(m);
            borderPaint.setShader(sweep);
            canvas.drawRoundRect(rect, r, r, borderPaint);

            // টেক্সট + ডানে ডাউনলোড আইকন (ছবির মতো)
            float textW = textPaint.measureText(label);
            float iconSize = dp(getContext(), 17);
            float gap = dp(getContext(), 10);
            float totalW = textW + gap + iconSize;
            float startContentX = (w - totalW) / 2f;
            float cy = h / 2f;

            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = cy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, startContentX, textY, textPaint);

            float ixStart = startContentX + textW + gap;
            float ix = ixStart + iconSize / 2f;
            canvas.drawLine(ix, cy - iconSize * 0.42f, ix, cy + iconSize * 0.24f, iconPaint);
            canvas.drawLine(ix - iconSize * 0.28f, cy + iconSize * 0.02f, ix, cy + iconSize * 0.26f, iconPaint);
            canvas.drawLine(ix + iconSize * 0.28f, cy + iconSize * 0.02f, ix, cy + iconSize * 0.26f, iconPaint);
            canvas.drawLine(ixStart, cy + iconSize * 0.42f, ixStart + iconSize, cy + iconSize * 0.42f, iconPaint);

            canvas.restoreToCount(save);
        }
    }
}
