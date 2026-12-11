package com.backrt.gameontv;
import com.backrt.gameontv.api.GameRuntimeEntry;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.util.Arrays;

/** Downloads one ABI-specific game plugin into private storage without installation. */
public final class MainActivity extends Activity {
    private static final long MAX_PLUGIN_BYTES = 180L * 1024 * 1024;
    private TextView status;
    private Button action;
    private ProgressBar progress;
    private boolean busy;
    private boolean returningFromGame;
    private long offeredVersion;
    private JSONObject offeredManifest;


    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String requested = GameCatalog.actionGame(this, getIntent().getStringExtra(GameCatalog.ACTION_ID));
        if (requested != null) getIntent().putExtra(GameRuntimeEntry.GAME_ID_EXTRA, requested);
        RuntimeUpdates.configure(this, getIntent());
        returningFromGame=state!=null&&state.getBoolean("game_base_returning",false);
        buildUi();
        AppUpdater.checkInBackground(this);
        if (Build.VERSION.SDK_INT < 26) {
            status.setText(R.string.game_base_runtime_unsupported_android);
            action.setVisibility(View.GONE);
            return;
        }
        action.setOnClickListener(v -> onActionClick());
        action.requestFocus();
        if (!returningFromGame && !(BuildConfig.DEBUG && getIntent().getBooleanExtra("gameontv.test.preview", false))
                && (GameRuntimeStore.ready(this) || getIntent().getStringExtra(GameRuntimeEntry.GAME_ID_EXTRA)!=null)) prepare();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);returningFromGame=false;setIntent(intent);RuntimeUpdates.configure(this,intent);
        String requested = GameCatalog.actionGame(this,intent.getStringExtra(GameCatalog.ACTION_ID));
        if (requested != null) intent.putExtra(GameRuntimeEntry.GAME_ID_EXTRA,requested);
        if(Build.VERSION.SDK_INT>=26 && (GameRuntimeStore.ready(this)||intent.getStringExtra(GameRuntimeEntry.GAME_ID_EXTRA)!=null)) prepare();
    }

    @Override protected void onResume() { super.onResume();if(returningFromGame)finish(); }
    @Override protected void onSaveInstanceState(Bundle out) {out.putBoolean("game_base_returning",returningFromGame);super.onSaveInstanceState(out);}

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(0xffeef3f8);
        setContentView(scroll);
        FrameLayout backdrop = new FrameLayout(this);
        backdrop.setMinimumHeight(getResources().getDisplayMetrics().heightPixels);
        backdrop.setPadding(dp(24), dp(24), dp(24), dp(24));
        scroll.addView(backdrop, new ScrollView.LayoutParams(-1, -2));
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(27), dp(24), dp(27), dp(24));
        card.setClipChildren(false);
        card.setClipToPadding(false);
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(Color.WHITE);
        surface.setCornerRadius(dp(22));
        surface.setStroke(dp(1), 0xffd5e1ed);
        card.setBackground(surface);
        card.setElevation(dp(10));
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int width = Math.min(dp(390), Math.min(Math.max(dp(280), Math.round(screenWidth * .42f)), screenWidth - dp(48)));
        backdrop.addView(card, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));
        TextView brand = new TextView(this);
        brand.setText("Game on TV");
        brand.setTextColor(0xff2476d8);
        brand.setTextSize(13);
        brand.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(brand);
        TextView title = new TextView(this);
        title.setText(R.string.game_base_center);
        title.setTextColor(0xff182435);
        title.setTextSize(26);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams heading = new LinearLayout.LayoutParams(-1, -2);
        heading.topMargin = dp(8);
        card.addView(title, heading);
        status = new TextView(this);
        status.setText(R.string.game_base_module_ready_to_download);
        status.setTextColor(0xff657386);
        status.setTextSize(15);
        status.setMinHeight(dp(45));
        LinearLayout.LayoutParams label = new LinearLayout.LayoutParams(-1, -2);
        label.topMargin = dp(8);
        card.addView(status, label);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff2476d8));
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(-1, dp(5));
        bar.topMargin = dp(12);
        card.addView(progress, bar);
        action = new Button(this);
        action.setText(R.string.game_base_module_download);
        action.setAllCaps(false);
        action.setTextSize(16);
        action.setTextColor(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_selected},
                        new int[]{android.R.attr.state_focused}, new int[]{}},
                new int[]{0xff182435, 0xff182435, Color.WHITE}));
        action.setBackground(buttonBackground(true));
        LinearLayout buttons = new LinearLayout(this);
        buttons.setClipChildren(false);
        buttons.setClipToPadding(false);
        LinearLayout.LayoutParams buttonRow = new LinearLayout.LayoutParams(-1, dp(48));
        buttonRow.topMargin = dp(16);
        card.addView(buttons, buttonRow);
        Button later = new Button(this);
        later.setText(R.string.game_base_module_back);
        later.setAllCaps(false);
        later.setTextSize(15);
        later.setTextColor(0xff2476d8);
        later.setBackground(buttonBackground(false));
        later.setOnClickListener(v -> finish());
        buttons.addView(later, new LinearLayout.LayoutParams(dp(106), -1));
        LinearLayout.LayoutParams primary = new LinearLayout.LayoutParams(0, -1, 1);
        primary.leftMargin = dp(10);
        buttons.addView(action, primary);
    }

    private StateListDrawable buttonBackground(boolean primary) {
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(primary ? 0xff2476d8 : Color.WHITE);
        normal.setCornerRadius(dp(12));
        normal.setStroke(dp(2), primary ? 0xff2476d8 : 0xffd6e3ef);
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0xffdeedff);
        focused.setCornerRadius(dp(12));
        focused.setStroke(dp(4), 0xff2476d8);
        StateListDrawable states = new StateListDrawable();
        if (primary) {
            GradientDrawable busyFocused = new GradientDrawable();
            busyFocused.setColor(0xffc3ccd5);
            busyFocused.setCornerRadius(dp(12));
            busyFocused.setStroke(dp(4), 0xff2476d8);
            GradientDrawable busyNormal = new GradientDrawable();
            busyNormal.setColor(0xffc3ccd5);
            busyNormal.setCornerRadius(dp(12));
            busyNormal.setStroke(dp(2), 0xffb0bac5);
            states.addState(new int[]{android.R.attr.state_selected,
                    android.R.attr.state_focused}, busyFocused);
            states.addState(new int[]{android.R.attr.state_selected}, busyNormal);
        }
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{}, normal);
        return states;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private void onActionClick() {
        if (busy) {
            Toast.makeText(this, R.string.game_base_module_busy_toast, Toast.LENGTH_SHORT).show();
            return;
        }
        prepare();
    }

    private void prepare() {
        if (busy) return;
        String selectedAbi = GameRuntimeStore.abi();
        if (selectedAbi == null) { showError(R.string.game_base_module_unsupported_abi); return; }
        boolean hadComponent = GameRuntimeStore.ready(this);
        if(RuntimeUpdates.apiBase(this).isEmpty()&&RuntimeUpdates.backupBase(this).isEmpty()) {
            if(hadComponent)launchGame();else showError(R.string.game_base_module_unavailable);return;
        }
        busy = true;
        action.setSelected(true);
        action.setText(R.string.game_base_module_busy_button);
        progress.setVisibility(View.VISIBLE);
        status.setText(hadComponent ? R.string.game_base_module_checking : R.string.game_base_module_downloading);
        RuntimeUpdates.IO.execute(() -> {
            try {
                File plugin = download(selectedAbi);
                if (plugin == null) { runOnUiThread(this::launchGame); return; }
                if (plugin != null) {
                    verifyArchive(plugin);
                    runOnUiThread(() -> status.setText(R.string.game_base_module_installing));
                    GameRuntimeStore.stage(this, plugin, offeredManifest);
                    // The private staged copy is now authoritative; do not retain a second engine APK.
                    if (!plugin.delete()) android.util.Log.w("GameOnTVGameModule", "Download cache cleanup deferred");
                }
                runOnUiThread(this::launchGame);
            }
            catch (Exception error) { android.util.Log.e("GameOnTVGameModule", "Module loading failed", error);
                runOnUiThread(() -> {
                    if (hadComponent && GameRuntimeStore.ready(this)) launchGame();
                    else showError(R.string.game_base_module_failed);
                }); }
        });
    }

    private File download(String selectedAbi) throws Exception {
        JSONObject manifest = RuntimeUpdates.gameManifest(this, selectedAbi);
        long version = manifest.getLong("versionCode");
        if (!GamePluginVersion.compatible(version, manifest.getInt("hostApiVersion"),
                manifest.getLong("minHostVersionCode"), manifest.getLong("maxHostVersionCode"),
                BuildConfig.VERSION_CODE)
                || !getPackageName().equals(manifest.getString("hostPackageName"))
                || !"com.backrt.gameontv.runtime".equals(manifest.getString("packageName"))
                || !selectedAbi.equals(manifest.getString("abi"))
                || !Signatures.certificate(this).equalsIgnoreCase(manifest.getString("signingCertificateSha256")))
            throw new IllegalArgumentException("Incompatible game plugin");
        if (GameRuntimeStore.ready(this) && !GamePluginVersion.newer(GameRuntimeStore.version(this), version)) {
            if (GameRuntimeStore.ready(this)) return null;
            throw new IllegalArgumentException("Invalid game plugin version");
        }
        offeredVersion = version;
        offeredManifest = manifest;
        JSONObject item = manifest.getJSONObject("plugin");
        String name = "game_base_" + selectedAbi.replace('-', '_') + ".apk";
        String url = item.getString("url");
        String hash = item.getString("sha256");
        long size = item.getLong("sizeBytes");
        if (!name.equals(item.getString("name")) || !com.backrt.gameontv.api.PluginTransport.allowed(url)
                || !hash.matches("[a-fA-F0-9]{64}") || size <= 0 || size > MAX_PLUGIN_BYTES)
            throw new IllegalArgumentException("Invalid game plugin metadata");
        File directory = new File(getCacheDir(), "game-runtime-download/" + version + "/" + selectedAbi);
        if (!directory.isDirectory() && !directory.mkdirs()) throw new java.io.IOException("Cannot create module cache");
        File file = new File(directory, name);
        if (!file.isFile() || file.length() != size || !hash.equalsIgnoreCase(sha256(file))) {
            File partial = new File(directory, name + ".part");
            HttpURLConnection connection = RuntimeUpdates.open(url);
            try {
                if (connection.getResponseCode() != 200 || connection.getContentLength() > MAX_PLUGIN_BYTES)
                    throw new java.io.IOException("Game plugin download refused");
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                long received = 0;int previousPercent=-1;
                try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(partial)) {
                    byte[] buffer = new byte[32768]; int count;
                    while ((count = in.read(buffer)) != -1) {
                        received += count;
                        if (received > size) throw new java.io.IOException("Game plugin too large");
                        digest.update(buffer, 0, count); out.write(buffer, 0, count);
                        int percent = (int) (received * 100 / size);
                        if(percent!=previousPercent) {previousPercent=percent;runOnUiThread(() -> {if(!isDestroyed())progress.setProgress(percent);});}
                    }
                }
                if (received != size || !hash.equalsIgnoreCase(Signatures.hex(digest.digest())))
                    throw new java.io.IOException("Game plugin checksum mismatch");
                if (file.exists() && !file.delete()) throw new java.io.IOException("Cannot replace cached plugin");
                if (!partial.renameTo(file)) throw new java.io.IOException("Cannot cache game plugin");
            } finally { connection.disconnect(); partial.delete(); }
        }
        return file;
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[32768]; int count;
            while ((count = in.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        return Signatures.hex(digest.digest());
    }

    @SuppressWarnings("deprecation")
    private void verifyArchive(File file) throws Exception {
        PackageManager manager = getPackageManager();
        PackageInfo host = manager.getPackageInfo(getPackageName(), PackageManager.GET_SIGNATURES);
        PackageInfo archive = manager.getPackageArchiveInfo(file.getAbsolutePath(), PackageManager.GET_SIGNATURES);
        if (archive == null || !"com.backrt.gameontv.runtime".equals(archive.packageName)
                || archive.versionCode != offeredVersion
                || archive.signatures == null || host.signatures == null
                || !Arrays.equals(archive.signatures, host.signatures))
            throw new SecurityException("Game plugin identity or signature mismatch");
    }

    private void launchGame() {
        if (isFinishing() || isDestroyed()) return;
        busy = false;
        action.setSelected(false);
        try {
            returningFromGame=true;
            startActivity(new Intent(this, GameRuntimeHostActivity.class).putExtra(GameRuntimeEntry.GAME_ID_EXTRA, getIntent().getStringExtra(GameRuntimeEntry.GAME_ID_EXTRA)));
        } catch (Exception error) { returningFromGame=false;android.util.Log.e("GameOnTVGameModule", "Game runtime unavailable", error);
            showError(R.string.game_base_module_failed); }
    }

    private void showError(int text) {
        if (isFinishing() || isDestroyed()) return;
        busy = false;
        action.setSelected(false);
        status.setText(text);
        progress.setVisibility(View.GONE);
        action.setText(R.string.game_base_module_retry);
        action.setOnClickListener(v -> onActionClick());
        action.requestFocus();
    }
}
