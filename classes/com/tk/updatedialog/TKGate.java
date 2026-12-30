package com.tk.updatedialog;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;

public class TKGate extends ContentProvider {

    private static volatile boolean registered = false;

    @Override
    public boolean onCreate() {
        try {
            Context ctx = getContext();
            if (ctx == null) return true;

            String srcUrl = readMetaUrl(ctx, ctx.getPackageName());
            if (!TextUtils.isEmpty(srcUrl)) {
                TKCore.setDefaultUrl(srcUrl);
            }

            Context appCtx = ctx.getApplicationContext();
            if (appCtx instanceof Application && !registered) {
                registered = true;
                ((Application) appCtx).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityResumed(final Activity activity) {
                        if (activity == null) return;
                        String currentUrl = TKCore.getDefaultUrl();
                        if (TextUtils.isEmpty(currentUrl)) {
                            String metaUrl = readMetaUrl(activity, activity.getPackageName());
                            if (!TextUtils.isEmpty(metaUrl)) {
                                TKCore.setDefaultUrl(metaUrl);
                                currentUrl = metaUrl;
                            }
                        }
                        TKCore.show(activity, currentUrl);
                    }

                    @Override public void onActivityCreated(Activity a, Bundle b) {}
                    @Override public void onActivityStarted(Activity a) {}
                    @Override public void onActivityPaused(Activity a) {}
                    @Override public void onActivityStopped(Activity a) {}
                    @Override public void onActivitySaveInstanceState(Activity a, Bundle outState) {}
                    @Override public void onActivityDestroyed(Activity a) {}
                });
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    static String readMetaUrl(Context ctx, String pkg) {
        try {
            PackageManager pm = ctx.getPackageManager();
            String myName = TKGate.class.getName();

            ProviderInfo[] providers = pm.getPackageInfo(
                    pkg, PackageManager.GET_PROVIDERS | PackageManager.GET_META_DATA).providers;
            if (providers != null) {
                for (int i = 0; i < providers.length; i++) {
                    ProviderInfo pi = providers[i];
                    if (pi != null && myName.equals(pi.name) && pi.metaData != null) {
                        String v = pi.metaData.getString("tk_src");
                        if (!TextUtils.isEmpty(v)) return v.trim();
                        String v2 = pi.metaData.getString("mrtk_src");
                        if (!TextUtils.isEmpty(v2)) return v2.trim();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] sa, String so) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] sa) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] sa) { return 0; }
}
