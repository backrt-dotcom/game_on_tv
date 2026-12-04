package com.backrt.gameontv;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class AppUpdateManifestTest {
    private final String certificate = repeat('a',64);
    private static String repeat(char c,int count){return new String(new char[count]).replace('\0',c);}
    private JSONObject release()throws Exception {
        return new JSONObject().put("packageName","com.backrt.gameontv").put("versionCode",2).put("versionName","1.0.1")
                .put("url",AppUpdateManifest.RELEASES+"gameontv-v1.0.1/gameontv-1.0.1.apk")
                .put("sha256",repeat('b',64)).put("signingCertificateSha256",certificate).put("minSdk",21)
                .put("sizeBytes",64000).put("forceUpdate",false).put("minSupportedVersionCode",0);
    }
    private AppUpdateManifest parse(JSONObject json)throws Exception {return new AppUpdateManifest(json,"com.backrt.gameontv",certificate,28,1);}
    private void reject(JSONObject json)throws Exception {try{parse(json);fail("Invalid release accepted");}catch(java.io.IOException expected){}}
    @Test public void githubReleaseUsesIndependentAppIdentity()throws Exception {
        AppUpdateManifest m=parse(release());assertEquals(2,m.version);assertFalse(m.required);
        assertEquals("https://raw.githubusercontent.com/backrt-dotcom/game_on_tv/update-manifest/gameontv/config.json",AppUpdateManifest.URL);
    }
    @Test public void rejectsOldDesktopPackageAndCertificate()throws Exception {
        reject(release().put("packageName","com.gentv.tv"));
        reject(release().put("signingCertificateSha256",repeat('c',64)));
    }
    @Test public void rejectsOtherServersRepositoriesAndMislabelledAssets()throws Exception {
        String proper=release().getString("url");
        for(String url:new String[]{proper.replace("https:","http:"),proper.replace("backrt-dotcom","someone"),
                proper.replace("github.com","github.com.attacker.example"),proper+"?redirect=x",proper+"#x",
                proper.replace("1.0.1.apk","1.0.2.apk"),"https://api.example.org/tv/releases/gameontv.apk"})
            reject(release().put("url",url));
    }
    @Test public void rejectsInvalidSizeSdkHashAndVersion()throws Exception {
        reject(release().put("sizeBytes",0));reject(release().put("sizeBytes",AppUpdateManifest.MAX_BYTES+1));
        reject(release().put("minSdk",29));reject(release().put("sha256","abc"));
        reject(release().put("versionCode",0));reject(release().put("versionCode",2147483648L));
        reject(release().put("minSupportedVersionCode",3));
    }
    @Test public void updatePolicyCannotForceCurrentOrOlderVersion()throws Exception {
        assertTrue(parse(release().put("forceUpdate",true)).required);
        assertTrue(parse(release().put("minSupportedVersionCode",2)).required);
        assertFalse(parse(release().put("forceUpdate",true).put("versionCode",1)).required);
    }
}
