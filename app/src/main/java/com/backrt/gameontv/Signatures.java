package com.backrt.gameontv;
import android.content.Context;
import android.content.pm.PackageManager;
import java.security.MessageDigest;
final class Signatures {
 static String hex(byte[] bytes) { StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString(); }
 @SuppressWarnings("deprecation") static String certificate(Context c) throws Exception {
  android.content.pm.Signature[] s=c.getPackageManager().getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNATURES).signatures;
  if(s==null||s.length!=1)throw new SecurityException("One app signer required");
  return hex(MessageDigest.getInstance("SHA-256").digest(s[0].toByteArray()));
 }
}
