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
        @Override public String remoteAsset() { return "game_arcade_cinderwatch_remote.html"; }
    }
    public static final class Brushwild extends ShowcaseGamePlugin {
        @Override public String id() { return "brushwild"; }
        @Override public String entryUrl() { return "https://kevintngo.github.io/procedural-rpg/"; }
        @Override public String remoteAsset() { return "game_arcade_brushwild_remote.html"; }
    }

    public static final class StarterKitRacing extends ShowcaseGamePlugin {
        @Override public String id() { return "starter_kit_racing"; }
        @Override public String entryUrl() { return "https://playchive.ir/starter-kit-racing/"; }
    }
    public static final class PolyCity extends ShowcaseGamePlugin {
        @Override public String id() { return "poly_city"; }
        @Override public String entryUrl() { return "https://bhanu2006-24.github.io/racing-game/"; }
    }
    public static final class StillTime extends ShowcaseGamePlugin {
        @Override public String id() { return "still_time"; }
        @Override public String entryUrl() { return "https://still-time.typeonce.games/"; }
    }
    public static final class Mastermind extends ShowcaseGamePlugin {
        @Override public String id() { return "mastermind"; }
        @Override public String entryUrl() { return "https://mastermind.qiaomu.ai/"; }
        @Override public String remoteAsset() { return "game_arcade_mastermind_remote.html"; }
    }
    public static final class Origin extends ShowcaseGamePlugin {
        @Override public String id() { return "origin"; }
        @Override public String entryUrl() { return "https://dfarm6.github.io/origin-16bit-arpg/"; }
        @Override public String remoteAsset() { return "game_arcade_origin_remote.html"; }
    }
    public static final class MedievalQuest extends ShowcaseGamePlugin {
        @Override public String id() { return "medieval_quest"; }
        @Override public String entryUrl() { return "https://arifaydin12.github.io/medieval-quest-rpg/"; }
        @Override public String remoteAsset() { return "game_arcade_medieval_quest_remote.html"; }
    }
    public static final class VoidHarvest extends ShowcaseGamePlugin {
        @Override public String id() { return "void_harvest"; }
        @Override public String entryUrl() { return "https://vh.wellscoped.dev/"; }
        @Override public String remoteAsset() { return "game_arcade_void_harvest_remote.html"; }
    }
    public static final class Emberfall extends ShowcaseGamePlugin {
        @Override public String id() { return "emberfall"; }
        @Override public String entryUrl() { return "https://fahadibrahim93.github.io/emberfall/"; }
    }
    public static final class Skyhook extends ShowcaseGamePlugin {
        @Override public String id() { return "skyhook"; }
        @Override public String entryUrl() { return "https://leopechnicki.github.io/skyhook/"; }
    }
    public static final class PrismPulse extends ShowcaseGamePlugin {
        @Override public String id() { return "prism_pulse"; }
        @Override public String entryUrl() { return "https://reyrove.github.io/prism-pulse-game/"; }
    }
    public static final class GravityForge extends ShowcaseGamePlugin {
        @Override public String id() { return "gravity_forge"; }
        @Override public String entryUrl() { return "https://mohammed-farzan-javeed.github.io/gravity-forge/"; }
    }
    public static final class Jeweled extends ShowcaseGamePlugin {
        @Override public String id() { return "jeweled"; }
        @Override public String entryUrl() { return "https://jeweled.daddiego.com.ar/"; }
        @Override public String remoteAsset() { return "game_arcade_jeweled_remote.html"; }
    }
    public static final class WebTennis extends ShowcaseGamePlugin {
        @Override public String id() { return "web_tennis"; }
        @Override public String entryUrl() { return "https://markclausing.github.io/webtennis/"; }
        @Override public String remoteAsset() { return "game_arcade_web_tennis_remote.html"; }
    }
    public static final class ArcadeSoccer extends ShowcaseGamePlugin {
        @Override public String id() { return "arcade_soccer"; }
        @Override public String entryUrl() { return "https://iamsorenl.github.io/arcade-soccer/"; }
    }
    public static final class InklineTown extends ShowcaseGamePlugin {
        @Override public String id() { return "inkline_town"; }
        @Override public String entryUrl() { return "https://inkline.typeonce.games/"; }
        @Override public String remoteAsset() { return "game_arcade_inkline_town_remote.html"; }
    }
    public static final class FlatlandTD extends ShowcaseGamePlugin {
        @Override public String id() { return "flatland_td"; }
        @Override public String entryUrl() { return "https://tower.koalastuff.net/"; }
        @Override public String remoteAsset() { return "game_arcade_flatland_td_remote.html"; }
    }
}
