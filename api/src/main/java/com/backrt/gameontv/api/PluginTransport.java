package com.backrt.gameontv.api;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Shared bounded transport. HTTP loopback is exclusively for debug integration tests. */
public final class PluginTransport {
 private PluginTransport() {}
 public static boolean allowed(String value) {
  try {
   URI u = URI.create(value);
   for(String part:u.getPath()==null?new String[0]:u.getPath().split("/"))if(part.equals("..")||part.equals("."))return false;
   return u.getHost()!=null && u.getUserInfo()==null && u.getFragment()==null
    && ("https".equals(u.getScheme()) || BuildConfig.DEBUG && "http".equals(u.getScheme())
      && ("127.0.0.1".equals(u.getHost()) || "localhost".equals(u.getHost())));
  } catch (RuntimeException invalid) { return false; }
 }
 public static String base(String value) throws IOException {
  if (value==null || value.isEmpty()) return "";
  if (!allowed(value) || !value.endsWith("/") || URI.create(value).getQuery()!=null) throw new IOException("Invalid component service base");
  return value;
 }
 public static HttpURLConnection open(String value) throws IOException {
  for (int i=0;i<5;i++) {
   if (!allowed(value)) throw new IOException("HTTPS component address required");
   URI origin=URI.create(value);
   HttpURLConnection c=(HttpURLConnection)origin.toURL().openConnection();
   c.setConnectTimeout(8000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);
   c.setRequestProperty("User-Agent","GameOnTV-Games/1");
   int status;
   try { status=c.getResponseCode(); } catch(IOException error) { c.disconnect();throw error; }
   if (status==200) return c;
   String location=c.getHeaderField("Location");c.disconnect();
   if (location==null || !(status==301||status==302||status==303||status==307||status==308)) throw new IOException("Component HTTP "+status);
   URI next=origin.resolve(location);String h=next.getHost();
   boolean same=origin.getScheme().equals(next.getScheme()) && origin.getHost().equals(h) && origin.getPort()==next.getPort();
   boolean github="https".equals(next.getScheme()) && ("github.com".equals(origin.getHost())||"release-assets.githubusercontent.com".equals(origin.getHost())||"objects.githubusercontent.com".equals(origin.getHost()))
      && ("release-assets.githubusercontent.com".equals(h)||"objects.githubusercontent.com".equals(h));
   if (!same&&!github) throw new IOException("Unexpected component redirect");
   value=next.toString();
  }
  throw new IOException("Too many component redirects");
 }
 public static byte[] read(InputStream stream,int max) throws IOException {
  try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()) {
   byte[] bytes=new byte[8192];int count;
   while((count=in.read(bytes))!=-1) { if(out.size()+count>max) throw new IOException("Response too large");out.write(bytes,0,count); }
   return out.toByteArray();
  }
 }
 public interface Validator { void validate(JSONObject value) throws Exception; }
 public static JSONObject json(String primary,String fallback,String path,Validator validator) throws Exception {
  Exception first=null;
  for(String base:new String[]{primary,fallback}) {
   if(base==null||base.isEmpty())continue;
   HttpURLConnection c=null;
   try { c=open(base(base)+path);JSONObject value=new JSONObject(new String(read(c.getInputStream(),131072),StandardCharsets.UTF_8));validator.validate(value);return value; }
   catch(Exception error) { if(first==null)first=error;else error.addSuppressed(first);first=error; }
   finally { if(c!=null)c.disconnect(); }
  }
  throw first==null ? new IOException("Component service is not configured") : first;
 }
}
