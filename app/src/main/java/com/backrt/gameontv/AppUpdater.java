package com.backrt.gameontv;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import com.backrt.gameontv.api.PluginTransport;
import java.io.*;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import org.json.JSONObject;

/** Verified APK updates. Only the app uses Android's installer; game components never do. */
final class AppUpdater {
    interface Progress { void changed(int percent); }

    static File apk(Context context) { return new File(context.getCacheDir(), "game_base_update/gameontv.apk"); }

    static AppUpdateManifest check(Context context) throws Exception {
        HttpURLConnection connection = PluginTransport.open(AppUpdateManifest.URL);
        try {
            JSONObject json = new JSONObject(new String(PluginTransport.read(connection.getInputStream(), 65536), StandardCharsets.UTF_8));
            AppUpdateManifest manifest = parse(context, json);
            context.getSharedPreferences("game_base_app_update", 0).edit()
                    .putString("manifest", json.toString()).putLong("checkedAt", System.currentTimeMillis()).apply();
            return manifest;
        } finally { connection.disconnect(); }
    }

    static AppUpdateManifest parse(Context context, JSONObject json) throws Exception {
        return new AppUpdateManifest(json, context.getPackageName(), Signatures.certificate(context),
                Build.VERSION.SDK_INT, BuildConfig.VERSION_CODE);
    }

    static void checkInBackground(Context context) {
        Context app = context.getApplicationContext();
        long checked = app.getSharedPreferences("game_base_app_update", 0).getLong("checkedAt", 0);
        if (System.currentTimeMillis() - checked < 6 * 60 * 60 * 1000L) return;
        RuntimeUpdates.IO.execute(() -> { try { check(app); } catch (Exception unavailable) {
            android.util.Log.i("GameOnTVUpdate", "GitHub update check unavailable");
        } });
    }

    static AppUpdateManifest saved(Context context) throws Exception {
        return parse(context, new JSONObject(context.getSharedPreferences("game_base_app_update", 0).getString("manifest", "")));
    }

    static File download(Context context, AppUpdateManifest release, Progress progress) throws Exception {
        if (release.version <= BuildConfig.VERSION_CODE) throw new IOException("Update must be newer");
        File destination = apk(context), directory = destination.getParentFile();
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot create update directory");
        File pending = new File(directory, "gameontv.part");
        HttpURLConnection connection = PluginTransport.open(release.url);
        try {
            long declared = connection.getContentLength();
            if (declared != -1 && declared != release.size) throw new IOException("Update size mismatch");
            try (InputStream in = connection.getInputStream(); FileOutputStream out = new FileOutputStream(pending)) {
                byte[] buffer = new byte[32768]; int count, last = -1; long received = 0;
                while ((count = in.read(buffer)) != -1) {
                    received += count;
                    if (received > release.size) throw new IOException("Update exceeds declared size");
                    out.write(buffer, 0, count);
                    int percent = (int) (received * 100 / release.size);
                    if (percent != last) { last = percent; progress.changed(percent); }
                }
                out.getFD().sync();
            }
            verify(context, release, pending);
            if (destination.exists() && !destination.delete()) throw new IOException("Cannot replace update");
            if (!pending.renameTo(destination)) throw new IOException("Cannot activate update file");
            return destination;
        } finally { connection.disconnect(); pending.delete(); }
    }

    @SuppressWarnings("deprecation")
    static void verify(Context context, AppUpdateManifest manifest, File file) throws Exception {
        if (!file.isFile() || file.length() != manifest.size) throw new IOException("Missing or changed update");
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[32768]; int count;
            while ((count = in.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        if (!manifest.hash.equalsIgnoreCase(Signatures.hex(digest.digest()))) throw new IOException("Update hash mismatch");
        PackageManager manager = context.getPackageManager();
        PackageInfo actual = manager.getPackageArchiveInfo(file.getPath(), PackageManager.GET_SIGNATURES);
        PackageInfo own = manager.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
        if (actual == null || !context.getPackageName().equals(actual.packageName)
                || actual.versionCode != manifest.version || actual.versionCode <= BuildConfig.VERSION_CODE
                || !manifest.name.equals(actual.versionName) || actual.signatures == null
                || !Arrays.equals(actual.signatures, own.signatures)) throw new IOException("Update package identity mismatch");
    }
}
