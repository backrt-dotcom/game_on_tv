package com.backrt.gameontv;
import android.app.Service;
import android.content.Intent;
import android.os.*;
import java.util.Arrays;
import org.json.JSONObject;

/** GHCP 1 bound provider. Disk/asset snapshots never wait for network or engine download. */
public final class HomeContentService extends Service {
 private HandlerThread thread;private Handler handler;private Messenger messenger;
 @Override public void onCreate() {
  super.onCreate();thread=new HandlerThread("game_base_ghcp");thread.start();
  handler=new Handler(thread.getLooper(),request->{
   if(request.what!=1||request.replyTo==null)return true;
   String[] callers=getPackageManager().getPackagesForUid(request.sendingUid);
   if(callers==null||!Arrays.asList(callers).contains("com.gentv.tv"))return true;
   Bundle data=request.getData();
   if(data.getInt("protocolMajor",0)!=1||!(getPackageName()+"/.HomeActivity").equals(data.getString("component")))return true;
   try {
    JSONObject snapshot=GameCatalog.snapshot(GameCatalog.read(this),getPackageName(),data.getString("locale","en"),R.raw.game_base_kart_cover);
    if(Build.VERSION.SDK_INT<28)snapshot.put("items",new org.json.JSONArray());
    String json=snapshot.toString();if(json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>65536)return true;
    Message response=Message.obtain(null,2);response.arg1=request.arg1;Bundle reply=new Bundle();reply.putString("snapshot",json);response.setData(reply);request.replyTo.send(response);
   }catch(Exception unavailable){/* Host keeps its ordinary app tile on any provider failure. */}
   return true;
  });messenger=new Messenger(handler);
 }
 @Override public IBinder onBind(Intent intent){return messenger.getBinder();}
 @Override public boolean onUnbind(Intent intent){handler.removeCallbacksAndMessages(null);return super.onUnbind(intent);}
 @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);thread.quitSafely();super.onDestroy();}
}
