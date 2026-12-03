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
 private ArrivalAlarmScheduler(){}
 public static int schedule(Context context,String json){
  int count=0;
  try{
   JSONArray jobs=new JSONArray(json);AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
   if(am==null){Log.e("RailMonitor","AlarmManager tidak tersedia.");return 0;}
   long now=System.currentTimeMillis();boolean exact=Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms();
   for(int i=0;i<jobs.length();i++){
    JSONObject job=jobs.getJSONObject(i);long at=job.getLong("at");if(at<=now+5000L)continue;
    String kind=job.getString("kind"),train=job.getString("train"),station=job.getString("station");
    String key=kind+"|"+train+"|"+station+"|"+at;int requestCode=key.hashCode()&0x7fffffff;
    Intent intent=new Intent(context,ArrivalNotificationReceiver.class);
    intent.setAction("id.semarang.railmonitor.ARRIVAL."+requestCode);
    intent.putExtra("kind",kind);intent.putExtra("train",train);intent.putExtra("station",station);intent.putExtra("notification_id",requestCode);
    PendingIntent pi=PendingIntent.getBroadcast(context,requestCode,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    try{
     if(exact)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
     else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
     count++;
    }catch(SecurityException e){
     Log.w("RailMonitor","Izin alarm tepat tidak tersedia; memakai alarm inexact.",e);
     am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);count++;
    }
   }
   Log.i("RailMonitor","Alarm dijadwalkan="+count+", izin alarm tepat="+exact);
  }catch(Exception e){Log.e("RailMonitor","Gagal menjadwalkan alarm kedatangan",e);}
  return count;
 }
}