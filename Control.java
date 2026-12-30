package dev.orbit.home;
import java.net.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.util.concurrent.TimeUnit;

// Only fixed, bounded actions. Never accept command lines or paths from clients.
public final class Control {
 static final String NAME="dev.orbit.home.controls.v1";
 static boolean execute(String... argv)throws Exception{
  java.lang.Process proc=new ProcessBuilder(argv).redirectErrorStream(true).start();
  if(!proc.waitFor(5,TimeUnit.SECONDS)){proc.destroy();return false;}
  return proc.exitValue()==0;
 }
 static boolean theme(int style,int rgb)throws Exception{
  String key="theme_customization_overlay_packages",prefix="android.theme.customization.";
  String[] styles={"TONAL_SPOT","VIBRANT","EXPRESSIVE","SPRITZ"};
  if(style<0||style>4||rgb<0||rgb>0xffffff)return false;
  Process p=new ProcessBuilder("/system/bin/settings","get","secure",key).start();
  String raw;
  try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()))){raw=in.readLine();}
  if(!p.waitFor(3,TimeUnit.SECONDS)||p.exitValue()!=0||raw==null)return false;
  org.json.JSONObject config=new org.json.JSONObject(raw);
  String before=config.toString();
  if(style==4){
   config.remove(prefix+"system_palette");
   config.remove(prefix+"accent_color");
   config.put(prefix+"color_source","home_wallpaper");
   config.put(prefix+"color_index","1");
   config.put(prefix+"theme_style","VIBRANT");
  }else{
   String hex=String.format(java.util.Locale.ROOT,"%06x",rgb);
   config.put(prefix+"color_source","preset");
   config.put(prefix+"system_palette",hex);
   config.put(prefix+"accent_color",hex);
   config.put(prefix+"theme_style",styles[style]);
   config.remove(prefix+"color_index");
   config.remove(prefix+"color_both");
  }
  if(before.equals(config.toString()))return true;
  config.put("_applied_timestamp",System.currentTimeMillis());
  return execute("/system/bin/settings","put","secure",key,config.toString());
 }
 static boolean apply(int action,int value)throws Exception{
  if(action>=20&&action<=24)return theme(action-20,value);
  if(action==0)return true;
  if(action==3&&value>=1&&value<=255)return setting("screen_brightness",value);
  if(value!=0&&value!=1)return false;
  switch(action){
   case 1:return execute("/system/bin/cmd","wifi","set-wifi-enabled",value==1?"enabled":"disabled");
   case 2:return execute("/system/bin/cmd","bluetooth_manager",value==1?"enable":"disable");
   case 4:return setting("accelerometer_rotation",value);
   case 5:return setting("screen_brightness_mode",value);
  }
  return false;
 }
 static boolean setting(String name,int value)throws Exception{
  return execute("/system/bin/settings","put","system",name,Integer.toString(value));
 }
 static final int PORT=39731;
 static byte[] tag(String key,byte[] challenge,int id,int value,int status)throws Exception{
  Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key.getBytes("UTF-8"),"HmacSHA256"));
  mac.update(challenge);return mac.doFinal(java.nio.ByteBuffer.allocate(12).putInt(id).putInt(value).putInt(status).array());
 }
 static byte[] read(DataInputStream in)throws IOException{byte[] b=new byte[32];in.readFully(b);return b;}
 public static void main(String[] args)throws Exception{
  if(android.os.Process.myUid()!=2000)return;
  java.lang.Process p=new ProcessBuilder("/system/bin/content","call","--uri","content://dev.orbit.home.control","--method","session").start();
  String line=new BufferedReader(new InputStreamReader(p.getInputStream())).readLine();
  if(line==null)return;
  java.util.regex.Matcher match=java.util.regex.Pattern.compile("session=([a-zA-Z0-9_-]{43})").matcher(line);
  if(!match.find())return;
  String key=match.group(1);
  SecureRandom rng=new SecureRandom();
  try(ServerSocket server=new ServerSocket(PORT,8,InetAddress.getByName("127.0.0.1"))){
   while(true){
    try(Socket s=server.accept()){
     s.setSoTimeout(1000);
     DataInputStream in=new DataInputStream(s.getInputStream());
     DataOutputStream out=new DataOutputStream(s.getOutputStream());
     byte[] nonce=new byte[32];rng.nextBytes(nonce);out.write(nonce);
     int id=in.readInt(),value=in.readInt();
     if(!MessageDigest.isEqual(read(in),tag(key,nonce,id,value,-1)))continue;
     int result=apply(id,value)?1:0;out.writeInt(result);out.write(tag(key,nonce,id,value,result));
    }catch(Exception ignored){}
   }
  }
 }
 static boolean send(String key,int id,int value){
  try(Socket s=new Socket()){
   s.connect(new InetSocketAddress("127.0.0.1",PORT),500);s.setSoTimeout(6000);
   DataInputStream in=new DataInputStream(s.getInputStream());
   DataOutputStream out=new DataOutputStream(s.getOutputStream());
   byte[] nonce=read(in);
   out.writeInt(id);out.writeInt(value);out.write(tag(key,nonce,id,value,-1));
   int result=in.readInt();
   return result==1&&MessageDigest.isEqual(read(in),tag(key,nonce,id,value,result));
  }catch(Exception e){android.util.Log.w("OrbitControls",e.toString());return false;}
 }
}
