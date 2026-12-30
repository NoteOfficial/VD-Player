package com.tk.updatedialog;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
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

public class TKCore {

    private static volatile String defaultUrl = "https://pastebin.com/raw/আপনার_আইডি";
    private static final String DEFAULT_FOOTER = "TK OFFICIAL";

    private static WeakReference<Dialog> currentDialogRef = new WeakReference<Dialog>(null);
    private static WeakReference<Activity> currentActivityRef = new WeakReference<Activity>(null);
    private static volatile boolean fetching = false;
    private static volatile long lastFetchTime = 0L;

    public static void setDefaultUrl(String url) {
        if (!TextUtils.isEmpty(url)) {
            defaultUrl = url.trim();
        }
    }

    public static String getDefaultUrl() {
        return defaultUrl;
    }

    public static void show(final Activity act) {
        show(act, defaultUrl);
    }

    public static void show(final Activity act, final String jsonUrl) {
        if (act == null) return;
        try {
            if (isActivityDead(act)) return;

            Dialog existing = currentDialogRef.get();
            Activity existingAct = currentActivityRef.get();
            if (existing != null && existing.isShowing() && existingAct == act) {
                return;
            }

            final String targetUrl = !TextUtils.isEmpty(jsonUrl) ? jsonUrl.trim() : defaultUrl;
            if (TextUtils.isEmpty(targetUrl)) return;

            long now = System.currentTimeMillis();
            if (fetching && (now - lastFetchTime < 10000L)) return;
            fetching = true;
            lastFetchTime = now;

            new Thread(new Runnable() {
                @Override
                public void run() {
                    final UpdateConfig cfg = fetchConfig(targetUrl);
                    fetching = false;
                    if (cfg == null || !cfg.enabled) return;

                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            if (isActivityDead(act)) return;
                            showInternal(act, cfg);
                        }
                    });
                }
            }, "TKCoreFetcher").start();
        } catch (Throwable ignored) {
            fetching = false;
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
            URL url = new URL(rawUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setUseCaches(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; TKCore-UpdateDialog)");
            conn.setRequestProperty("Accept", "application/json,text/plain,*/*");

            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_SEE_OTHER) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (!TextUtils.isEmpty(loc)) {
                    return fetchConfig(loc);
                }
                return null;
            }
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
            final boolean isDark = "dark".equalsIgnoreCase(cfg.theme) || "black".equalsIgnoreCase(cfg.theme);

            final Dialog dialog = new Dialog(act);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);

            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                window.setDimAmount(isDark ? 0.72f : 0.56f);
            }

            final DualThemeCard root = new DualThemeCard(act, isDark);
            root.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            LinearLayout content = new LinearLayout(act);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            int padH = dp(act, 22);
            int padTop = dp(act, 22);
            int padBot = dp(act, 20);
            content.setPadding(padH, padTop, padH, padBot);

            // লোগো + ৩D পড/স্টেজ (ছবির মতো)
            final AnimatedLogoView logoView = new AnimatedLogoView(act, meta.icon, isDark);
            int logoSize = dp(act, 108);
            LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(logoSize, logoSize);
            logoLp.bottomMargin = dp(act, 0);
            content.addView(logoView, logoLp);

            // সোনালি MOD APK / NEW ব্যাজ (৩D রিবন/পিল)
            TextView badgeTv = new TextView(act);
            badgeTv.setText(cfg.latestLabel);
            badgeTv.setTextColor(Color.parseColor("#3E2700"));
            badgeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            badgeTv.setTypeface(Typeface.DEFAULT_BOLD);
            badgeTv.setPadding(dp(act, 16), dp(act, 4), dp(act, 16), dp(act, 4));
            badgeTv.setBackground(makeGradientPill(
                    Color.parseColor("#FDE68A"),
                    Color.parseColor("#F59E0B"),
                    Color.parseColor("#FFFBEB"),
                    dp(act, 10),
                    dp(act, 1.4f)
            ));
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLp.topMargin = -dp(act, 4);
            badgeLp.bottomMargin = dp(act, 10);
            content.addView(badgeTv, badgeLp);

            // শিরোনাম — ছবির মতো বড়, বোল্ড, স্পষ্ট সাদা (উভয় থিমেই হেডারের ডার্ক/গ্লাস স্কেলের ওপর)
            TextView titleTv = new TextView(act);
            titleTv.setText(cfg.title);
            titleTv.setTextColor(Color.WHITE);
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f);
            titleTv.setTypeface(Typeface.DEFAULT_BOLD);
            titleTv.setGravity(Gravity.CENTER);
            titleTv.setShadowLayer(dp(act, 6), 0, dp(act, 2), Color.parseColor("#880F172A"));
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleLp.bottomMargin = dp(act, 2);
            content.addView(titleTv, titleLp);

            // ভার্সন টেক্সট (ছবির মতো v6.2.0)
            TextView verTv = new TextView(act);
            String verText = !TextUtils.isEmpty(cfg.latestVersion)
                    ? ("v" + cfg.latestVersion)
                    : (cfg.currentLabel + " v" + meta.versionName);
            verTv.setText(verText);
            verTv.setTextColor(isDark ? Color.parseColor("#CBD5E1") : Color.parseColor("#1E293B"));
            verTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            verTv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            verLp.bottomMargin = dp(act, 14);
            content.addView(verTv, verLp);

            // স্ক্রলযোগ্য মেসেজ বক্স (ছবির মতো বুলেট ও কালারড আইকন)
            ScrollView scrollView = new ScrollView(act) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    int maxH = dp(getContext(), 155);
                    int cappedSpec = MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST);
                    super.onMeasure(widthMeasureSpec, cappedSpec);
                }
            };
            scrollView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            scrollView.setVerticalScrollBarEnabled(false);

            LinearLayout msgList = new LinearLayout(act);
            msgList.setOrientation(LinearLayout.VERTICAL);
            msgList.setPadding(dp(act, 8), dp(act, 2), dp(act, 8), dp(act, 4));

            String[] lines = (cfg.message != null ? cfg.message : "").split("\n");
            int[] accentColors = new int[]{
                    Color.parseColor("#F59E0B"), // Star gold
                    Color.parseColor("#0EA5E9"), // Shield blue
                    Color.parseColor("#EAB308"), // Bolt yellow
                    Color.parseColor("#10B981")  // Gear emerald
            };
            for (int i = 0; i < lines.length; i++) {
                String raw = lines[i].trim();
                if (TextUtils.isEmpty(raw)) continue;
                String clean = raw.replaceFirst("^[•\\-*]+\\s*", "");

                LinearLayout row = new LinearLayout(act);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);

                BulletIconView bullet = new BulletIconView(act, i % 4, accentColors[i % accentColors.length], isDark);
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(act, 28), dp(act, 22));
                bLp.rightMargin = dp(act, 6);
                row.addView(bullet, bLp);

                TextView lineTv = new TextView(act);
                lineTv.setText(clean);
                lineTv.setTextColor(isDark ? Color.parseColor("#E2E8F0") : Color.parseColor("#0F172A"));
                lineTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                lineTv.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(lineTv);

                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i < lines.length - 1) rLp.bottomMargin = dp(act, 10);
                msgList.addView(row, rLp);
            }
            scrollView.addView(msgList);

            LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            scrollLp.bottomMargin = dp(act, 18);
            content.addView(scrollView, scrollLp);

            // আপডেট বাটন (ছবির মতো সায়ান -> রয়্যাল ব্লু + ৩D গ্লো + ডাউনলোড আইকন)
            CyanBlueUpdateButton updateBtn = new CyanBlueUpdateButton(act, cfg.buttonText, isDark);
            updateBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openUpdateUrl(act, cfg.updateUrl);
                }
            });
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 54));
            btnLp.bottomMargin = dp(act, 10);
            content.addView(updateBtn, btnLp);

            // ফুটার
            TextView footerTv = new TextView(act);
            footerTv.setText(meta.appName + " • " + cfg.footer);
            footerTv.setTextColor(isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#64748B"));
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
            currentActivityRef = new WeakReference<Activity>(act);
            dialog.show();

            root.setScaleX(0.76f);
            root.setScaleY(0.76f);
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

            @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
            @Override public void setColorFilter(android.graphics.ColorFilter cf) { fill.setColorFilter(cf); }
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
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

    private static Bitmap drawableToSquareBitmap(Drawable d, int size) {
        if (d == null || size <= 0) return null;
        try {
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            int iw = d.getIntrinsicWidth();
            int ih = d.getIntrinsicHeight();
            if (iw <= 0 || ih <= 0) {
                d.setBounds(0, 0, size, size);
            } else {
                float scale = Math.max((float) size / iw, (float) size / ih);
                int sw = Math.round(iw * scale);
                int sh = Math.round(ih * scale);
                int left = (size - sw) / 2;
                int top = (size - sh) / 2;
                d.setBounds(left, top, left + sw, top + sh);
            }
            d.draw(c);
            return bmp;
        } catch (Throwable ignored) {
            return null;
        }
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
        String theme;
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

            c.theme = optString(obj, "theme", "light");
            c.title = optString(obj, "title", "New Update Available");
            c.message = optString(obj, "message", "A new version is ready.\nPlease update to continue.");
            c.buttonText = optString(obj, "button_text", "UPDATE NOW");
            c.updateUrl = optString(obj, "update_url", "");
            c.latestVersion = optString(obj, "latest_version", "");
            c.currentLabel = optString(obj, "current_label", "CURRENT");
            c.latestLabel = optString(obj, "latest_label", "MOD APK");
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
     * ছবির মতো বুলেট + আইকন (Star, Shield, Bolt, Gear)
     */
    private static final class BulletIconView extends View {
        private final int type;
        private final int color;
        private final boolean isDark;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        BulletIconView(Context context, int type, int color, boolean isDark) {
            super(context);
            this.type = type;
            this.color = color;
            this.isDark = isDark;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float h = getHeight();
            float cy = h / 2f;

            // ছোট ডট
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569"));
            canvas.drawCircle(dp(getContext(), 4), cy, dp(getContext(), 2.2f), paint);

            float ix = dp(getContext(), 17);
            float r = dp(getContext(), 6.5f);
            paint.setColor(color);

            if (type == 0) {
                // Star
                Path p = new Path();
                for (int i = 0; i < 10; i++) {
                    double rad = (i % 2 == 0) ? r : r * 0.45f;
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float x = ix + (float) (Math.cos(ang) * rad);
                    float y = cy + (float) (Math.sin(ang) * rad);
                    if (i == 0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                p.close();
                canvas.drawPath(p, paint);
            } else if (type == 1) {
                // Shield
                Path p = new Path();
                p.moveTo(ix, cy - r);
                p.lineTo(ix + r * 0.9f, cy - r * 0.4f);
                p.lineTo(ix + r * 0.65f, cy + r * 0.65f);
                p.lineTo(ix, cy + r * 1.05f);
                p.lineTo(ix - r * 0.65f, cy + r * 0.65f);
                p.lineTo(ix - r * 0.9f, cy - r * 0.4f);
                p.close();
                canvas.drawPath(p, paint);
            } else if (type == 2) {
                // Bolt
                Path p = new Path();
                p.moveTo(ix + r * 0.25f, cy - r);
                p.lineTo(ix - r * 0.65f, cy + r * 0.08f);
                p.lineTo(ix, cy + r * 0.08f);
                p.lineTo(ix - r * 0.25f, cy + r);
                p.lineTo(ix + r * 0.65f, cy - r * 0.08f);
                p.lineTo(ix, cy - r * 0.08f);
                p.close();
                canvas.drawPath(p, paint);
            } else {
                // Gear
                canvas.drawCircle(ix, cy, r * 0.72f, paint);
                paint.setColor(isDark ? Color.parseColor("#0F1523") : Color.WHITE);
                canvas.drawCircle(ix, cy, r * 0.30f, paint);
            }
        }
    }

    /**
     * ডুয়াল থিম কার্ড (Light ও Dark — উভয় থিমেই ছবির মতো হেডার, ওয়েভ, গ্লাস/3D ডেপথ)
     */
    private static final class DualThemeCard extends FrameLayout {
        private final boolean isDark;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint depthPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF cardRect = new RectF();

        private float sweepAngle = 0f;
        private float glowPulse = 0.72f;
        private float wavePhase = 0f;

        private ValueAnimator sweepAnim;
        private ValueAnimator glowAnim;
        private ValueAnimator waveAnim;

        DualThemeCard(Context context, boolean isDark) {
            super(context);
            this.isDark = isDark;
            setWillNotDraw(false);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(context, isDark ? 2.6f : 2.0f));
            glowPaint.setStyle(Paint.Style.STROKE);
            depthPaint.setStyle(Paint.Style.STROKE);
            depthPaint.setStrokeWidth(dp(context, 1.2f));

            wavePaint.setStyle(Paint.Style.STROKE);
            wavePaint.setStrokeWidth(dp(context, 2.2f));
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
            sweepAnim.setDuration(isDark ? 3600L : 4800L);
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
            glowAnim.setDuration(2500L);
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

            float glowPad = dp(getContext(), 11);
            cardRect.set(glowPad, glowPad, w - glowPad, h - glowPad);
            float radius = dp(getContext(), 28);

            // আউটার গ্লো (ডার্কে সফট 3D RGB, লাইটে সায়ান-সাদা)
            if (isDark) {
                int[] rgbColors = new int[]{
                        Color.argb((int) (36 * glowPulse), 56, 189, 248),
                        Color.argb((int) (28 * glowPulse), 168, 85, 247),
                        Color.argb((int) (22 * glowPulse), 244, 114, 182)
                };
                for (int i = 3; i >= 1; i--) {
                    float expand = i * dp(getContext(), 2.6f);
                    glowPaint.setColor(rgbColors[i - 1]);
                    glowPaint.setStrokeWidth(expand * 1.4f);
                    RectF gr = new RectF(
                            cardRect.left - expand * 0.45f,
                            cardRect.top - expand * 0.45f,
                            cardRect.right + expand * 0.45f,
                            cardRect.bottom + expand * 0.45f
                    );
                    canvas.drawRoundRect(gr, radius + expand * 0.35f, radius + expand * 0.35f, glowPaint);
                }
            } else {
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
            }

            int saveBg = canvas.save();
            Path clipPath = new Path();
            clipPath.addRoundRect(cardRect, radius, radius, Path.Direction.CW);
            canvas.clipPath(clipPath);

            float headerH = Math.min(cardRect.height() * 0.47f, dp(getContext(), 215));

            if (isDark) {
                bgPaint.setShader(new LinearGradient(
                        0, cardRect.top, 0, cardRect.bottom,
                        new int[]{Color.parseColor("#182032"), Color.parseColor("#0F1523"), Color.parseColor("#0B0F19")},
                        new float[]{0f, 0.50f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect, bgPaint);

                headerPaint.setShader(new LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH,
                        new int[]{Color.parseColor("#0F766E"), Color.parseColor("#312E81"), Color.parseColor("#4C1D95")},
                        new float[]{0f, 0.55f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH, headerPaint);

                fadePaint.setShader(new LinearGradient(
                        0, cardRect.top + headerH * 0.55f, 0, cardRect.top + headerH,
                        new int[]{Color.TRANSPARENT, Color.parseColor("#0F1523")},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top + headerH * 0.55f, cardRect.right, cardRect.top + headerH + 2, fadePaint);

                wavePaint.setColor(Color.argb(125, 165, 243, 252));
            } else {
                // ছবির মতো টিল-পার্পল হেডার থেকে সাদা নিচের অংশ
                bgPaint.setShader(new LinearGradient(
                        0, cardRect.top, 0, cardRect.bottom,
                        new int[]{Color.parseColor("#E6F2F6"), Color.parseColor("#F5F8FC"), Color.parseColor("#FFFFFF")},
                        new float[]{0f, 0.52f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect, bgPaint);

                headerPaint.setShader(new LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH * 0.85f,
                        new int[]{
                                Color.parseColor("#5CC4BA"),
                                Color.parseColor("#8CA6DB"),
                                Color.parseColor("#A48BD9")
                        },
                        new float[]{0f, 0.52f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH, headerPaint);

                // শিরোনামের পেছনে হালকা ডার্ক-গ্লাস স্কেলের মতো শ্যাডো যাতে সাদা লেখা স্পষ্ট থাকে
                scrimPaint.setShader(new RadialGradient(
                        cardRect.centerX(), cardRect.top + headerH * 0.82f, cardRect.width() * 0.55f,
                        new int[]{Color.argb(72, 15, 23, 42), Color.TRANSPARENT},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top + headerH * 0.55f, cardRect.right, cardRect.top + headerH + 14, scrimPaint);

                fadePaint.setShader(new LinearGradient(
                        0, cardRect.top + headerH * 0.72f, 0, cardRect.top + headerH,
                        new int[]{Color.TRANSPARENT, Color.parseColor("#E6FFFFFF"), Color.parseColor("#FFFFFF")},
                        new float[]{0f, 0.65f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top + headerH * 0.72f, cardRect.right, cardRect.top + headerH + 2, fadePaint);

                wavePaint.setColor(Color.argb(145, 255, 255, 255));
            }

            // দুই পাশের ওয়েভ লাইন (ছবির মতো)
            float midY = cardRect.top + dp(getContext(), 74);
            Path leftWave = new Path();
            for (int i = 0; i <= 40; i++) {
                float px = cardRect.left + (cardRect.width() * 0.25f) * (i / 40f);
                float py = midY + (float) Math.sin(i * 0.45f + wavePhase) * dp(getContext(), 8);
                if (i == 0) leftWave.moveTo(px, py);
                else leftWave.lineTo(px, py);
            }
            canvas.drawPath(leftWave, wavePaint);

            Path rightWave = new Path();
            for (int i = 0; i <= 40; i++) {
                float px = cardRect.right - (cardRect.width() * 0.25f) * (i / 40f);
                float py = midY + (float) Math.cos(i * 0.45f + wavePhase) * dp(getContext(), 8);
                if (i == 0) rightWave.moveTo(px, py);
                else rightWave.lineTo(px, py);
            }
            canvas.drawPath(rightWave, wavePaint);

            canvas.restoreToCount(saveBg);

            // বর্ডার
            SweepGradient sweep;
            if (isDark) {
                sweep = new SweepGradient(
                        cardRect.centerX(), cardRect.centerY(),
                        new int[]{
                                Color.parseColor("#38BDF8"),
                                Color.parseColor("#818CF8"),
                                Color.parseColor("#C084FC"),
                                Color.parseColor("#F472B6"),
                                Color.parseColor("#34D399"),
                                Color.parseColor("#38BDF8")
                        },
                        new float[]{0f, 0.2f, 0.4f, 0.6f, 0.8f, 1f}
                );
            } else {
                sweep = new SweepGradient(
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
            }
            Matrix m = new Matrix();
            m.postRotate(sweepAngle, cardRect.centerX(), cardRect.centerY());
            sweep.setLocalMatrix(m);
            borderPaint.setShader(sweep);
            canvas.drawRoundRect(cardRect, radius, radius, borderPaint);

            if (isDark) {
                depthPaint.setColor(Color.argb(38, 255, 255, 255));
                RectF inner = new RectF(cardRect);
                inner.inset(dp(getContext(), 2), dp(getContext(), 2));
                canvas.drawRoundRect(inner, radius - dp(getContext(), 2), radius - dp(getContext(), 2), depthPaint);
            }
        }
    }

    /**
     * লোগো + ৩D পড/স্টেজ + সোনালি রিং + ৫.২ সেকেন্ডের বাউন্স/দোল/ফেইড লুপ
     */
    private static final class AnimatedLogoView extends View {
        private final Bitmap iconBmp;
        private final boolean isDark;
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint podPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF iconRect = new RectF();

        private ValueAnimator loopAnim;
        private float dropOffset = 0f;
        private float swayAngle = 0f;
        private float alphaVal = 1f;

        AnimatedLogoView(Context context, Drawable icon, boolean isDark) {
            super(context);
            this.isDark = isDark;
            this.iconBmp = drawableToSquareBitmap(icon, dp(context, 84));
            setWillNotDraw(false);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(context, 3.2f));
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
            final float dropDist = dp(getContext(), 20);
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
                        swayAngle = (float) Math.sin(p * Math.PI * 4) * 5.5f;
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
            float cy = h / 2f - dp(getContext(), 4);
            float r = Math.min(w, h) * 0.34f;

            // ৩D পড / স্টেজ (ছবির মতো)
            RectF podRect = new RectF(
                    cx - r * 1.35f, cy + r * 0.62f,
                    cx + r * 1.35f, cy + r * 1.25f
            );
            podPaint.setShader(new LinearGradient(
                    podRect.left, podRect.top, podRect.right, podRect.bottom,
                    new int[]{Color.parseColor("#FDE68A"), Color.parseColor("#D97706"), Color.parseColor("#92400E")},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawOval(podRect, podPaint);

            // গ্লো
            int glowAlpha = (int) ((isDark ? 115 : 140) * alphaVal);
            glowPaint.setShader(new RadialGradient(
                    cx, cy + dropOffset, r * 1.55f,
                    new int[]{
                            isDark ? Color.argb(glowAlpha, 129, 140, 248) : Color.argb(glowAlpha, 254, 240, 138),
                            Color.argb(0, 254, 240, 138)
                    },
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(cx, cy + dropOffset, r * 1.55f, glowPaint);

            // সোনালি রিং
            ringPaint.setColor(Color.argb((int) (245 * alphaVal), 251, 191, 36));
            canvas.drawCircle(cx, cy + dropOffset, r + dp(getContext(), 3.2f), ringPaint);

            int save = canvas.save();
            canvas.translate(cx, cy + dropOffset);
            canvas.rotate(swayAngle);

            iconRect.set(-r, -r, r, r);
            Path path = new Path();
            path.addOval(iconRect, Path.Direction.CW);
            canvas.clipPath(path);

            if (iconBmp != null) {
                bmpPaint.setAlpha((int) (255 * alphaVal));
                canvas.drawBitmap(iconBmp, null, iconRect, bmpPaint);
            } else {
                bmpPaint.setColor(Color.argb((int) (255 * alphaVal), 34, 211, 238));
                canvas.drawOval(iconRect, bmpPaint);
            }

            canvas.restoreToCount(save);
        }
    }

    private static final class CyanBlueUpdateButton extends View {
        private final String label;
        private final boolean isDark;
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

        CyanBlueUpdateButton(Context context, String label, boolean isDark) {
            super(context);
            this.label = label;
            this.isDark = isDark;
            setClickable(true);
            setFocusable(true);

            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(dp(context, 16f));
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextAlign(Paint.Align.LEFT);

            iconPaint.setColor(Color.WHITE);
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeWidth(dp(context, 2.3f));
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

            bgPaint.setShader(new LinearGradient(
                    0, 0, w, 0,
                    isDark ? Color.parseColor("#06B6D4") : Color.parseColor("#22D3EE"),
                    isDark ? Color.parseColor("#4F46E5") : Color.parseColor("#4F6CF7"),
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRect(rect, bgPaint);

            float bandW = w * 0.28f;
            float startX = w * sheenPos;
            sheenPaint.setShader(new LinearGradient(
                    startX - bandW, 0, startX + bandW, h,
                    new int[]{Color.TRANSPARENT, Color.parseColor("#66FFFFFF"), Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawRect(rect, sheenPaint);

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
