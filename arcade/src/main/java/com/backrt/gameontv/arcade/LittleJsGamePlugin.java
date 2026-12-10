package com.backrt.gameontv.arcade;

import com.backrt.gameontv.content.GameContentEntry;

/** Game entries from the MIT-licensed LittleJS Arcade collection. */
public abstract class LittleJsGamePlugin implements GameContentEntry {
    @Override public final String remoteAsset() { return "game_arcade_remote.html"; }
    protected abstract String page();
    @Override public final String entryUrl() {
        return "https://killedbyapixel.github.io/LittleJSArcade/games/" + page() + ".html";
    }

    public static final class MicroRacer extends LittleJsGamePlugin {
        @Override public String id() { return "micro_racer"; }
        @Override protected String page() { return "microRacer"; }
    }
    public static final class Speedway extends LittleJsGamePlugin {
        @Override public String id() { return "speedway"; }
        @Override protected String page() { return "speedway"; }
    }
    public static final class Centibug extends LittleJsGamePlugin {
        @Override public String id() { return "centibug"; }
        @Override protected String page() { return "centibug"; }
    }
    public static final class EmojiSurvivors extends LittleJsGamePlugin {
        @Override public String id() { return "emoji_survivors"; }
        @Override protected String page() { return "emojiSurvivors"; }
    }
    public static final class SpaceIntruders extends LittleJsGamePlugin {
        @Override public String id() { return "space_intruders"; }
        @Override protected String page() { return "spaceIntruders"; }
    }
    public static final class RiverStrike extends LittleJsGamePlugin {
        @Override public String id() { return "river_strike"; }
        @Override protected String page() { return "riverStrike"; }
    }
    public static final class SpyDriver extends LittleJsGamePlugin {
        @Override public String id() { return "spy_driver"; }
        @Override protected String page() { return "spyDriver"; }
    }
    public static final class Powerwing extends LittleJsGamePlugin {
        @Override public String id() { return "powerwing"; }
        @Override protected String page() { return "powerwing"; }
    }
    public static final class Jumpman extends LittleJsGamePlugin {
        @Override public String id() { return "jumpman"; }
        @Override protected String page() { return "jumpman"; }
    }
    public static final class Boomer extends LittleJsGamePlugin {
        @Override public String id() { return "boomer"; }
        @Override protected String page() { return "boomer"; }
    }
    public static final class GeometryJump extends LittleJsGamePlugin {
        @Override public String id() { return "geometry_jump"; }
        @Override protected String page() { return "geometryJump"; }
    }
    public static final class Drillman extends LittleJsGamePlugin {
        @Override public String id() { return "drillman"; }
        @Override protected String page() { return "mrDrill"; }
    }
    public static final class Blastman extends LittleJsGamePlugin {
        @Override public String id() { return "blastman"; }
        @Override protected String page() { return "blastman"; }
    }
    public static final class Pong extends LittleJsGamePlugin {
        @Override public String id() { return "pong"; }
        @Override protected String page() { return "pong"; }
    }
    public static final class Pegball extends LittleJsGamePlugin {
        @Override public String id() { return "pegball"; }
        @Override protected String page() { return "pegball"; }
    }
    public static final class Pillars extends LittleJsGamePlugin {
        @Override public String id() { return "pillars"; }
        @Override protected String page() { return "pillars"; }
    }
    public static final class MoonLander extends LittleJsGamePlugin {
        @Override public String id() { return "moon_lander"; }
        @Override protected String page() { return "moonLander"; }
    }
    public static final class Jetdash extends LittleJsGamePlugin {
        @Override public String id() { return "jetdash"; }
        @Override protected String page() { return "jetdash"; }
    }
    public static final class Sokoban extends LittleJsGamePlugin {
        @Override public String id() { return "sokoban"; }
        @Override protected String page() { return "sokoban"; }
    }
    public static final class DrPill extends LittleJsGamePlugin {
        @Override public String id() { return "dr_pill"; }
        @Override protected String page() { return "drPill"; }
    }
    public static final class MoonBuggy extends LittleJsGamePlugin {
        @Override public String id() { return "moon_buggy"; }
        @Override protected String page() { return "moonbuggy"; }
    }
    public static final class TankCombat extends LittleJsGamePlugin {
        @Override public String id() { return "tank_combat"; }
        @Override protected String page() { return "tankCombat"; }
    }
}
