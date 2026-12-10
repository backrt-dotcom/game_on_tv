package com.backrt.gameontv;

import android.app.Activity;
import android.util.Log;
import android.view.KeyEvent;
import com.backrt.gameontv.api.GameRuntimeEntry;

/** Uses the system browser if the optional downloaded browser cannot initialize. */
final class FallbackBrowserGameScreen implements GameRuntimeEntry {
    private final GameRuntimeEntry enhanced;
    private final GameRuntimeEntry system;
    private GameRuntimeEntry active;

    FallbackBrowserGameScreen(GameRuntimeEntry enhanced, GameRuntimeEntry system) {
        this.enhanced = enhanced;
        this.system = system;
    }

    @Override public void create(Activity activity) {
        try {
            enhanced.create(activity);
            active = enhanced;
        } catch (RuntimeException | LinkageError error) {
            Log.w("GameOnTVGameRuntime", "Enhanced browser failed; using WebView", error);
            try { enhanced.destroy(); }
            catch (RuntimeException | LinkageError cleanup) {
                Log.w("GameOnTVGameRuntime", "Enhanced browser cleanup failed", cleanup);
            }
            system.create(activity);
            active = system;
        }
    }

    @Override public void start() { if (active != null) active.start(); }
    @Override public void stop() { if (active != null) active.stop(); }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return active != null && active.dispatchKeyEvent(event);
    }
    @Override public void destroy() { if (active != null) active.destroy(); }
}
