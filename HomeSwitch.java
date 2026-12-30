package app.kinotv.sky;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.content.Intent;
public class HomeSwitch extends AccessibilityService {
 private final android.content.BroadcastReceiver wake=new android.content.BroadcastReceiver(){
 public void onReceive(android.content.Context c,Intent i){
 if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){asleep=true;return;}
 if(Intent.ACTION_SCREEN_ON.equals(i.getAction())){openHome();if(asleep)playFlyby();asleep=false;}
 }
 };
 public void onCreate(){super.onCreate();android.content.IntentFilter filter=new android.content.IntentFilter(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_SCREEN_OFF);registerReceiver(wake,filter,android.content.Context.RECEIVER_NOT_EXPORTED);}
 public void onDestroy(){unregisterReceiver(wake);super.onDestroy();}
 protected void onServiceConnected(){
 super.onServiceConnected();android.util.Log.i("KinoBoot","service uptimeMs="+android.os.SystemClock.elapsedRealtime());
 int boot=android.provider.Settings.Global.getInt(getContentResolver(),"boot_count",-1);
 android.content.SharedPreferences p=getSharedPreferences("kino",0);
 if(boot>=0 && android.os.SystemClock.elapsedRealtime()<120000 && p.getInt("homeBoot",-1)!=boot){
 p.edit().putInt("homeBoot",boot).apply();
 openHome();playFlyby();
 }
 }
 public void onAccessibilityEvent(AccessibilityEvent e){
 if(android.os.SystemClock.elapsedRealtime()<Home.returnUntil && "ru.yourok.torrserve.ui.activities.main.MainActivity".contentEquals(String.valueOf(e.getClassName()))){
 Home.returnUntil=0;
 new android.os.Handler(getMainLooper()).postDelayed(this::openHome,1900);
 }
 if("com.google.android.apps.tv.launcherx.home.HomeActivity".contentEquals(String.valueOf(e.getClassName())))
 openHome();
 }
 private void openHome(){
 startActivity(new Intent(this,Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION));
 }
 boolean asleep;
 long lastCue=-10000;
 android.media.MediaPlayer player;
 private void playFlyby(){
 long now=android.os.SystemClock.elapsedRealtime();
 if(now-lastCue<5000)return;
 lastCue=now;
 new android.os.Handler(getMainLooper()).postDelayed(()->{
 if(asleep||player!=null)return;
 android.media.MediaPlayer m=new android.media.MediaPlayer();player=m;
 try(android.content.res.AssetFileDescriptor fd=getAssets().openFd("flyby.wav")){
 m.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
 m.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
 m.setVolume(.55f,.55f);
 m.setOnCompletionListener(a->{android.util.Log.i("KinoBoot","flyby complete");a.release();player=null;});
 m.setOnErrorListener((a,b,c)->{android.util.Log.w("KinoBoot","flyby error "+b);a.release();player=null;return true;});
 m.setOnPreparedListener(a->{a.start();android.util.Log.i("KinoBoot","flyby start");});
 m.prepareAsync();
 }catch(Exception e){m.release();player=null;android.util.Log.w("KinoBoot","flyby",e);}
 },900);
 }
 public void onInterrupt(){}
}
