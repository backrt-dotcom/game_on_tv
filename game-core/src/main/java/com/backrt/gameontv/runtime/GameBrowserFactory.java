package com.backrt.gameontv.runtime;

import com.backrt.gameontv.api.GameRuntimeEntry;
import com.backrt.gameontv.content.GameContentEntry;

/** Selects a browser without changing how individual game plugins are loaded. */
public interface GameBrowserFactory {
    GameRuntimeEntry create(GameContentEntry entry, ClassLoader loader, Runnable exit) throws Exception;
}
