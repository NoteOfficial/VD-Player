package com.mrtk.core;

import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;

public final class TKGate extends ContentProvider {
    public boolean onCreate() {
        try {
            String url = getContext().getPackageManager().getProviderInfo(
                    new ComponentName(getContext(), TKGate.class),
                    PackageManager.GET_META_DATA).metaData.getString("mrtk_src");
            TKCore.spin(getContext(), url);
        } catch (Exception ignored) {
        }
        return true;
    }
    public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    public String getType(Uri u) { return null; }
    public Uri insert(Uri u, ContentValues v) { return null; }
    public int delete(Uri u, String s, String[] a) { return 0; }
    public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
