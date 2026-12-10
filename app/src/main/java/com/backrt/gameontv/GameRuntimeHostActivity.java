package com.backrt.gameontv;
import com.backrt.gameontv.api.GameRuntimeEntry;
import com.backrt.gameontv.content.GameContentEntry;
import com.backrt.gameontv.runtime.GameCenterScreen;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.TextView;

/** Small Android host for the downloaded game's screen and lifecycle. */
public final class GameRuntimeHostActivity extends Activity {
    private GameRuntimeEntry game;
    private boolean visible;

    @Override protected void attachBaseContext(android.content.Context base) {
        try { super.attachBaseContext(new GamePluginContext(base)); }
        catch (java.io.IOException error) { throw new IllegalStateException("Game runtime unavailable", error); }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getIntent().putExtra(GameRuntimeEntry.API_BASE_EXTRA, RuntimeUpdates.apiBase(this))
                .putExtra(GameRuntimeEntry.CONTENT_BASE_EXTRA, RuntimeUpdates.backupBase(this))
                .putExtra(GameRuntimeEntry.BASE_VERSION_EXTRA, GameRuntimeStore.version(this));
        TextView loading = new TextView(this);
        loading.setText("游戏加载中…");
        loading.setTextColor(Color.WHITE);
        loading.setBackgroundColor(0xff0d1326);
        loading.setGravity(Gravity.CENTER);
        loading.setTextSize(20);
        setContentView(loading);
        new Thread(() -> {
            try {
                Class<?> browser = GameRuntimeStore.loader(this)
                        .loadClass("com.backrt.gameontv.runtime.BrowserGameScreen");
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    try {
                        game = new GameCenterScreen((entry, loader, exit) -> {
                            try {
                                GameRuntimeEntry enhanced = (GameRuntimeEntry) browser.getConstructor(
                                        GameContentEntry.class, ClassLoader.class, Runnable.class)
                                        .newInstance(entry, loader, exit);
                                return new FallbackBrowserGameScreen(enhanced,
                                        new SystemBrowserGameScreen(entry, loader, exit));
                            } catch (ReflectiveOperationException error) {
                                Log.w("GameOnTVGameRuntime", "Enhanced browser unavailable; using WebView", error);
                                return new SystemBrowserGameScreen(entry, loader, exit);
                            }
                        }, null);
                        game.create(this);
                        if (visible) game.start();
                    } catch (Throwable error) { showError(loading, error); }
                });
            } catch (Throwable error) { runOnUiThread(() -> showError(loading, error)); }
        }, "game-runtime-loader").start();
    }

    private void showError(TextView loading, Throwable error) {
        Log.e("GameOnTVGameRuntime", "Game loading failed", error);
        loading.setText("游戏组件加载失败，请返回重试");
        setContentView(loading);
    }

    @Override protected void onStart() {
        super.onStart();
        visible = true;
        if (game != null) game.start();
    }

    @Override protected void onStop() {
        visible = false;
        if (game != null) game.stop();
        super.onStop();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return game != null && game.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
    }

    @Override protected void onDestroy() {
        if (game != null) game.destroy();
        super.onDestroy();
    }
}
