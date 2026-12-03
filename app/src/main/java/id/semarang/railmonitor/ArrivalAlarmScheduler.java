package id.semarang.railmonitor;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
public final class ArrivalAlarmScheduler{
 private static final String ACTION_PREFIX="id.semarang.railmonitor.ARRIVAL_BATCH.";
 private ArrivalAlarmScheduler(){}
 public static int schedule(Context context,String json){
  try{
   JSONArray jobs=new JSONArray(json);AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
   if(am==null){Log.e("RailMonitor","AlarmManager tidak tersedia.");return 0;}
   long now=System.currentTimeMillis(),nextAt=Long.MAX_VALUE;boolean exact=Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms();
   // Cancel any previously queued alarms from both the old multi-alarm build and this rolling-alarm build.
   for(int i=0;i<jobs.length();i++){
    JSONObject j=jobs.getJSONObject(i);long at=j.getLong("at");
    String key=j.optString("kind")+"|"+j.optString("train")+"|"+j.optString("station")+"|"+at;
    int oldCode=key.hashCode()&0x7fffffff;
    Intent oldIntent=new Intent(context,ArrivalNotificationReceiver.class);
    PendingIntent oldPi=PendingIntent.getBroadcast(context,oldCode,oldIntent,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
    if(oldPi!=null){am.cancel(oldPi);oldPi.cancel();}
    Intent oldActionIntent=new Intent(context,ArrivalNotificationReceiver.class);
    oldActionIntent.setAction("id.semarang.railmonitor.ARRIVAL."+oldCode);
    PendingIntent oldActionPi=PendingIntent.getBroadcast(context,oldCode,oldActionIntent,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
    if(oldActionPi!=null){am.cancel(oldActionPi);oldActionPi.cancel();}
    int batchCode=("BATCH|"+at).hashCode()&0x7fffffff;
    Intent batchIntent=new Intent(context,ArrivalNotificationReceiver.class);
    batchIntent.setAction(ACTION_PREFIX+at);
    PendingIntent oldBatch=PendingIntent.getBroadcast(context,batchCode,batchIntent,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
    if(oldBatch!=null){am.cancel(oldBatch);oldBatch.cancel();}
    if(at>now+5000L&&at<nextAt)nextAt=at;
   }
   if(nextAt==Long.MAX_VALUE){Log.i("RailMonitor","Tidak ada alarm berikutnya dalam daftar.");return 0;}
   JSONArray batch=new JSONArray();
   for(int i=0;i<jobs.length();i++){
    JSONObject j=jobs.getJSONObject(i);
    if(Math.abs(j.getLong("at")-nextAt)<=1000L)batch.put(j);
   }
   int code=("BATCH|"+nextAt).hashCode()&0x7fffffff;
   Intent intent=new Intent(context,ArrivalNotificationReceiver.class);
   intent.setAction(ACTION_PREFIX+nextAt);
   intent.putExtra("batch_json",batch.toString());
   intent.putExtra("notification_id",code);
   PendingIntent pi=PendingIntent.getBroadcast(context,code,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   try{
    if(exact)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,nextAt,pi);
    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,nextAt,pi);
   }catch(SecurityException e){
    Log.w("RailMonitor","Izin alarm tepat tidak tersedia; memakai alarm inexact.",e);
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,nextAt,pi);exact=false;
   }
   Log.i("RailMonitor","Alarm berikutnya dipasang pada "+nextAt+", jumlah notifikasi bersamaan="+batch.length()+", exact="+exact);
   return 1;
  }catch(Exception e){Log.e("RailMonitor","Gagal menjadwalkan alarm kedatangan",e);return 0;}
 }
}