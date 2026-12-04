package com.backrt.gameontv;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.FileNotFoundException;

/** Grants the system installer read access to exactly one private, verified update file. */
public final class AppUpdateProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    private void requireUpdate(Uri uri) {
        if (!"content".equals(uri.getScheme()) || !(getContext().getPackageName()+".updates").equals(uri.getAuthority())
                || !"/app.apk".equals(uri.getPath()) || uri.getQuery()!=null || uri.getFragment()!=null)
            throw new SecurityException("Unknown update URI");
    }
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        requireUpdate(uri);
        if (!"r".equals(mode)) throw new FileNotFoundException("Update is read only");
        return ParcelFileDescriptor.open(AppUpdater.apk(getContext()), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public String getType(Uri uri) { requireUpdate(uri); return "application/vnd.android.package-archive"; }
    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        requireUpdate(uri);
        String[] columns = projection == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : projection;
        MatrixCursor result = new MatrixCursor(columns); Object[] row = new Object[columns.length];
        for (int i=0;i<columns.length;i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) row[i] = "gameontv.apk";
            if (OpenableColumns.SIZE.equals(columns[i])) row[i] = AppUpdater.apk(getContext()).length();
        }
        result.addRow(row); return result;
    }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new SecurityException("Read only"); }
    @Override public int delete(Uri uri, String selection, String[] args) { throw new SecurityException("Read only"); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new SecurityException("Read only"); }
}
