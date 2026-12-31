package dev.orbit.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;

import android.media.*;
import android.media.session.*;
import android.provider.Settings;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import org.json.*;
public class Main extends Activity {
 Gallery gallery; Home w; AudioManager audio; SharedPreferences prefs;
 volatile Map<String,ResolveInfo> entries=Collections.emptyMap();

 MediaController player; Bitmap cover; boolean running,ready;
 Handler handler=new Handler(Looper.getMainLooper());
 void note(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
 void launch(Intent i){try{startActivity(i);}catch(Exception e){Toast.makeText(this,"Недоступно на этом устройстве",0).show();}}
 public void onCreate(Bundle b){
  super.onCreate(b);gallery=new Gallery(this);prefs=getPreferences(0);audio=getSystemService(AudioManager.class);
  android.widget.FrameLayout frame=new android.widget.FrameLayout(this);
  frame.setBackgroundColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=30){
   float hz=0;
   for(Display.Mode mode:getDisplay().getSupportedModes())hz=Math.max(hz,mode.getRefreshRate());
   WindowManager.LayoutParams lp=getWindow().getAttributes();lp.preferredRefreshRate=hz;getWindow().setAttributes(lp);
  }
  w=new Home(this);frame.addView(w,-1,-1);setContentView(frame);
  if(Build.VERSION.SDK_INT>=30){
   getWindow().setDecorFitsSystemWindows(false);
   frame.setOnApplyWindowInsetsListener((v,i)->{
    // Keep the camera cutout clear even while the status bar is hidden.
    // Resize the drawer only. Keep the wallpaper behind the entire IME transition.
    Insets safe=i.getInsets(WindowInsets.Type.displayCutout());
    w.panels.keyboard(Math.max(0,i.getInsets(WindowInsets.Type.ime()).bottom-safe.bottom));
    v.setPadding(safe.left,0,safe.right,safe.bottom);
    return WindowInsets.CONSUMED;
   });
  }
  hideStatus();
  initCamera();ready=true;watchBattery();scan();
 }
 String previousList="";
 void scan(){new Thread(()->{
  PackageManager pm=getPackageManager();Map<String,ResolveInfo> map=new HashMap<>();JSONArray list=new JSONArray();
  for(ResolveInfo a:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   ActivityInfo ai=a.activityInfo;if(getPackageName().equals(ai.packageName))continue;
   String k=new ComponentName(ai.packageName,ai.name).flattenToString();

   map.put(k,a);list.put(new JSONArray().put(k).put(a.loadLabel(pm).toString()));
  }
  String next=list.toString();
  runOnUiThread(()->{
   if(isDestroyed())return;
   entries=map;
   if(!previousList.equals(next)){previousList=next;w.appsChanged();}
  });
 }).start();}
 final java.util.concurrent.ExecutorService commands=java.util.concurrent.Executors.newSingleThreadExecutor();
 boolean linked,torch;
 String flashId;
 android.hardware.camera2.CameraManager camera;
 final android.hardware.camera2.CameraManager.TorchCallback flashCallback=new android.hardware.camera2.CameraManager.TorchCallback(){
  public void onTorchModeChanged(String id,boolean on){if(id.equals(flashId)){torch=on;quickState();}}
 };
 void initCamera(){
  try{
   camera=getSystemService(android.hardware.camera2.CameraManager.class);
   for(String id:camera.getCameraIdList()){
    android.hardware.camera2.CameraCharacteristics c=camera.getCameraCharacteristics(id);
    if(Boolean.TRUE.equals(c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE))&&Integer.valueOf(1).equals(c.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING))){flashId=id;break;}
   }
   camera.registerTorchCallback(flashCallback,handler);
  }catch(Exception ignored){}
 }
 void toggleFlash(){
  try{
   if(checkSelfPermission("android.permission.CAMERA")!=0){requestPermissions(new String[]{"android.permission.CAMERA"},32);return;}
   if(flashId==null)initCamera();
   camera.setTorchMode(flashId,!torch);
  }catch(Exception e){note("Фонарик недоступен");}
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] grant){
  super.onRequestPermissionsResult(r,p,grant);
  if(r==52){
   w.studio.save("headset",grant.length>0&&grant[0]==0);
   watchBattery();if(w.panels.mode==3)w.panels.settings();return;
  }
  if(r==32&&grant.length>0&&grant[0]==0)toggleFlash();
 }
 int volume(int stream){return Math.round(100f*audio.getStreamVolume(stream)/Math.max(1,audio.getStreamMaxVolume(stream)));}
 int lightRevision;
 int preview=-1;
 void cancelLight(){
  preview=-1;lightRevision++;
  WindowManager.LayoutParams lp=getWindow().getAttributes();
  lp.screenBrightness=-1;getWindow().setAttributes(lp);
 }
 void brightness(int n,boolean commit){
  int value=Math.max(1,Math.round(n*2.55f));
  int revision=++lightRevision;
  if(preview!=value){
   preview=value;
   WindowManager.LayoutParams lp=getWindow().getAttributes();
   lp.screenBrightness=Math.max(.01f,value/255f);getWindow().setAttributes(lp);
  }
  if(!commit)return;
  boolean automatic=w.switches[5];
  commands.execute(()->{
   String key=KeyProvider.key(this);
   boolean ok=(!automatic||Control.send(key,5,0))&&Control.send(key,3,value);
   runOnUiThread(()->{
    if(isDestroyed()||revision!=lightRevision)return;
    if(!ok){note("Яркость изменена только в Orbit. Для Android нужен помощник ADB");return;}
    cancelLight();quickState();
   });
  });
 }
 void quickState(){
  if(!running||!ready)return;
  ContentResolver cr=getContentResolver();
  boolean wifi=getApplicationContext().getSystemService(android.net.wifi.WifiManager.class).isWifiEnabled();
  int bt=Settings.Global.getInt(cr,"bluetooth_on",0);
  int rotation=Settings.System.getInt(cr,"accelerometer_rotation",0);
  int auto=Settings.System.getInt(cr,"screen_brightness_mode",0);
  int light=Settings.System.getInt(cr,"screen_brightness",128);
  w.controls(linked,wifi,bt==1,rotation==1,auto==1,torch,preview<0?light:preview);
 }
 void command(int id,int value){
  if(!running||isDestroyed())return;
  if(id==6){toggleFlash();return;}
  if(id>=7&&id<=10){
   int stream=new int[]{3,2,5,4}[id-7];
   try{audio.setStreamVolume(stream,Math.round(audio.getStreamMaxVolume(stream)*Math.max(0,Math.min(100,value))/100f),0);}
   catch(Exception e){note("Android ограничил громкость");}
   quickState();return;
  }
  if(id<0||id>5)return;
  commands.execute(()->{
   boolean ok=Control.send(KeyProvider.key(Main.this),id,value);
   runOnUiThread(()->{
    if(isDestroyed())return;
    linked=ok;
    if(!ok&&id>0)note("Нужен помощник Orbit через ADB");quickState();
    if(id>0)handler.postDelayed(this::quickState,550);
   });
  });
 }
 void openApp(String k,RectF bounds){
  double left=bounds.left,top=bounds.top,width=bounds.width(),height=bounds.height();
    if(!running||!entries.containsKey(k))return;
    Intent intent=Intent.makeMainActivity(ComponentName.unflattenFromString(k))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    int vw=w.getWidth(),vh=w.getHeight();
    int x=Math.max(0,Math.min(vw-1,(int)Math.round(left*vw)));
    int y=Math.max(0,Math.min(vh-1,(int)Math.round(top*vh)));
    int dx=Math.min(vw-x,(int)Math.round(width*vw));
    int dy=Math.min(vh-y,(int)Math.round(height*vh));
    launching=true;
    if(dx<=0||dy<=0){launch(intent);return;}
    try{
     int startW=Math.max(dx,Math.round(vw*.22f));
     int startH=Math.round(startW*(float)vh/vw);
     ActivityOptions options=ActivityOptions.makeScaleUpAnimation(w,x+(dx-startW)/2,y+(dy-startH)/2,startW,startH);
     startActivity(intent,options.toBundle());
    }catch(RuntimeException ex){
     launching=false;
     launch(intent);
    }
 }
 void action(int id,int value){
   try{
    String[] intents={Settings.Panel.ACTION_INTERNET_CONNECTIVITY,Settings.ACTION_BLUETOOTH_SETTINGS,Settings.ACTION_SOUND_SETTINGS,Settings.ACTION_DISPLAY_SETTINGS,Settings.ACTION_SETTINGS,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,"android.intent.action.SHOW_ALARMS",Settings.ACTION_HOME_SETTINGS};
    if(id==5&&Build.VERSION.SDK_INT>=30){
     try{
      startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
       .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,new ComponentName(Main.this,Listener.class).flattenToString()));
      return;
     }catch(ActivityNotFoundException|SecurityException ignored){}
    }
    if(id==16 && player!=null){
     Intent open=getPackageManager().getLaunchIntentForPackage(player.getPackageName());
     if(open!=null)launch(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }
    if(id==17 && player!=null){
     MediaMetadata current=player.getMetadata();
     if(current!=null && current.getDescription().toString().equals(lastTrack)){
      PlaybackState.CustomAction action=collectionAction(player.getPlaybackState());
      if(action!=null && value==(savedAction(action)?2:1))
       player.getTransportControls().sendCustomAction(action,action.getExtras());
     }
    }
    if(id==14)launch(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    if(id==15)launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));
    if(id>=0&&id<intents.length)launch(new Intent(intents[id]));
    if(id==8)audio.setStreamVolume(3,Math.round(value*audio.getStreamMaxVolume(3)/100f),0);
    if(id==9){WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=Math.max(.01f,value/100f);getWindow().setAttributes(p);}
    if(id==10)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1);
    if(player!=null){MediaController.TransportControls t=player.getTransportControls();if(id==11)t.skipToPrevious();if(id==12)t.skipToNext();if(id==13){if(playing())t.pause();else t.play();}}
   }catch(Exception e){Toast.makeText(Main.this,"Действие недоступно",0).show();}
 }
 protected void onActivityResult(int r,int c,Intent i){
  super.onActivityResult(r,c,i);
  if(r!=1||c!=RESULT_OK||i==null)return;
  LinkedHashSet<android.net.Uri> selected=new LinkedHashSet<>();
  if(i.getData()!=null)selected.add(i.getData());
  ClipData clip=i.getClipData();
  if(clip!=null)for(int j=0;j<clip.getItemCount();j++)selected.add(clip.getItemAt(j).getUri());
  note("Добавляю обои…");
  new Thread(()->{
   JSONArray ids=new JSONArray();int failed=0;
   for(android.net.Uri uri:selected){
    try{ids.put(gallery.add(uri));}catch(Exception e){failed++;}
   }
   final int count=failed;
   runOnUiThread(()->{if(!isDestroyed())w.imported(ids,count);});
  }).start();
 }
 boolean playing(){return player!=null&&player.getPlaybackState()!=null&&player.getPlaybackState().getState()==3;}
 String lastTrack="";
 MediaController observed;
 final Runnable syncMedia=()->{if(running)media();};
 final MediaController.Callback changes=new MediaController.Callback(){
  private void sync(){handler.removeCallbacks(syncMedia);handler.post(syncMedia);}
  public void onPlaybackStateChanged(PlaybackState state){sync();}
  public void onMetadataChanged(MediaMetadata data){sync();}
  public void onSessionDestroyed(){sync();}
 };
 final MediaSessionManager.OnActiveSessionsChangedListener sessions=list->{if(running)media();};
 boolean watching;
 void observe(MediaController c){
  if(observed!=null&&c!=null&&observed.getSessionToken().equals(c.getSessionToken()))return;
  if(observed!=null)observed.unregisterCallback(changes);
  observed=c;cover=null;
  if(c!=null)c.registerCallback(changes,handler);
 }
 void stopWatch(){
  observe(null);
  if(watching)getSystemService(MediaSessionManager.class).removeOnActiveSessionsChangedListener(sessions);
  watching=false;handler.removeCallbacks(syncMedia);
 }
 boolean savedAction(PlaybackState.CustomAction action){
  String name=action.getName().toString().toLowerCase(Locale.ROOT);
  return name.startsWith("удалить")||name.startsWith("убрать")||name.startsWith("remove")||name.startsWith("unlike");
 }
 PlaybackState.CustomAction collectionAction(PlaybackState state){
  if(state==null||player==null)return null;
  String pkg=player.getPackageName();
  if("com.metrolist.music".equals(pkg)){
   for(PlaybackState.CustomAction a:state.getCustomActions())
    if("TOGGLE_LIKE".equals(a.getAction()))return a;
   return null;
  }
  if(!"com.spotify.music".equals(pkg))return null;
  for(PlaybackState.CustomAction a:state.getCustomActions()){
   String n=a.getName().toString().toLowerCase(Locale.ROOT);
   if(n.matches(".*(коллекци|избранн|любимы|library|liked songs|favorites).*")||n.equals("like")||n.equals("unlike"))return a;
  }
  return null;
 }
 void media(){
  try{
   if(!watching){
    getSystemService(MediaSessionManager.class).addOnActiveSessionsChangedListener(sessions,new ComponentName(this,Listener.class),handler);
    watching=true;
   }
   List<MediaController> all=getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(Main.this,Listener.class));
   player=null;
   for(MediaController m:all){
    PlaybackState state=m.getPlaybackState();
    if(state==null||m.getMetadata()==null)continue;
    if(state.getState()==PlaybackState.STATE_PLAYING){player=m;break;}
    if(player==null&&state.getState()==PlaybackState.STATE_PAUSED)player=m;
   }
   observe(player);
   MediaMetadata m=player==null?null:player.getMetadata();
   if(m!=null){
    cover=m.getDescription().getIconBitmap();
    lastTrack=m.getDescription().toString();PlaybackState s=player.getPlaybackState();long dur=m.getLong(MediaMetadata.METADATA_KEY_DURATION);
    long pos=s==null?0:s.getPosition()+(playing()&&s.getLastPositionUpdateTime()>0?(long)((SystemClock.elapsedRealtime()-s.getLastPositionUpdateTime())*s.getPlaybackSpeed()):0);
    PlaybackState.CustomAction fav=collectionAction(s);
    w.media(Objects.toString(m.getDescription().getTitle(),""),Objects.toString(m.getString(MediaMetadata.METADATA_KEY_ARTIST),""),
     playing(),cover,pos,dur,fav==null?0:savedAction(fav)?2:1);
    return;
   }
  }catch(Exception ignored){player=null;}
  cover=null;w.noMusic();
 }
 long chargeMinutes=-1;
 int headsetLevel=-1;
 boolean watchingBattery;
 static final String LEVEL="android.bluetooth.device.action.BATTERY_LEVEL_CHANGED";
 final BroadcastReceiver batteryReceiver=new BroadcastReceiver(){
  public void onReceive(Context context,Intent event){
   if(!watchingBattery)return;
   try{
    android.bluetooth.BluetoothDevice device=event.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
    if(device==null)return;
    android.bluetooth.BluetoothClass type=device.getBluetoothClass();
    if(type==null||type.getMajorDeviceClass()!=android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO)return;
    if(LEVEL.equals(event.getAction())){
     int n=event.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL",-1);
     headsetLevel=n>=0&&n<=100?n:-1;
    }else headsetLevel=-1;
    w.desk.invalidate();w.panels.refreshControls();
   }catch(SecurityException denied){headsetLevel=-1;}
  }
 };
 void watchBattery(){
  if(watchingBattery){unregisterReceiver(batteryReceiver);watchingBattery=false;}
  headsetLevel=-1;
  if(!w.cfg.optBoolean("headset")||(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Studio.BT)!=0))return;
  IntentFilter f=new IntentFilter(LEVEL);
  f.addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED);
  try{
   if(Build.VERSION.SDK_INT>=33)registerReceiver(batteryReceiver,f,Context.RECEIVER_EXPORTED);
   else registerReceiver(batteryReceiver,f);
   watchingBattery=true;
  }catch(SecurityException ignored){}
 }
 Runnable tick=()->{
  if(!running||!ready)return;
  refreshStatus();
 };
 void refreshStatus(){
  BatteryManager bm=getSystemService(BatteryManager.class);
  ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();
  getSystemService(ActivityManager.class).getMemoryInfo(mem);
  if(mem.totalMem>0)w.memory=(int)(100-100*mem.availMem/mem.totalMem);
  w.battery=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
  w.charging=bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)==BatteryManager.BATTERY_STATUS_CHARGING;
  long eta=w.charging&&w.battery<100?bm.computeChargeTimeRemaining():-1;
  chargeMinutes=eta>0?(eta+59999)/60000:-1;
  android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
  w.online=cm.getActiveNetwork()!=null;
  quickState();
  boolean allowed=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(Main.this,Listener.class));
  w.notifications(allowed,Listener.packages);
  if(allowed){Listener.ensureConnected(this);media();}else{stopWatch();player=null;cover=null;w.noMusic();}
  handler.postDelayed(tick,1500);
 }
 private void hideStatus(){
  if(Build.VERSION.SDK_INT>=30){
   WindowInsetsController controller=getWindow().getInsetsController();
   if(controller!=null){
    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    controller.hide(WindowInsets.Type.statusBars());
   }
  }else{
   View decor=getWindow().getDecorView();
   decor.setSystemUiVisibility(decor.getSystemUiVisibility()|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  }
 }
 @Override public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);
  if(focused)hideStatus();
 }
 volatile JSONObject homeTargets=new JSONObject();
 // Launcher3 GestureNavContract: only return geometry, never a surface or a handle to our window.
 private void replyToGesture(Intent intent){
  try{
   Bundle gesture=intent.getBundleExtra("gesture_nav_contract_v1");
   if(gesture==null)return;
   intent.removeExtra("gesture_nav_contract_v1");
   ComponentName component=gesture.getParcelable(Intent.EXTRA_COMPONENT_NAME);
   Message callback=gesture.getParcelable("android.intent.extra.REMOTE_CALLBACK");
   if(component==null||callback==null||callback.replyTo==null||
      !android.os.Process.myUserHandle().equals(gesture.getParcelable(Intent.EXTRA_USER)))return;
   JSONArray box=homeTargets.optJSONArray(component.getPackageName());
   if(box==null)box=homeTargets.optJSONArray("_drawer");
   if(box==null||w.getWidth()==0||w.getHeight()==0)return;
   int[] offset=new int[2];w.getLocationOnScreen(offset);
   RectF rect=new RectF();
   rect.set((float)box.getDouble(0)*w.getWidth(),(float)box.getDouble(1)*w.getHeight(),
     (float)box.getDouble(2)*w.getWidth(),(float)box.getDouble(3)*w.getHeight());
   if(rect.isEmpty()||!rect.intersect(0,0,w.getWidth(),w.getHeight()))return;
   rect.offset(offset[0],offset[1]);
   Message result=Message.obtain();result.copyFrom(callback);
   Bundle data=new Bundle();data.putParcelable("gesture_nav_contract_icon_position",rect);
   result.setData(data);callback.replyTo.send(result);
   android.util.Log.d("OrbitMotion","Sent home target "+rect);
  }catch(Exception ignored){}
 }
 private final Runnable refreshApps=()->{if(running)scan();};
 private boolean launching;
 public void onStop(){if(launching)w.close(false);super.onStop();}
 public void onResume(){
  super.onResume();running=true;boolean fromApp=launching;launching=false;w.resume(fromApp);
  handler.removeCallbacks(tick);handler.postDelayed(tick,fromApp?350:0);handler.postDelayed(refreshApps,550);
 }
 public void onPause(){running=false;stopWatch();handler.removeCallbacks(tick);handler.removeCallbacks(refreshApps);super.onPause();}
 public void onDestroy(){ready=false;if(watchingBattery)unregisterReceiver(batteryReceiver);handler.removeCallbacksAndMessages(null);commands.shutdownNow();w.dispose();if(camera!=null)camera.unregisterTorchCallback(flashCallback);super.onDestroy();}
 public void onBackPressed(){w.back();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);replyToGesture(i);w.close(!launching);}
}
