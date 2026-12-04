package com.backrt.gameontv.runtime;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import com.backrt.gameontv.api.PluginTransport;
final class GameNetwork {
 final String api,fallback;
 GameNetwork(String api,String fallback)throws IOException {this.api=PluginTransport.base(api);this.fallback=PluginTransport.base(fallback);}
 interface Validator { void validate(JSONObject value)throws Exception; }
 JSONObject catalog()throws Exception { return PluginTransport.json(api,fallback,"catalog.json",v->GameListing.parse(v)); }
 JSONObject manifest(String id,Validator validator)throws Exception {
  if(!GameListing.validId(id))throw new IOException("Invalid game ID");
  return PluginTransport.json(api,fallback,"games/"+id+"/manifest.json",validator::validate);
 }
 static HttpURLConnection connect(String value)throws IOException{return PluginTransport.open(value);}
 static HttpURLConnection download(String value)throws IOException{return PluginTransport.open(value);}
 static byte[] read(InputStream stream,int max)throws IOException{return PluginTransport.read(stream,max);}
}
