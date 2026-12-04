package com.backrt.gameontv;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import com.backrt.gameontv.api.GameRuntimeEntry;
import com.backrt.gameontv.runtime.EnhancedLauncher;
import com.backrt.gameontv.runtime.GameCenterScreen;

/** The game center is part of the installed app and never waits for a browser download. */
public final class HomeActivity extends Activity {
    private GameCenterScreen center;
    private boolean visible;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        show(getIntent());
        AppUpdater.checkInBackground(this);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (center != null) { center.stop(); center.destroy(); }
        show(intent);
        if (visible) center.start();
    }

    private void show(Intent intent) {
        RuntimeUpdates.configure(this, intent);
        String gameId = GameCatalog.actionGame(this, intent.getStringExtra(GameCatalog.ACTION_ID));
        if (gameId != null) intent.putExtra(GameRuntimeEntry.GAME_ID_EXTRA, gameId);
        intent.putExtra(GameRuntimeEntry.API_BASE_EXTRA, RuntimeUpdates.apiBase(this));
        intent.putExtra(GameRuntimeEntry.CONTENT_BASE_EXTRA, RuntimeUpdates.backupBase(this));
        intent.putExtra(GameRuntimeEntry.BASE_VERSION_EXTRA, Math.max(1, GameRuntimeStore.version(this)));
        // Android 8–13 need the downloadable browser. Android 14+ uses the
        // platform WebView; older releases cannot run this Gecko package.
        EnhancedLauncher enhanced = BrowserPolicy.useDownloadedBrowser(
                Build.VERSION.SDK_INT, GameRuntimeStore.abi() != null) ? selected -> {
            Intent setup = new Intent(this, MainActivity.class);
            if (selected != null) setup.putExtra(GameRuntimeEntry.GAME_ID_EXTRA, selected);
            startActivity(setup);
        } : null;
        center = new GameCenterScreen(SystemBrowserGameScreen::new, enhanced);
        center.create(this);
    }

    @Override protected void onStart() {
        super.onStart(); visible = true;
        if (center != null) center.start();
    }

    @Override protected void onStop() {
        visible = false;
        if (center != null) center.stop();
        super.onStop();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return center != null && center.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
    }

    @Override protected void onDestroy() {
        if (center != null) center.destroy();
        super.onDestroy();
    }
}
