package dev.orbit.home;
import android.animation.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Home extends FrameLayout {
 final Main a;
 final JSONObject cfg;
 final Dashboard desk;
 final Panels panels;
 final Studio studio;
 final ExecutorService io=Executors.newFixedThreadPool(2);
 final android.util.LruCache<String,Bitmap> icons=new android.util.LruCache<>(130);
 final Set<String> pending=new HashSet<>();
 final ArrayList<String> apps=new ArrayList<>(),pins=new ArrayList<>(),page=new ArrayList<>(),alerts=new ArrayList<>();
 final Map<String,String> labels=new HashMap<>();
 final String[] stock;
 ImageView background;
 Bitmap frost; int displayTone,oldTone; ValueAnimator transition;
 int generation,accent,battery,fav,light,memory;
 boolean charging,online,allowed,playing,dead;
 boolean[] switches=new boolean[7];
 String title="",artist="",notices="";
 long position,duration,stamp;
 Bitmap art;
 float u=1;
 static JSONObject object(String s){try{return new JSONObject(s);}catch(Exception e){return new JSONObject();}}
 static ArrayList<String> strings(JSONArray arr){
  ArrayList<String> out=new ArrayList<>();
  if(arr!=null)for(int i=0;i<arr.length();i++)out.add(arr.optString(i));
  return out;
 }
 static void put(JSONObject o,String k,Object value){try{o.put(k,value);}catch(JSONException ignored){}}
 JSONObject group(String name){
  JSONObject v=cfg.optJSONObject(name);
  if(v==null){v=new JSONObject();put(cfg,name,v);}return v;
 }
 Home(Main a){
  super(a);this.a=a;cfg=object(a.prefs.getString("config","{}"));
  stock=a.gallery.stock;
  List<String> hidden=strings(cfg.optJSONArray("hiddenWalls"));
  if(hidden.retainAll(Arrays.asList(stock)))put(cfg,"hiddenWalls",new JSONArray(hidden));
  pins.addAll(strings(cfg.optJSONArray("pins")));
  JSONArray pages=cfg.optJSONArray("pages");
  if(pages!=null)page.addAll(strings(pages.optJSONArray(0)));
  accent=Color.parseColor("#"+cfg.optString("iconTone","cec9ef"));
  displayTone=accent;
  panels=new Panels(this);desk=new Dashboard(this);studio=new Studio(this);addView(desk,-1,-1);
  String current=a.gallery.bundled(cfg.optString("wall","dots/skyh.jpg"));
  if(current.startsWith("dots/")&&!Arrays.asList(stock).contains(current))current=walls().get(0);
  wallpaper(current,false);
 }
 int px(float v){return Math.round(v*u);}
 protected void onSizeChanged(int w,int h,int oldW,int oldH){
  super.onSizeChanged(w,h,oldW,oldH);
  if(w>0&&h>0&&(!panels.open()||oldW!=w))u=Math.min(w/310f,getResources().getDisplayMetrics().heightPixels/310f);
 }
 void save(){
  put(cfg,"pins",new JSONArray(pins));
  JSONArray pages=cfg.optJSONArray("pages");if(pages==null)pages=new JSONArray();
  try{pages.put(0,new JSONArray(page));}catch(JSONException ignored){}
  put(cfg,"pages",pages);
  a.prefs.edit().putString("config",cfg.toString()).apply();
 }
 void appsChanged(){
  apps.clear();apps.addAll(a.entries.keySet());labels.clear();
  for(String k:apps)labels.put(k,a.entries.get(k).loadLabel(a.getPackageManager()).toString());
  java.text.Collator order=java.text.Collator.getInstance(new Locale("ru"));
  apps.sort((l,r)->order.compare(labels.get(l),labels.get(r)));
  if(!cfg.optBoolean("init")&&!apps.isEmpty()){
   for(String k:apps)if(pins.size()<5&&k.matches("(?i).*(dialer|telegram|chrome|camera|settings).*")&&!pins.contains(k))pins.add(k);
   put(cfg,"init",true);save();
  }
  notices=null;notifications(allowed,Listener.packages);desk.invalidate();
  panels.refreshApps();
 }
 Bitmap icon(String key){return icon(key,false);}
 Bitmap icon(String key,boolean notification){
  if(key==null)return null;
  ResolveInfo entry=a.entries.get(key);if(entry==null)return null;
  int color=!notification&&cfg.optBoolean("original")?0:accent;
  int shape=notification?0:cfg.optInt("shape");
  String token=key+":"+color+":"+shape;
  Bitmap cached=icons.get(token);
  if(cached!=null||dead)return cached;
  Bitmap previous=oldTone!=0&&color!=0?icons.get(key+":"+oldTone+":"+shape):null;
  if(!pending.add(token))return previous;
  io.execute(()->{
   try{
    Drawable d=entry.loadIcon(a.getPackageManager()).mutate();
    Bitmap im=Bitmap.createBitmap(112,112,Bitmap.Config.ARGB_8888);
    Canvas c=new Canvas(im);
    if(color==0){d.setBounds(0,0,112,112);d.draw(c);}
    else{
     Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
     paint.setColor(color);c.drawCircle(56,56,56,paint);
     int ink=Color.rgb(Color.red(color)/6,Color.green(color)/6,Color.blue(color)/6);
     if(key.startsWith("ru.ozon.app.android/")&&d instanceof AdaptiveIconDrawable){
      Drawable wordmark=((AdaptiveIconDrawable)d).getForeground().mutate();
      wordmark.setTint(ink);wordmark.setBounds(-6,-6,118,118);wordmark.draw(c);
     }else{
      Drawable mono=Build.VERSION.SDK_INT>=33&&d instanceof AdaptiveIconDrawable?((AdaptiveIconDrawable)d).getMonochrome():null;
      if(mono!=null){
       mono=mono.mutate();mono.setTint(ink);mono.setBounds(-18,-18,130,130);mono.draw(c);
      }
      if(mono==null||!IconPalette.useful(im,color))IconPalette.draw(im,d,color);
     }
    }
    if(shape!=0){
     Bitmap mask=Bitmap.createBitmap(112,112,Bitmap.Config.ARGB_8888);
     Canvas mc=new Canvas(mask);Paint brush=new Paint(3);
     brush.setColor(color==0?Color.WHITE:color);
     Path outline=new Path();
     if(shape==1)outline.addRoundRect(0,0,112,112,25,25,Path.Direction.CW);
     else if(shape==2){
      for(int i=0;i<96;i++){
       double t=i*Math.PI/48,x=Math.cos(t),y=Math.sin(t);
       float xx=(float)(56+56*Math.copySign(Math.sqrt(Math.abs(x)),x));
       float yy=(float)(56+56*Math.copySign(Math.sqrt(Math.abs(y)),y));
       if(i==0)outline.moveTo(xx,yy);else outline.lineTo(xx,yy);
      }outline.close();
     }else outline.addCircle(56,56,56,Path.Direction.CW);
     mc.drawPath(outline,brush);
     brush.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
     mc.drawBitmap(im,0,0,brush);im=mask;
    }
    icons.put(token,im);
   }catch(RuntimeException ignored){}
   post(()->{pending.remove(token);desk.invalidate();panels.iconReady(key);});
  });
  return previous;
 }
 void launch(String key,RectF bounds){
  if(!a.entries.containsKey(key))return;
  JSONObject counts=group("count");put(counts,key,counts.optInt(key)+1);save();
  a.openApp(key,bounds);
 }
 List<String> walls(){
  ArrayList<String> all=new ArrayList<>();
  try{all.addAll(strings(new JSONArray(a.gallery.list())));}catch(Exception ignored){}
  List<String> hidden=strings(cfg.optJSONArray("hiddenWalls"));
  for(String k:stock)if(!hidden.contains(k))all.add(k);
  return all;
 }
 Bitmap read(String key,int sample)throws IOException{
  try(InputStream in=key.startsWith("dots/")?a.getAssets().open(key):a.gallery.open(key)){
   BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=sample;
   Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IOException();return b;
  }
 }
 int extract(Bitmap b){
  Bitmap mini=Bitmap.createScaledBitmap(b,24,24,true);
  double[] sum=new double[3];double weight=0;
  for(int y=0;y<24;y++)for(int x=0;x<24;x++){
   int c=mini.getPixel(x,y),r=Color.red(c),g=Color.green(c),v=Color.blue(c);
   double w=1+Math.max(r,Math.max(g,v))-Math.min(r,Math.min(g,v));
   weight+=w;sum[0]+=r*w;sum[1]+=g*w;sum[2]+=v*w;
  }
  double min=Math.min(sum[0],Math.min(sum[1],sum[2])),max=Math.max(sum[0],Math.max(sum[1],sum[2]));
  int rgb=0;for(double n:sum)rgb=rgb*256+189+(int)Math.round(58*(n-min)/(max-min+3*weight));
  return 0xff000000|rgb;
 }
 void sync(boolean force){
  boolean home=cfg.optBoolean("syncHome",true);
  WallSync.request(a.getApplicationContext(),a.gallery,home?cfg.optString("wall"):"",home&&cfg.optBoolean("syncLock"),force);
  int style=cfg.optInt("themeStyle");
  if(style!=4)WallSync.palette(a.getApplicationContext(),style,accent&0xffffff,false);
 }
 void wallpaper(String key,boolean animate){
  int token=++generation;
  io.execute(()->{
   try{
    Bitmap b=read(key,1);int tone=extract(b);
    Bitmap blurred=Studio.blur(b);
    post(()->{
     if(dead||token!=generation)return;
     ImageView old=background,next=new ImageView(a);background=next;
     next.setScaleType(ImageView.ScaleType.CENTER_CROP);next.setImageBitmap(b);
     addView(next,indexOfChild(desk),new LayoutParams(-1,-1));
     frost=blurred;
     if(transition!=null)transition.cancel();
     oldTone=accent;
     if(animate||!cfg.has("iconTone"))accent=tone;
     put(cfg,"iconTone",String.format(Locale.ROOT,"%06x",accent&0xffffff));put(cfg,"wall",key);save();desk.invalidate();
     if(old!=null&&animate){
      int x=getWidth()/2,y=getHeight()/2;
      Animator reveal=ViewAnimationUtils.createCircularReveal(next,x,y,0,(float)Math.hypot(x,y)+3);
      reveal.setDuration(720);reveal.setInterpolator(new android.view.animation.PathInterpolator(.35f,0,.15f,1));
      reveal.addListener(new AnimatorListenerAdapter(){public void onAnimationEnd(Animator v){removeView(old);if(!dead&&generation==token)sync(true);}});
      transition=ValueAnimator.ofArgb(displayTone,accent);
      transition.setDuration(720);transition.setInterpolator(reveal.getInterpolator());
      transition.addUpdateListener(v->{displayTone=(int)v.getAnimatedValue();desk.invalidate();});
      transition.start();reveal.start();
     }else{displayTone=accent;if(old!=null)removeView(old);sync(animate);}
    });
   }catch(IOException e){post(()->{if(token==generation&&!dead){if(background==null&&!key.equals(stock[0]))wallpaper(stock[0],true);else a.note("Не удалось открыть фон");}});}
  });
 }
 void imported(JSONArray ids,int failed){
  List<String> hidden=strings(cfg.optJSONArray("hiddenWalls"));
  if(hidden.removeAll(strings(ids))){put(cfg,"hiddenWalls",new JSONArray(hidden));save();}
  if(ids.length()==1&&failed==0){close(false);wallpaper(ids.optString(0),true);}
  else{panels.settings();if(failed>0)a.note("Не удалось импортировать: "+failed);}
 }
 void notifications(boolean ok,String json){
  allowed=ok;
  if(!ok)json="[]";
  if(json.equals(notices))return;
  notices=json;alerts.clear();
  try{for(String pkg:strings(new JSONArray(json)))for(String k:apps)if(k.startsWith(pkg+"/")){alerts.add(k);break;}}catch(Exception ignored){}
  desk.invalidate();
 }
 void controls(boolean linked,boolean wifi,boolean bt,boolean rotate,boolean auto,boolean flash,int value){
  switches=new boolean[]{linked,wifi,bt,false,rotate,auto,flash};light=value;
  panels.refreshControls();desk.invalidate();
 }
 final Runnable hide=()->clearMusic();
 boolean hiding;
 void clearMusic(){title=artist="";position=duration=0;art=null;playing=false;hiding=false;fav=0;desk.invalidate();}
 void noMusic(){if(!hiding&&!title.isEmpty()){hiding=true;postDelayed(hide,5500);}}
 void media(String song,String who,boolean on,Bitmap cover,long pos,long dur,int saved){
  removeCallbacks(hide);hiding=false;
  if(fav!=saved&&song.equals(title))desk.pulse=SystemClock.uptimeMillis();
  title=song;artist=who;playing=on;art=cover;position=pos;duration=dur;fav=saved;stamp=SystemClock.elapsedRealtime();desk.invalidate();
 }
 void close(boolean animate){panels.close(animate);desk.finishEdit();}
 void back(){if(!panels.back())desk.finishEdit();}
 void resume(boolean fromApp){
  // Android already animates the return. Keep the launcher visible from frame one.
  if(fromApp)close(false);
  desk.invalidate();
 }
 void dispose(){dead=true;if(transition!=null)transition.cancel();removeCallbacks(hide);io.shutdownNow();}
}
