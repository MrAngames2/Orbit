package dev.orbit.home;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import org.json.JSONArray;
import java.security.*;

final class Gallery {
 private final Context context;
 private final File dir;
 final String[] stock;
 private final Map<String,String> bundled=new HashMap<>();
 Gallery(Context c){
  context=c.getApplicationContext();dir=context.getFilesDir();
  List<String> entries=new ArrayList<>();
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(context.getAssets().open("walls.txt"),"UTF-8"))){
   for(String line;(line=reader.readLine())!=null;){
    String[] fields=line.split(" ");
    entries.add(fields[0]);
    bundled.put("photo-"+fields[1],fields[0]);
   }
  }catch(IOException e){throw new IllegalStateException("Missing wallpaper list",e);}
  stock=entries.toArray(new String[0]);
  // The original importer used a fixed filename, so compare its contents once.
  if(file("custom").isFile()){
   try(InputStream in=open("custom")){
    MessageDigest digest=MessageDigest.getInstance("SHA-256");
    byte[] buffer=new byte[8192];
    for(int n;(n=in.read(buffer))!=-1;)digest.update(buffer,0,n);
    String match=bundled.get(photoId(digest));
    if(match!=null)bundled.put("custom",match);
   }catch(IOException|NoSuchAlgorithmException ignored){}
  }
 }
 private static String photoId(MessageDigest digest){
  StringBuilder name=new StringBuilder("photo-");
  for(byte x:digest.digest())name.append(String.format(Locale.ROOT,"%02x",x&255));
  return name.toString();
 }
 String bundled(String key){return bundled.getOrDefault(key,key);}
 private boolean valid(String name){return name.equals("custom")||name.matches("photo-[0-9a-f]{64}");}
 private File file(String name){if(!valid(name))throw new IllegalArgumentException();return new File(dir,name+".jpg");}
 String list(){
  File[] files=dir.listFiles();
  JSONArray arr=new JSONArray();
  if(files!=null){
   Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
   for(File f:files){
    String n=f.getName();if(!n.endsWith(".jpg"))continue;
    String key=n.substring(0,n.length()-4);
    if(valid(key)&&!bundled.containsKey(key))arr.put(key);
   }
  }
  return arr.toString();
 }
 boolean remove(String key){return valid(key)&&file(key).delete();}
 InputStream open(String key)throws IOException{return new FileInputStream(file(key));}
 String add(Uri uri)throws Exception{
  if(!"content".equals(uri.getScheme()))throw new IOException();
  Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.getContentResolver(),uri),(decoder,info,source)->{
   int w=info.getSize().getWidth(),h=info.getSize().getHeight();
   double scale=Math.min(1,2560.0/Math.max(w,h));
   decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
   decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
  });
  File tmp=File.createTempFile("import-",".tmp",dir);
  try{
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   try(DigestOutputStream stream=new DigestOutputStream(new FileOutputStream(tmp),digest)){
    if(!b.compress(Bitmap.CompressFormat.JPEG,94,stream))throw new IOException();
   }
   String id=photoId(digest);
   if(bundled.containsKey(id))return bundled.get(id);
   File dest=file(id);
   if(!dest.exists()&&!tmp.renameTo(dest))throw new IOException();
   return id;
  }finally{b.recycle();tmp.delete();}
 }
}
