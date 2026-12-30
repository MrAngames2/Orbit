package dev.orbit.home;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.OpenableColumns;
import java.io.*;
import org.json.JSONObject;

public final class PaletteProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 public Bundle call(String method,String arg,Bundle extras){
  if(!"tone".equals(method)||!"com.exteragram.messenger".equals(getCallingPackage()))return null;
  Bundle result=new Bundle();
  try{
   String json=getContext().getSharedPreferences("Main",0).getString("config","{}");
   String tone=new JSONObject(json).optString("iconTone","");
   if(tone.matches("[a-f0-9]{6}"))result.putString("rgb",tone);
  }catch(org.json.JSONException ignored){}
  return result;
 }
 private boolean plugin(Uri uri){return "/Orbit.plugin".equals(uri.getPath());}
 public String getType(Uri uri){return plugin(uri)?"application/octet-stream":null;}
 public Cursor query(Uri uri,String[] projection,String where,String[] args,String order){
  if(!plugin(uri))return null;
  MatrixCursor c=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});
  try(InputStream in=getContext().getAssets().open("Orbit.plugin")){
   c.addRow(new Object[]{"Orbit.plugin",in.available()});
  }catch(IOException ignored){}
  return c;
 }
 public synchronized ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!plugin(uri)||!"r".equals(mode))throw new FileNotFoundException();
  File f=new File(getContext().getCacheDir(),"Orbit.plugin");
  try(InputStream in=getContext().getAssets().open("Orbit.plugin");FileOutputStream out=new FileOutputStream(f)){
   byte[] buf=new byte[8192]; int n;
   while((n=in.read(buf))!=-1)out.write(buf,0,n);
  }catch(IOException e){throw new FileNotFoundException();}
  return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){return 0;}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
