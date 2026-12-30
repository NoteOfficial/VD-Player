package com.tk.updatedialog;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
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
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class TKCore {

    // এখানে আপনার Base64 লোগো কোড বসান (খালি রাখলে অ্যাপের আসল লোগো ব্যবহার হবে)
    public static String interyourLogo = "এখানে আমার লোগোর কোড লেইখা দিমু";

    private static volatile String defaultUrl = "";
    private static final String DEFAULT_FOOTER = "TK OFFICIAL";
    private static final String ASSET_MRTK = "MrTK";

    private static WeakReference<Dialog> currentDialogRef = new WeakReference<Dialog>(null);
    private static WeakReference<Activity> currentActivityRef = new WeakReference<Activity>(null);
    private static volatile boolean fetching = false;
    private static volatile long lastFetchTime = 0L;

    public static void setDefaultUrl(String url) {
        if (url != null) {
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

            // 1) Offline assets/MrTK check
            final UpdateConfig offlineCfg = readOfflineMrTKConfig(act);
            if (offlineCfg != null && offlineCfg.enabled) {
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        if (isActivityDead(act)) return;
                        showInternal(act, offlineCfg);
                    }
                });
                return;
            }

            // 2) Online JSON hook (tk_src / mrtk_src)
            String candidate = !TextUtils.isEmpty(jsonUrl) ? jsonUrl.trim() : defaultUrl;
            if (TextUtils.isEmpty(candidate)) {
                candidate = TKGate.readMetaUrl(act, act.getPackageName());
                if (!TextUtils.isEmpty(candidate)) {
                    defaultUrl = candidate.trim();
                }
            }
            if (TextUtils.isEmpty(candidate)) return;

            final String targetUrl = candidate;
            long now = System.currentTimeMillis();
            if (fetching && (now - lastFetchTime < 8000L)) return;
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

    private static UpdateConfig readOfflineMrTKConfig(Context ctx) {
        String raw = readAssetText(ctx, ASSET_MRTK);
        if (TextUtils.isEmpty(raw)) {
            raw = readAssetText(ctx, "MrTK.txt");
        }
        if (TextUtils.isEmpty(raw)) return null;

        UpdateConfig cfg = new UpdateConfig();
        cfg.enabled = false;
        cfg.theme = "light";
        cfg.title = "New Update Available";
        cfg.latestLabel = "MOD APK";
        cfg.buttonText = "UPDATE NOW";
        cfg.footer = DEFAULT_FOOTER;
        cfg.showApkBadge = false;
        cfg.message = "• All Premium Features Unlocked\n• Safe, Secure & Anti-Ban\n• Ad-Free & Fast Performance\n• New Pro Tools Added";

        String dateStr = null;
        String[] lines = raw.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (TextUtils.isEmpty(line) || line.startsWith("#") || line.startsWith("//")) continue;

            int eq = line.indexOf('=');
            if (eq > 0) {
                String k = line.substring(0, eq).trim().toLowerCase(Locale.US);
                String v = line.substring(eq + 1).trim();
                if ("date".equals(k) || "due".equals(k) || "expiry".equals(k)) {
                    dateStr = v;
                } else if ("url".equals(k) || "update_url".equals(k) || "link".equals(k)) {
                    cfg.updateUrl = v;
                } else if ("version".equals(k) || "latest_version".equals(k)) {
                    cfg.latestVersion = v;
                } else if ("theme".equals(k)) {
                    cfg.theme = v;
                } else if ("title".equals(k)) {
                    cfg.title = v;
                } else if ("badge".equals(k) || "label".equals(k)) {
                    cfg.latestLabel = v;
                } else if ("button".equals(k) || "button_text".equals(k)) {
                    cfg.buttonText = v;
                } else if ("footer".equals(k)) {
                    cfg.footer = v;
                } else if ("message".equals(k) || "msg".equals(k)) {
                    cfg.message = v.replace("\\n", "\n");
                } else if ("show_apk_badge".equals(k)) {
                    cfg.showApkBadge = "true".equalsIgnoreCase(v) || "1".equals(v);
                }
            } else if (dateStr == null) {
                dateStr = line;
            }
        }

        if (TextUtils.isEmpty(dateStr)) return cfg;
        Date dueDate = parseFlexibleDate(dateStr);
        if (dueDate == null) return cfg;

        Calendar dueCal = Calendar.getInstance();
        dueCal.setTime(dueDate);
        dueCal.set(Calendar.HOUR_OF_DAY, 0);
        dueCal.set(Calendar.MINUTE, 0);
        dueCal.set(Calendar.SECOND, 0);
        dueCal.set(Calendar.MILLISECOND, 0);

        Calendar todayStart = Calendar.getInstance();
        todayStart.set(Calendar.HOUR_OF_DAY, 0);
        todayStart.set(Calendar.MINUTE, 0);
        todayStart.set(Calendar.SECOND, 0);
        todayStart.set(Calendar.MILLISECOND, 0);

        cfg.enabled = !todayStart.before(dueCal);
        return cfg;
    }

    private static Date parseFlexibleDate(String input) {
        String s = input.trim();
        s = s.replaceAll("(\\d{1,2}[/-]\\d{1,2}[/-])200(\\d{2})$", "$120$2");
        String[] patterns = new String[]{
                "dd/MM/yyyy", "d/M/yyyy",
                "dd-MM-yyyy", "d-M-yyyy",
                "yyyy-MM-dd", "yyyy/MM/dd"
        };
        for (int i = 0; i < patterns.length; i++) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(patterns[i], Locale.US);
                sdf.setLenient(false);
                return sdf.parse(s);
            } catch (ParseException ignored) {
            }
        }
        return null;
    }

    private static String readAssetText(Context ctx, String fileName) {
        InputStream in = null;
        try {
            AssetManager am = ctx.getAssets();
            in = am.open(fileName);
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            br.close();
            String out = sb.toString();
            if (out.startsWith("\uFEFF")) out = out.substring(1);
            return out.trim();
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Throwable ignored) {}
            }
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
            if (jsonStr.startsWith("\uFEFF")) jsonStr = jsonStr.substring(1);
            jsonStr = jsonStr.trim();
            if (TextUtils.isEmpty(jsonStr)) return null;

            JSONObject obj = new JSONObject(jsonStr);
            return UpdateConfig.fromJson(obj);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
    }

    private static Bitmap decodeBase64Logo(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        String s = raw.trim();
        if (s.equals("এখানে আমার লোগোর কোড লেইখা দিমু")) return null;
        try {
            int comma = s.indexOf(',');
            if (comma >= 0 && s.substring(0, comma).toLowerCase(Locale.US).contains("base64")) {
                s = s.substring(comma + 1).trim();
            }
            byte[] bytes = Base64.decode(s, Base64.DEFAULT);
            if (bytes == null || bytes.length == 0) return null;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void showInternal(final Activity act, final UpdateConfig cfg) {
        try {
            Dialog prev = currentDialogRef.get();
            if (prev != null && prev.isShowing()) {
                try { prev.dismiss(); } catch (Throwable ignored) {}
            }

            AppMeta meta = readAppMeta(act);
            final boolean isDark = "dark".equalsIgnoreCase(cfg.theme) || "black".equalsIgnoreCase(cfg.theme);

            Bitmap customBmp = decodeBase64Logo(
                    !TextUtils.isEmpty(cfg.customLogoBase64) ? cfg.customLogoBase64 : interyourLogo
            );

            final Dialog dialog = new Dialog(act);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCancelable(false);
            dialog.setCanceledOnTouchOutside(false);

            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                window.setDimAmount(isDark ? 0.74f : 0.54f);
            }

            final Soft3DDialogCard root = new Soft3DDialogCard(act, isDark);
            root.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            LinearLayout content = new LinearLayout(act);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            content.setPadding(dp(act, 18), dp(act, 18), dp(act, 18), dp(act, 18));

            // 1) Full-bleed crisp 3D Logo Stage + Layered Light/Gold Pedestal
            final Animated3DLogoStage logoStage = new Animated3DLogoStage(
                    act, customBmp, meta.icon, isDark, cfg.showApkBadge
            );
            LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(act, 210), dp(act, 162));
            content.addView(logoStage, logoLp);

            // 2) 3D Golden MOD APK Badge
            TextView badgeTv = new TextView(act);
            badgeTv.setText(cfg.latestLabel);
            badgeTv.setTextColor(Color.parseColor("#422006"));
            badgeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            badgeTv.setTypeface(Typeface.DEFAULT_BOLD);
            badgeTv.setPadding(dp(act, 20), dp(act, 5), dp(act, 20), dp(act, 5));
            badgeTv.setBackground(makeGradientPill(
                    Color.parseColor("#FEF08A"),
                    Color.parseColor("#F59E0B"),
                    Color.parseColor("#FFFBEB"),
                    dp(act, 11),
                    dp(act, 1.5f)
            ));
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLp.topMargin = -dp(act, 2);
            badgeLp.bottomMargin = dp(act, 10);
            content.addView(badgeTv, badgeLp);

            // 3) Title
            TextView titleTv = new TextView(act);
            titleTv.setText(cfg.title);
            titleTv.setTextColor(isDark ? Color.WHITE : Color.parseColor("#1E293B"));
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f);
            titleTv.setTypeface(Typeface.DEFAULT_BOLD);
            titleTv.setGravity(Gravity.CENTER);
            titleTv.setShadowLayer(dp(act, 6), 0, dp(act, 2),
                    isDark ? Color.parseColor("#AA000000") : Color.parseColor("#CCFFFFFF"));
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleLp.bottomMargin = dp(act, 2);
            content.addView(titleTv, titleLp);

            // 4) Version
            TextView verTv = new TextView(act);
            String verText = !TextUtils.isEmpty(cfg.latestVersion)
                    ? ("v" + cfg.latestVersion)
                    : (cfg.currentLabel + " v" + meta.versionName);
            verTv.setText(verText);
            verTv.setTextColor(isDark ? Color.parseColor("#CBD5E1") : Color.parseColor("#334155"));
            verTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            verTv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            verLp.bottomMargin = dp(act, 14);
            content.addView(verTv, verLp);

            // 5) Feature list with 3D icons
            ScrollView scrollView = new ScrollView(act) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    int maxH = dp(getContext(), 164);
                    int cappedSpec = MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST);
                    super.onMeasure(widthMeasureSpec, cappedSpec);
                }
            };
            scrollView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            scrollView.setVerticalScrollBarEnabled(false);

            LinearLayout msgList = new LinearLayout(act);
            msgList.setOrientation(LinearLayout.VERTICAL);
            msgList.setPadding(dp(act, 10), dp(act, 2), dp(act, 8), dp(act, 4));

            String[] lines = (cfg.message != null ? cfg.message : "").split("\n");
            int[] accentColors = new int[]{
                    Color.parseColor("#FACC15"),
                    Color.parseColor("#38BDF8"),
                    Color.parseColor("#F59E0B"),
                    Color.parseColor("#0EA5E9")
            };
            for (int i = 0; i < lines.length; i++) {
                String raw = lines[i].trim();
                if (TextUtils.isEmpty(raw)) continue;
                String clean = raw.replaceFirst("^[•\\-*]+\\s*", "");

                LinearLayout row = new LinearLayout(act);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);

                BulletIconView bullet = new BulletIconView(act, i % 4, accentColors[i % accentColors.length], isDark);
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(act, 30), dp(act, 24));
                bLp.rightMargin = dp(act, 6);
                row.addView(bullet, bLp);

                TextView lineTv = new TextView(act);
                lineTv.setText(clean);
                lineTv.setTextColor(isDark ? Color.parseColor("#F1F5F9") : Color.parseColor("#1E293B"));
                lineTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                lineTv.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(lineTv);

                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i < lines.length - 1) rLp.bottomMargin = dp(act, 11);
                msgList.addView(row, rLp);
            }
            scrollView.addView(msgList);

            LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            scrollLp.bottomMargin = dp(act, 18);
            content.addView(scrollView, scrollLp);

            // 6) Cyan -> Royal Blue 3D Pill Button
            CyanBlueUpdateButton updateBtn = new CyanBlueUpdateButton(act, cfg.buttonText, isDark);
            updateBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openUpdateUrl(act, cfg.updateUrl);
                }
            });
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 56));
            btnLp.bottomMargin = dp(act, 10);
            content.addView(updateBtn, btnLp);

            // 7) Footer
            TextView footerTv = new TextView(act);
            footerTv.setText(meta.appName + " • " + cfg.footer);
            footerTv.setTextColor(isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#64748B"));
            footerTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            footerTv.setGravity(Gravity.CENTER);
            content.addView(footerTv);

            root.addView(content);

            FrameLayout outer = new FrameLayout(act);
            int marginH = dp(act, 16);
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

            root.setScaleX(0.84f);
            root.setScaleY(0.84f);
            root.setAlpha(0f);
            root.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(400)
                    .setInterpolator(new OvershootInterpolator(1.06f))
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
            @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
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
        boolean showApkBadge;
        String theme;
        String title;
        String message;
        String buttonText;
        String updateUrl;
        String latestVersion;
        String currentLabel;
        String latestLabel;
        String footer;
        String customLogoBase64;

        static UpdateConfig fromJson(JSONObject obj) {
            UpdateConfig c = new UpdateConfig();
            Object rawEnabled = obj.opt("enabled");
            if (rawEnabled instanceof Boolean) {
                c.enabled = ((Boolean) rawEnabled).booleanValue();
            } else if (rawEnabled != null) {
                c.enabled = "true".equalsIgnoreCase(String.valueOf(rawEnabled).trim());
            }

            c.showApkBadge = obj.optBoolean("show_apk_badge", false);
            c.customLogoBase64 = optString(obj, "interyourLogo", "");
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

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(isDark ? Color.parseColor("#94A3B8") : Color.parseColor("#475569"));
            canvas.drawCircle(dp(getContext(), 4), cy, dp(getContext(), 2.3f), paint);

            float ix = dp(getContext(), 18);
            float r = dp(getContext(), 7.2f);
            paint.setColor(color);

            if (type == 0) {
                Path p = new Path();
                for (int i = 0; i < 10; i++) {
                    double rad = (i % 2 == 0) ? r : r * 0.46f;
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float x = ix + (float) (Math.cos(ang) * rad);
                    float y = cy + (float) (Math.sin(ang) * rad);
                    if (i == 0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                p.close();
                canvas.drawPath(p, paint);
            } else if (type == 1) {
                Path p = new Path();
                p.moveTo(ix, cy - r);
                p.lineTo(ix + r * 0.92f, cy - r * 0.42f);
                p.lineTo(ix + r * 0.66f, cy + r * 0.66f);
                p.lineTo(ix, cy + r * 1.06f);
                p.lineTo(ix - r * 0.66f, cy + r * 0.66f);
                p.lineTo(ix - r * 0.92f, cy - r * 0.42f);
                p.close();
                canvas.drawPath(p, paint);
            } else if (type == 2) {
                Path p = new Path();
                p.moveTo(ix + r * 0.25f, cy - r);
                p.lineTo(ix - r * 0.68f, cy + r * 0.08f);
                p.lineTo(ix, cy + r * 0.08f);
                p.lineTo(ix - r * 0.25f, cy + r);
                p.lineTo(ix + r * 0.68f, cy - r * 0.08f);
                p.lineTo(ix, cy - r * 0.08f);
                p.close();
                canvas.drawPath(p, paint);
            } else {
                canvas.drawCircle(ix, cy, r * 0.74f, paint);
                paint.setColor(isDark ? Color.parseColor("#0F172A") : Color.WHITE);
                canvas.drawCircle(ix, cy, r * 0.30f, paint);
            }
        }
    }

    /**
     * Soft 3D Dual-Theme Card matching reference layout, circuit lines, pixel clusters, 4 side icons & smooth aura
     */
    private static final class Soft3DDialogCard extends FrameLayout {
        private final boolean isDark;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint waveGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint techPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint softGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconCardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF cardRect = new RectF();

        private float sweepAngle = 0f;
        private float pulse = 0.78f;
        private float wavePhase = 0f;

        private ValueAnimator sweepAnim;
        private ValueAnimator pulseAnim;
        private ValueAnimator waveAnim;

        Soft3DDialogCard(Context context, boolean isDark) {
            super(context);
            this.isDark = isDark;
            setWillNotDraw(false);
            setLayerType(LAYER_TYPE_SOFTWARE, null);

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(context, isDark ? 2.1f : 1.5f));

            softGlowPaint.setStyle(Paint.Style.STROKE);
            softGlowPaint.setStrokeWidth(dp(context, 8f));
            softGlowPaint.setMaskFilter(new BlurMaskFilter(dp(context, 16f), BlurMaskFilter.Blur.NORMAL));

            wavePaint.setStyle(Paint.Style.STROKE);
            wavePaint.setStrokeWidth(dp(context, 2.3f));
            wavePaint.setStrokeCap(Paint.Cap.ROUND);
            wavePaint.setStrokeJoin(Paint.Join.ROUND);

            waveGlowPaint.setStyle(Paint.Style.STROKE);
            waveGlowPaint.setStrokeWidth(dp(context, 6f));
            waveGlowPaint.setStrokeCap(Paint.Cap.ROUND);
            waveGlowPaint.setMaskFilter(new BlurMaskFilter(dp(context, 7f), BlurMaskFilter.Blur.NORMAL));

            techPaint.setStyle(Paint.Style.STROKE);
            techPaint.setStrokeWidth(dp(context, 1.15f));
            techPaint.setStrokeCap(Paint.Cap.ROUND);

            iconStrokePaint.setStyle(Paint.Style.STROKE);
            iconStrokePaint.setStrokeWidth(dp(context, 1.85f));
            iconStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            iconStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            startAnims();
        }

        @Override
        protected void onDetachedFromWindow() {
            stopAnims();
            super.onDetachedFromWindow();
        }

        private void startAnims() {
            stopAnims();

            sweepAnim = ValueAnimator.ofFloat(0f, 360f);
            sweepAnim.setDuration(isDark ? 4200L : 6200L);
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

            pulseAnim = ValueAnimator.ofFloat(0.68f, 1.0f);
            pulseAnim.setDuration(2600L);
            pulseAnim.setRepeatMode(ValueAnimator.REVERSE);
            pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
            pulseAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            pulseAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    pulse = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            pulseAnim.start();

            waveAnim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            waveAnim.setDuration(3600L);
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

        private void stopAnims() {
            if (sweepAnim != null) { sweepAnim.cancel(); sweepAnim = null; }
            if (pulseAnim != null) { pulseAnim.cancel(); pulseAnim = null; }
            if (waveAnim != null) { waveAnim.cancel(); waveAnim = null; }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            float pad = dp(getContext(), 16);
            cardRect.set(pad, pad, w - pad, h - pad);
            float radius = dp(getContext(), 28);

            // Smooth blurred aura around card
            int glowAlpha = (int) ((isDark ? 95 : 75) * pulse);
            softGlowPaint.setColor(isDark
                    ? Color.argb(glowAlpha, 129, 140, 248)
                    : Color.argb(glowAlpha, 148, 210, 245));
            canvas.drawRoundRect(cardRect, radius, radius, softGlowPaint);

            int save = canvas.save();
            Path clip = new Path();
            clip.addRoundRect(cardRect, radius, radius, Path.Direction.CW);
            canvas.clipPath(clip);

            float headerH = Math.min(cardRect.height() * 0.50f, dp(getContext(), 252));

            if (isDark) {
                bgPaint.setShader(new LinearGradient(
                        0, cardRect.top, 0, cardRect.bottom,
                        new int[]{Color.parseColor("#131C31"), Color.parseColor("#0B1120"), Color.parseColor("#070B14")},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect, bgPaint);

                headerPaint.setShader(new LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH,
                        new int[]{Color.parseColor("#0F766E"), Color.parseColor("#312E81"), Color.parseColor("#5B21B6")},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH, headerPaint);

                fadePaint.setShader(new LinearGradient(
                        0, cardRect.top + headerH * 0.58f, 0, cardRect.top + headerH,
                        new int[]{Color.TRANSPARENT, Color.parseColor("#0B1120")},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top + headerH * 0.58f, cardRect.right, cardRect.top + headerH + 2, fadePaint);

                wavePaint.setColor(Color.argb(200, 165, 243, 252));
                waveGlowPaint.setColor(Color.argb(110, 56, 189, 248));
                techPaint.setColor(Color.argb(95, 148, 163, 184));
                dotPaint.setColor(Color.argb(120, 196, 181, 253));
            } else {
                bgPaint.setShader(new LinearGradient(
                        0, cardRect.top, 0, cardRect.bottom,
                        new int[]{Color.parseColor("#EAF5F8"), Color.parseColor("#F4F8FC"), Color.parseColor("#F8FAFC")},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect, bgPaint);

                headerPaint.setShader(new LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH * 0.88f,
                        new int[]{Color.parseColor("#6CC9BE"), Color.parseColor("#8CA6DB"), Color.parseColor("#A58BD9")},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH, headerPaint);

                fadePaint.setShader(new LinearGradient(
                        0, cardRect.top + headerH * 0.62f, 0, cardRect.top + headerH,
                        new int[]{Color.TRANSPARENT, Color.parseColor("#E6F4F8FC"), Color.parseColor("#F4F8FC")},
                        new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(cardRect.left, cardRect.top + headerH * 0.62f, cardRect.right, cardRect.top + headerH + 2, fadePaint);

                wavePaint.setColor(Color.argb(215, 255, 255, 255));
                waveGlowPaint.setColor(Color.argb(110, 186, 230, 253));
                techPaint.setColor(Color.argb(110, 255, 255, 255));
                dotPaint.setColor(Color.argb(135, 255, 255, 255));
            }

            // Left & Right Circuit Bus Lines + Pixel/Dot Matrix Clusters
            float lX = cardRect.left + dp(getContext(), 6);
            float rX = cardRect.right - dp(getContext(), 6);
            float midY = cardRect.top + dp(getContext(), 108);

            // Left circuit lines
            canvas.drawLine(lX, midY - dp(24), lX + dp(46), midY - dp(24), techPaint);
            canvas.drawLine(lX + dp(46), midY - dp(24), lX + dp(68), midY - dp(8), techPaint);
            canvas.drawLine(lX, midY + dp(18), lX + dp(62), midY + dp(18), techPaint);
            canvas.drawCircle(lX + dp(68), midY - dp(8), dp(2.2f), dotPaint);
            drawDotMatrix(canvas, lX + dp(8), midY + dp(28), 5, 3, dp(5.5f), dp(4.5f));

            // Right circuit lines
            canvas.drawLine(rX, midY - dp(32), rX - dp(48), midY - dp(32), techPaint);
            canvas.drawLine(rX - dp(48), midY - dp(32), rX - dp(72), midY - dp(16), techPaint);
            canvas.drawLine(rX, midY + dp(12), rX - dp(64), midY + dp(12), techPaint);
            canvas.drawCircle(rX - dp(72), midY - dp(16), dp(2.2f), dotPaint);
            drawDotMatrix(canvas, rX - dp(42), midY - dp(58), 5, 3, dp(5.5f), dp(4.5f));

            // Animated Left & Right Waveforms with soft glow
            float waveY = cardRect.top + dp(getContext(), 84);
            float bob = (float) Math.sin(wavePhase * 0.8f) * dp(getContext(), 2.8f);
            Path leftW = new Path();
            for (int i = 0; i <= 36; i++) {
                float px = cardRect.left + dp(getContext(), 6) + (cardRect.width() * 0.23f) * (i / 36f);
                float py = waveY + bob + (float) Math.sin(i * 0.56f + wavePhase) * dp(getContext(), 10.5f);
                if (i == 0) leftW.moveTo(px, py);
                else leftW.lineTo(px, py);
            }
            canvas.drawPath(leftW, waveGlowPaint);
            canvas.drawPath(leftW, wavePaint);

            Path rightW = new Path();
            for (int i = 0; i <= 36; i++) {
                float px = cardRect.right - dp(getContext(), 6) - (cardRect.width() * 0.23f) * (i / 36f);
                float py = waveY - bob + (float) Math.cos(i * 0.56f + wavePhase) * dp(getContext(), 10.5f);
                if (i == 0) rightW.moveTo(px, py);
                else rightW.lineTo(px, py);
            }
            canvas.drawPath(rightW, waveGlowPaint);
            canvas.drawPath(rightW, wavePaint);

            // 4 Side 3D Icons positioned like reference screenshot
            float s = dp(getContext(), 34);
            float floatY = (float) Math.sin(wavePhase) * dp(getContext(), 3.4f);
            draw3DSideIcon(canvas, cardRect.left + dp(getContext(), 66), cardRect.top + dp(getContext(), 38) + floatY, s, 0);   // Play
            draw3DSideIcon(canvas, cardRect.left + dp(getContext(), 56), cardRect.top + dp(getContext(), 146) - floatY, s, 1);  // Gear
            draw3DSideIcon(canvas, cardRect.right - dp(getContext(), 66), cardRect.top + dp(getContext(), 38) - floatY, s, 2);  // Doc/Edit
            draw3DSideIcon(canvas, cardRect.right - dp(getContext(), 56), cardRect.top + dp(getContext(), 146) + floatY, s, 3); // Chat

            // Plus & 4-point sparkles
            sparklePaint.setStyle(Paint.Style.STROKE);
            sparklePaint.setStrokeWidth(dp(getContext(), 1.8f));
            sparklePaint.setColor(Color.argb((int) (210 * pulse), 255, 255, 255));
            drawPlus(canvas, cardRect.left + dp(getContext(), 28), cardRect.top + dp(getContext(), 44), dp(getContext(), 5.5f));
            drawPlus(canvas, cardRect.right - dp(getContext(), 112), cardRect.top + dp(getContext(), 76), dp(getContext(), 4.5f));

            sparklePaint.setStyle(Paint.Style.FILL);
            drawFourSparkle(canvas, cardRect.left + dp(getContext(), 156), cardRect.top + dp(getContext(), 38), dp(getContext(), 8.5f) * pulse);

            canvas.restoreToCount(save);

            // Thin crisp border
            SweepGradient sweep = isDark
                    ? new SweepGradient(cardRect.centerX(), cardRect.centerY(),
                    new int[]{Color.parseColor("#38BDF8"), Color.parseColor("#818CF8"),
                            Color.parseColor("#C084FC"), Color.parseColor("#F472B6"),
                            Color.parseColor("#34D399"), Color.parseColor("#38BDF8")}, null)
                    : new SweepGradient(cardRect.centerX(), cardRect.centerY(),
                    new int[]{Color.WHITE, Color.parseColor("#BAE6FD"),
                            Color.parseColor("#DDD6FE"), Color.WHITE}, null);
            Matrix m = new Matrix();
            m.postRotate(sweepAngle, cardRect.centerX(), cardRect.centerY());
            sweep.setLocalMatrix(m);
            borderPaint.setShader(sweep);
            canvas.drawRoundRect(cardRect, radius, radius, borderPaint);
        }

        private void drawDotMatrix(Canvas canvas, float startX, float startY, int cols, int rows, float dx, float dy) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if ((r + c) % 3 == 0) continue;
                    canvas.drawCircle(startX + c * dx, startY + r * dy, dp(1.1f), dotPaint);
                }
            }
        }

        private void drawFourSparkle(Canvas canvas, float cx, float cy, float r) {
            Path p = new Path();
            p.moveTo(cx, cy - r);
            p.quadraticTo(cx, cy, cx + r, cy);
            p.quadraticTo(cx, cy, cx, cy + r);
            p.quadraticTo(cx, cy, cx - r, cy);
            p.quadraticTo(cx, cy, cx, cy - r);
            p.close();
            canvas.drawPath(p, sparklePaint);
        }

        private void draw3DSideIcon(Canvas canvas, float cx, float cy, float size, int type) {
            RectF r = new RectF(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
            float rad = dp(getContext(), 10);
            iconCardPaint.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                    isDark
                            ? new int[]{Color.argb(215, 30, 41, 59), Color.argb(180, 15, 23, 42)}
                            : new int[]{Color.argb(228, 255, 255, 255), Color.argb(175, 226, 232, 240)},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(r, rad, rad, iconCardPaint);

            iconStrokePaint.setColor(isDark ? Color.parseColor("#93C5FD") : Color.parseColor("#64748B"));
            canvas.drawRoundRect(r, rad, rad, iconStrokePaint);

            if (type == 0) {
                Path p = new Path();
                p.moveTo(cx - size * 0.14f, cy - size * 0.22f);
                p.lineTo(cx + size * 0.24f, cy);
                p.lineTo(cx - size * 0.14f, cy + size * 0.22f);
                p.close();
                canvas.drawPath(p, iconStrokePaint);
            } else if (type == 1) {
                canvas.drawCircle(cx, cy, size * 0.22f, iconStrokePaint);
                canvas.drawCircle(cx, cy, size * 0.08f, iconStrokePaint);
            } else if (type == 2) {
                RectF doc = new RectF(cx - size * 0.2f, cy - size * 0.24f, cx + size * 0.2f, cy + size * 0.24f);
                canvas.drawRoundRect(doc, 5, 5, iconStrokePaint);
                canvas.drawLine(cx - size * 0.1f, cy - size * 0.06f, cx + size * 0.1f, cy - size * 0.06f, iconStrokePaint);
            } else {
                RectF bub = new RectF(cx - size * 0.24f, cy - size * 0.18f, cx + size * 0.24f, cy + size * 0.16f);
                canvas.drawRoundRect(bub, 9, 9, iconStrokePaint);
            }
        }

        private void drawPlus(Canvas canvas, float cx, float cy, float arm) {
            canvas.drawLine(cx - arm, cy, cx + arm, cy, sparklePaint);
            canvas.drawLine(cx, cy - arm, cx, cy + arm, sparklePaint);
        }
    }

    /**
     * Reference-grade 3D Medallion Stage: twin glowing orbital ribbons, layered pedestal, full-bleed App/Base64 Logo & 3D stars
     */
    private static final class Animated3DLogoStage extends View {
        private final Bitmap iconBmp;
        private final boolean isDark;
        private final boolean showApkBadge;
        private final Paint podPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orbitGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint apkBoxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint apkTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private ValueAnimator anim;
        private float phase = 0f;

        Animated3DLogoStage(Context context, Bitmap customBmp, Drawable fallbackIcon, boolean isDark, boolean showApkBadge) {
            super(context);
            this.isDark = isDark;
            this.showApkBadge = showApkBadge;
            int targetSize = dp(context, 156);
            if (customBmp != null) {
                this.iconBmp = Bitmap.createScaledBitmap(customBmp, targetSize, targetSize, true);
            } else {
                this.iconBmp = drawableToSquareBitmap(fallbackIcon, targetSize);
            }
            setWillNotDraw(false);
            setLayerType(LAYER_TYPE_SOFTWARE, null);

            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(context, 2.8f));
            ringPaint.setStrokeCap(Paint.Cap.ROUND);

            orbitGlowPaint.setStyle(Paint.Style.STROKE);
            orbitGlowPaint.setStrokeWidth(dp(context, 7.5f));
            orbitGlowPaint.setStrokeCap(Paint.Cap.ROUND);
            orbitGlowPaint.setMaskFilter(new BlurMaskFilter(dp(context, 7f), BlurMaskFilter.Blur.NORMAL));

            apkTextPaint.setColor(Color.WHITE);
            apkTextPaint.setTextSize(dp(context, 12f));
            apkTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
            apkTextPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            anim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            anim.setDuration(4200L);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    phase = ((Float) animation.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            anim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (anim != null) { anim.cancel(); anim = null; }
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            float cx = w / 2f;
            float bob = (float) Math.sin(phase) * dp(getContext(), 3.4f);
            float logoCy = h * 0.41f + bob;
            float r = dp(getContext(), 52);

            // 1) Multi-layered 3D Pedestal (outer soft ring + cream/gold inner disc)
            RectF outerRim = new RectF(cx - dp(getContext(), 76), h * 0.72f, cx + dp(getContext(), 76), h * 0.99f);
            podPaint.setShader(new LinearGradient(outerRim.left, outerRim.top, outerRim.right, outerRim.bottom,
                    new int[]{Color.parseColor("#CBD5E1"), Color.parseColor("#94A3B8"), Color.parseColor("#64748B")},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawOval(outerRim, podPaint);

            RectF midStep = new RectF(cx - dp(getContext(), 64), h * 0.69f, cx + dp(getContext(), 64), h * 0.91f);
            podPaint.setShader(new LinearGradient(midStep.left, midStep.top, midStep.right, midStep.bottom,
                    new int[]{Color.parseColor("#F8FAFC"), Color.parseColor("#E2E8F0"), Color.parseColor("#94A3B8")},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawOval(midStep, podPaint);

            RectF goldDisc = new RectF(cx - dp(getContext(), 50), h * 0.67f, cx + dp(getContext(), 50), h * 0.84f);
            podPaint.setShader(new LinearGradient(goldDisc.left, goldDisc.top, goldDisc.right, goldDisc.bottom,
                    new int[]{Color.parseColor("#FEF9C3"), Color.parseColor("#FDE047"), Color.parseColor("#D97706")},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawOval(goldDisc, podPaint);

            // 2) Smooth Radial Aura
            glowPaint.setShader(new RadialGradient(cx, logoCy, r * 2.1f,
                    new int[]{Color.argb(165, 254, 240, 138), Color.argb(0, 254, 240, 138)},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, logoCy, r * 2.1f, glowPaint);

            // 3) Back Orbital Light Ribbon
            int saveOrbitBack = canvas.save();
            canvas.rotate(-16f + (float) Math.sin(phase * 0.5f) * 5f, cx, logoCy);
            RectF orbRect = new RectF(cx - dp(getContext(), 92), logoCy - dp(getContext(), 26),
                    cx + dp(getContext(), 92), logoCy + dp(getContext(), 26));
            orbitGlowPaint.setColor(Color.argb(140, 254, 240, 138));
            canvas.drawArc(orbRect, 190f, 175f, false, orbitGlowPaint);
            ringPaint.setColor(Color.argb(230, 254, 249, 195));
            canvas.drawArc(orbRect, 190f, 175f, false, ringPaint);
            canvas.restoreToCount(saveOrbitBack);

            // 4) Full-bleed App / Base64 Logo
            int saveIcon = canvas.save();
            RectF iconRect = new RectF(cx - r, logoCy - r, cx + r, logoCy + r);
            Path clip = new Path();
            clip.addOval(iconRect, Path.Direction.CW);
            canvas.clipPath(clip);
            if (iconBmp != null) {
                canvas.drawBitmap(iconBmp, null, iconRect, bmpPaint);
            } else {
                bmpPaint.setColor(Color.parseColor("#22D3EE"));
                canvas.drawOval(iconRect, bmpPaint);
            }
            canvas.restoreToCount(saveIcon);

            // 5) Golden 3D Bevel Ring
            ringPaint.setStrokeWidth(dp(getContext(), 5.2f));
            ringPaint.setShader(new LinearGradient(cx - r, logoCy - r, cx + r, logoCy + r,
                    new int[]{Color.parseColor("#FEF08A"), Color.parseColor("#F59E0B"), Color.parseColor("#B45309")},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, logoCy, r + dp(getContext(), 2.5f), ringPaint);
            ringPaint.setShader(null);

            // 6) Front Orbital Light Ribbon
            int saveOrbitFront = canvas.save();
            canvas.rotate(-16f + (float) Math.sin(phase * 0.5f) * 5f, cx, logoCy);
            ringPaint.setStrokeWidth(dp(getContext(), 2.8f));
            orbitGlowPaint.setColor(Color.argb(150, 253, 224, 71));
            canvas.drawArc(orbRect, 10f, 165f, false, orbitGlowPaint);
            ringPaint.setColor(Color.argb(240, 254, 240, 138));
            canvas.drawArc(orbRect, 10f, 165f, false, ringPaint);
            canvas.restoreToCount(saveOrbitFront);

            if (showApkBadge) {
                RectF apkBox = new RectF(cx - dp(getContext(), 24), logoCy + dp(getContext(), 18),
                        cx + dp(getContext(), 24), logoCy + dp(getContext(), 38));
                apkBoxPaint.setColor(Color.parseColor("#10B981"));
                canvas.drawRoundRect(apkBox, dp(getContext(), 6), dp(getContext(), 6), apkBoxPaint);
                Paint.FontMetrics fm = apkTextPaint.getFontMetrics();
                canvas.drawText("APK", cx, apkBox.centerY() - (fm.ascent + fm.descent) / 2f, apkTextPaint);
            }

            // 7) 3D Stars around logo
            drawStar(canvas, cx - dp(getContext(), 74), logoCy - dp(getContext(), 10) - bob * 0.5f, dp(getContext(), 12.5f));
            drawStar(canvas, cx + dp(getContext(), 74), logoCy + dp(getContext(), 10) + bob * 0.5f, dp(getContext(), 14.5f));
            drawStar(canvas, cx + dp(getContext(), 46), logoCy - dp(getContext(), 48), dp(getContext(), 7.5f));
        }

        private void drawStar(Canvas canvas, float cx, float cy, float r) {
            starPaint.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                    new int[]{Color.parseColor("#FEF08A"), Color.parseColor("#F59E0B")},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            Path p = new Path();
            for (int i = 0; i < 10; i++) {
                double rad = (i % 2 == 0) ? r : r * 0.45f;
                double ang = -Math.PI / 2 + i * Math.PI / 5;
                float x = cx + (float) (Math.cos(ang) * rad);
                float y = cy + (float) (Math.sin(ang) * rad);
                if (i == 0) p.moveTo(x, y);
                else p.lineTo(x, y);
            }
            p.close();
            canvas.drawPath(p, starPaint);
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
            textPaint.setTextSize(dp(context, 16.5f));
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextAlign(Paint.Align.LEFT);

            iconPaint.setColor(Color.WHITE);
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeWidth(dp(context, 2.4f));
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            iconPaint.setStrokeJoin(Paint.Join.ROUND);

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(context, 1.6f));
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
