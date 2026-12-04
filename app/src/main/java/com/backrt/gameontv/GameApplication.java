package com.backrt.gameontv;

import android.app.Application;
import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

/** Only game processes attach the runtime; the icon and GHCP service stay lightweight. */
public final class GameApplication extends Application {
    @Override protected void attachBaseContext(Context base) {
        Context attached = base;
        String process = null;
        if (Build.VERSION.SDK_INT >= 28) process = Application.getProcessName();
        else if (Build.VERSION.SDK_INT >= 26) {
            ActivityManager.RunningAppProcessInfo info = new ActivityManager.RunningAppProcessInfo();
            ActivityManager.getMyMemoryState(info);
            process = info.processName;
        }
        if (process != null && process.startsWith(base.getPackageName() + ":")) {
            try { attached = new GamePluginContext(base); }
            catch (java.io.IOException error) {
                throw new IllegalStateException("Game runtime unavailable", error);
            }
        }
        super.attachBaseContext(attached);
    }
}
