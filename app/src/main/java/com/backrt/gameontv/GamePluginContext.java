package com.backrt.gameontv;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.content.res.AssetManager;
import android.content.res.Resources;
import java.io.IOException;

/** Gecko resolves omni.ja and Android resources through its application context. */
final class GamePluginContext extends ContextWrapper {
    private final ClassLoader loader;
    private final Resources resources;
    private final ApplicationInfo info;

    GamePluginContext(Context base) throws IOException {
        super(base);
        loader = GameRuntimeStore.loader(base);
        String archive = GameRuntimeStore.archive(base).getAbsolutePath();
        info = new ApplicationInfo(base.getApplicationInfo());
        info.sourceDir = archive;
        info.publicSourceDir = archive;
        try {
            // API 28 is the runtime minimum. The downloaded, verified APK is never installed.
            AssetManager assets = AssetManager.class.getDeclaredConstructor().newInstance();
            int cookie = (Integer) AssetManager.class.getMethod("addAssetPath", String.class)
                    .invoke(assets, archive);
            if (cookie == 0) throw new IOException("Cannot attach runtime resources");
            Resources original = base.getResources();
            resources = new Resources(assets, original.getDisplayMetrics(), original.getConfiguration());
        } catch (ReflectiveOperationException error) {
            throw new IOException("Cannot load runtime resources", error);
        }
    }

    // Gecko keeps this context for the entire process. An Activity's ContextImpl carries a
    // window token; retaining it makes later bindService calls fail after that Activity dies.
    @Override public Context getApplicationContext() { return getBaseContext().getApplicationContext(); }
    @Override public void registerComponentCallbacks(android.content.ComponentCallbacks callback) {
        getBaseContext().getApplicationContext().registerComponentCallbacks(callback);
    }
    @Override public void unregisterComponentCallbacks(android.content.ComponentCallbacks callback) {
        getBaseContext().getApplicationContext().unregisterComponentCallbacks(callback);
    }
    @Override public ClassLoader getClassLoader() { return loader; }
    @Override public Resources getResources() { return resources; }
    @Override public AssetManager getAssets() { return resources.getAssets(); }
    @Override public ApplicationInfo getApplicationInfo() { return info; }
    @Override public String getPackageResourcePath() { return info.publicSourceDir; }
    @Override public String getPackageCodePath() { return info.sourceDir; }
}
