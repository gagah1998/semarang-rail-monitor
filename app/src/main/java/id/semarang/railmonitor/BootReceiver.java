package id.semarang.railmonitor;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
public class BootReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context context,Intent intent){
  String action=intent==null?null:intent.getAction();
  if(Intent.ACTION_BOOT_COMPLETED.equals(action)||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)){
   String jobs=context.getSharedPreferences("rail_monitor",Context.MODE_PRIVATE).getString("pending_jobs",null);
   if(jobs!=null){int count=ArrivalAlarmScheduler.schedule(context,jobs);Log.i("RailMonitor","Alarm dipulihkan: "+count);}
  }
 }
}