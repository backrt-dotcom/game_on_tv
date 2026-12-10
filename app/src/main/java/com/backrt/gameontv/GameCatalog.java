package com.backrt.gameontv;
import android.content.Context;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.backrt.gameontv.api.PluginTransport;

/** Public game metadata only; no player account or private history is exposed through GHCP. */
final class GameCatalog {
 static final String ACTION_ID="com.gentv.tv.home.ACTION_ID";
 static JSONObject read(Context c) throws Exception {
  JSONObject bundled=parse(PluginTransport.read(c.getAssets().open("game_base_catalog.json"),131072));
  File file=new File(c.getFilesDir(),"game-content/catalog.json");
  if(file.isFile())try {
   JSONObject saved=parse(PluginTransport.read(new FileInputStream(file),131072));
   if(saved.optLong("catalogRevision",0)>=bundled.optLong("catalogRevision",0))return saved;
  }catch(Exception ignored){}
  return bundled;
 }
 static JSONObject parse(byte[] bytes)throws Exception {
  JSONObject root=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
  if(root.getInt("schemaVersion")!=1)throw new IOException("Unknown catalog schema");
  JSONArray games=root.getJSONArray("games");if(games.length()>100)throw new IOException("Catalog too large");
  Set<String> ids=new HashSet<>();
  for(int i=0;i<games.length();i++) {
   JSONObject g=games.getJSONObject(i);String id=g.getString("id"),pluginId=g.optString("pluginId",id);
   if(!id.matches("[a-z][a-z0-9_]{0,31}")||!pluginId.matches("[a-z][a-z0-9_]{0,31}")||!ids.add(id)
     ||!g.getString("packageName").equals("com.backrt.gameontv."+pluginId+".plugin")
     ||!g.getString("entryClass").startsWith("com.backrt.gameontv."+pluginId+"."))throw new IOException("Invalid game identity");
   text(g.getString("title"),80);text(g.getString("titleEn"),80);
   text(g.optString("description"),160);text(g.optString("descriptionEn"),160);
   text(g.optString("detail"),600);text(g.optString("detailEn"),600);
   text(g.optString("controls"),160);text(g.optString("controlsEn"),160);
   text(g.optString("genre"),40);text(g.optString("genreEn"),40);
   if(!g.optString("category","arcade").matches("racing|action|shooter|arcade|puzzle|sports|strategy|rpg|retro"))
    throw new IOException("Invalid game category");
  }
  return root;
 }
 private static void text(String value,int maximum)throws IOException {
  if(value.length()>maximum)throw new IOException("Catalog text too long");
  for(int i=0;i<value.length();i++) {char c=value.charAt(i);if(Character.isISOControl(c)||c>=0x202a&&c<=0x202e||c>=0x2066&&c<=0x2069)throw new IOException("Invalid catalog text");}
 }
 static String actionGame(Context c,String action) {
  if(action==null||!action.matches("play:[a-z][a-z0-9_]{0,31}"))return null;
  try {return actionGame(read(c),action);}catch(Exception invalid){return null;}
 }
 static String actionGame(JSONObject catalog,String action)throws Exception {
  if(action==null||!action.matches("play:[a-z][a-z0-9_]{0,31}"))return null;
  String id=action.substring(5);JSONArray games=catalog.getJSONArray("games");
  for(int i=0;i<games.length();i++)if(id.equals(games.getJSONObject(i).getString("id")))return id;
  return null;
 }
 static JSONObject snapshot(JSONObject catalog,String packageName,String locale,int coverResource)throws Exception {
  boolean zh=locale.startsWith("zh");JSONArray items=new JSONArray(),games=catalog.getJSONArray("games");
  for(int i=0;i<Math.min(6,games.length());i++) {
   JSONObject g=games.getJSONObject(i);String id=g.getString("id");
   items.put(new JSONObject().put("id",id).put("title",g.getString(zh?"title":"titleEn"))
    .put("subtitle",g.optString(zh?"description":"descriptionEn"))
    .put("activity",packageName+"/.HomeActivity").put("actionId","play:"+id));
   if("kart".equals(id))items.getJSONObject(items.length()-1).put("image","android.resource://"+packageName+"/"+coverResource);
  }
  return new JSONObject().put("protocolMajor",1).put("snapshotId","games-"+Integer.toHexString(catalog.toString().hashCode()))
    .put("template","media_row").put("title",zh?"Game on TV":"GameOnTV Games").put("privacy","public").put("ttlSeconds",60).put("items",items);
 }
}
