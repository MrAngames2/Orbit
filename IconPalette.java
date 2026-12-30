package dev.orbit.home;
import android.graphics.*;
import android.graphics.drawable.Drawable;
final class IconPalette {
 // Some packages supply a nearly empty adaptive icon mask. Count real ink before using it.
 static boolean useful(Bitmap image,int bg){
  int ink=0;
  for(int y=6;y<106;y+=3)for(int x=6;x<106;x+=3)
   if((x-56)*(x-56)+(y-56)*(y-56)<2500&&Color.green(image.getPixel(x,y))<Color.green(bg)*.55f)ink++;
  return ink>61&&ink<740;
 }
 static void draw(Bitmap image,Drawable icon,int tint){
  image.eraseColor(Color.TRANSPARENT);
  Canvas c=new Canvas(image);
  icon.setBounds(0,0,112,112);icon.draw(c);
  int[] pixels=new int[112*112],bins=new int[4096];
  image.getPixels(pixels,0,112,0,0,112,112);
  int count=0,base=Color.WHITE;
  for(int y=0;y<112;y++)for(int x=0;x<112;x++){
   int d=(x-56)*(x-56)+(y-56)*(y-56);
   if(d<1550||d>2600)continue;
   int p=pixels[y*112+x];
   if(Color.alpha(p)<180)continue;
   int bin=(Color.red(p)>>4)*256+(Color.green(p)>>4)*16+(Color.blue(p)>>4);
   if(++bins[bin]>count){base=p;count=bins[bin];}
  }
  // Measure distance from the surrounding color so yellow or blue marks remain visible on white.
  for(int j=0;j<pixels.length;j++){
   int p=pixels[j],dx=j%112-56,dy=j/112-56;
   int diff=Math.max(Math.abs(Color.red(p)-Color.red(base)),Math.max(Math.abs(Color.green(p)-Color.green(base)),Math.abs(Color.blue(p)-Color.blue(base))));
   float k=Math.min(1f,Math.max(0,(diff-8)/112f))*Color.alpha(p)/255f;
   float t=1-.86f*k;
   int alpha=(int)(255*Math.min(1,Math.max(0,56-Math.sqrt(dx*dx+dy*dy))));
   pixels[j]=Color.argb(alpha,(int)(Color.red(tint)*t),(int)(Color.green(tint)*t),(int)(Color.blue(tint)*t));
  }
  image.setPixels(pixels,0,112,0,0,112,112);
 }
}
