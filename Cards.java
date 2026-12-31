package dev.orbit.home;

import android.app.AlertDialog;
import android.graphics.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.JSONObject;

/** The two original widgets and three optional compact tiles share layout and gestures. */
final class Cards {
 final Home h;
 final Dashboard desk;
 final String[] ids={"time","music","calendar","power","ram"};
 final String[] names={"Часы","Плеер","Календарь","Заряд телефона","Оперативная память"};
 final RectF[] boxes;
 final JSONObject visible,shapes;
 final RectF ring=new RectF(15,10,78,73);
 long minute=-1;
 String date="",weekday="";
 Cards(Home home){
  h=home;desk=h.desk;
  boxes=new RectF[]{desk.clock,desk.music,new RectF(),new RectF(),new RectF()};
  visible=h.group("visibleWidgets");shapes=h.group("widgetShapes");
 }
 boolean enabled(int i){return visible.optBoolean(ids[i],i<2);}
 boolean shown(int i){return enabled(i)&&(i!=1||desk.edit||!h.title.isEmpty());}
 int index(String key){for(int i=0;i<ids.length;i++)if(key.equals(ids[i]))return i;return -1;}
 void toggle(int i,boolean on){
  Home.put(visible,ids[i],on);h.save();desk.invalidate();
 }
 void add(){
  ArrayList<String> options=new ArrayList<>();
  ArrayList<Integer> indices=new ArrayList<>();
  for(int i=0;i<ids.length;i++)if(!enabled(i)){options.add(names[i]);indices.add(i);}
  if(options.isEmpty()){h.a.note("Все виджеты уже на экране");return;}
  new AlertDialog.Builder(h.a).setTitle("Добавить виджет")
   .setItems(options.toArray(new String[0]),(dlg,n)->toggle(indices.get(n),true)).show();
 }
 int removeAt(float x,float y){
  for(int i=ids.length-1;i>=0;i--){
   RectF r=boxes[i];
   if(shown(i)&&Math.hypot(x-r.left-6,y-r.top-6)<15)return i;
  }
  return -1;
 }
 String hit(float x,float y){
  for(int i=ids.length-1;i>=0;i--)if(shown(i)&&boxes[i].contains(x,y))return ids[i];
  return "";
 }
 void draw(Canvas c,long ms){
  Dashboard d=desk;
  for(int i=0;i<ids.length;i++){
   if(!shown(i))continue;
   RectF r=boxes[i];
   float width=i==1?257:93;
   if(i==0)d.bounds(r,ids[i],93,89,13,d.H-180);
   else if(i==1)d.bounds(r,ids[i],257,88,(d.W-257)/2,41);
   else d.bounds(r,ids[i],93,89,(d.W-289)/2+(i-2)*98,Math.min(160,d.H-182));
   c.save();c.translate(r.left,r.top);c.scale(r.width()/width,r.width()/width);
   if(i==0)d.drawClock(c);else if(i==1)d.player(c,ms);else tile(c,i);
   c.restore();
  }
  if(d.edit)for(int i=0;i<ids.length;i++)if(shown(i)){
   RectF r=boxes[i];d.mark(c,r);
   float x=r.left+6,y=r.top+6;
   d.fill(0xffffb4a8);c.drawCircle(x,y,10,d.p);
   d.rect(c,x-5,y-1,10,2,1,Dashboard.INK);
  }
 }
 boolean hasTiles(){return enabled(2)||enabled(3)||enabled(4);}
 void nextShape(String id){
  int shape=shapes.optInt(id,2);
  Home.put(shapes,id,shape==2?1:shape==1?0:shape==0?3:2);
  desk.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
 }
 void tile(Canvas c,int i){
  Dashboard d=desk;
  int fg=d.mix(d.tint,Color.WHITE,.22f);
  int shape=shapes.optInt(ids[i],2);
  d.widgetBase(c,shape,d.glass);
  if(shape==3)d.p.setShadowLayer(4,0,1,Color.BLACK);
  if(i==2){
   long now=System.currentTimeMillis();
   if(minute!=now/60000){
    minute=now/60000;Locale ru=new Locale("ru");Date today=new Date(now);
    date=new SimpleDateFormat("d",ru).format(today);
    weekday=new SimpleDateFormat("EEEE",ru).format(today);
   }
   d.rect(c,22,15,49,4,2,d.tint);
   d.text(c,date,46.5f,54,35,fg,true,80);
   d.text(c,weekday,46.5f,70,10,d.tint,false,74);
  }else{
   int level=i==3?h.battery:h.memory;
   d.stroke((d.tint&0xffffff)|0x33000000,4);c.drawOval(ring,d.p);
   d.stroke(d.tint,4);c.drawArc(ring,-90,3.6f*d.limit(level,0,100),false,d.p);
   d.text(c,level<0?"—":level+"%",46.5f,45,18,fg,true,55);
   d.text(c,i==4?"ОЗУ":h.charging?"Зарядка":"Заряд",46.5f,57,8,d.tint,false,49);
  }
  d.p.clearShadowLayer();
 }
}
