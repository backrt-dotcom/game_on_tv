package com.backrt.gameontv;
import android.content.*;
import java.net.HttpURLConnection;
import java.util.concurrent.*;
import org.json.JSONObject;
import com.backrt.gameontv.api.PluginTransport;
final class RuntimeUpdates {
 static final ExecutorService IO=Executors.newFixedThreadPool(2);
 static String apiBase(Context c) { return BuildConfig.DEBUG ? c.getSharedPreferences("game_base_network",0).getString("testBase",BuildConfig.GITHUB_COMPONENT_BASE_URL) : BuildConfig.GITHUB_COMPONENT_BASE_URL; }
 // Kept empty for compatibility with already downloaded host API 3 components.
 static String backupBase(Context c) { return ""; }
 static void configure(Context c,Intent intent) {
  if(BuildConfig.DEBUG&&intent.getBooleanExtra("gameontv.test.clear",false)) c.getSharedPreferences("game_base_network",0).edit().remove("testBase").apply();
  String test=intent.getStringExtra("gameontv.test.base");
  if(BuildConfig.DEBUG&&test!=null&&test.matches("http://127\\.0\\.0\\.1:[0-9]+/")) c.getSharedPreferences("game_base_network",0).edit().putString("testBase",test).apply();
 }
 static HttpURLConnection open(String url) throws java.io.IOException { return PluginTransport.open(url); }
 static JSONObject gameManifest(Context c,String abi) throws Exception {
  return PluginTransport.json(apiBase(c),backupBase(c),"runtime/"+abi+"/manifest.json",m->{
   if(!c.getPackageName().equals(m.getString("hostPackageName"))||!"com.backrt.gameontv.runtime".equals(m.getString("packageName"))
    ||!abi.equals(m.getString("abi"))||!GamePluginVersion.compatible(m.getLong("versionCode"),m.getInt("hostApiVersion"),m.getLong("minHostVersionCode"),m.getLong("maxHostVersionCode"),BuildConfig.VERSION_CODE)
    ||!Signatures.certificate(c).equalsIgnoreCase(m.getString("signingCertificateSha256")))throw new SecurityException("Incompatible runtime manifest");
   JSONObject p=m.getJSONObject("plugin");if(p.getLong("sizeBytes")<=0||p.getLong("sizeBytes")>180L*1024*1024||!p.getString("sha256").matches("[a-fA-F0-9]{64}")||!PluginTransport.allowed(p.getString("url")))throw new SecurityException("Invalid runtime asset");
  });
 }
}
