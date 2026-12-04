package com.backrt.gameontv;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public final class BrowserPolicyTest {
    @Test public void choosesEngineForAndroidEightThroughThirteen() {
        assertFalse(BrowserPolicy.useDownloadedBrowser(25, true));
        assertTrue(BrowserPolicy.useDownloadedBrowser(26, true));
        assertTrue(BrowserPolicy.useDownloadedBrowser(33, true));
        assertFalse(BrowserPolicy.useDownloadedBrowser(34, true));
        assertFalse(BrowserPolicy.useDownloadedBrowser(33, false));
    }
}
