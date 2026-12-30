package app.kinotv.sky;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

public class Home extends Main {
 LinearLayout history;View kino;TextView caption;
 int retry; Forecast forecast;TextView clear;
 static long returnUntil, nextAttempt;
 boolean cached;
 Space sky;TextView planet,weather,orbit;
 int section=0;
 View yt;
 TextView hint;
 ScrollView sc;
 LinearLayout manage,left,info;
 ArrayList<Item> visibleFilms=new ArrayList<>();
 void decorate(View tile,int idx){
 tile.setFocusable(true);tile.setClickable(true);tile.setId(View.generateViewId());
 View.OnFocusChangeListener f=(v,on)->{
 int[] palette=idx==0?new int[]{0xff184b79,0xff0f2c51}:idx==1?new int[]{0xff135555,0xff0c3034}:new int[]{0xff37243a,0xff1a1b29};
 GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,palette);
 bg.setCornerRadius(dp(15));bg.setStroke(dp(on?2:1),on?0xff86f7df:0x30ffffff);v.setBackground(bg);
 if(on&&section!=idx){section=idx;showCards();}
 };tile.setOnFocusChangeListener(f);f.onFocusChange(tile,false);
 }
 LinearLayout brand(boolean video){
 LinearLayout tile=line(false);tile.setGravity(17);decorate(tile,video?2:1);
 tile.setContentDescription(video?"YouTube":"Кинопульт");
 tile.addView(new View(this){
 protected void onDraw(Canvas c){
 float u=getWidth()/60f;c.save();c.scale(u,u);
 Paint p=new Paint(3);p.setColor(video?0xffff1436:0xff72edd1);
 if(video)c.drawRoundRect(2,11,58,49,11,11,p);
 else{c.drawRoundRect(7,22,53,51,5,5,p);
 c.save();c.rotate(-13,7,21);c.drawRoundRect(7,13,53,21,2,2,p);p.setColor(0xff164849);p.setStrokeWidth(4);for(int i=14;i<51;i+=12)c.drawLine(i,13,i-5,21,p);c.restore();}
 p.setColor(video?Color.WHITE:0xff104444);Path play=new Path();float a=video?25:26;
 play.moveTo(a,video?21:28);play.lineTo(video?40:39,video?30:36);play.lineTo(a,video?39:44);play.close();c.drawPath(play,p);c.restore();
 }},dp(57),dp(57));return tile;
 }
 void initHome(){
 FrameLayout frame=new FrameLayout(this);
 sky=new Space(this);frame.addView(sky,-1,-1);
 LinearLayout root=line(true);root.setGravity(Gravity.TOP);frame.addView(root,-1,-1);
 root.setPadding(dp(30),dp(9),dp(30),dp(8));
 LinearLayout header=line(false);
 forecast=new Forecast(this);header.addView(forecast.city,dp(462),-2);
 header.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
 TextClock clock=new TextClock(this);clock.setFormat12Hour("HH:mm");clock.setFormat24Hour("HH:mm");clock.setTextSize(34);clock.setTextColor(-1);clock.setTimeZone(forecast.tz());header.addView(clock);
 TextClock date=new TextClock(this);date.setFormat12Hour("EEEE, d MMMM");date.setFormat24Hour("EEEE, d MMMM");date.setTimeZone(forecast.tz());date.setTextColor(0xffd5deef);date.setTextSize(16);date.setPadding(dp(17),0,0,0);
 header.addView(date,-2,-2);header.addView(new View(this),dp(22),1);
 ImageButton gear=new ImageButton(this);gear.setImageResource(getResources().getIdentifier("gear","drawable",getPackageName()));style(gear);gear.setPadding(dp(9),dp(9),dp(9),dp(9));gear.setContentDescription("Настройки Android TV");gear.setOnLongClickListener(v->{tools();return true;});gear.setOnClickListener(v->settings());header.addView(gear,dp(44),dp(44));root.addView(header,-1,dp(54));
 left=line(true);left.setGravity(Gravity.TOP);root.addView(left,dp(462),-2);
 LinearLayout apps=line(false);left.addView(apps,dp(462),dp(94));
 weather=label("Погода",23,-1);decorate(weather,0);weather.setGravity(17);weather.setOnLongClickListener(v->{forecast.more();return true;});weather.setOnClickListener(v->forecast.open());apps.addView(weather,dp(146),dp(86));
 kino=brand(false);yt=brand(true);
 for(View tile:new View[]{kino,yt}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(146),dp(86));lp.leftMargin=dp(12);apps.addView(tile,lp);}
 yt.setOnClickListener(v->launch(Tube.PKG));
 kino.setOnClickListener(v->startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP)));
 kino.setOnLongClickListener(v->{settings();return true;});
 gear.setId(View.generateViewId());for(View tile:new View[]{weather,kino,yt})tile.setNextFocusUpId(gear.getId());
 yt.setNextFocusRightId(gear.getId());gear.setNextFocusDownId(weather.getId());gear.setNextFocusLeftId(yt.getId());
 caption=label("История просмотра",17,0xffe6f4f6);caption.setGravity(16);manage=line(false);left.addView(manage,-1,dp(39));manage.addView(caption,new LinearLayout.LayoutParams(0,-1,1));
 clear=label("Очистить",14,0xffd5deef);style(clear);clear.setGravity(17);clear.setOnClickListener(v->{if(section==2)deleteVideo(null);});manage.addView(clear,-2,dp(32));
 sc=new ScrollView(this);sc.setVerticalScrollBarEnabled(false);sc.setFocusable(false);
 history=line(true);history.setGravity(Gravity.TOP);sc.addView(history,-1,-2);left.addView(sc,-1,dp(276));
 hint=label("",13,0xffb5c7dc);left.addView(hint,-1,dp(28));
 info=line(true);info.setId(View.generateViewId());style(info);info.setOnClickListener(v->openSpace(false));info.setOnFocusChangeListener((v,on)->{v.setBackgroundColor(on?0xff184b51:0);});info.setBackgroundColor(0);info.setNextFocusLeftId(yt.getId());yt.setNextFocusRightId(info.getId());info.setNextFocusUpId(gear.getId());info.setGravity(Gravity.CENTER);
 orbit=label("",13,0xffa4d8ec);orbit.setLetterSpacing(.12f);planet=label("",29,-1);
 orbit.setGravity(17);planet.setGravity(17);info.addView(orbit);info.addView(planet);
 FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(420),dp(86),Gravity.BOTTOM|Gravity.RIGHT);pos.rightMargin=dp(28);pos.bottomMargin=dp(16);frame.addView(info,pos);
 TextView credits=label("ОК  ·  Масштаб     /     Карты · Solar System Scope · CC BY 4.0",10,0xff8ea6be);credits.setGravity(17);FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(420),dp(17),Gravity.BOTTOM|Gravity.RIGHT);cp.rightMargin=dp(28);frame.addView(credits,cp);
 setContentView(frame);showCards();weather.requestFocus();
 frame.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
 public boolean onPreDraw(){frame.getViewTreeObserver().removeOnPreDrawListener(this);android.util.Log.i("KinoBoot","first frame uptimeMs="+SystemClock.elapsedRealtime());return true;}});
 prefs.edit().remove("forecast14").remove("forecast14stamp").remove("weatherTime").remove("weather").apply();
 }
 boolean foreground;
 Atlas atlas;
 void arm(){weather.removeCallbacks(sleepTask);if(foreground&&prefs.getBoolean("idle",true))weather.postDelayed(sleepTask,180000);}
 final Runnable sleepTask=()->{if(foreground&&hasWindowFocus()&&getSystemService(android.os.PowerManager.class).isInteractive())openSpace(true);else arm();};
 void openSpace(boolean idle){if(atlas!=null&&atlas.isShowing())return;
 weather.removeCallbacks(sleepTask);atlas=new Atlas(this,sky.which,idle);atlas.show();atlas.draw();}
 public void onUserInteraction(){super.onUserInteraction();if(weather!=null)arm();}
 void tools(){
 android.app.ActivityManager.MemoryInfo mem=new android.app.ActivityManager.MemoryInfo();
 getSystemService(android.app.ActivityManager.class).getMemoryInfo(mem);
 android.view.Display.Mode m=getWindowManager().getDefaultDisplay().getMode();
 String report="Свободно "+getFilesDir().getFreeSpace()/1073741824+" ГБ    ·    ОЗУ доступно "+mem.availMem/1048576+" МБ";
 new android.app.AlertDialog.Builder(this).setTitle(report).setItems(new String[]{m.getPhysicalWidth()+" × "+m.getPhysicalHeight()+"  /  "+Math.round(m.getRefreshRate())+" Гц   ·   Настройки Android","Космическая заставка через 3 мин   ·   "+(prefs.getBoolean("idle",true)?"Вкл":"Выкл"),"Показать заставку","Очистить кеш обложек","Проверить TorrServe","Город прогноза   ·   "+forecast.location()},(d,i)->{
 if(i==0)settings();
 if(i==1){prefs.edit().putBoolean("idle",!prefs.getBoolean("idle",true)).apply();arm();}
 if(i==2)openSpace(true);
 if(i==3){cache.evictAll();java.io.File[] files=getCacheDir().listFiles();if(files!=null)for(java.io.File f:files)if(f.getName().matches("poster-[0-9a-f]+[.]jpg"))f.delete();Toast.makeText(this,"Кеш обложек очищен",0).show();}
 if(i==5)forecast.selectCity();
 if(i==4)io.execute(()->{try{request(base+"/echo",null);runOnUiThread(()->Toast.makeText(this,"TorrServe на связи",0).show());}catch(Exception e){runOnUiThread(()->Toast.makeText(this,"TorrServe не отвечает",0).show());}});
 }).show();
 }
 void settings(){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}
 void scene(){
 String[] names={"Меркурий","Венера","Земля","Марс","Юпитер","Сатурн","Уран","Нептун","Луна","Солнце","Плутон","Церера","Титан","Европа","Комета Галлея","Млечный Путь","Андромеда","Туманность Ориона","Крабовидная туманность","Столпы Творения","Галактика Водоворот"};
 String[] facts={"Естественный спутник Земли","Наша звезда","Карликовая планета пояса Койпера","Карликовая планета в поясе астероидов","Крупнейший спутник Сатурна","Ледяной спутник Юпитера","Облетает Солнце примерно за 76 лет","Наша галактика · иллюстрация","Соседняя спиральная галактика","Здесь рождаются звёзды","Остаток взрыва сверхновой","Облака газа и пыли в туманности Орёл","Спиральная галактика и её спутник"};
 int[] order={3,2,8,4,5,9,0,6,1,7};
 int step=(prefs.getInt("spaceStep",-1)+1)%order.length;
 if(!prefs.getBoolean("globes1",false)){step=0;prefs.edit().putBoolean("globes1",true).apply();}
 int i=order[step];prefs.edit().putInt("spaceStep",step).apply();
 planet.setText(names[i]);planet.setTextSize(names[i].length()>20?23:28);
 orbit.setLetterSpacing(.035f);orbit.setText(i<8?(i+1)+"-я планета от Солнца":facts[i-8]);
 forecast.start();sky.show(i);
 }
 final Runnable tick=()->updateWeather();
 void updateWeather(){forecast.update();}
 boolean removing;
 void askRemove(Item a,boolean libraryToo){
 if(a==null)return;
 String name=libraryToo?"Удалить из медиатеки?":"Убрать из истории?";
 String msg=a.title+"\n\n"+(libraryToo?"Эта раздача исчезнет из «Моих фильмов» и истории.":"Фильм останется в «Моих фильмах».");
 android.app.AlertDialog confirm=new android.app.AlertDialog.Builder(this).setTitle(name).setMessage(msg).setNegativeButton("Отмена",null).setPositiveButton("Удалить",(dialog,id)->removeHistory(a,libraryToo)).show();
 confirm.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).requestFocus();
 }
 void removeHistory(Item a,boolean libraryToo){
 if(a==null||removing)return;removing=true;version++;
 io.execute(()->{
 try{
 JSONArray before=rows(request(base+"/viewed",new JSONObject().put("action","list")));
 Set<String> hashes=new HashSet<>();
 for(int k=0;k<before.length();k++){
 JSONObject row=before.getJSONObject(k);String hash=row.getString("hash");
 if(!hash.equalsIgnoreCase(a.hash))continue;
 if(!hash.matches("[a-fA-F0-9]{40}"))continue;
 hashes.add(hash.toLowerCase(Locale.ROOT));
 request(base+"/viewed",new JSONObject().put("action","rem").put("hash",hash).put("file_index",row.getInt("file_index")));
 }
 JSONArray after=rows(request(base+"/viewed",new JSONObject().put("action","list")));
 for(int k=0;k<after.length();k++)if(hashes.contains(after.getJSONObject(k).getString("hash").toLowerCase(Locale.ROOT)))throw new java.io.IOException();
 if(libraryToo){
 request(base+"/torrents",new JSONObject().put("action","rem").put("hash",a.hash));
 JSONArray db=rows(request(base+"/torrents",new JSONObject().put("action","list")));
 for(int k=0;k<db.length();k++)if(a.hash.equalsIgnoreCase(db.getJSONObject(k).optString("hash")))throw new java.io.IOException();
 }
 SharedPreferences.Editor ed=prefs.edit().remove("recentFilms");for(String id:hashes)ed.remove("last-"+id);ed.apply();
 runOnUiThread(()->done(libraryToo?"Удалено из медиатеки":"Запись убрана из истории"));
 }catch(Exception error){runOnUiThread(()->done("Не все изменения подтверждены. Проверьте историю."));}
 });
 }
 void done(String message){removing=false;if(isDestroyed())return;Toast.makeText(this,message,0).show();kino.requestFocus();refresh();}
 void launch(String pkg){
 try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){Toast.makeText(this,"Приложение недоступно",0).show();}}
 public void onBackPressed(){weather.requestFocus();}
 protected void onNewIntent(Intent intent){super.onNewIntent(intent);weather.requestFocus();sc.scrollTo(0,0);if(hasWindowFocus())forecast.start();}
 public void onResume(){super.onResume();foreground=true;arm();retry=0;weather.requestFocus();sc.scrollTo(0,0);scene();if(section==2)showCards();
 if(history.getChildCount()==0)try{
 JSONArray old=rows(prefs.getString("recentFilms","[]"));
 ArrayList<Item> prior=new ArrayList<>();
 for(int i=0;i<old.length();i++)prior.add(new Item(old.getJSONObject(i),true));
 if(!prior.isEmpty()){draw(prior,version+1);cached=true;}
 }catch(Exception ignored){}
 refresh();}
 public void onPause(){foreground=false;weather.removeCallbacks(sleepTask);if(atlas!=null)atlas.dismiss();sky.stop();weather.removeCallbacks(health);forecast.stop();version++;super.onPause();}
 final Runnable health=()->checkServer();
 void checkServer(){int gen=version;if(isDestroyed()||isFinishing())return;
 io.execute(()->{try{request(base+"/echo",null);runOnUiThread(()->{if(gen==version)weather.postDelayed(health,45000);});}catch(Exception ex){runOnUiThread(()->{if(gen==version&&hasWindowFocus()){retry=0;refresh();}else if(gen==version)weather.postDelayed(health,15000);});}});}
 void refresh(){
 weather.removeCallbacks(health);
 int gen=++version;
 io.execute(()->{try{
 JSONArray db=rows(request(base+"/torrents",new JSONObject().put("action","list")));
 JSONArray seen=rows(request(base+"/viewed",new JSONObject().put("action","list")));
 Set<String> ids=new HashSet<>();for(int i=0;i<seen.length();i++)ids.add(seen.getJSONObject(i).optString("hash").toLowerCase(Locale.ROOT));
 ArrayList<Item> films=new ArrayList<>();
 for(int i=0;i<db.length();i++){Item a=new Item(db.getJSONObject(i),true);if(ids.contains(a.hash)&&a.hash.matches("[a-f0-9]{40}"))films.add(a);}
 Collections.sort(films,(a,b)->Long.compare(prefs.getLong("last-"+b.hash,0),prefs.getLong("last-"+a.hash,0)));
 JSONArray snapshot=new JSONArray();
 for(Item a:films)snapshot.put(new JSONObject().put("hash",a.hash).put("title",a.title).put("torrent_size",(long)(a.gb*1073741824.)).put("poster",a.poster));
 runOnUiThread(()->{if(gen==version){prefs.edit().putString("recentFilms",snapshot.toString()).apply();cached=!films.isEmpty();draw(films,gen);weather.postDelayed(health,15000);}});
 }catch(Exception ex){runOnUiThread(()->{if(version!=gen)return;
 long now=SystemClock.elapsedRealtime();
 if(retry>=1 && now>60000 && now>nextAttempt && hasWindowFocus()){
 nextAttempt=now+90000;returnUntil=now+6500;
 try{startActivity(new Intent().setClassName("ru.yourok.torrserve","ru.yourok.torrserve.ui.activities.main.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION));}
 catch(Exception ignored){returnUntil=0;}
 }
 if(++retry<8){if(!cached)caption.setText("Загружаем историю…");caption.postDelayed(()->{if(version==gen)refresh();},3500);}
 else {caption.setText(cached?"История просмотра   ·   Сервер недоступен":"Сервер недоступен");weather.postDelayed(health,45000);}});}});
 }
 void draw(ArrayList<Item> films,int gen){
 visibleFilms=films;if(section==1)showCards();
 }
 void putCell(LinearLayout tile,int count,int height){
 if(count%3==0)history.addView(line(false),-1,dp(height+10));
 LinearLayout group=(LinearLayout)history.getChildAt(history.getChildCount()-1);
 LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(146),dp(height));if(count%3!=0)lp.leftMargin=dp(12);group.addView(tile,lp);
 tile.setOnFocusChangeListener(wrapFocus(tile.getOnFocusChangeListener(),group));
 }
 View.OnFocusChangeListener wrapFocus(View.OnFocusChangeListener orig,View group){
 return (v,on)->{if(orig!=null)orig.onFocusChange(v,on);if(on)sc.post(()->sc.smoothScrollTo(0,group.getTop()));};
 }
 JSONArray videos(){try{return new JSONArray(getSharedPreferences("tube",0).getString("recent","[]"));}catch(Exception ignored){return new JSONArray();}}
 void deleteVideo(JSONObject one){
 android.app.AlertDialog dlg=new android.app.AlertDialog.Builder(this).setTitle(one==null?"Очистить локальную историю YouTube?":"Убрать ролик с главной?").setMessage("История в аккаунте YouTube сохранится.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(dialog,id)->{
 JSONArray old=videos(),keep=new JSONArray();for(int i=0;i<old.length();i++){JSONObject v=old.optJSONObject(i);if(one==null||one.optString("key").equals(v.optString("key")))deleteFile(Tube.fileName(v.optString("key")));else keep.put(v);}
 getSharedPreferences("tube",0).edit().putString("recent",keep.toString()).apply();yt.requestFocus();showCards();
 }).show();dlg.getButton(-2).requestFocus();
 }
 void showCards(){
 if(history==null)return;
 history.removeAllViews();sc.scrollTo(0,0);manage.setVisibility(section==0?View.GONE:View.VISIBLE);
 boolean overview=section==0;
 hint.setVisibility(overview?View.GONE:View.VISIBLE);
 sc.getLayoutParams().height=dp(overview?370:262);sc.requestLayout();
 clear.setVisibility(View.GONE);
 if(section==0){forecast.embed(history);return;}
 caption.setText(section==1?"История Кинопульта":"История YouTube");
 hint.setText("Удерживайте ОК на карточке для удаления");
 if(section==2){
 JSONArray videos=videos();
 if(videos.length()==0){
 history.addView(label("Здесь появятся новые просмотры YouTube на этой приставке.",16,0xffc7d7e8));hint.setText("");return;}
 clear.setVisibility(section==2?View.VISIBLE:View.GONE);
 for(int k=0;k<Math.min(30,videos.length());k++){
 JSONObject video=videos.optJSONObject(k);String id=video.optString("id"),title=video.optString("title");
 LinearLayout tile=line(true);style(tile);tile.setPadding(dp(5),dp(4),dp(5),dp(4));
 ImageView pic=new ImageView(this);pic.setBackgroundColor(0xff192940);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);tile.addView(pic,-1,dp(72));
 TextView titleView=label(title,13,-1);titleView.setMaxLines(2);titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(titleView,-1,dp(39));
 tile.setOnLongClickListener(v->{deleteVideo(video);return true;});
 tile.setOnClickListener(v->{
 String url="https://www.youtube.com/"+(id.isEmpty()?"results?search_query="+android.net.Uri.encode(title):"watch?v="+id);
 try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)).setPackage(Tube.PKG));}catch(Exception e){launch(Tube.PKG);}});
 putCell(tile,k,120);
 io.execute(()->{try{
 Bitmap b=BitmapFactory.decodeFile(getFileStreamPath(Tube.fileName(video.optString("key"))).getPath());
 if(b==null&&!id.isEmpty())try(java.io.InputStream input=conn("https://i.ytimg.com/vi/"+id+"/mqdefault.jpg").getInputStream()){b=BitmapFactory.decodeStream(input);}
 final Bitmap result=b;if(b!=null)runOnUiThread(()->pic.setImageBitmap(result));
 }catch(Exception ignored){}});
 }return;
 }
 if(visibleFilms.isEmpty()){history.addView(label("Здесь появятся просмотренные фильмы",16,0xffb5c7dc));hint.setText("");return;}
 HashSet<String> unique=new HashSet<>();int count=0;
 for(Item a:visibleFilms){
 if(!unique.add(normalizeTitle(a.name)+a.year))continue;
 if(count==30)break;

 LinearLayout tile=line(true);style(tile);tile.setPadding(dp(6),dp(6),dp(6),dp(6));
 ImageView pic=new ImageView(this);pic.setBackgroundColor(0xff0c1b2c);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
 tile.addView(pic,-1,dp(154));
 TextView title=label(a.name,14,-1);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(title,-1,dp(24));
 tile.addView(label((a.four?"4K":a.hd?"1080p":"")+(a.fast?" "+(a.fps==1?"HFR":a.fps+"fps"):a.hdr?" HDR":"")+"  "+a.size+progress(a),12,0xff83e5cd),-1,dp(20));
 tile.setOnClickListener(v->play(a));
 tile.setOnLongClickListener(v->{new android.app.AlertDialog.Builder(this).setTitle(a.name).setItems(new String[]{"Убрать из истории","Удалить из медиатеки","Отмена"},(dlg,opt)->{if(opt<2)askRemove(a,opt==1);}).show();return true;});
 putCell(tile,count++,214);
 io.execute(()->{Bitmap b=cover(a);if(b!=null)runOnUiThread(()->pic.setImageBitmap(b));});
 }
 }
}
