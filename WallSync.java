package dev.orbit.home;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

final class WallSync {
 private static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static final AtomicInteger revision=new AtomicInteger();
 private static final AtomicInteger colors=new AtomicInteger();
 static void palette(Context ctx,int style,int rgb,boolean manual){
  if(style<0||style>4||rgb<0||rgb>0xffffff)return;
  int token=colors.incrementAndGet();
  worker.execute(()->{
   if(token!=colors.get())return;
   if(!Control.send(KeyProvider.key(ctx),20+style,rgb)&&manual){
    new Handler(Looper.getMainLooper()).post(()->Toast.makeText(ctx,"Для палитры нужна служба Orbit через ADB",Toast.LENGTH_LONG).show());
   }
  });
 }
 static void request(Context context,Gallery gallery,String key,boolean lock,boolean force){
  int token=revision.incrementAndGet();
  if(key==null||key.isEmpty())return;
  worker.execute(()->{
   if(token!=revision.get())return;
   WallpaperManager wm=context.getSystemService(WallpaperManager.class);
   SharedPreferences prefs=context.getSharedPreferences("wall-sync",0);
   int target=WallpaperManager.FLAG_SYSTEM;
   try{
    for(int i=0;i<(lock?2:1);i++){
     target=i==0?WallpaperManager.FLAG_SYSTEM:WallpaperManager.FLAG_LOCK;
     if(token!=revision.get())return;
     if(key.equals(prefs.getString("key"+target,"")) &&
       (!force || wm.getWallpaperId(target)==prefs.getInt("id"+target,-1)))continue;
     if(!wm.isWallpaperSupported()||!wm.isSetWallpaperAllowed())throw new IOException();
     try(InputStream in=key.matches("dots/[a-z]+[.]jpg")?context.getAssets().open(key):gallery.open(key)){
      if(token!=revision.get())return;
      int id=wm.setStream(in,null,false,target);
      if(id<=0)throw new IOException();
      prefs.edit().putString("key"+target,key).putInt("id"+target,id).apply();
     }
    }
   }catch(IOException|RuntimeException err){
    android.util.Log.w("Orbit","Wallpaper sync failed",err);
    String msg=target==WallpaperManager.FLAG_LOCK?"Не удалось обновить экран блокировки":"Не удалось применить обои Android";
    new Handler(Looper.getMainLooper()).post(()->{
     if(token==revision.get())Toast.makeText(context,msg,Toast.LENGTH_SHORT).show();
    });
   }
  });
 }
}
