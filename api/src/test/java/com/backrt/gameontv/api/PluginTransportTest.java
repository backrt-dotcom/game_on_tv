package com.backrt.gameontv.api;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
public class PluginTransportTest {
 @Test public void failedOrInvalidPrimaryImmediatelyUsesBackup()throws Exception {
  java.net.ServerSocket server=new java.net.ServerSocket(0,8,java.net.InetAddress.getByName("127.0.0.1"));
  java.util.List<String> calls=java.util.Collections.synchronizedList(new java.util.ArrayList<>());
  Thread responder=new Thread(()->{
   while(!server.isClosed())try(java.net.Socket socket=server.accept()) {
    socket.setSoTimeout(3000);
    BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream(),java.nio.charset.StandardCharsets.US_ASCII));
    String path=in.readLine().split(" ")[1];calls.add(path);
    String line;while((line=in.readLine())!=null&&!line.isEmpty()){}
    byte[] bytes=(path.startsWith("/invalid/")?"{\"api\":99}":"{\"api\":3}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
    OutputStream out=socket.getOutputStream();
    out.write(("HTTP/1.1 "+(path.startsWith("/failed/")?"503 Unavailable":"200 OK")+"\r\nConnection: close\r\nContent-Length: "+bytes.length+"\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    out.write(bytes);out.flush();
   }catch(IOException closed){if(!server.isClosed())throw new java.io.UncheckedIOException(closed);}
  });
  responder.setDaemon(true);responder.start();
  try {
   String base="http://127.0.0.1:"+server.getLocalPort()+"/";
   PluginTransport.Validator validator=value->{if(value.getInt("api")!=3)throw new SecurityException("Wrong contract");};
   assertEquals(3,PluginTransport.json(base+"failed/",base+"backup/","manifest.json",validator).getInt("api"));
   assertEquals(java.util.Arrays.asList("/failed/manifest.json","/backup/manifest.json"),calls);
   calls.clear();
   assertEquals(3,PluginTransport.json(base+"invalid/",base+"backup/","manifest.json",validator).getInt("api"));
   assertEquals(java.util.Arrays.asList("/invalid/manifest.json","/backup/manifest.json"),calls);
   calls.clear();
   PluginTransport.json(base+"valid/",base+"backup/","manifest.json",validator);
   assertEquals(java.util.Collections.singletonList("/valid/manifest.json"),calls);
  }finally{server.close();responder.join(1000);}
 }
 @Test public void productionUrlsAndTraversalAreChecked() {
  assertTrue(PluginTransport.allowed("https://example.org/games/kart.apk"));
  for(String bad:new String[]{"http://example.org/game.apk","file:///tmp/game.apk","https://user:pass@example.org/game.apk","https://example.org/game.apk#x","https://example.org/a/../game.apk","https://example.org/a/%2e%2e/game.apk"})assertFalse(bad,PluginTransport.allowed(bad));
 }
 @Test public void onlyDebugAllowsHttpLoopback() {assertEquals(BuildConfig.DEBUG,PluginTransport.allowed("http://127.0.0.1:12345/"));}
 @Test public void responseReadIsBounded()throws Exception {
  assertArrayEquals(new byte[]{1,2},PluginTransport.read(new ByteArrayInputStream(new byte[]{1,2}),2));
  try{PluginTransport.read(new ByteArrayInputStream(new byte[3]),2);fail();}catch(IOException expected){}
 }
}
