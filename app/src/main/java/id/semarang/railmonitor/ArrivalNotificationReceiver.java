package id.semarang.railmonitor;
import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
public class ArrivalNotificationReceiver extends BroadcastReceiver{
 private static final String CHANNEL_ID="train_arrivals_v2";
 @Override public void onReceive(Context context,Intent intent){
  try{
   if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
    Log.w("RailMonitor","Alarm diterima tetapi izin notifikasi belum diberikan.");scheduleNext(context);return;
   }
   NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
   if(nm==null||!nm.areNotificationsEnabled()){Log.w("RailMonitor","Notifikasi aplikasi dinonaktifkan.");scheduleNext(context);return;}
   if(Build.VERSION.SDK_INT>=26&&nm.getNotificationChannel(CHANNEL_ID)==null){
    NotificationChannel ch=new NotificationChannel(CHANNEL_ID,"Pengingat Kedatangan Kereta",NotificationManager.IMPORTANCE_HIGH);
    ch.setDescription("Pengingat dua menit sebelum dan saat jadwal kedatangan kereta");ch.enableVibration(true);nm.createNotificationChannel(ch);
   }
   JSONArray batch=new JSONArray(intent.getStringExtra("batch_json"));
   StringBuilder lines=new StringBuilder();boolean hasArrived=false;
   for(int i=0;i<batch.length();i++){
    JSONObject job=batch.getJSONObject(i);boolean arrived="arrived".equals(job.optString("kind"));hasArrived|=arrived;
    String train=job.optString("train","Kereta"),station=job.optString("station","stasiun tujuan");
    if(lines.length()>0)lines.append("\n");
    lines.append(train).append(arrived?" · jadwal tiba sekarang di ":" · diperkirakan tiba 2 menit lagi di ").append(station);
   }
   String title;if(batch.length()==1){JSONObject first=batch.getJSONObject(0);String train=first.optString("train","Kereta");title=train+(hasArrived?" · TIBA SEKARANG":" · 2 MENIT LAGI");}else{title="Pengingat kedatangan kereta ("+batch.length()+")";}
   Intent open=new Intent(context,MainActivity.class);open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   PendingIntent content=PendingIntent.getActivity(context,9002,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   int id=intent.getIntExtra("notification_id",(int)System.currentTimeMillis());
   Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,CHANNEL_ID):new Notification.Builder(context);
   Notification n=b.setSmallIcon(R.drawable.ic_stat_train).setContentTitle(title).setContentText(lines.toString())
    .setStyle(new Notification.BigTextStyle().bigText(lines.toString())).setContentIntent(content).setAutoCancel(true)
    .setCategory(Notification.CATEGORY_EVENT).setPriority(Notification.PRIORITY_HIGH).build();
   nm.notify(id,n);Log.i("RailMonitor","Notifikasi ditampilkan: "+lines);
  }catch(Exception e){Log.e("RailMonitor","Gagal menampilkan notifikasi kedatangan",e);}
  scheduleNext(context);
 }
 private void scheduleNext(Context context){
  String jobs=context.getSharedPreferences("rail_monitor",Context.MODE_PRIVATE).getString("pending_jobs",null);
  if(jobs!=null)ArrivalAlarmScheduler.schedule(context,jobs);
 }
}