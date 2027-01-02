package com.mrtk.core;

import android.app.Application;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;

/*
 * হুক ১ (Manifest): অ্যাপ চালু হলে Android নিজেই এটা চালায়। smali এডিট লাগে না।
 * meta-data "mrtk_src" এ config.json এর লিংক দিতে হবে।
 */
public class TKGate extends ContentProvider {

    @Override public boolean onCreate() {
        try {
            Context c = getContext();
            if (c != null) {
                String src = null;
                try {
                    ProviderInfo pi = c.getPackageManager().getProviderInfo(
                            new ComponentName(c, TKGate.class.getName()), PackageManager.GET_META_DATA);
                    if (pi != null && pi.metaData != null) src = pi.metaData.getString("mrtk_src");
                } catch (Throwable t) { }
                Context app = c.getApplicationContext();
                if (app instanceof Application) TKCore.begin((Application) app, src);
            }
        } catch (Throwable t) { }
        return true;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
