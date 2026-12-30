package app.kinotv.sky;
import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Atlas extends Dialog {
 static final int[] size={4879,12104,12756,6792,142984,120536,51118,49528,3475,1392700};
 static final String[] name={"Меркурий","Венера","Земля","Марс","Юпитер","Сатурн","Уран","Нептун","Луна","Солнце"};
 static final String[] fact={"Самая близкая к Солнцу планета. Год длится всего 88 земных дней.","Один оборот вокруг оси занимает больше времени, чем оборот вокруг Солнца.","От Северного полюса до Южного через центр около 12 714 км.","Сутки на Марсе длиннее земных примерно на 40 минут.","Несмотря на размер, Юпитер делает оборот всего за 10 часов.","Кольца состоят в основном из кусочков льда. Сравниваем саму планету.","Ось наклонена почти на прямой угол. Планета словно лежит на боку.","Свет от Солнца идёт до Нептуна около четырёх часов.","Луна повёрнута к нам почти всегда одной стороной.","Свет от Солнца идёт до Земли около восьми минут."};
 final Home h; final boolean idle; final FrameLayout frame;
 int page; Space one,two; boolean info;
 final Runnable cycle=()->change(1);
 Atlas(Home h,int index,boolean idle){
 super(h,android.R.style.Theme_Material_NoActionBar_Fullscreen);this.h=h;this.idle=idle;
 page=index>=0&&index<10?index:index==10?40:index==11?55:index==12?26:index==13?13:2;if(idle&&page>=10)page=2;
 frame=new FrameLayout(h);setContentView(frame);
 getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
 setOnDismissListener(d->{release();if(h.foreground){h.sky.active=true;h.sky.invalidate();h.arm();}});
 }
 void release(){frame.removeCallbacks(cycle);if(one!=null)one.stop();if(two!=null)two.stop();}
 void put(View v,int x,int y,int w,int height){
 FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(h.dp(w),h.dp(height));lp.topMargin=h.dp(y);lp.leftMargin=h.dp(x);frame.addView(v,lp);}
 void text(String s,int y,int sz,int color){TextView t=h.label(s,sz,color);t.setGravity(17);put(t,25,y,910,sz+17);}
 Space globe(int id,int middle,int diameter){
 Space v=new Space(h);v.solo=true;int box=id==5?Math.round(diameter*.495f/.212f):diameter;
 put(v,middle-box/2,227-box/2,box,box);v.show(id);return v;}
 void change(int delta){int count=idle?10:100;page=(page+delta+count)%count;draw();}
 void extra(){
  String[] entry=Catalog.objects[page-10];double diameter=Double.parseDouble(entry[3]);
  text("‹    "+entry[0]+"   ·   "+entry[1]+"    ›",14,25,-1);
  text(entry[2]+"    /    "+(page+1)+" из 100",57,16,0xff85dfcf);
  two=globe(2,688,260);
  float raw=(float)(260*diameter/12756.);
  final float visible=raw<14?84:raw;
  View body=new View(h){protected void onDraw(Canvas c){
   float radius=getWidth()*.48f;
   Paint p=new Paint(3);p.setShader(new RadialGradient(radius*.67f,radius*.61f,radius*1.35f,0xffd6d4cc,0xff424a58,Shader.TileMode.CLAMP));
   c.drawCircle(getWidth()/2f,getHeight()/2f,radius,p);
  }};
  int box=Math.max(2,Math.round(visible/.96f));put(body,268-box/2,227-box/2,box,box);
  text(String.format(new Locale("ru"),"Средний диаметр  %s км      •      Земля  12 756 км",entry[3].replace('.',',')),378,19,-1);
  text(info?String.format(new Locale("ru"),"Вдоль диаметра Земли поместится примерно %,.1f таких тел",12756/diameter):
   raw<14?String.format(new Locale("ru"),"Схема увеличена в %,.1f раза для видимости",visible/raw):"Схема в общем масштабе с Землёй",420,17,0xff84e8d4);
  text("← →  По одному     ↑ ↓  По десять     ОК  Сравнение     Назад  Выход",473,15,0xffb7cde5);
  text("Размеры · NASA / JPL     Земля · Solar System Scope, CC BY 4.0",506,11,0xff8ca4bc);
 }
 void draw(){
 release();frame.removeAllViews();h.sky.active=false;
 frame.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff12283f,0xff040916}));
 TextClock clock=new TextClock(h);clock.setFormat24Hour("HH:mm");clock.setFormat12Hour("HH:mm");clock.setTextSize(23);clock.setTextColor(0xffc7e5ff);put(clock,836,18,110,45);
 if(page>=10){extra();return;}
 text((idle?"":"‹    ")+name[page]+(idle?"":"    ›"),14,29,-1);
 int big=page==5?132:300;
 int max=Math.max(size[page],size[2]);
 one=globe(page,276,Math.max(2,Math.round(big*(float)size[page]/max)));
 String detail;
 if(page==2){

 {put(new View(h){protected void onDraw(Canvas c){
 Paint p=new Paint();p.setColor(0xff95aabc);c.drawRect(0,0,getWidth(),getHeight(),p);p.setColor(0xff273957);
 for(int i=0;i<9;i++)for(int j=0;j<7;j++)c.drawRect(h.dp(9+j*30),h.dp(7+i*28),h.dp(26+j*30),h.dp(24+i*28),p);
 }},589,100,219,252);}
 detail="Земля  •  12 756 км         Девятиэтажка  ≈ 27 м  •  увеличено";
 }else{
 two=globe(2,690,Math.max(2,Math.round(big*12756f/max)));
 detail=String.format(new Locale("ru"),"%s   %,d км      /      Земля   12 756 км      •      %.2f земного диаметра",name[page],size[page],size[page]/12756.);
 }
 text(detail,383,19,0xff84e8d4);
 text(page==2&&!info?"Вдоль экваториального диаметра поместилось бы около 472 000 таких домов.":fact[page],422,17,-1);
 text(idle?"Любая кнопка пульта возвращает на главную":info?"ОК  ·  Скрыть подробности          ←  →  Выбор          Назад  ·  Выход":"← →  Выбор     ↑ ↓  По десять     ОК  Подробнее     Назад  Выход",477,15,0xffb7cde5);
 text(info?"Вращение ускорено. Диаметры планет даны по экватору. Карты · Solar System Scope, CC BY 4.0":"Карты · Solar System Scope   /   CC BY 4.0",508,11,0xff8ca4bc);
 if(idle)frame.postDelayed(cycle,22000);
 }
 public boolean dispatchKeyEvent(KeyEvent e){
 int key=e.getKeyCode();
 if(e.getAction()!=KeyEvent.ACTION_DOWN)return true;
 if(idle||key==4){dismiss();return true;}
 if(key==19||key==20)change(key==19?-10:10);
 else if(key==21||key==22)change(key==21?-1:1);
 else if(key==23||key==66){info=!info;draw();}
 return true;
 }
}
