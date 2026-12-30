package app.kinotv.sky;
import android.app.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.regex.*;
import org.json.*;

public class Main extends Activity {
 final ExecutorService io=Executors.newFixedThreadPool(3);
 final String base="http://127.0.0.1:8090";
 SharedPreferences prefs;
 LinearLayout list; EditText query; TextView status,filter; ScrollView scroll;
 final ExecutorService trackers=Executors.newFixedThreadPool(3);
 Item origin;
 String previousQuery="",restoreHash="";
 int previousMode;
 void alternatives(Item a){
 if(origin==null){previousQuery=query.getText().toString();previousMode=mode;}
 origin=a;query.setText(a.name);query.setSelection(query.length());load(false);
 }
 void leaveVersions(){
 if(origin==null)return;
 restoreHash=origin.hash;origin=null;query.setText(previousQuery);mode=previousMode;
 }
 boolean later;
 void movies(){later=false;leaveVersions();load(true);}
 void search(){later=false;String q=query.getText().toString();leaveVersions();restoreHash="";query.setText(q);load(false);}
 String normalizeTitle(String s){return s.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[^а-яa-z0-9]","");}
 boolean sameMovie(Item a,Item b){
 if(!a.year.isEmpty()&&!b.year.isEmpty()&&!a.year.equals(b.year))return false;
 String wanted=normalizeTitle(b.name);
 if(wanted.equals(normalizeTitle(a.name)))return true;
 for(String part:a.title.split(" \\(")[0].split(" / "))if(wanted.equals(normalizeTitle(part)))return true;
 return false;
 }
 final Handler monitor=new Handler(Looper.getMainLooper());
 int session;
 void observe(String hash){
 int id=++session;
 for(int sec:new int[]{6,12,20,32,48,70})monitor.postDelayed(()->{
 if(id!=session||io.isShutdown())return;
 io.execute(()->{try{
 JSONArray db=rows(request(base+"/torrents",new JSONObject().put("action","list")));
 for(int i=0;i<db.length();i++){
 JSONObject j=db.getJSONObject(i);
 if(!hash.equalsIgnoreCase(j.optString("hash"))||!j.has("download_speed")||!j.optString("stat_string").toLowerCase(Locale.ROOT).contains("preload"))continue;
 long speed=Math.round(j.optDouble("download_speed",0));
 if(id==session&&speed>0)prefs.edit().putLong("rate-"+hash,speed).putLong("rateTime-"+hash,System.currentTimeMillis()).apply();
 }
 }catch(Exception ignored){}});
 },sec*1000L);
 }
 int mode,version; boolean library=true;
 ArrayList<Item> items=new ArrayList<>();
 HashSet<String> saved=new HashSet<>();
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 LinearLayout line(boolean col){LinearLayout l=new LinearLayout(this);l.setOrientation(col?1:0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 TextView label(String s,int size,int color){
 TextView t=new TextView(this); t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 void style(View v){
 v.setFocusable(true);v.setClickable(true);
 View.OnFocusChangeListener f=(a,on)->{GradientDrawable g=new GradientDrawable();g.setColor(on?0xff184b51:0xff162537);g.setCornerRadius(dp(9));if(on)g.setStroke(dp(2),0xff65f1c1);a.setBackground(g);};
 f.onFocusChange(v,false);v.setOnFocusChangeListener(f);v.setPadding(dp(12),dp(6),dp(12),dp(6));}
 TextView button(LinearLayout bar,String text,Runnable job){
 TextView t=label(text,15,-1);t.setGravity(17);style(t);t.setOnClickListener(v->job.run());
 LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(46));lp.leftMargin=dp(8);bar.addView(t,lp);return t;}
 public void onCreate(Bundle b){
 super.onCreate(b);prefs=getSharedPreferences("kino",0);mode=prefs.getInt("mode",0);
 if(this instanceof Home){((Home)this).initHome();return;}
 LinearLayout root=line(true);root.setBackgroundColor(0xff091321);root.setPadding(dp(32),dp(18),dp(32),dp(10));
 LinearLayout bar=line(false);root.addView(bar,-1,dp(54));bar.addView(label("КИНОПУЛЬТ   ",20,0xff65f1c1));
 query=new EditText(this);query.setHint("Название фильма");query.setHintTextColor(0xffb5c7dc);query.setTextColor(-1);query.setTextSize(17);query.setSingleLine();query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);style(query);
 bar.addView(query,new LinearLayout.LayoutParams(0,dp(46),1));query.setOnEditorActionListener((t,id,e)->{search();return true;});
 button(bar,"Голос",this::speak);button(bar,"Поиск",this::search);button(bar,"Мои фильмы",this::movies);button(bar,"★",()->{later=true;leaveVersions();load(true);});
 button(bar,"Источники",()->new AlertDialog.Builder(this).setTitle("Источники").setMessage(Sources.info()).setPositiveButton("ОК",null).show());
 filter=button(bar,"",()->{mode=(mode+1)%5;if(origin==null)prefs.edit().putInt("mode",mode).apply();render();});
 status=label("",14,0xffb5c7dc);status.setGravity(16);root.addView(status,-1,dp(40));
 scroll=new ScrollView(this);list=line(true);scroll.addView(list,-1,-2);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 setContentView(root);getWindow().setSoftInputMode(3);query.requestFocus();load(true);
 }
 public void onResume(){
 super.onResume();resumed=true;if(list==null)return;
 for(int k=0;k<list.getChildCount();k++){
 View row=list.getChildAt(k);
 if(!(row instanceof LinearLayout))continue;
 for(Item a:items)if(!a.hash.isEmpty()&&a.hash.equals(row.getTag())){
 a.refreshRate();
 TextView rate=row.findViewWithTag("measurement");
 if(rate!=null)showSpeed(rate,a);
 break;
 }
 }
 }
 void showSpeed(TextView t,Item a){
 t.setVisibility(a.rate>0?View.VISIBLE:View.GONE);
 if(a.rate>0){long need=prefs.getLong("need-"+a.hash,StreamPlan.required((long)(a.gb*1073741824.),7200));int signal=StreamPlan.signal(a.rate,need);t.setTextColor(a.gb<=0?0xff90dafe:signal==2?0xff68efb2:signal==0?0xffff8780:0xffffcf66);t.setText(String.format(new Locale("ru"),"%.1f Мбит/с",a.rate/125000.));}
 }
 void speak(){
 try{startActivityForResult(new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,"free_form").putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,"ru-RU"),212);}
 catch(Exception e){status.setText("На приставке нет доступного приложения распознавания речи");}
 }
 protected void onActivityResult(int request,int result,Intent i){
 super.onActivityResult(request,result,i);
 if(request==212&&result==RESULT_OK&&i!=null){ArrayList<String> values=i.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);if(values!=null&&!values.isEmpty()){query.setText(values.get(0));search();}}
 }
 String group(Item a){return normalizeTitle(a.name)+"#"+a.year;}
 String progress(Item a){int p=prefs.getInt("progress-"+a.hash,-1);return p<0?"":"  ·  "+p+"%";}
 void card(Item a){
 String key="later-"+group(a);boolean in=prefs.getBoolean(key,false);
 ArrayList<String> options=new ArrayList<>();options.add(in?"Убрать из «На потом»":"★ На потом");options.add("Найти другие версии");options.add("О фильме");
 for(Item b:a.copies)options.add("▶  "+b.size+"    "+b.title);
 new AlertDialog.Builder(this).setTitle(a.name+"  "+a.year+progress(a)).setItems(options.toArray(new String[0]),(d,n)->{
 if(n==0){prefs.edit().putBoolean(key,!in).apply();load(true);}
 else if(n==1)alternatives(a);else if(n==2)new AlertDialog.Builder(this).setTitle(a.name+"  "+a.year).setMessage(a.title+"\n\n"+prefs.getString("synopsis-"+a.name+"_"+a.year,"Описание пока недоступно")).setPositiveButton("Закрыть",null).show();else play(a.copies.get(n-3));}).show();
 }
 QuickStart quick;
 boolean resumed;
 protected void onPause(){resumed=false;if(quick!=null)quick.cancel();super.onPause();}
 void fastMenu(Item a){
 String[] actions=saved.contains(a.hash)?new String[]{"Проверить и запустить","Отмена"}:new String[]{"Проверить и запустить","Сохранить без запуска","Отмена"};
 new AlertDialog.Builder(this).setTitle("Быстрый старт  ·  до трёх раздач").setItems(actions,(d,i)->{
 if(i==0&&quick==null&&!adding){quick=new QuickStart(this,a);quick.start();}
 else if(i==1&&actions.length==3)choose(a,false);
 }).show();
 }
 public void onBackPressed(){if(later&&library){movies();return;}if(!library){movies();query.requestFocus();}else super.onBackPressed();}
 public void onDestroy(){monitor.removeCallbacksAndMessages(null);version++;trackers.shutdownNow();io.shutdownNow();super.onDestroy();}
 HttpURLConnection conn(String s)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(s).openConnection();c.setRequestProperty("User-Agent","KinoPult/1.0 AndroidTV");c.setConnectTimeout(5000);c.setReadTimeout(18000);return c;}
 String request(String url,JSONObject post)throws Exception{
 HttpURLConnection c=conn(url);
 try{if(post!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(post.toString().getBytes("UTF-8"));}}
 try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder s=new StringBuilder();String a;while((a=r.readLine())!=null)s.append(a);return s.toString();}}finally{c.disconnect();}}
 JSONArray rows(String s)throws Exception{return s.isEmpty()||s.equals("null")?new JSONArray():new JSONArray(s);}
 class Item{
 ArrayList<Item> copies=new ArrayList<>();int fps,peers;long rate;boolean exact;String tracker,topic,download;String title,name,hash,magnet,poster,size,year;int seeds,score;double gb;boolean four,hd,fast,hdr;
 Item(JSONObject j,boolean lib){
 tracker=j.optString("Tracker","RuTor");topic=j.optString("Topic","");download=j.optString("Download","");
 title=j.optString(lib?"title":"Title");if(title.isEmpty())title=j.optString("name");
 hash=j.optString(lib?"hash":"Hash").toLowerCase(Locale.ROOT);
 magnet=j.optString("Magnet","magnet:?xt=urn:btih:"+hash);poster=j.optString("poster","");
 name=j.optString("Name",title.split(" / | \\(")[0]).trim();
 Matcher m=Pattern.compile("\\b(19\\d\\d|20\\d\\d)\\b").matcher(title);year=m.find()?m.group():"";
 String s=title.toLowerCase(Locale.ROOT);
 four=s.matches(".*\\b(4k|4к|2160p?|2160р)\\b.*");hd=s.contains("1080");
 fps=StreamPlan.frames(s);fast=fps>0;
 hdr=s.contains("hdr");seeds=j.optInt("Seed");peers=Math.max(0,j.optInt("Peer"));
 refreshRate();
 size=j.optString("Size","");
 try{gb=Double.parseDouble(size.split(" ")[0].replace(',','.'));if(size.contains("MB"))gb/=1024;if(size.contains("TB"))gb*=1024;}catch(Exception ignored){}
 if(lib){long bytes=j.optLong("torrent_size");try{JSONArray fs=new JSONObject(j.optString("data")).getJSONObject("TorrServer").getJSONArray("Files");if(bytes==0)for(int k=0;k<fs.length();k++)bytes+=fs.getJSONObject(k).optLong("length");}catch(Exception ignored){}if(bytes>0){gb=bytes/1073741824.;size=String.format(Locale.US,"%.1f ГБ",gb);}}
 boolean processed=s.matches(".*(upscal|апскейл|апскал|нейросет|topaz|interpol|интерпол|сглаж|dnr|шумодав|искусственн).*");
 boolean disc=s.matches(".*(bdrip|bdremux|blu-ray|blu ray).*");
 score=(int)(13*Math.log(1+seeds))+(disc?26:s.contains("web-dl")?16:0)+(four?14:0)+(s.contains("imax")?6:0)-(gb>35?35:0)-(processed?75:0)-(s.contains("dolby vision")&&!hdr?22:0)-(s.contains("3d")?60:0)-(hd&&gb<3||four&&gb<7?27:0);
 }
 void refreshRate(){
 long age=System.currentTimeMillis()-prefs.getLong("rateTime-"+hash,0);
 rate=age>=0&&age<1800000L?prefs.getLong("rate-"+hash,0):0;
 }
 double availability(){
 double size=gb>0?gb:12;
 if(rate>0)return Math.min(60.,10.*rate/StreamPlan.required((long)(size*1073741824.),7200));
 if(System.currentTimeMillis()-prefs.getLong("rateTime-"+hash,0)<1800000L)return -1;
 return seeds/Math.sqrt(1+peers*.3)/Math.sqrt(Math.max(3,size)/8);
 }
 boolean show(){if(library||mode==3)return true;if(seeds<1)return false;if(mode==4)return fast;
 return mode==1?four:mode==2?hd&&!four&&gb<=18:(four&&gb<=35||hd&&!four&&gb<=18);}
 }

 int frameOrder(Item a,Item b){
 if(a.seeds==0||b.seeds==0)return Integer.compare(b.seeds,a.seeds);
 int fa=a.fps==1?47:a.fps,fb=b.fps==1?47:b.fps;
 return Integer.compare(fb,fa);
 }
 void load(boolean lib){
 String q=query.getText().toString().trim();if(!lib&&q.isEmpty()){query.requestFocus();status.setText("Введите название");return;}
 ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
 final boolean onlyLater=later;final Item target=lib?null:origin;
 int gen=++version;library=lib;items.clear();status.setText(lib?"Открываем медиатеку…" :target==null?"Ищем раздачи…":"Другие версии  ·  "+target.name+"  "+target.year+"  ·  Поиск…");list.removeAllViews();
 io.execute(()->{try{
 JSONArray db=rows(request(base+"/torrents",new JSONObject().put("action","list")));
 HashMap<String,String> titles=new HashMap<>();for(int k=0;k<db.length();k++)titles.put(db.getJSONObject(k).optString("title"),db.getJSONObject(k).optString("hash").toLowerCase(Locale.ROOT));
 HashSet<String> known=new HashSet<>();for(int k=0;k<db.length();k++)known.add(db.getJSONObject(k).optString("hash").toLowerCase(Locale.ROOT));
 JSONArray data=lib?db:new JSONArray();
 if(!lib){
 ArrayList<Future<JSONArray>> jobs=new ArrayList<>();
 for(int x=0;x<3;x++){final int id=x;jobs.add(trackers.submit(()->Sources.search(id,q)));}
 try{data=rows(request(base+"/search?query="+Uri.encode(q),null));Sources.state.put("RuTor","найдено "+data.length());}
 catch(Exception e){Sources.state.put("RuTor","нет соединения");}
 long until=System.currentTimeMillis()+4250;
 for(Future<JSONArray> job:jobs)try{JSONArray extra=job.get(Math.max(1,until-System.currentTimeMillis()),TimeUnit.MILLISECONDS);for(int k=0;k<extra.length();k++)data.put(extra.get(k));}catch(Exception ignored){}
 }
 ArrayList<Item> found=new ArrayList<>();for(int i=0;i<data.length();i++){Item a=new Item(data.getJSONObject(i),lib);if(!lib){if(a.hash.isEmpty()&&!a.topic.isEmpty()){a.hash=prefs.getString("topic-"+a.topic,titles.getOrDefault(a.title,""));a.refreshRate();}String main=a.title.split(" \\(")[0];for(String part:main.split(" / "))if(q.equalsIgnoreCase(part.trim())){a.exact=true;break;}}if(!a.topic.isEmpty()||a.hash.matches("[a-f0-9]{40}"))found.add(a);}
 if(lib){
 LinkedHashMap<String,Item> groups=new LinkedHashMap<>();
 found.sort((a,b)->Long.compare(prefs.getLong("last-"+b.hash,0),prefs.getLong("last-"+a.hash,0)));
 for(Item a:found){String id=group(a);if(onlyLater&&!prefs.getBoolean("later-"+id,false))continue;
 if(!groups.containsKey(id))groups.put(id,a);groups.get(id).copies.add(a);}
 found.clear();found.addAll(groups.values());
 }
 if(target!=null){
 found.removeIf(a->!sameMovie(a,target));
 Collections.sort(found,(a,b)->{
 int cur=Boolean.compare(a.hash.equals(target.hash),b.hash.equals(target.hash));
 if(cur!=0)return cur;
 int priority=frameOrder(a,b);if(priority!=0)return priority;
 int byRate=Double.compare(b.availability(),a.availability());
 return byRate!=0?byRate:Integer.compare(b.score,a.score);
 });
 }else if(!lib)Collections.sort(found,(a,b)->{
 int f=frameOrder(a,b);
 if(a.exact==b.exact&&f!=0)return f;
 return Sources.compare(a.exact,a.seeds,a.score,b.exact,b.seeds,b.score);});
 runOnUiThread(()->{if(gen==version){saved=known;items=found;if(target!=null&&items.stream().noneMatch(a->a.show()&&!a.hash.equals(target.hash)))mode=3;render();if(lib&&!restoreHash.isEmpty()){for(int z=0;z<list.getChildCount();z++)if(restoreHash.equals(list.getChildAt(z).getTag()))list.getChildAt(z).requestFocus();restoreHash="";}if(!lib&&list.getChildCount()>0)list.getChildAt(0).requestFocus();}});
 }catch(Exception e){android.util.Log.w("KinoTV","load",e);runOnUiThread(()->{if(gen==version){items.clear();status.setText("Нет ответа. Откройте TorrServe и повторите поиск.");}});}});
 }
 void render(){
 String[] modes={"Детали","Только 4K","1080p","Все версии","48–60 FPS"};
 filter.setText(modes[mode]+"  ›");list.removeAllViews();scroll.scrollTo(0,0);
 int count=0;for(Item a:items)if(a.show())count++;
 status.setText(library?(later?"★ На потом":"Мои фильмы")+"  ·  "+count+"    /    ОК — смотреть    ·    → Версии    ·    Удержать ОК — копии и ★":count==0?"Нет подходящих раздач. Попробуйте «Все версии» или измените запрос.":"Найдено    "+count+" из "+items.size()+"    /    "+(mode==0?"4K до 35 ГБ  ·  1080p до 18 ГБ":modes[mode])+"    /    ▲ раздающие   ·   ОК — смотреть   ·   удержать — сохранить");
 if(origin!=null&&count>0)status.setText("Версии  ·  "+count+"     /     Сначала 60 FPS   ·   ▲ раздают    /    ОК — смотреть    ·    Удержать ОК — быстрый старт");
 append(0,version);
 }
 void append(int start,int gen){
 int n=0;for(int k=start;k<items.size();k++){Item a=items.get(k);if(!a.show())continue;
 if(n++==14){int next=k;TextView more=button(list,"Показать ещё",()->{int i=list.getChildCount()-1;list.removeViewAt(i);append(next,gen);list.getChildAt(i).requestFocus();});break;}
 LinearLayout row=line(false);style(row);row.setTag(a.hash);
 row.setOnKeyListener((v,key,e)->{
 if(key!=KeyEvent.KEYCODE_DPAD_RIGHT||origin!=null)return false;
 if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)alternatives(a);
 return true;});
 row.setOnClickListener(v->{selectedRow=v;choose(a,true);});if(library)row.setOnLongClickListener(v->{card(a);return true;});else if(origin!=null)row.setOnLongClickListener(v->{fastMenu(a);return true;});else if(!saved.contains(a.hash))row.setOnLongClickListener(v->{choose(a,false);return true;});
 ImageView pic=new ImageView(this);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);pic.setBackgroundColor(0xff24374d);row.addView(pic,dp(62),dp(90));
 LinearLayout text=line(true);text.setPadding(dp(16),0,dp(10),0);row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
 TextView title=label((prefs.getBoolean("later-"+group(a),false)?"★ ":"")+a.name+"  "+a.year+progress(a)+(a.copies.size()>1?"   ×"+a.copies.size():""),18,-1);title.setSingleLine();text.addView(title);
 TextView sub=label(a.title,13,0xffbecfe2);sub.setMaxLines(2);text.addView(sub);
 text.addView(label((a.four?"4K   ":a.hd?"1080p   ":"")+(a.hdr?"HDR   ":"")+(a.fast?StreamPlan.badge(a.fps)+"   ":"")+a.size+(library?"":"   ·   "+a.tracker)+(a.gb>35?"   ·   большой файл":"")+(!library&&saved.contains(a.hash)?"   ✓ в медиатеке":""),14,0xff65f1c1));
 LinearLayout side=line(true);side.setGravity(Gravity.RIGHT);row.addView(side);
 if(!library)side.addView(label("▲ "+a.seeds,17,-1));
 if(origin==null)side.addView(label("Версии  →",15,0xff8ce5dc));
 else if(a.hash.equals(origin.hash))side.addView(label("Выбрана ранее",13,0xffffbf7c));
 TextView measure=label("",14,0xff90dafe);measure.setTag("measurement");showSpeed(measure,a);side.addView(measure);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(106));lp.bottomMargin=dp(7);list.addView(row,lp);
 io.execute(()->{if(version!=gen)return;Bitmap bmp=cover(a);if(bmp!=null)runOnUiThread(()->{if(version==gen)pic.setImageBitmap(bmp);});});
 }}
 View selectedRow;
 boolean adding;
 void choose(Item a,boolean watch){
 if(adding)return;
 if(saved.contains(a.hash)){play(a);return;}
 adding=true;final int actionVersion=version;
 status.setText("Добавляем в медиатеку…");
 io.execute(()->{try{
 JSONObject j=new JSONObject().put("action","add").put("link",a.topic.isEmpty()?a.magnet:Sources.link(a.topic,a.download)).put("save_to_db",true).put("title",a.title).put("category","movie").put("poster",a.poster);
 JSONObject result=new JSONObject(request(base+"/torrents",j));if(a.hash.isEmpty())a.hash=result.optString("hash");if(!a.hash.matches("[a-fA-F0-9]{40}")||!a.hash.equalsIgnoreCase(result.optString("hash")))throw new IOException();
 runOnUiThread(()->{adding=false;if(version!=actionVersion)return;saved.add(a.hash);if(!a.topic.isEmpty())prefs.edit().putString("topic-"+a.topic,a.hash).apply();status.setText("Сохранено в «Мои фильмы»");if(watch&&resumed){if(selectedRow!=null)selectedRow.setTag(a.hash);play(a);}else movies();});
 }catch(Exception e){runOnUiThread(()->{adding=false;if(actionVersion==version)status.setText("Раздача недоступна или требует входа. Выберите другую.");});}});}
 void play(Item a){
 prefs.edit().putString("watchHash",a.hash).putString("watchTitle",a.title).putLong("last-"+a.hash,System.currentTimeMillis()).apply();
 try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("magnet:?xt=urn:btih:"+a.hash)).setPackage("ru.yourok.torrserve"));observe(a.hash);}
 catch(Exception e){status.setText("Откройте фильм в TorrServe");}}
 android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<>(22);
 synchronized Bitmap cover(Item a){
 String key=a.name+"_"+a.year;
 if(a.poster.isEmpty())a.poster=prefs.getString(key,"");
 if(cache.get(key)!=null)return cache.get(key);
 File posterFile=new File(getCacheDir(),"poster-"+Integer.toHexString(key.hashCode())+".jpg");
 if(posterFile.exists()){Bitmap disk=BitmapFactory.decodeFile(posterFile.getPath());if(disk!=null){cache.put(key,disk);return disk;}}
 if(a.poster.isEmpty()&&prefs.getLong("retry"+key,0)<System.currentTimeMillis()){
 int y=0;try{y=Integer.parseInt(a.year);}catch(Exception ignored){}
 String[] pages={a.name+" (фильм, "+y+")",a.name,a.name+" (фильм, "+(y+1)+")",a.name+" (фильм)"};
 for(String p:pages)try{JSONObject page=new JSONObject(request("https://ru.wikipedia.org/api/rest_v1/page/summary/"+Uri.encode(p.replace(" ","_")),null));
 if(!page.optString("extract").toLowerCase(Locale.ROOT).matches("(?s).*(фильм|сериал|кинокартин).*"))continue;
 prefs.edit().putString("synopsis-"+key,page.optString("extract")).apply();a.poster=page.getJSONObject("thumbnail").getString("source");break;}catch(Exception ignored){}
 }
 if(!a.poster.startsWith("https://")){prefs.edit().putLong("retry"+key,System.currentTimeMillis()+3600000L).apply();return null;}
 try{HttpURLConnection c=conn(a.poster);try(InputStream in=c.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b!=null){b=Bitmap.createScaledBitmap(b,144,210,true);cache.put(key,b);prefs.edit().putString(key,a.poster).apply();try(FileOutputStream file=new FileOutputStream(posterFile)){b.compress(Bitmap.CompressFormat.JPEG,90,file);}catch(IOException ignored){}return b;}}finally{c.disconnect();}}catch(Exception e){android.util.Log.w("KinoTV","cover",e);}return null;
 }
}
