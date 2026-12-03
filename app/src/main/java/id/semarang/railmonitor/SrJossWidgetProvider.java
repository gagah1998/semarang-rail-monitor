package id.semarang.railmonitor;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class SrJossWidgetProvider extends AppWidgetProvider {
 private static final String PREFS="rail_monitor";
 private static final String ACTION_REFRESH="id.semarang.railmonitor.WIDGET_REFRESH";
 private static final TimeZone WIB=TimeZone.getTimeZone("Asia/Jakarta");
 @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){for(int id:ids)updateOne(c,manager,id);scheduleRefresh(c);}
 @Override public void onEnabled(Context c){scheduleRefresh(c);}
 @Override public void onDisabled(Context c){cancelRefresh(c);}
 @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);if(ACTION_REFRESH.equals(i.getAction()))refreshAll(c);}
 static void refreshAll(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);ComponentName n=new ComponentName(c,SrJossWidgetProvider.class);int[] ids=m.getAppWidgetIds(n);for(int id:ids)updateOne(c,m,id);}
 private static void updateOne(Context c,AppWidgetManager m,int id){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_sr_joss);
  long now=System.currentTimeMillis();
  v.setTextViewText(R.id.widget_clock,new SimpleDateFormat("HH:mm",new Locale("id","ID")).format(new Date(now))+" WIB");
  String raw=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString("widget_schedules",null);
  try{
   if(raw==null)throw new Exception("Buka aplikasi untuk memuat jadwal");
   JSONObject all=new JSONObject(raw);
   fillStation(v,all.optJSONArray("poncol"),"widget_poncol",now);
   fillStation(v,all.optJSONArray("tawang"),"widget_tawang",now);
  }catch(Exception e){
   v.setTextViewText(R.id.widget_poncol_train,"Buka aplikasi SR Joss!");
   v.setTextViewText(R.id.widget_poncol_status,"Memuat data jadwal");
   v.setTextViewText(R.id.widget_poncol_time,"--:--");
   v.setTextViewText(R.id.widget_poncol_countdown,"");
   v.setTextViewText(R.id.widget_tawang_train,"Buka aplikasi SR Joss!");
   v.setTextViewText(R.id.widget_tawang_status,"Memuat data jadwal");
   v.setTextViewText(R.id.widget_tawang_time,"--:--");
   v.setTextViewText(R.id.widget_tawang_countdown,"");
  }
  Intent open=new Intent(c,MainActivity.class);
  PendingIntent pi=PendingIntent.getActivity(c,7001,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  v.setOnClickPendingIntent(R.id.widget_root,pi);
  m.updateAppWidget(id,v);
 }
 private static void fillStation(RemoteViews v,JSONArray a,String prefix,long now)throws Exception{
  int trainId=prefix.equals("widget_poncol")?R.id.widget_poncol_train:R.id.widget_tawang_train;
  int statusId=prefix.equals("widget_poncol")?R.id.widget_poncol_status:R.id.widget_tawang_status;
  int timeId=prefix.equals("widget_poncol")?R.id.widget_poncol_time:R.id.widget_tawang_time;
  int cdId=prefix.equals("widget_poncol")?R.id.widget_poncol_countdown:R.id.widget_tawang_countdown;
  if(a==null||a.length()==0){v.setTextViewText(trainId,"Tidak ada jadwal");v.setTextViewText(statusId,"");v.setTextViewText(timeId,"--:--");v.setTextViewText(cdId,"");return;}
  Calendar base=Calendar.getInstance(WIB);int best=-1;long bestAt=Long.MAX_VALUE;boolean arrived=false;
  for(int i=0;i<a.length();i++){
   JSONObject x=a.getJSONObject(i);String hm=x.optString("time","00:00");String[] p=hm.split(":");if(p.length!=2)continue;
   Calendar target=(Calendar)base.clone();target.set(Calendar.HOUR_OF_DAY,Integer.parseInt(p[0]));target.set(Calendar.MINUTE,Integer.parseInt(p[1]));target.set(Calendar.SECOND,0);target.set(Calendar.MILLISECOND,0);
   long at=target.getTimeInMillis();boolean fin=x.optBoolean("final",false);long dwell=(fin?8:4)*60*1000L;
   if(at<=now&&now<at+dwell){if(at>bestAt||best==-1){best=i;bestAt=at;arrived=true;}continue;}
   if(at<=now)target.add(Calendar.DAY_OF_YEAR,1);
   at=target.getTimeInMillis();if(at<bestAt){best=i;bestAt=at;arrived=false;}
  }
  if(best<0){v.setTextViewText(trainId,"Tidak ada jadwal");v.setTextViewText(statusId,"");v.setTextViewText(timeId,"--:--");v.setTextViewText(cdId,"");return;}
  JSONObject x=a.getJSONObject(best);String name=x.optString("name","Kereta");String train=name.replaceFirst("\\s+KA\\s+"," · KA ");
  String status=arrived?"SUDAH TIBA":(x.optBoolean("final",false)?"TUJUAN AKHIR":"TRANSIT");
  long mins=Math.max(0,(bestAt-now+59999)/60000);
  String countdown=arrived?"Sedang tiba":mins+" menit lagi";
  v.setTextViewText(trainId,train);v.setTextViewText(statusId,status);v.setTextViewText(timeId,x.optString("time","--:--"));v.setTextViewText(cdId,countdown);
 }
 private static void scheduleRefresh(Context c){
  AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);Intent i=new Intent(c,SrJossWidgetProvider.class);i.setAction(ACTION_REFRESH);
  PendingIntent pi=PendingIntent.getBroadcast(c,7002,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis()+60000,60000,pi);
 }
 private static void cancelRefresh(Context c){
  AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);Intent i=new Intent(c,SrJossWidgetProvider.class);i.setAction(ACTION_REFRESH);
  PendingIntent pi=PendingIntent.getBroadcast(c,7002,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);am.cancel(pi);
 }
}