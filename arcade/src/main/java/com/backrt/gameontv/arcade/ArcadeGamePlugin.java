package com.backrt.gameontv.arcade;

import com.backrt.gameontv.content.GameContentEntry;

/** One signed content package with several independent game entries. */
public abstract class ArcadeGamePlugin implements GameContentEntry {
    @Override public final String remoteAsset() { return "game_arcade_remote.html"; }

    public static final class Snake extends ArcadeGamePlugin {
        @Override public String id() { return "snake"; }
        @Override public String entryUrl() { return "https://opengames-dev.github.io/snake/"; }
    }
    public static final class Labyrinth extends ArcadeGamePlugin {
        @Override public String id() { return "labyrinth"; }
        @Override public String entryUrl() { return "https://opengames-dev.github.io/labyrinth/"; }
    }
    public static final class Flap extends ArcadeGamePlugin {
        @Override public String id() { return "flap"; }
        @Override public String entryUrl() { return "https://opengames-dev.github.io/flap/"; }
    }
    public static final class Blocks extends ArcadeGamePlugin {
        @Override public String id() { return "blocks"; }
        @Override public String entryUrl() { return "https://opengames-dev.github.io/blocks/"; }
    }
    public static final class Runner extends ArcadeGamePlugin {
        @Override public String id() { return "runner"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/runner/"; }
    }
    public static final class Breakout extends ArcadeGamePlugin {
        @Override public String id() { return "breakout"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/breakout/"; }
    }
    public static final class Astro extends ArcadeGamePlugin {
        @Override public String id() { return "astro"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/astro/"; }
    }
    public static final class Whac extends ArcadeGamePlugin {
        @Override public String id() { return "whac"; }
        @Override public String entryUrl() { return "https://opengames-dev.github.io/whac-a-mole/"; }
    }
    public static final class Hop extends ArcadeGamePlugin {
        @Override public String id() { return "hop"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/hop/"; }
    }
    public static final class Bubbles extends ArcadeGamePlugin {
        @Override public String id() { return "bubbles"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/bubbles/"; }
    }
    public static final class Golf extends ArcadeGamePlugin {
        @Override public String id() { return "golf"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/golf/"; }
    }
    public static final class Pinball extends ArcadeGamePlugin {
        @Override public String id() { return "pinball"; }
        @Override public String entryUrl() { return "https://tmhsdigital.github.io/GH-Arcade/games/pinball/"; }
    }
}
