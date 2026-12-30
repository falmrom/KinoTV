package app.kinotv.sky;
import android.app.*;
import android.media.AudioManager;
import android.os.SystemClock;
import org.json.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.*;

final class QuickStart {
 final Main h;
 final List<Main.Item> queue=new ArrayList<>();
 volatile boolean cancelled;
 final AlertDialog dialog;
 final int generation;
 QuickStart(Main h,Main.Item start){
  this.h=h;generation=h.version;
  queue.add(start);
  for(Main.Item a:h.items){
   if(queue.size()==3)break;
   if(a!=start&&a.show()&&a.seeds>0&&!a.hash.equals(h.origin.hash)&&h.sameMovie(start,a)
    &&(start.year.isEmpty()||start.year.equals(a.year))&&a.hd==start.hd&&a.four==start.four
    &&(a.hash.isEmpty()||!a.hash.equals(start.hash)))queue.add(a);
  }
  dialog=new AlertDialog.Builder(h).setTitle("Быстрый старт").setMessage("Проверяем TorrServe…")
   .setNegativeButton("Отмена",(d,n)->cancel()).setOnCancelListener(d->cancel()).create();
 }
 void start(){dialog.show();h.io.execute(this::run);}
 void cancel(){cancelled=true;dialog.dismiss();}
 boolean busy(){return h.getSystemService(AudioManager.class).isMusicActive();}
 void check() throws InterruptedException {
  if(cancelled||Thread.currentThread().isInterrupted()||busy())throw new InterruptedException();
 }
 void display(String msg){h.runOnUiThread(()->{if(!cancelled&&dialog.isShowing())dialog.setMessage(msg);});}
 JSONObject api(String op,String hash) throws Exception {
  String response=h.request(h.base+"/torrents",new JSONObject().put("action",op).put("hash",hash));
  return response.trim().isEmpty()?new JSONObject():new JSONObject(response);
 }
 boolean free() throws Exception{
  JSONArray all=h.rows(h.request(h.base+"/torrents",new JSONObject().put("action","list")));
  for(int n=0;n<all.length();n++)if(all.getJSONObject(n).optInt("stat",-1)!=5)return false;
  return true;
 }
 JSONObject singleVideo(JSONObject state){
  JSONArray files=state.optJSONArray("file_stats");JSONObject video=null;
  if(files==null)return null;
  for(int i=0;i<files.length();i++){
   JSONObject f=files.optJSONObject(i);
   if(f!=null&&f.optLong("length")>50*StreamPlan.M&&f.optString("path").toLowerCase(Locale.ROOT).matches(".*[.](mkv|mp4|avi|m4v|mov|ts|m2ts|webm)$")){
    if(video!=null)return null;
    video=f;
   }
  }
  return video;
 }
 void record(Main.Item a,long speed,long need){
  h.prefs.edit().putLong("rate-"+a.hash,speed).putLong("need-"+a.hash,need)
   .putLong("rateTime-"+a.hash,System.currentTimeMillis()).apply();
 }
 boolean test(Main.Item a,int pos) throws Exception{
  String label=(pos+1)+" / "+queue.size()+"    "+a.size+"    "+a.tracker;
  display(label+"\nПодключение к раздающим…");
  String link=a.topic.isEmpty()?a.magnet:Sources.link(a.topic,a.download);
  check();
  if(!free())throw new InterruptedException();
  check();
  JSONObject j=new JSONObject(h.request(h.base+"/torrents",new JSONObject().put("action","add").put("link",link)
   .put("title",a.title).put("save_to_db",false)));
  String hash=j.getString("hash").toLowerCase(Locale.ROOT);
  if(!hash.matches("[a-f0-9]{40}"))return false;
  boolean keep=false;
  Future<?> preload=null;
  try{
   if(!a.hash.isEmpty()&&!a.hash.equals(hash))return false;
   a.hash=hash;
   if(!a.topic.isEmpty())h.prefs.edit().putString("topic-"+a.topic,hash).apply();
   long deadline=SystemClock.elapsedRealtime()+12500;
   while(j.optInt("stat")!=3&&SystemClock.elapsedRealtime()<deadline){
    check();Thread.sleep(550);j=api("get",hash);
   }
   JSONObject f=singleVideo(j);
   if(f==null||j.optInt("stat")!=3||f.optInt("id")<1)return false;
   long length=f.getLong("length"),initial=j.optLong("bytes_read_useful_data");
   String path=h.base+"/stream/check?link="+hash+"&index="+f.getInt("id")+"&preload=1&stat=1";
   check();
   preload=h.trackers.submit(()->{if(!cancelled)h.request(path,null);return null;});
   long started=SystemClock.elapsedRealtime();
   boolean qualified=false;
   long bestRate=0;
   while(true){
    Thread.sleep(800);check();j=api("get",hash);
    long elapsed=SystemClock.elapsedRealtime()-started;
    long bytes=Math.max(0,j.optLong("bytes_read_useful_data")-initial);
    long filled=j.optLong("preloaded_bytes");
    long ceiling=j.optLong("preload_size");
    if(ceiling<1){if(elapsed>4000)return false;continue;}
    long rate=StreamPlan.average(0,bytes,elapsed);
    long need=StreamPlan.required(length,j.optLong("duration_seconds"));
    if(!qualified&&StreamPlan.candidate(elapsed,bytes,rate,need,ceiling)){qualified=true;bestRate=rate;}
    long target=StreamPlan.warmTarget(qualified?bestRate:rate,need,ceiling);
    display(label+String.format(new Locale("ru"),"\n%.1f Мбит/с   ·   ориентир %.1f Мбит/с\nБуфер %d / %d МиБ",rate/125000.,need/125000.,filled/StreamPlan.M,target/StreamPlan.M));
    if(qualified&&filled>=target&&StreamPlan.signal(rate,need)>=1){
     check();record(a,rate,need);keep=true;return true;
    }
    if((!qualified&&StreamPlan.expired(elapsed,bytes))||elapsed>34000||filled>=ceiling){
     record(a,rate,need);return false;
    }
   }
  }finally{
   if(!keep){
    if(preload!=null)preload.cancel(true);
    if(!busy())try{api("drop",hash);}catch(Exception ignored){}
   }
  }
 }
 void run(){
  Main.Item result=null;
  String status="Нет уверенного замера. Выберите копию вручную или повторите позже.";
  try{
   check();
   if(!free())throw new InterruptedException();
   for(int i=0;i<queue.size();i++){
    check();Main.Item a=queue.get(i);
    try{if(test(a,i)){result=a;break;}}
    catch(InterruptedException ex){throw ex;}catch(Exception ignored){}
   }
  }catch(InterruptedException ex){status="Проверка остановлена. Завершите активные потоки и повторите.";}
   catch(Exception ex){status="Проверка недоступна. Проверьте TorrServe.";}
  final Main.Item best=result;final String msg=status;
  h.runOnUiThread(()->{
   dialog.dismiss();h.quick=null;
   if(cancelled||h.isFinishing()||h.isDestroyed()||generation!=h.version)return;
   for(Main.Item a:queue)a.refreshRate();
   if(best!=null&&!busy()){h.selectedRow=null;h.choose(best,true);}
   else{h.render();h.status.setText(msg);if(h.list.getChildCount()>0)h.list.getChildAt(0).requestFocus();}
  });
 }
}
