package dev.orbit.home;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import org.json.*;

final class Panels {
 final Home h;final Main a;
 FrameLayout shade;
 LinearLayout card;
 GridView grid;
 EditText search;
 LinearLayout frequent,extra;
 TextView count;
 int mode;
 boolean replacingSheet;
 QuickPanel quickPanel;
 View moving;
 LinearLayout group;
 int ink(){return h.desk.mix(h.accent,Color.WHITE,.4f);}
 Drawable glyph(int res,int size,int tint){
  Drawable icon=a.getDrawable(res).mutate();icon.setTint(tint);icon.setBounds(0,0,d(size),d(size));return icon;
 }
 ImageView image(int res,int size,int tint){
  ImageView im=new ImageView(a);im.setImageDrawable(glyph(res,size,tint));im.setScaleType(ImageView.ScaleType.FIT_CENTER);return im;
 }
 void group(){
  gap(9);group=column();group.setBackground(bg(0x0dffffff,17));group.setClipToOutline(true);
  add(card,group,-2);
 }
 void setting(String label,int res,Runnable click){
  TextView t=text(label,12,false);t.setOnClickListener(v->click.run());t.setTextColor(ink());
  t.setPadding(d(12),0,d(12),0);t.setCompoundDrawablePadding(d(11));
  t.setCompoundDrawables(res==0?null:glyph(res,16,h.accent),null,res==R.drawable.ic_house||res==R.drawable.ic_settings?glyph(R.drawable.ic_arrow_up_right,15,h.accent):null,null);
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x26ffffff),new ColorDrawable(0),null));
  grouped(t);
 }
 void grouped(View v){
  if(group.getChildCount()>0){View rule=new View(a);rule.setBackgroundColor(0x12ffffff);group.addView(rule,-1,1);}
  add(group,v,43);
 }
 final List<String> results=new ArrayList<>();
 final List<ImageView> appImages=new ArrayList<>();
 static final int INK=0xff16171c,SURFACE=0x14ffffff,FG=0xfff1f1f3;
 Panels(Home h){this.h=h;a=h.a;}
 int d(float v){return h.px(v);}
 boolean open(){return shade!=null;}
 GradientDrawable bg(int color,float radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(radius));return g;}
 LinearLayout row(){LinearLayout r=new LinearLayout(a);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
 LinearLayout column(){LinearLayout c=row();c.setOrientation(LinearLayout.VERTICAL);return c;}
 void add(LinearLayout v,View child,int height){v.addView(child,new LinearLayout.LayoutParams(-1,height<0?height:d(height)));}
 void cell(LinearLayout v,View child,int height){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,d(height),1);lp.setMargins(d(2),0,d(2),0);v.addView(child,lp);}
 TextView text(String s,float size,boolean bold){
  TextView t=new TextView(a);t.setText(s);t.setTextColor(ink());t.setTextSize(0,d(size));t.setGravity(Gravity.CENTER_VERTICAL);t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);t.setIncludeFontPadding(false);
  if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
  return t;
 }
 void style(TextView t,boolean on){
  t.setTextColor(on?INK:ink());t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x38ffffff),bg(on?h.accent:SURFACE,16),null));
 }
 TextView button(String s,boolean on,Runnable act){
  TextView t=text(s,11,on);t.setGravity(Gravity.CENTER);style(t,on);t.setOnClickListener(v->act.run());return t;
 }
 void gap(int n){add(card,new Space(a),n);}
 void line(String label,Runnable action){
  gap(5);TextView b=button(label,false,action);b.setPadding(d(13),0,d(13),0);b.setGravity(Gravity.CENTER_VERTICAL);add(card,b,40);
 }
 boolean back(){if(!open())return false;if(mode==4)settings();else close(true);return true;}
 void close(boolean animate){
  if(!open())return;
  FrameLayout prev=shade;View sheet=moving;int oldMode=mode;
  if(search!=null) a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
  shade=null;card=null;mode=0;grid=null;search=null;frequent=null;count=null;
  quickPanel=null;appImages.clear();
  h.desk.widgets(true,animate);
  if(animate){
   if(oldMode==3||oldMode==4)prev.animate().alpha(0).setDuration(165).start();
   sheet.animate().alpha(0).scaleX(.96f).scaleY(.96f).translationY(d(oldMode==2?-10:18)).setInterpolator(new android.view.animation.PathInterpolator(.32f,0,.26f,1)).setDuration(165).withEndAction(()->h.removeView(prev)).start();
  }else h.removeView(prev);
 }
 void start(int id,String name){
  boolean already=open();
  replacingSheet=mode==3||mode==4;
  close(false);mode=id;h.desk.widgets(false,!already);shade=new FrameLayout(a);
  shade.setOnClickListener(v->close(true));card=column();card.setGravity(Gravity.TOP);
  int pad=id==2?0:id==3||id==4?15:12;
  card.setPadding(d(pad),d(pad),d(pad),d(pad));card.setClickable(true);
  if(name!=null){
   LinearLayout head=row();cell(head,text(name,20,true),36);
   ImageView exit=image(R.drawable.ic_x,17,ink());exit.setBackground(bg(0x12ffffff,18));
   exit.setPadding(d(9),d(9),d(9),d(9));exit.setContentDescription("Закрыть");exit.setOnClickListener(v->back());
   head.addView(exit,d(36),d(36));add(card,head,36);
  }
 }
 void present(){
  boolean panel=mode==2,drawer=mode==1;
  boolean landscape=h.getWidth()>h.getHeight();
  int w=Math.min(h.getWidth()-d(18),d(panel?282:drawer&&landscape?430:288));
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,-2,panel?Gravity.TOP|Gravity.END:Gravity.CENTER);
  if(panel)lp.setMargins(0,d(41),d(9),d(23));
  else if(drawer&&landscape)lp.setMargins(0,d(45),0,d(19));
  else if(drawer)lp.setMargins(0,d(64),0,d(50));
  else lp.setMargins(0,d(53),0,d(39));
  View body=card;
  if(!drawer){
   ScrollView sv=new ScrollView(a);sv.setVerticalScrollBarEnabled(false);sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
   sv.addView(card,-1,-2);body=sv;
  }
  int color=h.desk.mix(0xff060606,h.accent,mode==3||mode==4?.11f:.12f);
  boolean settingsSheet=mode==3||mode==4;
  if(settingsSheet){
   // Blend the waves into the surface only near the bottom of the sheet.
   int rgb=color&0xffffff;
   GradientDrawable veil=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,null);
   veil.setColors(new int[]{rgb,rgb,rgb|0x99000000,rgb|0xd6000000},new float[]{0,.71f,.89f,1});
   shade.setBackground(veil);
   if(!replacingSheet){
    shade.setAlpha(0);
    shade.animate().alpha(1).setDuration(275).setInterpolator(new android.view.animation.PathInterpolator(.18f,.78f,.21f,1)).start();
   }
  }
  body.setBackground(bg(settingsSheet?color:(color&0xffffff)|0xf0000000,panel?26:23));
  if(h.cfg.optBoolean("glass")&&h.frost!=null){
   View surface=body;Bitmap b=h.frost;int radius=d(panel?26:23);
   body.setBackground(new Drawable(){
    final Paint paint=new Paint(3);
    final RectF dst=new RectF();
    final int[] xy=new int[2],origin=new int[2];
    public void draw(Canvas canvas){
     View sheet=surface;
     sheet.getLocationInWindow(xy);h.getLocationInWindow(origin);
     float scale=Math.max(h.getWidth()/(float)b.getWidth(),h.getHeight()/(float)b.getHeight());
     float x=origin[0]-xy[0]+(h.getWidth()-scale*b.getWidth())/2;
     float y=origin[1]-xy[1]+(h.getHeight()-scale*b.getHeight())/2;
     dst.set(x,y,x+b.getWidth()*scale,y+b.getHeight()*scale);
     canvas.drawBitmap(b,null,dst,paint);
     canvas.drawColor((color&0xffffff)|0xc9000000);
    }
    public void getOutline(Outline o){o.setRoundRect(getBounds(),radius);}
    public void setAlpha(int n){paint.setAlpha(n);}
    public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.OPAQUE;}
   });
  }
  body.setClipToOutline(true);moving=body;
  if(panel){body.setPivotX(w);body.setPivotY(0);}
  shade.addView(body,lp);h.addView(shade,-1,-1);
  if(settingsSheet&&replacingSheet)return;
  body.setAlpha(settingsSheet?1:0);body.setScaleX(.96f);body.setScaleY(.96f);body.setTranslationY(d(panel?-10:18));
  body.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setDuration(275).setInterpolator(new android.view.animation.PathInterpolator(.18f,.78f,.21f,1)).start();
 }
 void iconReady(String key){for(ImageView im:appImages)if(key.equals(im.getTag()))im.setImageBitmap(h.icon(key));}
 View tile(String key){
  LinearLayout v=column();v.setGravity(Gravity.CENTER);
  ImageView im=new ImageView(a);im.setTag(key);appImages.add(im);im.setImageBitmap(h.icon(key));v.addView(im,d(34),d(34));
  TextView name=text(h.labels.get(key),9,false);name.setGravity(Gravity.CENTER);add(v,name,19);
  v.setOnClickListener(e->{
   int[] pos=new int[2],origin=new int[2];im.getLocationOnScreen(pos);h.getLocationOnScreen(origin);
   h.launch(key,new RectF((pos[0]-origin[0])/(float)h.getWidth(),(pos[1]-origin[1])/(float)h.getHeight(),im.getWidth()/(float)h.getWidth(),im.getHeight()/(float)h.getHeight()));
  });
  v.setOnLongClickListener(e->{pinMenu(key);return true;});
  v.setOnTouchListener((e,event)->{float scale=event.getActionMasked()==0?.91f:1;
   if(event.getActionMasked()!=2)im.animate().scaleX(scale).scaleY(scale).setDuration(105).start();return false;});
  v.setLayoutParams(new AbsListView.LayoutParams(-1,d(62)));return v;
 }
 int keyboardHeight;
 void keyboard(int height){
  keyboardHeight=height;
  if(mode!=1||shade==null)return;
  if(shade.getPaddingBottom()!=height)shade.setPadding(0,0,0,height);
 }
 void drawer(){
  start(1,null);keyboard(keyboardHeight);
  LinearLayout bar=row();bar.setBackground(bg(0x7510121b,21));bar.setPadding(d(11),0,d(5),0);
  bar.addView(image(R.drawable.ic_search,17,0xffdad9e9),d(17),d(17));bar.addView(new Space(a),d(6),1);
  search=new EditText(a);search.setTextSize(0,d(12));search.setSingleLine();search.setBackground(null);search.setTextColor(FG);
  search.setHintTextColor(0xffbdbdc4);search.setHint("Поиск Orbit · > команды");search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
  search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  bar.setFocusableInTouchMode(true);cell(bar,search,41);
  ImageView clear=image(R.drawable.ic_x,16,0xffdad9e9);clear.setOnClickListener(v->search.setText(""));clear.setVisibility(View.GONE);
  clear.setPadding(d(6),d(6),d(6),d(6));bar.addView(clear,d(28),d(28));
  ImageView settings=image(R.drawable.ic_sliders_horizontal,17,0xffdad9e9);
  settings.setContentDescription("Настройки");settings.setOnClickListener(v->settings());
  settings.setPadding(d(6),d(6),d(6),d(6));bar.addView(settings,d(30),d(30));add(card,bar,42);
  extra=column();
  ScrollView suggestions=new ScrollView(a){
   protected void onMeasure(int width,int height){super.onMeasure(width,MeasureSpec.makeMeasureSpec(d(108),MeasureSpec.AT_MOST));}
  };
  suggestions.addView(extra);add(card,suggestions,-2);
  frequent=column();TextView freq=text("  Часто используемые",10,false);freq.setPadding(0,d(8),0,0);freq.setTextColor(0xffcfcede);add(frequent,freq,32);
  ArrayList<String> ranked=new ArrayList<>(h.apps);JSONObject usage=h.group("count");
  ranked.sort((l,r)->Integer.compare(usage.optInt(r),usage.optInt(l)));
  LinearLayout popular=row();for(int i=0;i<Math.min(4,ranked.size());i++)cell(popular,tile(ranked.get(i)),62);
  add(frequent,popular,62);add(card,frequent,94);gap(12);
  grid=new GridView(a);grid.setNumColumns(h.getWidth()>h.getHeight()?6:4);grid.setSelector(new ColorDrawable(0));
  grid.setVerticalScrollBarEnabled(false);grid.setVerticalSpacing(d(4));grid.setClipToPadding(false);
  grid.setAdapter(new BaseAdapter(){
   public int getCount(){return results.size();}
   public Object getItem(int i){return results.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View old,ViewGroup parent){
    if(old!=null)appImages.remove(((LinearLayout)old).getChildAt(0));
    return tile(results.get(i));
   }
  });
  LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,d(300),1);card.addView(grid,gl);
  gap(5);View divider=new View(a);divider.setBackgroundColor(0x20ffffff);card.addView(divider,-1,1);
  count=new TextView(a){
   protected void onDraw(Canvas c){super.onDraw(c);if(getTag()!=null){
    Paint p=getPaint();String value=getTag().toString();c.drawText(value,getWidth()-d(3)-p.measureText(value),getBaseline(),p);
   }}
  };count.setTextSize(0,d(10));count.setGravity(Gravity.CENTER_VERTICAL);count.setTextColor(0xffbfbfc6);count.setPadding(d(3),d(5),d(3),0);add(card,count,24);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable s){clear.setVisibility(s.length()>0?View.VISIBLE:View.GONE);refreshApps();}
  });
  search.setOnEditorActionListener((v,id,e)->{if(results.isEmpty()&&extra.getChildCount()==1)extra.getChildAt(0).performClick();else if(results.size()==1)h.launch(results.get(0),new RectF(.4f,.4f,.1f,.05f));return true;});
  shade.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(mode==1&&b!=ob)refreshApps();});
  refreshApps();present();bar.requestFocus();
 }
 void refreshApps(){
  if(mode!=1||search==null||grid==null)return;
  String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
  frequent.setVisibility(q.isEmpty()&&h.getHeight()-keyboardHeight>d(550)?View.VISIBLE:View.GONE);
  results.clear();for(String k:h.apps)if(h.labels.get(k).toLowerCase(Locale.ROOT).contains(q))results.add(k);
  ((BaseAdapter)grid.getAdapter()).notifyDataSetChanged();grid.setSelection(0);
  String msg=results.isEmpty()?"Ничего не найдено":"Библиотека     "+results.size()+" / "+h.apps.size();
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("([0-9]+(?:[.][0-9]+)?) *([+*/-]) *([0-9]+(?:[.][0-9]+)?)").matcher(q.replace(',','.'));
  if(m.matches()){double x=Double.parseDouble(m.group(1)),y=Double.parseDouble(m.group(3));String op=m.group(2);
   msg=op.equals("/")&&y==0?"Делить на ноль нельзя":"= "+java.text.NumberFormat.getInstance().format(op.equals("+")?x+y:op.equals("-")?x-y:op.equals("*")?x*y:x/y);}
  if(!results.isEmpty()){
   count.setText("Библиотека");
   count.setTag(results.size()+" / "+h.apps.size());
  }else{count.setTag(null);count.setText(msg);}
  h.studio.search(q,extra);
 }
 void pinMenu(String key){
  start(6,h.labels.get(key));pinOption(h.pins,key,6,"В док","Убрать из дока");pinOption(h.page,key,12,"На рабочий стол", "Убрать со стола");
  android.content.pm.ResolveInfo entry=a.entries.get(key);
  if(entry!=null&&(entry.activityInfo.applicationInfo.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)==0){
   String pkg=entry.activityInfo.packageName;
   line("Удалить приложение",()->{
    close(false);a.launch(new android.content.Intent(android.content.Intent.ACTION_DELETE,android.net.Uri.fromParts("package",pkg,null)));
   });
   ((TextView)card.getChildAt(card.getChildCount()-1)).setTextColor(0xffffafa6);
  }
  present();
 }
 void pinOption(List<String> list,String key,int max,String add,String remove){
  line(list.contains(key)?remove:add,()->{
   list.removeIf(k->!h.apps.contains(k));
   if(!list.remove(key)){if(list.size()>=max){a.note("Нет свободных мест");return;}list.add(key);}
   h.save();close(true);
  });
 }
 void alerts(){
  start(5,"Уведомления");
  if(!h.allowed)line("Настроить доступ",()->a.action(5,0));
  else if(h.alerts.isEmpty())add(card,text("Нет новых уведомлений",12,false),35);
  else for(String key:h.alerts){LinearLayout l=row();cell(l,tile(key),65);cell(l,text(h.labels.get(key),12,false),65);l.setOnClickListener(v->h.launch(key,new RectF(.2f,.45f,.1f,.05f)));add(card,l,65);}
  present();
 }
 void refreshControls(){if(quickPanel!=null)quickPanel.refresh();}
 SeekBar slider(int initial,IntConsumer change){
  SeekBar s=new SeekBar(a);s.setMax(100);s.setProgress(initial);
  android.content.res.ColorStateList color=android.content.res.ColorStateList.valueOf(h.accent);
  s.setProgressTintList(color);s.setThumbTintList(color);
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int n,boolean user){if(user)change.accept(n);}
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){}
  });return s;
 }
 void quick(){
  start(2,null);quickPanel=new QuickPanel(h);add(card,quickPanel,494);present();a.command(0,0);
 }
 void wallpaperMark(ImageView mark,boolean checked,int color){
  GradientDrawable circle=new GradientDrawable();
  circle.setShape(GradientDrawable.OVAL);
  circle.setColor(checked?color:0x77101218);
  if(!checked)circle.setStroke(d(1.6f),0xe6ffffff);
  mark.setBackground(circle);
  mark.setImageDrawable(checked?glyph(R.drawable.ic_check,15,INK):null);
 }
 void settings(){settings(false,-1);}
 void settings(boolean manage,int offset){
  start(3,"Orbit");
  List<String> all=h.walls();
  LinearLayout heading=row();TextView head=text("Обои",14,true);heading.addView(head,d(40),d(35));
  TextView badge=text(String.valueOf(all.size()),11,false);badge.setGravity(Gravity.CENTER);badge.setBackground(bg(0x14ffffff,9));badge.setTextColor(0xffc7c8c3);
  heading.addView(badge,d(22),d(17));cell(heading,new Space(a),20);
  HorizontalScrollView scroll=new HorizontalScrollView(a);scroll.setHorizontalScrollBarEnabled(false);
  Set<String> selected=new LinkedHashSet<>();
  TextView remove=button("Убрать",false,()->remove(selected,scroll));
  remove.setEnabled(false);remove.setAlpha(.45f);
  final int removalColor=0xffffb4ab;
  remove.setTextColor(removalColor);
  remove.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffb4ab),bg(0x24ffb4ab,16),null));
  LinearLayout.LayoutParams removeParams=new LinearLayout.LayoutParams(d(82),d(32));
  removeParams.rightMargin=d(8);heading.addView(remove,removeParams);
  TextView toggle=text("",11,false);toggle.setGravity(Gravity.CENTER);
  heading.addView(toggle,d(78),d(32));gap(8);add(card,heading,38);gap(5);
  List<Runnable> refreshMarks=new ArrayList<>();
  // Keep the strip and decoded thumbnails attached during mode changes.
  java.util.function.Consumer<Boolean> editMode=editing->{
   toggle.setSelected(editing);
   toggle.setText(editing?"Готово":"Изменить");
   toggle.setTypeface(editing?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
   toggle.getLayoutParams().width=d(editing?68:78);
   style(toggle,editing);
   selected.clear();
   remove.setVisibility(editing?View.VISIBLE:View.GONE);
   remove.setText("Убрать");remove.setEnabled(false);remove.setAlpha(.45f);
   for(Runnable refresh:refreshMarks)refresh.run();
  };
  toggle.setOnClickListener(v->editMode.accept(!toggle.isSelected()));
  LinearLayout strip=row();scroll.addView(strip,-2,-1);
  for(String key:all){
   FrameLayout frame=new FrameLayout(a);ImageView im=new ImageView(a);
   im.setContentDescription("Обои "+(strip.getChildCount()+1));im.setScaleType(ImageView.ScaleType.CENTER_CROP);
   im.setBackground(bg(SURFACE,13));im.setClipToOutline(true);frame.addView(im,-1,-1);
   boolean picked=key.equals(h.cfg.optString("wall"));
   if(picked){
    GradientDrawable outline=bg(0,15);outline.setStroke(d(2),h.accent);frame.setForeground(outline);
   }
   ImageView mark=new ImageView(a);
   {
    mark.setPadding(d(2.5f),d(2.5f),d(2.5f),d(2.5f));
    mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(19),d(19),Gravity.TOP|Gravity.END);
    lp.setMargins(0,d(6),d(6),0);frame.addView(mark,lp);
   }
   refreshMarks.add(()->{
    boolean editing=toggle.isSelected();
    mark.animate().cancel();mark.setScaleX(1);mark.setScaleY(1);
    mark.setVisibility(editing||picked?View.VISIBLE:View.INVISIBLE);
    if(editing||picked)wallpaperMark(mark,!editing,h.accent);
    frame.setSelected(false);
    im.animate().cancel();im.setAlpha(1f);
   });
   frame.setOnClickListener(v->{
    if(!toggle.isSelected()){close(false);h.wallpaper(key,true);return;}
    boolean chosen=!selected.remove(key);
    if(chosen){
     if(selected.size()>=all.size()-1){a.note("Оставь хотя бы один фон");return;}
     selected.add(key);
    }
    wallpaperMark(mark,chosen,removalColor);
    mark.animate().cancel();
    mark.setScaleX(.78f);mark.setScaleY(.78f);
    mark.animate().scaleX(1).scaleY(1).setDuration(195).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
    im.animate().alpha(chosen?.55f:1f).setDuration(145).start();
    frame.setSelected(chosen);
    remove.setEnabled(!selected.isEmpty());remove.setAlpha(selected.isEmpty()?.45f:1f);
    remove.setText(selected.isEmpty()?"Убрать":"Убрать ("+selected.size()+")");
   });
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d(67),d(113));lp.rightMargin=d(8);strip.addView(frame,lp);
   if(offset<0&&picked)scroll.post(()->scroll.scrollTo(frame.getLeft()-(scroll.getWidth()-frame.getWidth())/2,0));
   h.io.execute(()->{try{Bitmap bmp=h.read(key,5);im.post(()->{if(im.isAttachedToWindow())im.setImageBitmap(bmp);});}catch(Exception ignored){}});
  }
  editMode.accept(manage);
  if(offset>=0)scroll.post(()->scroll.scrollTo(offset,0));
  scroll.setPadding(d(3),0,d(3),0);add(card,scroll,123);gap(5);
  LinearLayout actions=row();TextView plus=button("＋  Добавить",true,()->a.action(10,0));plus.setTextSize(0,d(13));plus.setBackground(bg(h.accent,22));cell(actions,plus,43);
  add(card,actions,44);gap(21);group();
  boolean home=h.cfg.optBoolean("syncHome",true);
  toggleSetting("Обои Android",home,()->{Home.put(h.cfg,"syncHome",!home);if(home)Home.put(h.cfg,"syncLock",false);h.save();h.sync(true);settings();});
  String[] styles={"Orbit · Мягкая","Orbit · Яркая","Orbit · Экспрессия","Orbit · Сдержанная","Авто · Android"};
  LinearLayout picker=row();picker.setPadding(d(12),0,d(12),0);
  TextView styleTitle=text("Палитра Android",12,false);picker.addView(styleTitle,d(111),d(40));
  cell(picker,button(styles[h.cfg.optInt("themeStyle")]+"   ﹀",false,()->new AlertDialog.Builder(a).setTitle("Палитра Android").setItems(styles,(dlg,n)->{Home.put(h.cfg,"themeStyle",n);h.save();WallSync.palette(a.getApplicationContext(),n,h.accent&0xffffff,true);settings();}).show()),30);grouped(picker);
  if(home)toggleSetting("Экран блокировки",h.cfg.optBoolean("syncLock"),()->{Home.put(h.cfg,"syncLock",!h.cfg.optBoolean("syncLock"));h.save();h.sync(true);settings();});
  group();setting("Оформление",R.drawable.ic_palette,h.studio::appearance);
  setting("Жесты",R.drawable.ic_sliders_horizontal,h.studio::gestures);
  h.studio.headset();
  group();setting("Вид часов",R.drawable.ic_clock_3,this::clock);
  setting("Виджеты",R.drawable.ic_layout_grid,()->{close(false);h.desk.edit=true;h.desk.invalidate();});
  setting("Значки · "+(h.cfg.optBoolean("original")?"оригинальные":"в тон обоям"),R.drawable.ic_palette,()->{Home.put(h.cfg,"original",!h.cfg.optBoolean("original"));h.save();settings();});
  group();setting("Домашний экран Android",R.drawable.ic_house,()->a.action(7,0));
  setting("Настройки системы",R.drawable.ic_settings,()->a.action(4,0));
  if(!h.allowed)setting("Доступ к плееру и уведомлениям",R.drawable.ic_bell,()->a.action(5,0));
  present();
 }
 void toggleSetting(String label,boolean state,Runnable change){
  LinearLayout r=row();r.setPadding(d(10),0,d(12),0);cell(r,text(label,12,false),43);
  FrameLayout track=new FrameLayout(a);track.setBackground(bg(state?h.accent:0x38ffffff,16));
  View thumb=new View(a);thumb.setBackground(bg(state?INK:-1,8));
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(14),d(14),Gravity.CENTER_VERTICAL|Gravity.START);lp.leftMargin=d(state?17:3);
  track.addView(thumb,lp);r.addView(track,d(34),d(20));r.setOnClickListener(v->change.run());grouped(r);
 }
 void confirm(String prompt,String yes,Runnable action){
  new AlertDialog.Builder(a).setMessage(prompt).setNegativeButton("Отмена",null).setPositiveButton(yes,(dlg,n)->action.run()).show();
 }
 void remove(Set<String> selected,HorizontalScrollView scroll){
  if(selected.isEmpty())return;
  confirm("Убрать из списка ("+selected.size()+")? Оригиналы останутся в галерее.","Убрать",()->{
   List<String> all=h.walls();
   selected.retainAll(all);
   if(selected.containsAll(all)){a.note("Оставь хотя бы один фон");return;}
   List<String> hidden=Home.strings(h.cfg.optJSONArray("hiddenWalls"));
   String current=h.cfg.optString("wall");
   String next=WallRemoval.apply(all,selected,current,hidden,a.gallery::remove);
   Home.put(h.cfg,"hiddenWalls",new JSONArray(hidden));
   if(!next.equals(current)){Home.put(h.cfg,"wall",next);h.wallpaper(next,true);}
   h.save();settings(true,scroll.getScrollX());
   if(!selected.isEmpty())a.note("Не удалось убрать фонов: "+selected.size());
  });
 }
 void clock(){
  start(4,"Вид часов");
  JSONObject prefs=h.group("clock");
  View preview=new View(a){
   protected void onDraw(Canvas c){
    if(h.background!=null){
     Bitmap b=((BitmapDrawable)h.background.getDrawable()).getBitmap();
     float factor=Math.max(getWidth()/(float)b.getWidth(),getHeight()/(float)b.getHeight());
     float x=(getWidth()-b.getWidth()*factor)/2,y=(getHeight()-b.getHeight()*factor)/2;
     c.drawBitmap(b,null,new RectF(x,y,getWidth()-x,getHeight()-y),null);
    }
    c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(h.u,h.u);c.translate(-46.5f,-44.5f);
    h.desk.drawClock(c);c.restore();
   }
  };
  gap(9);if(h.background!=null){

   preview.setBackground(bg(SURFACE,16));preview.setClipToOutline(true);
  }add(card,preview,113);
  options("Форма","shape",new String[]{"Цветок","Круг","Квадрат","Без фона"},preview);
  options("Дата","date",new String[]{"Полная","31.12","День","Скрыть"},preview);
  options("Цифры","font",new String[]{"Жирные","Обычные","С засечками"},preview);
  add(card,text("Плотность фона",11,false),28);
  add(card,slider(prefs.optInt("opacity",100),n->{Home.put(prefs,"opacity",n);preview.invalidate();h.desk.invalidate();h.save();}),35);
  LinearLayout actions=row();cell(actions,button("Сбросить",false,()->{h.cfg.remove("clock");h.save();clock();}),38);cell(actions,button("Готово",true,()->close(true)),38);add(card,actions,42);present();
 }
 void options(String title,String key,String[] labels,View preview){
  JSONObject cfg=h.group("clock");add(card,text(title,11,false),28);
  LinearLayout r=row();
  for(int i=0;i<labels.length;i++){
   int selected=i;
   TextView b=button(labels[i],i==cfg.optInt(key),()->{
    Home.put(cfg,key,selected);h.save();preview.invalidate();h.desk.invalidate();
    for(int j=0;j<r.getChildCount();j++)style((TextView)r.getChildAt(j),selected==j);
   });b.setTextSize(0,d(10));cell(r,b,34);
  }add(card,r,36);
 }
}
