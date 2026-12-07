package com.backrt.gameontv;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
public class GameCatalogTest {
 private JSONObject game(String id)throws Exception {return new JSONObject().put("id",id).put("title","卡丁车").put("titleEn","Kart").put("description","游戏").put("packageName","com.backrt.gameontv."+id+".plugin").put("entryClass","com.backrt.gameontv."+id+".Entry");}
 private JSONObject catalog(int count)throws Exception {JSONArray a=new JSONArray();for(int i=0;i<count;i++)a.put(game(i==0?"kart":"game"+i));return new JSONObject().put("schemaVersion",1).put("games",a);}
 private JSONObject parse(JSONObject c)throws Exception{return GameCatalog.parse(c.toString().getBytes(StandardCharsets.UTF_8));}
 @Test public void cardsAreGHCPPublicAndLimitedToSix()throws Exception {
  JSONObject s=GameCatalog.snapshot(parse(catalog(8)),"com.backrt.gameontv","zh-CN",123);
  assertEquals(1,s.getInt("protocolMajor"));assertEquals("public",s.getString("privacy"));assertEquals("media_row",s.getString("template"));assertEquals(6,s.getJSONArray("items").length());
  JSONObject first=s.getJSONArray("items").getJSONObject(0);assertEquals("play:kart",first.getString("actionId"));assertEquals("com.backrt.gameontv/.HomeActivity",first.getString("activity"));assertEquals("android.resource://com.backrt.gameontv/123",first.getString("image"));assertFalse(s.has("background"));
 }
 @Test public void actionCannotInjectUrlsOrUnknownGames()throws Exception {
  JSONObject c=parse(catalog(1));assertEquals("kart",GameCatalog.actionGame(c,"play:kart"));
  for(String bad:new String[]{"https://example.org/","play:../kart","play:unknown","kart","play:Kart"})assertNull(GameCatalog.actionGame(c,bad));assertNull(GameCatalog.actionGame(c,null));
 }
 @Test public void catalogRejectsDuplicateAndForeignIdentity()throws Exception {
  JSONObject c=catalog(1);c.getJSONArray("games").put(game("kart"));reject(c);
  c=catalog(1);c.getJSONArray("games").getJSONObject(0).put("packageName","com.other.app");reject(c);
  c=catalog(1);c.getJSONArray("games").getJSONObject(0).put("title","bad\ntext");reject(c);
 }
 @Test public void sharedPluginHasIndependentGameActions()throws Exception {
  JSONObject c=catalog(1),snake=game("snake");
  snake.put("pluginId","arcade").put("packageName","com.backrt.gameontv.arcade.plugin")
   .put("entryClass","com.backrt.gameontv.arcade.ArcadeGamePlugin$Snake");
  c.getJSONArray("games").put(snake);
  JSONObject parsed=parse(c);
  assertEquals("snake",GameCatalog.actionGame(parsed,"play:snake"));
  assertEquals("kart",GameCatalog.actionGame(parsed,"play:kart"));
 }
 private void reject(JSONObject c)throws Exception {try{parse(c);fail("Invalid catalog accepted");}catch(java.io.IOException expected){}}
}
