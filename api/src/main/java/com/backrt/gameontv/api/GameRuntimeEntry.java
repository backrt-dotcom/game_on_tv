package com.backrt.gameontv.api;

import android.app.Activity;
import android.view.KeyEvent;

/** Stable host contract for a game archive loaded without Android package installation. */
public interface GameRuntimeEntry {
    int API_VERSION = 3;
    String API_BASE_EXTRA = "gameontv.game.api_base";
    String CONTENT_BASE_EXTRA = "gameontv.game.content_base";
    String BASE_VERSION_EXTRA = "gameontv.game.base_version";
    String GAME_ID_EXTRA = "gameontv.game.id";
    void create(Activity activity);
    void start();
    void stop();
    boolean dispatchKeyEvent(KeyEvent event);
    void destroy();
}
