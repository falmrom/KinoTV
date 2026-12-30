package app.kinotv.sky;
public class PlanTest {
 static int n;
 static void expect(boolean ok){n++;if(!ok)throw new AssertionError("case "+n);}
 public static void main(String[] args) {
  long m=StreamPlan.M;
  expect(StreamPlan.frames("Constantine 1080p | 60 fps")==60);
  expect(StreamPlan.frames("H.265 59,94 FPS")==59);
  expect(StreamPlan.frames("1080p50")==50);
  expect(StreamPlan.frames("2160р60")==60);
  expect(StreamPlan.frames("60 GB 24 fps 1948")==0);
  expect(StreamPlan.frames("BDRip 48 к/с")==48);
  expect(StreamPlan.frames("HFR")==1);
  expect(StreamPlan.frames("160 fps")==0);
  expect(StreamPlan.average(10*m,18*m,4000)==2*m);
  expect(StreamPlan.signal(131,100)==2);
  expect(StreamPlan.signal(100,100)==1);
  expect(StreamPlan.signal(99,100)==0);
  expect(!StreamPlan.candidate(11000,4*m,m,2*m,128*m));
  expect(StreamPlan.candidate(6000,12*m,2*m,m,128*m));
  expect(StreamPlan.expired(15000,0));
  expect(StreamPlan.warmTarget(2*m,m,128*m)==30*m);
  expect(StreamPlan.warmTarget(3*m,m,128*m)==18*m);
  expect(StreamPlan.warmTarget(14*m,10*m,128*m)==128*m);
  expect(StreamPlan.required(3600*m,3600)==m);
  expect(StreamPlan.required(7200*m,0)==m);
  expect(Catalog.objects.length==90);
  for(String[] r:Catalog.objects)expect(r.length==4&&Double.parseDouble(r[3])>0&&!r[0].isEmpty()&&!r[2].isEmpty());
  System.out.println("OK "+n+" checks");
 }
}
