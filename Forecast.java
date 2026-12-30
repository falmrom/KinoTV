package app.kinotv.sky;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;

class Forecast {
 final Home h;
 JSONObject data;
 Dialog panel;
 Chart hours,week;
 TextView note;
 int offset,now;
 long stamp;
 final int mint=0xff72edd1,ink=0xffeef6ff,muted=0xffb7c8df,wet=0xff67ccff,chance=0xffc7a6ff,rain=0xff79e6b5,sun=0xffffc65b;
 String location(){return h.prefs.getString("cityName","Нижний Новгород");}
 String tz(){return h.prefs.getString("cityTimezone","Europe/Moscow");}
 void selectCity(){
 EditText edit=new EditText(h);edit.setSingleLine();edit.setHint("Название города");
 new AlertDialog.Builder(h).setTitle("Город прогноза").setView(edit).setNegativeButton("Отмена",null).setPositiveButton("Найти",(dialog,b)->{
 String name=edit.getText().toString().trim();if(name.isEmpty())return;
 h.io.execute(()->{try{
 JSONArray places=new JSONObject(h.request("https://geocoding-api.open-meteo.com/v1/search?language=ru&count=7&name="+android.net.Uri.encode(name),null)).getJSONArray("results");
 String[] titles=new String[places.length()];
 for(int k=0;k<titles.length;k++){JSONObject o=places.getJSONObject(k);titles[k]=o.getString("name")+" · "+o.optString("admin1")+" · "+o.optString("country");}
 h.runOnUiThread(()->{if(!h.foreground)return;new AlertDialog.Builder(h).setTitle("Выберите город").setItems(titles,(d,i)->{
 JSONObject o=places.optJSONObject(i);
 String timezone=o.optString("timezone","");if(timezone.isEmpty())return;
 h.prefs.edit().putString("cityName",o.optString("name")).putString("cityTimezone",timezone).putString("cityLat",o.optString("latitude")).putString("cityLon",o.optString("longitude")).apply();
 h.recreate();}).show();});
 }catch(Exception e){h.runOnUiThread(()->Toast.makeText(h,"Не удалось найти город",0).show());}});
 }).show();
 }
 String endpoint(){return "https://api.open-meteo.com/v1/forecast?latitude="+h.prefs.getString("cityLat","56.3269")+"&longitude="+h.prefs.getString("cityLon","44.0059")+"&current=temperature_2m,relative_humidity_2m,weather_code,is_day,apparent_temperature,wind_speed_10m,wind_direction_10m&wind_speed_unit=ms&hourly=temperature_2m,relative_humidity_2m,weather_code,is_day,precipitation_probability,precipitation,rain,showers,snowfall&daily=sunrise,sunset,daylight_duration,weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,rain_sum,snowfall_sum,showers_sum&timezone="+android.net.Uri.encode(tz())+"&forecast_days=14";}
 TextView city;AlertDialog details;
 Forecast(Home home){h=home;city=h.label(location(),17,0xffc5d6e8);city.setSingleLine();city.setEllipsize(android.text.TextUtils.TruncateAt.END);}
 String clock(String value){return value.length()>=16?value.substring(11,16):"—";}
 String wind(JSONObject j){String[] directions={"С","СВ","В","ЮВ","Ю","ЮЗ","З","СЗ"};return directions[((j.optInt("wind_direction_10m")+22)/45)%8]+" "+num(j.optDouble("wind_speed_10m"))+" м/с";}
 String summary(){
 JSONObject j=data.optJSONObject("current"),day=data.optJSONObject("daily"),hr=data.optJSONObject("hourly");
 int minutes=(int)Math.round(val(day,"daylight_duration",0)/60);
 int delta=(int)Math.round((val(day,"daylight_duration",1)-val(day,"daylight_duration",0))/60);
 String[] phases={"Новолуние","Растущий серп","Первая четверть","Растущая Луна","Полнолуние","Убывающая Луна","Последняя четверть","Стареющий серп"};
 int phase=(int)Math.round((System.currentTimeMillis()-947182440000L)/86400000./29.53058885*8)&7;
 String text="Ощущается "+deg(j.optDouble("apparent_temperature"))+"     Ветер "+wind(j)+"\nВосход "+clock(day.optJSONArray("sunrise").optString(0))+"     Закат "+clock(day.optJSONArray("sunset").optString(0))+
 "\nСветовой день "+minutes/60+" ч "+minutes%60+" мин     Завтра "+(delta>0?"+":"")+delta+" мин\nЛуна ≈ "+phases[phase];
 int start=time().get(Calendar.HOUR_OF_DAY),first=-1,end=-1;
 String risk="";
 for(int i=start;i<start+24;i++){
 int code=(int)val(hr,"weather_code",i);
 if(first<0&&val(hr,"precipitation",i)>0)first=i;
 if(first>=0&&end<0&&val(hr,"precipitation",i)==0)end=i;
 if(risk.isEmpty()){
 String event=code>=95?"Гроза":code==75||code==86?"Сильный снег":code==66||code==67||code==56||code==57?"Риск гололёда":code==65||code==82?"Сильный дождь":"";
 if(!event.isEmpty())risk="\n"+event+" около "+(i%24)+":00";}}
 return text+"\n"+(first<0?"В ближайшие сутки осадки не ожидаются":"Осадки с "+(first%24)+":00"+(end<0?" и далее":" до "+(end%24)+":00"))+risk+"\n\nОценка по прогнозу Open-Meteo. Обновлено в "+fmt("HH:mm",stamp);
 }
 void more(){
 if(!today()){update();return;}
 details=new AlertDialog.Builder(h).setTitle(location()+"  ·  Сегодня").setMessage(summary()).setPositiveButton("Закрыть",null).show();
 }
 int d(int n){return h.dp(n);}
 String num(double x){return Double.isNaN(x)?"—":Long.toString(Math.round(x));}
 String deg(double x){return Double.isNaN(x)?"—":(Math.round(x)>0?"+":"")+num(x)+"°";}
 String mm(double x){return Double.isNaN(x)?"—":x==0?"0":x<.1?"<0,1":String.format(new Locale("ru"),"%.1f",x);}
 Calendar time(){return Calendar.getInstance(TimeZone.getTimeZone(tz()));}
 String fmt(String pattern,long ts){SimpleDateFormat f=new SimpleDateFormat(pattern,new Locale("ru"));f.setTimeZone(time().getTimeZone());return f.format(ts);}
 int generation,failures;
 boolean loading;
 long received;
 static final long LIMIT=1800000L;
 boolean fresh(long t){long age=System.currentTimeMillis()-t;return age>=0&&age<LIMIT;}
 boolean today(){return data!=null&&fresh(stamp)&&android.os.SystemClock.elapsedRealtime()-received<LIMIT&&fmt("yyyy-MM-dd",System.currentTimeMillis()).equals(data.optJSONObject("daily").optJSONArray("time").optString(0));}
 final Runnable expire=()->{if(!today()){data=null;render();update();}};
 void stop(){
 generation++;loading=false;data=null;
 h.weather.removeCallbacks(expire);h.weather.removeCallbacks(h.tick);
 if(panel!=null&&panel.isShowing())panel.dismiss();
 render();
 }
 void start(){
 stop();failures=0;
 update();
 }
 void update(){
 if(loading)return;
 final int seq=++generation;
 loading=true;
 h.weather.removeCallbacks(h.tick);
 if(!today())data=null;render();
 h.io.execute(()->{try{
 JSONObject j=new JSONObject(h.request(endpoint(),null));
 JSONObject current=j.getJSONObject("current");
 SimpleDateFormat parser=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm",Locale.US);
 parser.setTimeZone(time().getTimeZone());parser.setLenient(false);
 long observed=parser.parse(current.getString("time")).getTime();
 if(!fresh(observed)||!fmt("yyyy-MM-dd",System.currentTimeMillis()).equals(j.getJSONObject("daily").getJSONArray("time").getString(0))||j.getJSONObject("hourly").getJSONArray("time").length()<336||j.getJSONObject("daily").getJSONArray("time").length()!=14||current.isNull("temperature_2m")||current.isNull("weather_code"))throw new Exception();
 h.runOnUiThread(()->{
 if(seq!=generation)return;
 loading=false;
 if(!fresh(observed)){failed();return;}
 data=j;stamp=observed;received=android.os.SystemClock.elapsedRealtime();failures=0;
 render();
 android.util.Log.i("KinoBoot","fresh forecast uptimeMs="+received+" ageMs="+(System.currentTimeMillis()-stamp));
 Calendar midnight=time();midnight.add(Calendar.DAY_OF_MONTH,1);midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);midnight.set(Calendar.SECOND,0);midnight.set(Calendar.MILLISECOND,0);
 long remaining=Math.max(1,Math.min(midnight.getTimeInMillis(),stamp+LIMIT)-System.currentTimeMillis());
 h.weather.removeCallbacks(expire);h.weather.postDelayed(expire,remaining);
 h.weather.postDelayed(h.tick,Math.min(3600000-System.currentTimeMillis()%3600000,Math.min(600000,Math.max(30000,remaining-60000))));
 });
 }catch(Exception e){h.runOnUiThread(()->{if(seq==generation)failed();});}});
 }
 void failed(){
 loading=false;failures++;
 if(!today()){data=null;render();}
 h.weather.removeCallbacks(h.tick);h.weather.postDelayed(h.tick,failures<4?3000:30000);
 }
 String condition(int c){return c<0?"—":c==0?"Ясно":c<3?"Облачно":c==3?"Пасмурно":c<50?"Туман":c>=95?"Гроза":c>=71&&c<=77||c>=85?"Снег":c<60?"Морось":"Дождь";}
 void render(){
 if(!today()){
 city.setText(location());if(details!=null)details.dismiss();
 h.weather.setText("Погода");h.weather.setCompoundDrawables(null,null,null,null);
 if(compactHours!=null){compactHours.invalidate();compactDays.invalidate();}
 if(panel!=null&&panel.isShowing())panel.dismiss();
 return;}
 JSONObject j=data.optJSONObject("current");
 now=time().get(Calendar.HOUR_OF_DAY);
 {
 city.setTextSize(15);city.setText(location()+"    ·    Ощущается "+deg(j.optDouble("apparent_temperature"))+"    ·    "+wind(j));if(details!=null&&details.isShowing())details.setMessage(summary());
 h.weather.setText(" "+deg(j.optDouble("temperature_2m")));
 Drawable icon=new Symbol(j.optInt("weather_code",-1),j.optInt("is_day")==1);icon.setBounds(0,0,d(29),d(29));h.weather.setCompoundDrawables(icon,null,null,null);
 }
 if(panel!=null&&panel.isShowing())draw();
 if(compactHours!=null){compactHours.invalidate();compactDays.invalidate();}
 }
 class Symbol extends Drawable {
 int code;boolean day;
 Symbol(int c,boolean b){code=c;day=b;}
 public void setAlpha(int a){} public void setColorFilter(ColorFilter f){} public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 public void draw(Canvas c){
 Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/40f,b.height()/40f);
 Paint p=new Paint(3);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(2);
 if(code<3){
 c.save();c.translate(code==0?20:14,code==0?20:14);
 if(day){p.setColor(sun);c.drawCircle(0,0,8,p);for(int i=0;i<8;i++){c.drawLine(0,12,0,15,p);c.rotate(45);}}
 else{p.setColor(0xffffdf93);c.drawCircle(0,0,12,p);p.setColor(0xff14253a);c.drawCircle(5,-4,10,p);}c.restore();}
 if(code>=1){
 p.setColor(code>=50?0xff94b9de:0xffd5e5f7);c.drawCircle(12,21,7,p);c.drawCircle(21,16,9,p);c.drawCircle(29,21,7,p);c.drawRect(12,19,29,28,p);
 if(code>=95){p.setColor(sun);Path z=new Path();z.moveTo(20,21);z.lineTo(14,32);z.lineTo(20,32);z.lineTo(17,40);z.lineTo(28,27);z.lineTo(22,27);z.lineTo(26,21);z.close();c.drawPath(z,p);}
 else if(code>=50){boolean snow=code>=71&&code<=77||code>=85;p.setColor(snow?0xffedfcff:wet);for(int x=12;x<=30;x+=9){if(snow){for(int k=0;k<3;k++){c.save();c.rotate(k*60,x,34);c.drawLine(x,31.5f,x,36.5f,p);c.restore();}}else c.drawLine(x,31,x-3,36,p);}}
 else if(code>=45){c.drawLine(9,32,28,32,p);c.drawLine(13,36,32,36,p);}
 }c.restore();
 }}
 TextView text(String s,int sz,int color){TextView v=h.label(s,sz,color);v.setGravity(17);v.setSingleLine();return v;}
 void open(){
 if(!today()){update();Toast.makeText(h,"Обновляем прогноз",0).show();return;}
 panel=new Dialog(h,android.R.style.Theme_Material_NoActionBar_Fullscreen);
 LinearLayout root=h.line(true);root.setBackgroundColor(0xff081321);root.setPadding(d(23),d(6),d(23),d(4));root.setGravity(Gravity.TOP);
 LinearLayout bar=h.line(false);bar.addView(text(location(),21,ink));note=text("",13,muted);bar.addView(note,new LinearLayout.LayoutParams(0,-2,1));
 TextView close=h.button(bar,"Закрыть",()->panel.dismiss());root.addView(bar,-1,d(48));
 hours=new Chart(false);week=new Chart(true);
 root.addView(hours,-1,d(223));root.addView(week,-1,d(229));
 root.addView(text("Удерживайте ОК на плитке погоды для подробностей    ·    Open-Meteo",13,muted),-1,d(25));
 panel.setContentView(root);now=time().get(Calendar.HOUR_OF_DAY);offset=0;
 panel.setOnKeyListener((dlg,key,e)->{
 if(key!=21&&key!=22)return false;
 if(e.getAction()==0){offset=Math.max(0,Math.min(12,offset+(key==21?-1:1)));hours.invalidate();}return true;});
 panel.show();close.requestFocus();draw();
 }
 void draw(){
 now=time().get(Calendar.HOUR_OF_DAY);
 note.setText("На "+fmt("dd.MM, HH:mm",stamp)+"    ·    Стрелки  ‹  ›  для прокрутки часов");
 hours.invalidate();week.invalidate();
 }
 double val(JSONObject obj,String k,int i){JSONArray a=obj.optJSONArray(k);return a==null?Double.NaN:a.optDouble(i,Double.NaN);}
 Chart compactHours,compactDays;
 void embed(LinearLayout list){
 compactHours=new Chart(false);compactDays=new Chart(true);
 for(Chart v:new Chart[]{compactHours,compactDays}){
 v.small=true;list.addView(v,-1,d(185));
 }
 }
 boolean dayStart(int i){return i>0&&data.optJSONObject("daily").optJSONArray("time").optString(i).endsWith("-01");}
 class Chart extends View{
 boolean small;
 final boolean daily;
 Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final int snow=0xff8adfff,water=0xff3ce3a7,mixed=0xffba9bff;
 Chart(boolean daily){super(h);this.daily=daily;}
 void txt(Canvas c,String s,float x,float y,float size,int color,boolean left){
 if(small&&left&&x==10){x=5;size=13;}
 p.setColor(color);p.setTextAlign(left?Paint.Align.LEFT:Paint.Align.CENTER);p.setTextSize(size);if(!left&&small&&p.measureText(s)>(daily?25:30))p.setTextSize(size*(daily?25:30)/p.measureText(s));p.setStyle(Paint.Style.FILL);c.drawText(s,x,y,p);}
 void rect(Canvas c,float x,float y,float w,float height,int color,float rad){
 p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawRoundRect(x,y,x+w,y+height,rad,rad,p);}
 protected void onDraw(Canvas c){
 if(!today()){
 if(!daily)txt(c,loading?"Обновляем прогноз…":"Нет свежих данных · ОК для повтора",d(8),d(44),d(16),muted,true);
 return;}
 c.save();float scale=getWidth()/(small?462f:914f);c.scale(scale,small?getHeight()/222f:scale);
 now=time().get(Calendar.HOUR_OF_DAY);
 int count=daily?14:12,first=daily?0:now+(small?0:offset);float step=(small?385f:798f)/count,left=small?76:115;
  JSONObject j=data.optJSONObject(daily?"daily":"hourly");
 double[] hi=new double[count],lo=new double[count],prec=new double[count];
 double top=-100,bottom=100,maxRain=daily?3:1;
 for(int n=0;n<count;n++){
 int i=n+first;
 hi[n]=val(j,daily?"temperature_2m_max":"temperature_2m",i);lo[n]=daily?val(j,"temperature_2m_min",i):hi[n];prec[n]=val(j,daily?"precipitation_sum":"precipitation",i);
 if(!Double.isNaN(hi[n]))top=Math.max(top,hi[n]);if(!Double.isNaN(lo[n]))bottom=Math.min(bottom,lo[n]);if(!Double.isNaN(prec[n]))maxRain=Math.max(maxRain,prec[n]);}
 double range=Math.max(4,top-bottom);
 txt(c,daily?"14 дней":small?"12 часов":"24 часа",4,19,17,ink,true);
 if(!daily){
 txt(c,small?"24 ч · ОК":"Часы "+(offset+1)+"–"+(offset+12)+" из 24",small?88:120,18,14,muted,true);
 String[] periods={"Ночь","Утро","День","Вечер"};int[] hues={0xff9caeff,0xffffbd72,0xff72dbff,0xffebaaff};
 for(int k=0;k<4;k++){float x=small?188+k*68:375+k*129;rect(c,x,8,9,10,hues[k],3);txt(c,periods[k],x+13,18,14,hues[k],true);}
 }else if(small){
 txt(c,daily?fmt("dd.MM",System.currentTimeMillis())+" — "+fmt("dd.MM",System.currentTimeMillis()+13L*86400000):"24 ч · ОК",88,18,14,muted,true);
 txt(c,"Дождь",215,18,14,water,true);txt(c,"Снег",282,18,14,snow,true);txt(c,"Смешанные",338,18,14,mixed,true);
 }else{
 txt(c,daily?"Максимум и минимум за день":small?"С текущего часа   ·   Обновлено в "+fmt("HH:mm",stamp):"Часы "+(offset+1)+"–"+(offset+12)+" из 24",118,18,14,muted,true);
 String[] types={"Дождь","Снег","Смешанные"};int[] hues={water,snow,mixed};
 for(int k=0;k<3;k++){float x=616+k*89;rect(c,x,8,10,10,hues[k],3);txt(c,types[k],x+15,18,13,hues[k],true);}
 }
 rect(c,0,26,small?462:914,193,0xff122237,10);
 txt(c,daily?"Число":"Время",10,45,14,muted,true);
 txt(c,daily?"Макс. °C":"Темп. °C",10,85,15,sun,true);
 if(daily)txt(c,"Мин. °C",10,120,14,0xffb7d1ef,true);
 txt(c,small?"Осад. мм":"Осадки, мм",10,163,14,ink,true);
 txt(c,"Шанс, %",10,187,14,chance,true);
 txt(c,small?"Влажн. %":"Влажность, %",10,210,14,wet,true);
 float[] xs=new float[count],ys=new float[count],mins=new float[count];
 for(int n=0;n<count;n++){
 int i=n+first;float x=left+(n+.5f)*step;xs[n]=x;
 ys[n]=(float)(daily?87+20*(top-hi[n])/range:90+29*(top-hi[n])/range);
 mins[n]=(float)(92+27*(top-lo[n])/range);
 int code=(int)val(j,"weather_code",i);
 double snowfall=val(j,daily?"snowfall_sum":"snowfall",i);
 double liquid=val(j,daily?"rain_sum":"rain",i)+val(j,daily?"showers_sum":"showers",i);
 int color=snowfall>0?(liquid>0?mixed:snow):liquid>0?water:code>=71&&code<=77||code==85||code==86?snow:water;
 boolean highlight=i==0||!daily&&i==now;
 if(!daily){
 int hr=i%24,phase=hr<6||hr>=22?0:hr<10?1:hr<17?2:3;
 int[] tint={0xff182449,0xff443428,0xff123951,0xff39294c};
 int[] accent={0xff9caeff,0xffffbd72,0xff72dbff,0xffebaaff};
 rect(c,x-step/2,26,step+.25f,193,tint[phase],0);
 rect(c,x-step/2,26,step+.25f,3,accent[phase],0);
 if(n>0&&(hr==6||hr==10||hr==17||hr==22))rect(c,x-step/2,26,1.5f,193,accent[phase],0);
 if(highlight){p.setColor(mint);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawRoundRect(x-step/2+1,27,x+step/2-1,218,5,5,p);}
 }else if(highlight)rect(c,x-step/2,26,step,193,0xff1a414c,7);
 if(n>0)rect(c,x-step/2,30,1,184,0x24b7c8df,0);
 if(daily&&dayStart(i)||!daily&&i==24)rect(c,x-step/2,26,2,193,mint,1);
 Calendar day=time();day.add(Calendar.DATE,daily?i:i/24);
 String date=daily?fmt(small?"dd":"dd.MM",day.getTimeInMillis()):String.format(Locale.ROOT,small?"%02d":"%02d:00",i%24);
 txt(c,date,x,45,15,highlight?mint:ink,false);
 Symbol sym=new Symbol(code,daily||val(j,"is_day",i)==1);sym.setBounds((int)x-12,46,(int)x+12,70);sym.draw(c);
 if(prec[n]>0){float height=(float)(Math.max(3,prec[n]/maxRain*(daily?15:24)));rect(c,x-step*.34f,147-height,step*.68f,height,color,3);rect(c,x-step*.46f,147,step*.92f,21,(color&0xffffff)|0x20000000,3);}
 txt(c,mm(prec[n]),x,163,15,prec[n]>0?color:0xff8199b3,false);
 double prob=val(j,daily?"precipitation_probability_max":"precipitation_probability",i);
 txt(c,Double.isNaN(prob)?"—":num(prob),x,187,15,chance,false);
 double rh=0;int samples=0;for(int z=0;z<(daily?24:1);z++){double v=val(data.optJSONObject("hourly"),"relative_humidity_2m",daily?24*i+z:i);if(!Double.isNaN(v)){rh+=v;samples++;}}
 txt(c,samples==0?"—":num(rh/samples),x,210,15,wet,false);
 }
 for(int z=0;z<(daily?2:1);z++){
 float[] y=z==0?ys:mins;int col=z==0?sun:0xffb7d1ef;
 p.setColor(col);p.setStrokeWidth(z==0?2.2f:1.55f);
 for(int n=1;n<count;n++)if(!Float.isNaN(y[n])&&!Float.isNaN(y[n-1]))c.drawLine(xs[n-1],y[n-1],xs[n],y[n],p);
 for(int n=0;n<count;n++)if(!Float.isNaN(y[n])){p.setColor(col);c.drawCircle(xs[n],y[n],3,p);txt(c,deg(z==0?hi[n]:lo[n]),xs[n],y[n]+(z==0?-5:13),z==0?15:13,col,false);}
 }
 c.restore();
 }
 }
}
