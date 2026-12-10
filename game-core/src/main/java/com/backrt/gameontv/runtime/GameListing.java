package com.backrt.gameontv.runtime;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Small catalog contract; game-specific code and controls are never bundled into this list. */
final class GameListing {
    final String id, pluginId, title, titleEn, description, descriptionEn;
    final String detail, detailEn, controls, controlsEn, genre, genreEn, category, packageName, entryClass;

    GameListing(JSONObject item) throws Exception {
        id = item.getString("id");
        if (!validId(id)) throw new IOException("Invalid game ID");
        pluginId = item.optString("pluginId", id);
        if (!validId(pluginId)) throw new IOException("Invalid game plugin ID");
        packageName = item.getString("packageName");
        entryClass = item.getString("entryClass");
        String prefix = "com.backrt.gameontv." + pluginId + ".";
        if (!packageName.equals(prefix + "plugin") || !entryClass.startsWith(prefix)
                || !entryClass.matches("[A-Za-z0-9_.$]+")) throw new IOException("Invalid game entry");
        title = text(item.getString("title"), 80);
        titleEn = text(item.optString("titleEn", title), 80);
        description = text(item.optString("description", ""), 240);
        descriptionEn = text(item.optString("descriptionEn", description), 240);
        detail = text(item.optString("detail", description), 600);
        detailEn = text(item.optString("detailEn", descriptionEn), 600);
        controls = text(item.optString("controls", ""), 160);
        controlsEn = text(item.optString("controlsEn", controls), 160);
        genre = text(item.optString("genre", "游戏"), 40);
        genreEn = text(item.optString("genreEn", "Game"), 40);
        category = item.optString("category", "arcade");
        if (!category.matches("racing|action|shooter|arcade|puzzle|sports|strategy|rpg|retro"))
            throw new IOException("Invalid game category");
    }

    static boolean validId(String id) { return id != null && id.matches("[a-z][a-z0-9_]{0,39}"); }
    private static String text(String text, int max) throws IOException {
        if (text.length() > max) throw new IOException("Catalog text too long");
        for (int i = 0; i < text.length(); i++) {
            char value = text.charAt(i);
            if (Character.isISOControl(value) || value >= 0x202a && value <= 0x202e
                    || value >= 0x2066 && value <= 0x2069)
                throw new IOException("Invalid catalog text");
        }
        return text;
    }
    static List<GameListing> parse(JSONObject catalog) throws Exception {
        if (catalog.getInt("schemaVersion") != 1) throw new IOException("Unsupported game catalog");
        JSONArray items = catalog.getJSONArray("games");
        if (items.length() > 100) throw new IOException("Too many games");
        List<GameListing> result = new ArrayList<>();
        HashSet<String> ids = new HashSet<>();
        for (int i = 0; i < items.length(); i++) {
            GameListing game = new GameListing(items.getJSONObject(i));
            if (!ids.add(game.id)) throw new IOException("Duplicate game ID");
            result.add(game);
        }
        return result;
    }
}
