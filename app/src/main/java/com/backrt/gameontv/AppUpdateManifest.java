package com.backrt.gameontv;

import java.io.IOException;
import java.net.URI;
import org.json.JSONObject;

/** One GitHub source, independent of the desktop's package and release history. */
final class AppUpdateManifest {
    static final String URL = "https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/config.json";
    static final String RELEASES = "https://github.com/backrt-dotcom/game_on_tv/releases/download/";
    static final long MAX_BYTES = 256L * 1024 * 1024;
    final long version, size;
    final String name, url, hash;
    final boolean required;

    AppUpdateManifest(JSONObject json, String packageName, String certificate, int sdk, long current) throws Exception {
        version = json.getLong("versionCode");
        name = json.getString("versionName");
        url = json.getString("url");
        hash = json.getString("sha256");
        size = json.getLong("sizeBytes");
        long minimum = json.optLong("minSupportedVersionCode", 0);
        int minSdk = json.getInt("minSdk");
        if (!packageName.equals(json.getString("packageName")) || version < 1 || version > Integer.MAX_VALUE || minimum < 0 || minimum > version
                || minSdk < 21 || minSdk > sdk || size < 1 || size > MAX_BYTES
                || !name.matches("[0-9]+\\.[0-9]+\\.[0-9]+") || !hash.matches("[a-fA-F0-9]{64}")
                || !certificate.equalsIgnoreCase(json.getString("signingCertificateSha256")))
            throw new IOException("Incompatible app update");
        if (!validAsset(url, name)) throw new IOException("App updates must use this project's GitHub Release");
        required = version > current && (json.optBoolean("forceUpdate", false) || current < minimum);
    }

    static boolean validAsset(String value, String name) {
        try {
            URI uri = URI.create(value);
            return uri.getUserInfo() == null && uri.getPort() == -1 && uri.getQuery() == null && uri.getFragment() == null
                    && value.equals(RELEASES + "gameontv-v" + name + "/gameontv-" + name + ".apk");
        } catch (IllegalArgumentException invalid) { return false; }
    }
}
