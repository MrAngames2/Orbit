package dev.orbit.home;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.*;
import android.util.SparseArray;
import java.util.*;
import java.text.SimpleDateFormat;

final class QuickPanel extends View {
 final Home h;final Main a;
 final Paint p=new Paint(3);
 final SparseArray<Drawable> icons=new SparseArray<>();
 final int[] meters=new int[11];
 float unit;
 int drag=-1,pressed;
 int accent,fg;
 static final int dark=0xff16171e;
 static final int[] keys={6,4,5},keyIcons={R.drawable.ic_flashlight,R.drawable.ic_rotate_cw,R.drawable.ic_sun_dim};
 static final String[] keyNames={"Фонарик","Поворот","Автояркость"},levelNames={"Звонок","Уведомления","Будильник"};
 static final int[] levelIcons={R.drawable.ic_phone,R.drawable.ic_bell,R.drawable.ic_clock};
 QuickPanel(Home home){super(home.a);h=home;a=h.a;setClickable(true);setContentDescription("Быстрые настройки");refresh();}
 void refresh(){
  for(int id=7;id<=10;id++)if(drag!=id)meters[id]=a.volume(new int[]{3,2,5,4}[id-7]);
  if(drag!=3)meters[3]=Math.round(100*h.light/255f);
  invalidate();
 }
 void round(Canvas c,float x,float y,float w,float ht,float r,int color){
  p.setColor(color);c.drawRoundRect(x,y,x+w,y+ht,r,r,p);
 }
 void text(Canvas c,String s,float x,float y,float size,int color,boolean bold,boolean center){
  p.setColor(color);p.setTextSize(size);p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);
  p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.create("sans-serif-medium",0));c.drawText(s,x,y,p);
 }
 void icon(Canvas c,int id,int x,int y,int size,int color){
  Drawable dr=icons.get(id);if(dr==null){dr=a.getDrawable(id).mutate();icons.put(id,dr);}
  dr.setTint(color);dr.setBounds(x,y,x+size,y+size);dr.draw(c);
 }
 void radio(Canvas c,int id,int y){
  boolean active=h.switches[id];int color=active?dark:fg;
  round(c,14,y,142,67,active?15:19,active?accent:0x14ffffff);
  icon(c,id==1?R.drawable.ic_wifi:R.drawable.ic_bluetooth,24,y+25,17,color);
  text(c,id==1?"Wi-Fi":"Bluetooth",48,y+30,11.5f,color,false,false);
  text(c,active?"Включено":"Выкл.",48,y+46,10,color,false,false);
  icon(c,R.drawable.ic_arrow_up_right,132,y+26,14,color);
 }
 void meter(Canvas c,int id,int x){
  int n=meters[id];float ht=122*n/100f;
  round(c,x,69,47,122,23,0x18ffffff);
  if(ht>0){
   c.save();Path path=new Path();path.addRoundRect(x,69,x+47,191,23,23,Path.Direction.CW);c.clipPath(path);
   round(c,x,191-ht,47,ht,23,accent);c.restore();
  }
  text(c,n+"%",x+23.5f,91,11.5f,ht>104?dark:fg,true,true);
  icon(c,id==3?R.drawable.ic_sun:R.drawable.ic_volume_2,x+14,159,18,ht>22?dark:fg);
  text(c,id==3?"Яркость":"Звук",x+23.5f,208,11,fg,false,true);
 }
 protected void onDraw(Canvas c){
  unit=getWidth()/282f;c.save();c.scale(unit,unit);
  accent=h.accent;fg=h.desk.mix(accent,-1,.42f);
  Date now=new Date();
  text(c,new SimpleDateFormat("HH:mm",Locale.ROOT).format(now),14,36,23,fg,false,false);
  text(c,new SimpleDateFormat("EEE, d MMMM",new Locale("ru")).format(now),14,51,10,0xffcfced6,false,false);
  round(c,188,16,36,36,18,0x12ffffff);round(c,232,16,36,36,18,0x12ffffff);
  icon(c,R.drawable.ic_settings,197,25,18,fg);icon(c,R.drawable.ic_x,241,25,18,fg);
  radio(c,1,69);radio(c,2,145);meter(c,7,165);meter(c,3,221);
  for(int i=0;i<3;i++){
   int x=14+i*87;boolean active=h.switches[keys[i]];
   round(c,x,228,80,55,17,active?accent:0x12ffffff);
   icon(c,keyIcons[i],x+31,237,18,active?dark:fg);
   text(c,keyNames[i],x+40,271,11,active?dark:fg,false,true);
  }
  round(c,14,297,254,128,19,0x0fffffff);
  for(int i=0;i<3;i++){
   int y=321+i*40,n=meters[8+i];
   icon(c,levelIcons[i],24,y-7,14,fg);
   text(c,levelNames[i],44,y+4,10.5f,fg,false,false);
   round(c,122,y-3.5f,103,7,4,0x2bffffff);round(c,122,y-3.5f,1.03f*n,7,4,accent);
   round(c,122+.89f*n,y-9,14,18,6,accent);text(c,n+"%",245,y+4,10.5f,fg,true,true);
  }
  icon(c,R.drawable.ic_battery,16,453,14,fg);text(c,h.battery+"%",33,464,11,fg,true,false);
  if(a.chargeMinutes>0)text(c,"Ещё ~"+a.chargeMinutes+" мин",14,481,9,fg,false,false);
  icon(c,R.drawable.ic_cpu,91,453,14,fg);text(c,"ОЗУ "+h.memory+"%",110,464,11,fg,true,false);
  round(c,185,443,81,35,18,0x12ffffff);text(c,"Система",194,464,11,fg,false,false);icon(c,R.drawable.ic_arrow_up_right,242,453,14,fg);
  c.restore();
 }
 void set(float x,float y,boolean release){
  int n=Math.round(Math.max(0,Math.min(100,drag<=7?(191-y)*100/122:(x-122)*100/103)));
  if(drag==3)a.brightness(n,release);
  else if(meters[drag]!=n)a.command(drag,n);
  meters[drag]=n;invalidate();
 }
 public boolean onTouchEvent(MotionEvent event){
  float x=event.getX()/unit,y=event.getY()/unit;
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    drag=-1;
    if(y>=64&&y<216&&x>160)drag=x>=217?3:7;
    if(y>=301&&y<421&&x>=112)drag=8+(int)((y-301)/40);
    if(drag!=-1){getParent().requestDisallowInterceptTouchEvent(true);set(x,y,false);}
    break;
   case MotionEvent.ACTION_MOVE:if(drag!=-1)set(x,y,false);break;
   case MotionEvent.ACTION_CANCEL:if(drag==3)a.cancelLight();drag=-1;refresh();break;
   case MotionEvent.ACTION_UP:
    if(drag!=-1){set(x,y,true);drag=-1;return true;}
    if(y<63){if(x>228)h.close(true);else if(x>180)h.panels.settings();}
    else if(y<217&&x<160){
     int id=y<140?1:2;if(x>=124||!a.linked)a.action(id-1,0);else a.command(id,h.switches[id]?0:1);
    }else if(y>=228&&y<284){
     int id=keys[Math.min(2,Math.max(0,(int)((x-14)/87)))];a.command(id,h.switches[id]?0:1);
    }else if(y>=435&&x>173)a.action(4,0);
    break;
  }
  return true;
 }
}
