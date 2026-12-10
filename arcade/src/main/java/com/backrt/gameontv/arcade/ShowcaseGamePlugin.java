package com.backrt.gameontv.arcade;

import com.backrt.gameontv.content.GameContentEntry;

/** Full-featured browser games with entries in the shared signed arcade archive. */
public abstract class ShowcaseGamePlugin implements GameContentEntry {
    @Override public String remoteAsset() { return "game_arcade_remote.html"; }

    public static final class NightRun extends ShowcaseGamePlugin {
        @Override public String id() { return "night_run"; }
        @Override public String entryUrl() { return "https://goodstuff.pixijs.io/night-run/"; }
    }
    public static final class Driftline extends ShowcaseGamePlugin {
        @Override public String id() { return "driftline"; }
        @Override public String entryUrl() { return "https://bborbe.github.io/driftline/"; }
    }
    public static final class Cinderwatch extends ShowcaseGamePlugin {
        @Override public String id() { return "cinderwatch"; }
        @Override public String entryUrl() { return "https://kevintngo.github.io/cinderwatch/"; }
        @Override public String remoteAsset() { return "game_cinderwatch_remote.html"; }
    }
    public static final class Brushwild extends ShowcaseGamePlugin {
        @Override public String id() { return "brushwild"; }
        @Override public String entryUrl() { return "https://kevintngo.github.io/procedural-rpg/"; }
        @Override public String remoteAsset() { return "game_brushwild_remote.html"; }
    }
}
