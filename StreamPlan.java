package app.kinotv.sky;

// All rates in bytes per second. Keep the system cache policy intact.
final class StreamPlan {
 static final java.util.regex.Pattern RATE=java.util.regex.Pattern.compile(
  "(?iu)(?:(?<![\\p{L}\\d.,])(?:48|50|59[.,]94|60)(?:[.,]0+)?\\s*(?:fps|фпс|к/с|кадр(?:ов|а)?/с|hz|гц)\\b|(?:720|1080|2160)[pр][ ._-]?(?:48|50|59[.,]94|60)\\b)");
 static int frames(String title){
  java.util.regex.Matcher m=RATE.matcher(title);
  if(!m.find())return java.util.regex.Pattern.compile("(?i)\\bhfr\\b").matcher(title).find()?1:0;
  String match=m.group().replaceFirst("(?iu)^(720|1080|2160)[pр][ ._-]?","");
  return match.startsWith("59")?59:Integer.parseInt(match.substring(0,2));
 }
 static String badge(int frames){
  return frames==0?"":frames==1?"HFR":frames==59?"59,94 FPS":frames+" FPS";
 }
 static final long M=1048576L;
 static long required(long length,long seconds){
  return Math.max(1,length/(seconds>0?seconds:7200L));
 }
 static long average(long start,long bytes,long millis){
  return Math.round(1000d*Math.max(0,bytes-start)/Math.max(1,millis));
 }
 static int signal(long rate,long need){
  if(rate<need)return 0;
  return rate>=need*1.3?2:1;
 }
 static long warmTarget(long rate,long need,long ceiling){
  long seconds=rate>=need*2.5?18:rate>=need*1.75?30:50;
  return Math.min(ceiling,Math.max(8*M,need*seconds));
 }
 static boolean candidate(long elapsed,long bytes,long rate,long need,long ceiling){
  return (elapsed>=5500||bytes>=Math.min(16*M,ceiling))&&bytes>=Math.min(2*M,ceiling)&&signal(rate,need)==2;
 }
 static boolean expired(long elapsed,long bytes){
  return elapsed>=14500||bytes>=24*M;
 }
}
