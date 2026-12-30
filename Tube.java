package app.kinotv.sky;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.media.session.*;
import android.service.notification.NotificationListenerService;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;
public class Tube extends NotificationListenerService {
 static final String PKG="com.google.android.youtube.tv";
 MediaSessionManager manager;
 MediaController controller;
 String previous="";
 final MediaSessionManager.OnActiveSessionsChangedListener changed=this::bind;
 final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
 final Runnable capture=()->save();
 final MediaController.Callback callback=new MediaController.Callback(){
 public void onMetadataChanged(MediaMetadata m){schedule();}
 public void onPlaybackStateChanged(PlaybackState s){schedule();}
 public void onSessionDestroyed(){bind(Collections.emptyList());}
 };
 public void onListenerConnected(){
 manager=getSystemService(MediaSessionManager.class);
 ComponentName me=new ComponentName(this,Tube.class);
 try{manager.removeOnActiveSessionsChangedListener(changed);manager.addOnActiveSessionsChangedListener(changed,me);bind(manager.getActiveSessions(me));}catch(SecurityException ignored){}
 }
 public void onListenerDisconnected(){detach();}
 public void onDestroy(){detach();super.onDestroy();}
 void detach(){if(manager!=null)manager.removeOnActiveSessionsChangedListener(changed);bind(Collections.emptyList());}
 MediaController vlc;
 final Runnable progress=new Runnable(){public void run(){
 if(vlc==null)return;
 try{
 MediaMetadata m=vlc.getMetadata();PlaybackState s=vlc.getPlaybackState();
 SharedPreferences p=getSharedPreferences("kino",0);
 String hash=p.getString("watchHash","");
 if(m!=null&&s!=null&&!hash.isEmpty()&&p.getString("watchTitle","").equals(String.valueOf(m.getDescription().getTitle()))){
 long total=m.getLong(MediaMetadata.METADATA_KEY_DURATION),pos=s.getPosition();
 if(pos>=0&&s.getState()==PlaybackState.STATE_PLAYING&&s.getLastPositionUpdateTime()>0)pos+=(long)((android.os.SystemClock.elapsedRealtime()-s.getLastPositionUpdateTime())*s.getPlaybackSpeed());
 if(pos>0&&total>0&&pos<=total)p.edit().putInt("progress-"+hash,(int)(100*pos/total)).apply();
 }
 }catch(Exception ignored){}
 handler.postDelayed(this,15000);
 }};
 void bind(List<MediaController> all){
 handler.removeCallbacks(progress);vlc=null;
 if(all!=null)for(MediaController v:all)if("org.videolan.vlc".equals(v.getPackageName())){vlc=v;handler.post(progress);break;}
 MediaController next=null;
 if(all!=null)for(MediaController m:all)if(PKG.equals(m.getPackageName())){next=m;break;}
 if(controller!=null&&next!=null&&controller.getSessionToken().equals(next.getSessionToken()))return;
 if(controller!=null)controller.unregisterCallback(callback);handler.removeCallbacks(capture);
 controller=next;previous="";
 if(next!=null){next.registerCallback(callback);schedule();}
 }
 void schedule(){if(!handler.hasCallbacks(capture))handler.postDelayed(capture,2500);}
 static String id(String source){
 if(source==null)return "";
 if(source.matches("[a-zA-Z0-9_-]{11}"))return source;
 Matcher m=Pattern.compile("(?:[?&]v=|youtu\\.be/|/shorts/|/embed/|/vi/|/vi_webp/)([a-zA-Z0-9_-]{11})(?:$|[?&#/])").matcher(source);
 return m.find()?m.group(1):"";
 }
 void save(){
 if(controller==null)return;
 PlaybackState s=controller.getPlaybackState();MediaMetadata m=controller.getMetadata();
 if(s==null||s.getState()!=PlaybackState.STATE_PLAYING||m==null)return;
 MediaDescription desc=m.getDescription();
 if(desc.getTitle()==null)return;
 String title=desc.getTitle().toString().trim();if(title.isEmpty()||title.equalsIgnoreCase("YouTube"))return;
 String video=id(desc.getMediaId());if(video.isEmpty())video=id(String.valueOf(desc.getMediaUri()));
 if(video.isEmpty())video=id(String.valueOf(desc.getIconUri()));
 String key=video.isEmpty()?title:video;
 if(previous.equals(key))return;
 try{
 SharedPreferences prefs=getSharedPreferences("tube",0);
 JSONArray old=new JSONArray(prefs.getString("recent","[]"));
 JSONObject item=new JSONObject().put("key",key).put("title",title).put("id",video).put("author",desc.getSubtitle()==null?"":desc.getSubtitle().toString());
 Bitmap art=desc.getIconBitmap();
 if(art!=null)try(FileOutputStream file=openFileOutput(fileName(key),MODE_PRIVATE)){
 Bitmap.createScaledBitmap(art,320,180,true).compress(Bitmap.CompressFormat.JPEG,88,file);
 }catch(Exception ignored){}
 JSONArray recent=new JSONArray().put(item);
 for(int i=0;i<old.length();i++){JSONObject prev=old.getJSONObject(i);
 if(key.equals(prev.getString("key")))continue;
 if(recent.length()<30)recent.put(prev);else deleteFile(fileName(prev.getString("key")));}
 prefs.edit().putString("recent",recent.toString()).apply();previous=key;
 }catch(Exception ignored){}
 }
 static String fileName(String key){return "video_"+UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".jpg";}
}
