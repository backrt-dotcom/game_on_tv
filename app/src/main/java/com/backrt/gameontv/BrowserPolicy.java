package com.backrt.gameontv;

/** Chooses the browser from the Android release and available CPU package. */
final class BrowserPolicy {
    private BrowserPolicy() { }

    static boolean useDownloadedBrowser(int sdk, boolean supportedAbi) {
        return sdk >= 26 && sdk < 34 && supportedAbi;
    }
}
