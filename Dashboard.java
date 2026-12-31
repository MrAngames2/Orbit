package dev.orbit.home;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.text.TextUtils;
import android.text.TextPaint;
import java.util.*;
import java.text.SimpleDateFormat;
import org.json.*;

final class Dashboard extends View {
 float visibility=1;
 android.animation.ValueAnimator fade;
 final Path wave=new Path();
 final RectF arc=new RectF();
 final Home h;
 final Main a;
 final TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final Path path=new Path();
 final RectF clock=new RectF(),music=new RectF(),box=new RectF();
 final LinkedHashMap<String,RectF> targets=new LinkedHashMap<>();
 final List<String> dock=new ArrayList<>();
 float W,H,dx,dy,x,y,scale;
 long pulse=-1000,lastFav;
 int tint,glass,slot=-1;
 String hit="",widget="";
 boolean edit,held,move,resize,snapX,snapY;
 final RectF start=new RectF();
 static final int INK=0xff17181e;
 Dashboard(Home h){super(h.a);this.h=h;a=h.a;setClickable(true);
  wave.moveTo(0,16);wave.quadTo(25,60,45,32);wave.quadTo(65,4,91,32);
  wave.quadTo(117,60,131,39);wave.quadTo(145,18,172,22);wave.quadTo(199,26,213,37);
  wave.quadTo(227,48,255,25);wave.quadTo(283,2,310,17);wave.lineTo(310,120);wave.lineTo(0,120);wave.close();
 }
 void widgets(boolean visible,boolean animate){
  float end=visible?1:0;
  if(fade!=null)fade.cancel();
  if(!animate||visibility==end){visibility=end;invalidate();return;}
  fade=android.animation.ValueAnimator.ofFloat(visibility,end);fade.setDuration(230);
  fade.setInterpolator(new android.view.animation.PathInterpolator(.18f,.78f,.21f,1));
  fade.addUpdateListener(v->{visibility=(float)v.getAnimatedValue();invalidate();});fade.start();
 }
 String layoutKey(){return W>H?"landWidgets":"widgets";}
 int mix(int base,int color,float ratio){return Color.rgb((int)(Color.red(base)*(1-ratio)+Color.red(color)*ratio),(int)(Color.green(base)*(1-ratio)+Color.green(color)*ratio),(int)(Color.blue(base)*(1-ratio)+Color.blue(color)*ratio));}
 void fill(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);p.setShader(null);}
 void stroke(int c,float weight){fill(c);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(weight);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 void rect(Canvas c,float x,float y,float w,float ht,float r,int color){fill(color);c.drawRoundRect(x,y,x+w,y+ht,r,r,p);}
 void text(Canvas c,String s,float x,float y,float size,int color,boolean bold,float width){
  fill(color);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
  c.drawText(TextUtils.ellipsize(s,p,width,TextUtils.TruncateAt.END).toString(),x,y,p);
 }
 final Rect artSource=new Rect();
 void pic(Canvas c,Bitmap b,float l,float t,float size,float radius){
  if(b==null||b.isRecycled())return;
  box.set(l,t,l+size,t+size);fill(Color.WHITE);
  if(radius>0){c.save();path.reset();path.addRoundRect(box,radius,radius,Path.Direction.CW);c.clipPath(path);}
  // A video thumbnail can be wider than the square album-art slot.
  int w=b.getWidth(),ht=b.getHeight(),side=Math.min(w,ht);
  int left=(w-side)/2,top=(ht-side)/2;
  artSource.set(left,top,left+side,top+side);
  c.drawBitmap(b,artSource,box,p);if(radius>0)c.restore();
 }
 float limit(float n,float min,float max){return Math.max(min,Math.min(max,n));}
 void bounds(RectF r,String id,float w,float height,float left,float top){
  JSONObject obj=h.group(layoutKey()).optJSONObject(id);
  float s=obj==null?1:limit((float)obj.optDouble("s",1),.7f,Math.min(1.85f,Math.min((W-20)/w,(H-120)/height)));
  if(obj!=null){left=(float)obj.optDouble("x",0)*W;top=(float)obj.optDouble("y",0)*H;}
  left=limit(left,10,W-w*s-10);top=limit(top,39,H-height*s-82);
  r.set(left,top,left+w*s,top+height*s);
 }
 long minute=-1;int dateStyle=-1;
 String timeText="",dayText="";
 final Path flower=new Path();
 void widgetBase(Canvas c,int shape,int bg){
  if(shape==3)return;
  c.save();c.translate(46.5f,44.5f);fill(bg);
  if(shape==0){
   if(flower.isEmpty()){
    for(int i=0;i<=180;i++){
     double t=i*Math.PI/90,r=46+2*Math.cos(12*t);
     float x=(float)(r*Math.cos(t)),y=(float)(r*Math.sin(t));
     if(i==0)flower.moveTo(x,y);else flower.lineTo(x,y);
    }
    flower.close();
   }
   c.drawPath(flower,p);
  }else if(shape==1)c.drawCircle(0,0,46,p);
  else rect(c,-46,-46,92,92,23,bg);
  c.restore();
 }
 void drawClock(Canvas c){
  JSONObject o=h.group("clock");int shape=o.optInt("shape"),font=o.optInt("font"),date=o.optInt("date");
  long now=System.currentTimeMillis();
  if(minute!=now/60000||dateStyle!=date){
   minute=now/60000;dateStyle=date;
   timeText=new SimpleDateFormat("HH:mm",Locale.ROOT).format(new Date(now));
   dayText=new SimpleDateFormat(date==1?"dd.MM":date==2?"EEEE":"EEE, d MMMM",new Locale("ru")).format(new Date(now));
  }
  int bg=(glass&0xffffff)|(Math.round(2.39f*o.optInt("opacity",100))<<24);
  widgetBase(c,shape,bg);
  c.save();c.translate(46.5f,44.5f);
  if(shape==3||o.optInt("opacity",100)<35)p.setShadowLayer(4,0,1,Color.BLACK);
  int fg=mix(tint,Color.WHITE,.22f);
  fill(fg);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(30);p.setLetterSpacing(font==2?-.016f:-.04f);
  p.setTypeface(font==0?Typeface.DEFAULT_BOLD:font==1?Typeface.DEFAULT:Typeface.create(Typeface.SERIF,Typeface.BOLD));
  c.drawText(timeText,0,date==3?10:4,p);p.setLetterSpacing(0);
  if(date!=3)text(c,dayText,0,19,8.7f,fg,false,87);
  p.clearShadowLayer();c.restore();
 }
 int pressedControl;
 float compression;
 android.animation.ValueAnimator pressAnim;
 int controlAt(float px,float py){
  float l=(px-music.left)*257/music.width(),t=(py-music.top)*88/music.height();
  if(h.fav!=0&&l>=48&&l<82&&t>=48)return 17;
  return t>40&&l>142?(l<178?11:l<212?13:12):16;
 }
 void pressControl(int id){
  if(pressAnim!=null)pressAnim.cancel();
  pressedControl=id;
  pressAnim=android.animation.ValueAnimator.ofFloat(.35f,1f);
  pressAnim.setDuration(72);
  animatePress();
 }
 void animatePress(){
  pressAnim.addUpdateListener(v->{compression=(float)v.getAnimatedValue();invalidate();});
  pressAnim.start();
 }
 void releaseControl(boolean click){
  if(pressedControl==0)return;
  pressAnim.cancel();
  if(click)performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
  pressAnim=android.animation.ValueAnimator.ofFloat(click?Math.max(.74f,compression):compression,0f);
  pressAnim.setInterpolator(click?new android.view.animation.OvershootInterpolator(2f):new android.view.animation.DecelerateInterpolator());
  pressAnim.setDuration(click?235:110);
  animatePress();
 }
 void scaleControl(Canvas c,int id){
  if(pressedControl!=id)return;
  float scale=1-.17f*compression;
  c.scale(scale,scale);
 }
 void player(Canvas c,long ms){
  rect(c,0,0,257,88,20,glass);
  if(h.art==null){
   p.setShader(new LinearGradient(9,79,79,9,new int[]{0xff1b1029,0xffc54a63,0xff334379,0xff76b7cc},null,Shader.TileMode.CLAMP));
   c.drawRoundRect(9,9,79,79,14,14,p);
   p.setShader(new RadialGradient(53,32,24,0xffffbaad,0x00ffbaad,Shader.TileMode.CLAMP));
   c.drawRoundRect(9,9,79,79,14,14,p);
  }
  pic(c,h.art,9,9,70,14);
  if(h.fav!=0){
   c.save();c.translate(65.5f,65.5f);scaleControl(c,17);
   rect(c,-13.5f,-13.5f,27,27,11,0xe4111117);
   float f=(ms-pulse)/380f,s=f>=1?1:1+.27f*(float)Math.sin(2*Math.PI*f)*(1-f);
   c.scale(s,s);path.reset();path.moveTo(0,6);path.cubicTo(-14,-3,-4,-9,0,-4);path.cubicTo(4,-9,14,-3,0,6);
   if(h.fav==2)fill(tint);else stroke(tint,1.65f);c.drawPath(path,p);
   if(f<1&&h.fav==2){stroke(tint,1);for(int i=0;i<7;i++){c.rotate(360f/7);c.drawLine(0,8+3*f,0,11+f,p);}}
   c.restore();if(f<1)postInvalidateOnAnimation();
  }
  c.save();c.translate(90,0);
  p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(13);p.setTextAlign(Paint.Align.LEFT);fill(mix(tint,-1,.55f));
  boolean headphones=a.headsetLevel>=0&&h.cfg.optBoolean("headset");
  c.drawText(TextUtils.ellipsize(h.title.isEmpty()?"Плеер":h.title,p,headphones?110:158,TextUtils.TruncateAt.END).toString(),0,23,p);
  p.setTextSize(10);p.setTypeface(Typeface.DEFAULT);p.setAlpha(205);
  c.drawText(TextUtils.ellipsize(h.artist,p,158,TextUtils.TruncateAt.END).toString(),0,37,p);
  if(headphones){
   rect(c,113,10,45,17,8.5f,(tint&0xffffff)|0x26_000000);
   stroke(tint,1.25f);c.drawArc(119,14,128,23,180,180,false,p);
   rect(c,118.4f,18,2.6f,5,1.3f,tint);rect(c,126,18,2.6f,5,1.3f,tint);
   text(c,a.headsetLevel+"%",142,21.5f,9,tint,true,24);
   p.setTextAlign(Paint.Align.LEFT);
  }

  rect(c,0,58,48,3,2,0x38ffffff);
  float progress=h.duration<=0?0:limit((h.position+(h.playing?SystemClock.elapsedRealtime()-h.stamp:0))/(float)h.duration,0,1);
  rect(c,0,58,48*progress,3,2,tint);
  for(int i=-1;i<=1;i++){
   c.save();c.translate(108.5f+i*34,58.5f);
   scaleControl(c,i<0?11:i==0?13:12);
   if(i==0)rect(c,-15.5f,-15.5f,31,31,16,tint);
   if(i==0&&h.playing){rect(c,-5,-6,3.7f,12,2,INK);rect(c,1.3f,-6,3.7f,12,2,INK);}
   else{
    if(i<0)c.scale(-1,1);
    if(i==0)c.translate(1.7f,0);
    int col=i==0?INK:mix(tint,-1,.5f);if(i!=0)rect(c,5,-6,2.7f,12,1.4f,col);
    path.reset();path.moveTo(-5,-5);path.lineTo(4,0);path.lineTo(-5,5);path.close();stroke(col,2.2f);c.drawPath(path,p);fill(col);c.drawPath(path,p);
   }c.restore();
  }c.restore();
 }
 // Timings, phases and easing from the original Orbit miniEq keyframes.
 private static final float[] REST={.28f,.55f,.81f,.39f,.62f,.32f,.48f};
 private static final float[] TIMES={0,.3f,.55f,.78f,1},LEVELS={.14f,1.1f,.38f,.7f,.14f};
 private final android.view.animation.PathInterpolator ease=new android.view.animation.PathInterpolator(.25f,.1f,.25f,1);
 private long eqStart;
 private int lastBars;
 float level(int i,long elapsed){
  if(!h.playing)return REST[i%REST.length];
  int duration=540+10*(i*13%41);
  float t=((elapsed+10*(i*37%97))%duration)/(float)duration;
  int j=0;while(j<3&&t>TIMES[j+1])j++;
  float f=ease.getInterpolation((t-TIMES[j])/(TIMES[j+1]-TIMES[j]));
  return LEVELS[j]+(LEVELS[j+1]-LEVELS[j])*f;
 }
 void equalizer(Canvas c,long ms){
  int count=h.alerts.size(),bars=count>2?5:count==2?9:13;
  if(lastBars!=bars||eqStart==0)eqStart=ms;
  if(!h.playing)eqStart=0;
  lastBars=bars;
  float left=count==0?37:count==1?35:52;
  if(count>2){
   String more="+"+Math.min(99,count-2);
   p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(7.5f);
   float width=p.measureText(more);
   text(c,more,48+width/2,21,7.5f,tint,true,width+1);left+=width+2;
  }
  float width=Math.min(2.5f,(82-left)/bars);
  int color=h.playing?Color.rgb(Math.min(255,Math.round(Color.red(tint)*1.2f)),Math.min(255,Math.round(Color.green(tint)*1.2f)),Math.min(255,Math.round(Color.blue(tint)*1.2f))):tint;
  for(int i=0;i<bars;i++){
   float v=14*level(i,ms-eqStart);
   rect(c,left+(82-left-width)*i/(bars-1),18.5f-v/2,width,v,width/2,color);
  }
 }
 void top(Canvas c,long ms){
  if(frost(c,8,5,80,27,14)){
   frost(c,94,5,36,27,14);frost(c,W-130,5,122,27,14);
   glass=(glass&0xffffff)|0xaf000000;
  }
  rect(c,8,5,80,27,14,glass);rect(c,94,5,36,27,14,glass);rect(c,W-130,5,122,27,14,glass);
  int n=Math.min(2,h.alerts.size());
  for(int i=0;i<n;i++)themed(c,h.alerts.get(i),true,14+17*i,11,15);
  if(n==0){stroke(tint,1.6f);path.reset();path.moveTo(16,21);path.cubicTo(20,19,15,12,22,12);path.cubicTo(29,12,24,19,28,21);path.close();c.drawPath(path,p);c.drawLine(21,24,23,24,p);}
  equalizer(c,ms);
  stroke(tint,1.6f);c.drawRoundRect(105,12,119,25,2,2,p);c.drawCircle(109,16,1,p);path.reset();path.moveTo(107,24);path.lineTo(114,17);path.lineTo(118,21);c.drawPath(path,p);
  c.save();c.translate(W-122,18);int fg=mix(tint,-1,.45f);
  stroke(h.switches[1]?fg:0x70ffffff,1.9f);
  for(int j=1;j<=3;j++){float r=j*3.4f;c.drawArc(9-r,6-r,9+r,6+r,225,90,false,p);}
  c.drawPoint(9,6,p);
  for(int j=0;j<4;j++)rect(c,24+j*4,4-j*3,2.1f,3+j*3,1,h.online?fg:0x70ffffff);
  text(c,h.battery+"%",59,4,11,fg,true,36);
  c.translate(-1.5f,0);
  stroke(h.battery<16&&!h.charging?0xffff8f80:fg,1.4f);c.drawRoundRect(79,-4,96,5,2,2,p);c.drawLine(98,-1,98,2,p);
  rect(c,81,-2,13*limit(h.battery/100f,0,1),5,1,fg);
  if(h.charging){
   path.reset();
   path.moveTo(107.5f,-6.6f);
   path.cubicTo(108,-7.35f,109,-7,108.85f,-6.1f);
   path.lineTo(108.2f,-2);
   path.quadTo(108.05f,-1.3f,108.8f,-1.3f);
   path.lineTo(111,-1.3f);
   path.cubicTo(112,-1.3f,112.2f,-.45f,111.6f,.25f);
   path.lineTo(106,6.7f);
   path.cubicTo(105.4f,7.4f,104.5f,6.9f,104.8f,6);
   path.lineTo(106.05f,2);
   path.quadTo(106.3f,1.3f,105.5f,1.3f);
   path.lineTo(104,1.3f);
   path.cubicTo(103,1.3f,102.8f,.5f,103.3f,-.25f);
   path.close();fill(tint);c.drawPath(path,p);
  }
  c.restore();
 }
 boolean frost(Canvas c,float l,float t,float w,float ht,float radius){
  Bitmap b=h.frost;if(b==null||!h.cfg.optBoolean("glass"))return false;
  float scale=Math.max(W/b.getWidth(),H/b.getHeight());
  float x=b.getWidth()*scale/2,y=b.getHeight()*scale/2;
  box.set(W/2-x,H/2-y,W/2+x,H/2+y);
  path.reset();path.addRoundRect(l,t,l+w,t+ht,radius,radius,Path.Direction.CW);
  c.save();c.clipPath(path);fill(-1);p.setFilterBitmap(true);c.drawBitmap(b,null,box,p);c.restore();return true;
 }
 void mark(Canvas c,RectF r){
  stroke(tint,1.3f);p.setPathEffect(new DashPathEffect(new float[]{4,3},0));c.drawRoundRect(r,14,14,p);p.setPathEffect(null);
  fill(tint);c.drawCircle(r.right-5,r.bottom-5,12,p);text(c,"↘",r.right-5,r.bottom,14,INK,true,22);
 }
 int filterColor,filterBase;
 ColorMatrixColorFilter filter;
 void themed(Canvas c,String key,boolean notification,float x,float y,float size){
  Bitmap icon=h.icon(key,notification);
  if(icon==null)return;
  boolean themed=notification||!h.cfg.optBoolean("original");
  if(themed){
   int base=h.icons.get(key+":"+h.accent+":"+(notification?0:h.cfg.optInt("shape")))==icon?h.accent:h.oldTone;
   if(base!=0&&base!=tint){
    if(filterColor!=tint||filterBase!=base){
     filterColor=tint;filterBase=base;
     ColorMatrix matrix=new ColorMatrix();
     matrix.setScale(Color.red(tint)/(float)Math.max(1,Color.red(base)),Color.green(tint)/(float)Math.max(1,Color.green(base)),Color.blue(tint)/(float)Math.max(1,Color.blue(base)),1);
     filter=new ColorMatrixColorFilter(matrix);
    }
    p.setColorFilter(filter);
   }
  }
  pic(c,icon,x,y,size,0);p.setColorFilter(null);
 }
 void addTarget(Canvas c,JSONObject data,String key,float x,float y,boolean pinned){
  RectF r=new RectF(x-17,y-17,x+17,y+17);
  if(data!=null)targets.put((pinned?"d":"p")+key,r);
  putTarget(data,key.split("/")[0],r);
  if(slot>=0&&hit.equals("d"+key)&&pinned)return;
  float size=pinned?33:34;themed(c,key,false,x-size/2,y-size/2,size);
  if(!pinned)text(c,h.labels.get(key),x,y+29,9,-1,false,65);
 }
 void putTarget(JSONObject data,String k,RectF r){
  if(data==null)return;
  JSONArray list=new JSONArray();for(float v:new float[]{r.left/W,r.top/H,r.right/W,r.bottom/H})list.put(Float.valueOf(v));Home.put(data,k,list);
 }
 int lastSignature;
 LinearGradient shadow;float shadowH;
 protected void onDraw(Canvas c){
  W=getWidth()/h.u;H=getHeight()/h.u;if(H<100)return;
  c.save();c.scale(h.u,h.u);
  tint=h.displayTone;glass=(mix(0xff060606,tint,.12f)&0xffffff)|0xef000000;
  long ms=SystemClock.uptimeMillis();
  if(shadow==null||shadowH!=H){shadowH=H;shadow=new LinearGradient(0,0,0,H,new int[]{0x33000000,0,0,0x55000000},new float[]{0,.34f,.65f,1},Shader.TileMode.CLAMP);}
  fill(Color.WHITE);p.setShader(shadow);c.drawRect(0,0,W,H,p);
  int amplitude=h.cfg.optInt("tempo",2)==0?0:h.cfg.optInt("waves",1);
  for(int j=0;j<2;j++){
   float phase=0;
   if(amplitude>0){
    float tempo=h.cfg.optInt("tempo",2)*(h.playing?1.35f:1);
    phase=(.5f-.5f*(float)Math.cos(ms*tempo*Math.PI/9000+j*1.6))*amplitude*.38f;
   }
   c.save();c.translate(-12*phase,H-115+13*j+20*phase);c.scale((1+.2f*phase)*W/310f,1);
   fill(j==0?mix(0xff121212,tint,.68f):tint);p.setAlpha(j==0?122:84);c.drawPath(wave,p);c.restore();
  }
  if(!edit){int solid=glass;top(c,ms);glass=solid;}
  if(visibility<=0&&!edit){c.restore();if(a.running&&h.playing)postInvalidateOnAnimation();else if(a.running&&amplitude>0&&!h.panels.open())postInvalidateDelayed(33);return;}
  if(visibility<1)c.saveLayerAlpha(0,34,W,H,Math.round(255*visibility));
  else c.save();
  c.translate(0,9*(1-visibility));
  h.studio.cards.draw(c,ms);
  if(edit){
   stroke(tint,1);
   if(snapX)c.drawLine(W/2,0,W/2,H,p);if(snapY)c.drawLine(0,H/2,W,H/2,p);
   if(h.studio.cards.hasTiles()){
    p.setShadowLayer(3,0,1,Color.BLACK);
    text(c,"Коснись виджета, чтобы сменить форму",W/2,H-74,9,-1,false,W-20);
    p.clearShadowLayer();
   }
   rect(c,W/2-141,H-66,282,40,20,glass);
   text(c,"＋ Добавить",W/2-94,H-41,12,tint,true,91);
   text(c,"Сбросить",W/2,H-41,12,tint,true,91);
   text(c,"Готово",W/2+94,H-41,12,tint,true,91);
  }else{
   int signature=Objects.hash(W,H,h.pins,h.page,h.labels.size());
   JSONObject data=null;
   if(signature!=lastSignature){
    data=new JSONObject();targets.clear();lastSignature=signature;
   }
   dock.clear();
   for(String k:h.pins)if(h.labels.containsKey(k))dock.add(k);
   int i=0;
   for(String k:h.page)if(h.labels.containsKey(k)){addTarget(c,data,k,W/2-105+i%4*70,H/2-58+i/4*61,false);i++;}
   c.translate(0,27*(1-visibility));
   float dw=Math.min(252,W-28);
   if(!dock.isEmpty()){
    boolean frosted=frost(c,W/2-dw/2,H-79,dw,51,23);
    rect(c,W/2-dw/2,H-79,dw,51,23,frosted?0x77212420:0x9d212420);
   }
   for(i=0;i<dock.size();i++)addTarget(c,data,dock.get(i),W/2+((i+.5f)/dock.size()-.5f)*(dw-10),H-53.5f,true);
   if(slot>=0&&hit.length()>1)pic(c,h.icon(hit.substring(1)),x-20,y-27,40,0);
   putTarget(data,"_drawer",new RectF(W/2-16,H-119,W/2+16,H-87));if(data!=null)a.homeTargets=data;
  }
  c.restore();c.restore();
  if(a.running&&h.playing)postInvalidateOnAnimation();else if(a.running&&amplitude>0&&!h.panels.open())postInvalidateDelayed(33);
 }
 final Runnable hold=this::onHold;
 void onHold(){
  if(hit.isEmpty()||move||edit)return;
  if(hit.equals("music"))releaseControl(false);
  held=true;performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
  if(h.studio.cards.index(hit)>=0){edit=true;widget=hit;beginEdit();}
  else if(hit.startsWith("d"))slot=dock.indexOf(hit.substring(1));
  else if(hit.startsWith("p"))h.panels.pinMenu(hit.substring(1));
  invalidate();
 };
 String identify(float x,float y){
  if(!edit)for(Map.Entry<String,RectF> e:targets.entrySet()){
   RectF r=e.getValue();if(Math.abs(x-r.centerX())<20&&Math.abs(y-r.centerY())<21)return e.getKey();
  }
  return h.studio.cards.hit(x,y);
 }
 int removing=-1;
 void beginEdit(){
  start.set(h.studio.cards.boxes[h.studio.cards.index(widget)]);
  resize=dx>start.right-20&&dy>start.bottom-20;
  scale=start.width()/(widget.equals("music")?257:93);
 }
 void finishEdit(){edit=false;snapX=snapY=false;slot=-1;removeCallbacks(hold);invalidate();}
 void drag(){
  float l=start.left,t=start.top,s=scale;
  if(resize)s*=1+((x-dx)*start.width()+(y-dy)*start.height())/(start.width()*start.width()+start.height()*start.height());
  else{
   l+=x-dx;t+=y-dy;
   float gx=(W-start.width())/2,gy=(H-start.height())/2;
   snapX=Math.abs(l-gx)<(snapX?16:8);snapY=Math.abs(t-gy)<(snapY?16:8);
   if(snapX)l=gx;if(snapY)t=gy;
  }
  JSONObject v=new JSONObject();Home.put(v,"x",l/W);Home.put(v,"y",t/H);Home.put(v,"s",limit(s,.7f,1.85f));Home.put(h.group(layoutKey()),widget,v);invalidate();
 }
 void tap(){
  if(y<38){
   if(x<91)h.panels.alerts();else if(x<134)h.panels.settings();else if(x>W-134)h.panels.quick();
  }else if(hit.equals("time"))a.action(6,0);
  else if(hit.equals("music")){
   int id=controlAt(dx,dy);
   if(id==17){
    long now=SystemClock.uptimeMillis();if(now-lastFav>700){lastFav=now;a.action(17,h.fav);}
   }else a.action(id,0);
  }else if(targets.containsKey(hit)){
   RectF r=targets.get(hit);h.launch(hit.substring(1),new RectF(r.left/W,r.top/H,r.width()/W,r.height()/H));
  }else if(y>H-90)h.panels.drawer();
 }
 long lastTap;
 float tapX,tapY;
 boolean multi;
 public boolean onTouchEvent(MotionEvent e){
  x=e.getX()/h.u;y=e.getY()/h.u;
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN)multi=false;
  if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN&&!edit&&slot<0){
   multi=true;removeCallbacks(hold);if(hit.equals("music"))releaseControl(false);
  }
  if(multi){
   if(e.getActionMasked()==MotionEvent.ACTION_POINTER_UP&&Math.abs(e.getY(0)/h.u-dy)>24)
    h.studio.gesture(e.getY(0)/h.u<dy?5:6);
   return true;
  }
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    dx=x;dy=y;hit=identify(x,y);move=held=false;slot=-1;widget="";
    if(!edit&&hit.equals("music")){
     int id=controlAt(dx,dy);
     if(id!=16)pressControl(id);
    }
    if(edit){
     removing=h.studio.cards.removeAt(dx,dy);
     if(removing<0&&!hit.isEmpty()){widget=hit;beginEdit();}
    }else postDelayed(hold,415);
    return true;
   case MotionEvent.ACTION_MOVE:
    if(!move&&Math.hypot(x-dx,y-dy)<6)return true;
    if(!move&&hit.equals("music"))releaseControl(false);
    removeCallbacks(hold);move=true;
    if(edit&&!widget.isEmpty())drag();
    else if(slot>=0&&!dock.isEmpty()){
     int to=(int)limit((x-W/2)/242*dock.size()+dock.size()/2f,0,dock.size()-1);
     if(to!=slot){String k=hit.substring(1);h.pins.remove(k);h.pins.add(Math.min(to,h.pins.size()),k);slot=to;performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
     invalidate();
    }
    return true;
   case MotionEvent.ACTION_UP:
    removeCallbacks(hold);
    if(edit){
     snapX=snapY=false;
     if(!move&&!held){
      if(removing>=0&&removing==h.studio.cards.removeAt(x,y))h.studio.cards.toggle(removing,false);
      else if(removing<0&&!resize&&h.studio.cards.index(widget)>=2)h.studio.cards.nextShape(widget);
      else if(y>H-73&&y<H-18&&Math.abs(x-W/2)<145){
       if(x<W/2-47)h.studio.cards.add();
       else if(x<W/2+47)h.cfg.remove(layoutKey());
       else finishEdit();
      }
     }
     removing=-1;
     h.save();
    }else if(slot>=0){slot=-1;if(!move)h.panels.pinMenu(hit.substring(1));h.save();}
    else if(!held){
     if(!move){
      if(hit.equals("music")&&controlAt(dx,dy)!=16)releaseControl(true);
      if(hit.isEmpty()&&dy>38&&dy<H-90){
       long now=e.getEventTime();
       if(now-lastTap<320&&Math.hypot(dx-tapX,dy-tapY)<22){lastTap=0;h.studio.gesture(4);}
       else{lastTap=now;tapX=dx;tapY=dy;}
      }else tap();
     }
     else if(Math.abs(y-dy)>Math.max(23,Math.abs(x-dx)))h.studio.gesture(y<dy?0:1);
     else if(Math.abs(x-dx)>Math.max(30,Math.abs(y-dy)*1.4f)){
      if(hit.equals("music"))a.action(x<dx?12:11,0);
      else if(dx<24&&h.studio.mapping(7)!=0)h.studio.gesture(7);
      else if(dx>W-24&&h.studio.mapping(8)!=0)h.studio.gesture(8);
      else h.studio.gesture(x<dx?2:3);
     }
    }
    invalidate();return true;
   case MotionEvent.ACTION_CANCEL:if(hit.equals("music"))releaseControl(false);removeCallbacks(hold);slot=-1;snapX=snapY=false;invalidate();return true;
  }
  return true;
 }
}
