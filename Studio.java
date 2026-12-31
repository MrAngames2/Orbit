package dev.orbit.home;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class Studio {
 final Home h;
 final Main a;
 final Panels ui;
 final JSONObject cfg;
 final Cards cards;
 Studio(Home home){
  h=home;a=h.a;ui=h.panels;cfg=h.cfg;cards=new Cards(h);
 }
 // Blur at wallpaper load time. Never allocate a full-resolution copy on a frame.
 static Bitmap blur(Bitmap src){
  float k=Math.min(1,180f/Math.max(src.getWidth(),src.getHeight()));
  int w=Math.max(1,Math.round(src.getWidth()*k)),ht=Math.max(1,Math.round(src.getHeight()*k));
  Bitmap small=Bitmap.createScaledBitmap(src,w,ht,true);
  int[] in=new int[w*ht],out=new int[w*ht];
  small.getPixels(in,0,w,0,0,w,ht);
  for(int pass=0;pass<4;pass++){
   for(int y=0;y<ht;y++)for(int x=0;x<w;x++){
    int r=0,g=0,b=0;
    for(int i=-2;i<=2;i++){
     int px=pass%2==0?Math.min(w-1,Math.max(0,x+i)):x;
     int py=pass%2==1?Math.min(ht-1,Math.max(0,y+i)):y;
     int c=in[py*w+px];r+=Color.red(c);g+=Color.green(c);b+=Color.blue(c);
    }
    out[y*w+x]=Color.rgb(r/5,g/5,b/5);
   }
   int[] tmp=in;in=out;out=tmp;
  }
  return Bitmap.createBitmap(in,w,ht,Bitmap.Config.ARGB_8888);
 }
 void save(String key,Object value){Home.put(cfg,key,value);h.save();h.desk.invalidate();}
 void choice(String title,String key,String[] values,int def,Runnable back){
  int selected=cfg.optInt(key,def);
  ui.line(title+"  ·  "+values[selected],()->new AlertDialog.Builder(a).setTitle(title)
   .setSingleChoiceItems(values,selected,(dialog,n)->{dialog.dismiss();save(key,n);back.run();}).show());
 }
 void appearance(){
  ui.start(4,"Оформление");
  choice("Волны","waves",new String[]{"Без движения","Лёгкие","Выразительные","Глубокие"},1,this::appearance);
  choice("Скорость","tempo",new String[]{"Пауза","Медленно","Обычно","Быстро"},2,this::appearance);
  choice("Форма","shape",new String[]{"Как раньше","Скруглённый квадрат","Суперэллипс","Круг"},0,this::appearance);
  ui.group();
  boolean glass=cfg.optBoolean("glass");
  ui.toggleSetting("Стеклянные панели",glass,()->{save("glass",!glass);appearance();});
  ui.present();
 }
 static final String[] gestures={"Вверх","Вниз","Влево","Вправо","Двойное касание","Два пальца вверх","Два пальца вниз","От левого края","От правого края"};
 static final String[] actions={"Нет действия","Приложения","Быстрая панель","Поиск","Уведомления","Настройки Orbit","Часы","Пауза / продолжить"};
 static final int[] defaults={1,2,3,4,0,0,0,0,0};
 int mapping(int i){return cfg.optInt("gesture"+i,defaults[i]);}
 void gestures(){
  ui.start(4,"Жесты");
  for(int i=0;i<gestures.length;i++)choice(gestures[i],"gesture"+i,actions,defaults[i],this::gestures);
  ui.line("Вернуть исходные жесты",()->{for(int i=0;i<gestures.length;i++)cfg.remove("gesture"+i);h.save();gestures();});
  ui.present();
 }
 void gesture(int id){run(mapping(id));}
 void run(int action){
  switch(action){
   case 1:ui.drawer();break;
   case 2:ui.quick();break;
   case 3:ui.drawer();EditText input=ui.search;input.requestFocus();
    input.post(()->{if(input==ui.search)a.getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(input,0);});break;
   case 4:ui.alerts();break;
   case 5:ui.settings();break;
   case 6:a.action(6,0);break;
   case 7:a.action(13,0);break;
  }
 }
 static final String BT="android.permission.BLUETOOTH_CONNECT";
 void headset(){
  boolean headset=cfg.optBoolean("headset")&&(Build.VERSION.SDK_INT<31||a.checkSelfPermission(BT)==0);
  ui.toggleSetting("Заряд наушников",headset,()->{
   if(!headset&&Build.VERSION.SDK_INT>=31&&a.checkSelfPermission(BT)!=0)a.requestPermissions(new String[]{BT},52);
   else{save("headset",!headset);a.watchBattery();ui.settings();}
  });
 }
 void search(String q,LinearLayout list){
  list.removeAllViews();if(q.isEmpty())return;
  String[] names={"Настройки Orbit","Звук и вибрация","Экран","Bluetooth","Wi-Fi","Уведомления","Быстрая панель","Часы","Оформление","Жесты"};
  Runnable[] tasks={ui::settings,()->a.action(2,0),()->a.action(3,0),()->a.action(1,0),()->a.action(0,0),ui::alerts,ui::quick,()->a.action(6,0),this::appearance,this::gestures};
  for(int i=0;i<names.length;i++)if(names[i].toLowerCase(Locale.ROOT).contains(q))result(list,names[i],tasks[i]);
  if(q.startsWith(">")){
   String cmd=q.substring(1).trim();
   for(int i=1;i<actions.length;i++)if(actions[i].toLowerCase(Locale.ROOT).contains(cmd)){
    int id=i;result(list,actions[i],()->{ui.close(false);run(id);});
   }
  }
 }
 void result(LinearLayout list,String label,Runnable act){
  ui.add(list,ui.button(label,false,act),34);
  if(ui.results.isEmpty())ui.count.setText("Результаты поиска");
 }
}
