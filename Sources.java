package app.kinotv.sky;
import org.jsoup.*;
import org.jsoup.nodes.*;
import org.json.*;
import java.util.*;
import java.util.regex.*;
import java.util.concurrent.*;
import java.net.*;
class Sources {
 static final String[] names={"NNM-Club","RuTracker","Kinozal"};
 static final String[] hosts={"https://nnmclub.to","https://rutracker.org","https://kinozal.me"};
 static final ConcurrentHashMap<String,String> state=new ConcurrentHashMap<>();
 static String info(){
 String s="Последний поиск\n\nRuTor — "+state.getOrDefault("RuTor","нет данных");
 for(String name:names)s+="\n"+name+" — "+state.getOrDefault(name,"нет данных");
 return s+"\n\n▲ — число раздающих. При равенстве учитываем источник и обработку видео.";
 }
 static String size(String input){
 Matcher m=Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*([ГМТGMT])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(input);
 if(!m.find())return "";
 String unit=m.group(2).toUpperCase(Locale.ROOT);
 return m.group(1).replace(',','.')+("ГG".contains(unit)?" GB":"МM".contains(unit)?" MB":" TB");
 }
 static String absolute(Element e,int site,String prefix){
 if(e==null)return "";
 String u=e.absUrl("href");
 return u.startsWith(hosts[site]+prefix)?u:"";
 }
 static final long[] retry=new long[3];
 static JSONArray search(int site,String q){
 if(System.currentTimeMillis()<retry[site])return new JSONArray();
 JSONArray out=new JSONArray();String name=names[site];state.put(name,"поиск…");
 try{
 String url=hosts[site]+(site==2?"/browse.php?s="+URLEncoder.encode(q,"windows-1251"):"/forum/tracker.php");
 if(site==1)url+="?nm="+URLEncoder.encode(q,"windows-1251");
 Connection c=Jsoup.connect(url).timeout(4000).maxBodySize(2500000);
 Document doc=site==0?c.postDataCharset("windows-1251").data("f[]","-1","o","10","s","2","tm","-1","shf","1","sha","1","ta","-1","sns","-1","sds","4","nm",q,"submit","Поиск").post():c.get();
 for(Element row:doc.select(new String[]{"tr:has(td.seedmed)","table#tor-tbl tbody tr","tr:has(td.nam)"}[site])){
 try{
 Element a=row.selectFirst(new String[]{"a[href^=viewtopic.php?t=]","a.tLink","td.nam a[href^=/details.php]"}[site]);
 String topic=absolute(a,site,site==2?"/details.php?":"/forum/viewtopic.php?");
 if(topic.isEmpty())continue;
 String dl=site==0?absolute(row.selectFirst("a[href^=download.php?id=]"),0,"/forum/download.php?id="):"";
 String seeds=row.select(new String[]{"td.seedmed b","td:nth-child(7) b","td:nth-child(5)"}[site]).text().replaceAll("[^0-9]","");
 String sz=site==2?size(row.select("td:nth-child(4)").text()):String.format(Locale.US,"%.2f GB",Long.parseLong(site==0?row.select("td:nth-child(6) u").text():row.select("td.tor-size").attr("data-ts_text"))/1073741824.);
 if(sz.isEmpty()||seeds.isEmpty())continue;
 out.put(new JSONObject().put("Tracker",name).put("Title",a.text()).put("Size",sz).put("Seed",Integer.parseInt(seeds)).put("Topic",topic).put("Download",dl));
 }catch(Exception ignored){}
 }
 boolean login=doc.location().contains("login.php")||doc.selectFirst("input[type=password]")!=null;
 state.put(name,out.length()>0?"найдено "+out.length():login?"нужен вход":"нет открытых раздач");
 }catch(Exception e){retry[site]=System.currentTimeMillis()+180000;state.put(name,"нет соединения");}
 return out;
 }
 static String link(String topic,String download)throws Exception{
 if(!download.isEmpty())return download;
 Element a=Jsoup.connect(topic).timeout(7000).get().selectFirst("a[href^=magnet:]");
 if(a==null)throw new java.io.IOException("login");
 return a.attr("href");
 }
 static int compare(boolean exactA,int seedsA,int qualityA,boolean exactB,int seedsB,int qualityB){
 if(exactA!=exactB)return exactA?-1:1;
 return seedsA!=seedsB?Integer.compare(seedsB,seedsA):Integer.compare(qualityB,qualityA);
 }
}
