package app.kinotv.sky;
import android.graphics.*;
import android.view.View;
import java.util.Random;
public class Space extends View {
 boolean active,solo;
 int serial;
 void stop(){active=false;serial++;image=null;stars=null;motion=null;surface.setShader(null);}
 Bitmap stars;
 RuntimeShader motion;
 long epoch;
 final Paint surface=new Paint(7);
 boolean globe(){return which<=9;}
 static final String EFFECT=
 "uniform shader photo; uniform float2 bounds; uniform float4 geo; uniform float t;"+
 "half4 main(float2 xy){"+
 "float2 q=(xy-0.5*bounds)/bounds.y;float2 v=float2(geo.x*q.x+geo.y*q.y,-geo.y*q.x+geo.x*q.y);"+
 "float r=dot(v,v);float rings=length(float2(v.x,v.y*3.8));"+
 "if(geo.z==5. && rings>1.17 && rings<2.32 && (v.y>0.||r>=1.)){"+
 "float bands=.68+.12*sin(110.*rings)+.07*sin(240.*rings);if(rings>1.93&&rings<2.01)bands=.14; if(rings<1.46)bands*=.46;"+
 "return half4(half3(.98,.89,.73)*half(bands),1.);}"+
 "if(r>1.)return half4(0.);float z=sqrt(max(0.,1.-r));"+
 "float u=fract(.5+atan(v.x,max(.0001,z))*.15915494-t);float latitude=.5+asin(clamp(v.y,-1.,1.))*.31830989;"+
 "half3 col=photo.eval(float2(u,latitude)*bounds).rgb;"+
 "float light=geo.z==9.?(.84+.23*z):.18+.96*sqrt(max(0.,dot(float3(q,z),float3(-.43,-.32,.844))));"+
 "return half4(col*half(light),1.);}";
 void prepareMotion(Bitmap b){
 motion=null;epoch=android.os.SystemClock.uptimeMillis();
 if(!globe()||android.os.Build.VERSION.SDK_INT<33)return;
 try{
 BitmapShader texture=new BitmapShader(b,Shader.TileMode.REPEAT,Shader.TileMode.CLAMP);
 texture.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
 motion=new RuntimeShader(EFFECT);motion.setInputShader("photo",texture);
 motion.setFloatUniform("bounds",(float)b.getWidth(),(float)b.getHeight());
 double angle=Math.toRadians(new double[]{0,177.4,23.44,25.19,3.13,26.73,97.77,28.32,0,7.25}[which]);
 motion.setFloatUniform("geo",(float)Math.cos(angle),(float)Math.sin(angle),(float)which,0f);
 surface.setShader(motion);
 }catch(Exception e){motion=null;android.util.Log.w("KinoBoot","motion",e);}
 }
 Bitmap image;int which;
 final Home host;
 Space(Home h){super(h);host=h;}
 void show(int i){
 int sequence=++serial;which=i;boolean mapped=globe()&&android.os.Build.VERSION.SDK_INT>=33;active=true;image=null;
 host.io.execute(()->{try(java.io.InputStream stream=host.getAssets().open(mapped&&i==8?"map8moon.jpg":(mapped?"map":"")+i+".jpg")){
 Bitmap b=BitmapFactory.decodeStream(stream);
 post(()->{if(active&&serial==sequence){image=b;if(mapped)prepareMotion(b);else motion=null;invalidate();}});
 }catch(Exception ignored){}});
 }
 protected void onDraw(Canvas c){
 float w=getWidth(),h=getHeight(),x=w*.752f,y=h*.473f;
 Paint p=new Paint(7);
 if(solo){x=w/2;y=h/2;}else{
 if(stars==null||stars.getWidth()!=getWidth()||stars.getHeight()!=getHeight()){
 stars=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);
 Canvas bg=new Canvas(stars);
 bg.drawColor(0xff020409);
 p.setShader(new RadialGradient(x,y,w*.55f,0xff142e49,0xff020409,Shader.TileMode.CLAMP));bg.drawPaint(p);p.setShader(null);
 Random r=new Random(409);
 for(int i=0;i<1150;i++){p.setColor(0xffd9ecff);p.setAlpha(30+r.nextInt(165));bg.drawCircle(w*r.nextFloat(),h*r.nextFloat(),h*(.00035f+.00105f*r.nextFloat()),p);}
 p.setAlpha(255);p.setShader(new LinearGradient(0,0,w*.63f,0,0xe0122036,0x00040a16,Shader.TileMode.CLAMP));bg.drawPaint(p);p.setShader(null);
 }
 c.drawBitmap(stars,0,0,null); }
 if(image!=null){
 if(motion!=null&&c.isHardwareAccelerated()){
 float seconds=(android.os.SystemClock.uptimeMillis()-epoch)*.001f;
 float period=new float[]{155,185,85,87,54,57,72,69,0,145}[which];
 motion.setFloatUniform("t",(seconds/period)%1f);
 float radius=solo?h*(which==5?.212f:.495f):h*(which==5?.211f:.317f);
 float pad=which==5?2.33f:1.002f;
 surface.setShader(motion);
 c.save();c.translate(x,y);c.scale(radius/image.getHeight(),radius/image.getHeight());
 c.translate(-image.getWidth()*.5f,-image.getHeight()*.5f);
 float cx=image.getWidth()*.5f,cy=image.getHeight()*.5f,extent=image.getHeight()*pad;
 c.drawRect(cx-extent,cy-extent,cx+extent,cy+extent,surface);c.restore();
 if(active&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(solo?88:66);
 }else{
 float ratio=solo?Math.min(w/image.getWidth(),h/image.getHeight()):Math.min(w*.443f/image.getWidth(),h*.625f/image.getHeight());
 float a=image.getWidth()*ratio/2,b=image.getHeight()*ratio/2;
 p.setAlpha(255);
 c.drawBitmap(image,null,new RectF(x-a,y-b,x+a,y+b),p);
 }
 }
 }
}
