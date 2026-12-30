package dev.orbit.home;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.database.Cursor;
public class KeyProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 static synchronized String key(Context c){
  SharedPreferences prefs=c.getSharedPreferences("bridge",0);
  String token=prefs.getString("token",null);
  if(token==null){
   byte[] bytes=new byte[32];new java.security.SecureRandom().nextBytes(bytes);
   token=android.util.Base64.encodeToString(bytes,11);
   prefs.edit().putString("token",token).commit();
  }
  return token;
 }
 public Bundle call(String method,String arg,Bundle extras){
  if(Binder.getCallingUid()!=2000||!"session".equals(method))throw new SecurityException();
  Bundle b=new Bundle();b.putString("session",key(getContext()));return b;
 }
 public Cursor query(Uri u,String[] a,String b,String[] c,String d){return null;}
 public String getType(Uri u){return null;}
 public Uri insert(Uri u,ContentValues v){return null;}
 public int delete(Uri u,String s,String[] a){return 0;}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
