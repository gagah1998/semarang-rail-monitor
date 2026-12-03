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
public class ArrivalNotificationReceiver extends BroadcastReceiver{
 private static final String CHANNEL_ID="train_arrivals_v2";
 @Override public void onReceive(Context context,Intent intent){
  if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   Log.w("RailMonitor","Alarm diterima tetapi izin notifikasi belum diberikan.");return;
  }
  NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
  if(nm==null||!nm.areNotificationsEnabled()){Log.w("RailMonitor","Alarm diterima tetapi notifikasi aplikasi dinonaktifkan.");return;}
  if(Build.VERSION.SDK_INT>=26&&nm.getNotificationChannel(CHANNEL_ID)==null){
   NotificationChannel ch=new NotificationChannel(CHANNEL_ID,"Pengingat Kedatangan Kereta",NotificationManager.IMPORTANCE_HIGH);
   ch.setDescription("Pengingat dua menit sebelum dan saat jadwal kedatangan kereta");ch.enableVibration(true);nm.createNotificationChannel(ch);
  }
  String kind=intent.getStringExtra("kind"),train=intent.getStringExtra("train"),station=intent.getStringExtra("station");
  if(train==null)train="Kereta";if(station==null)station="stasiun tujuan";
  boolean arrived="arrived".equals(kind);
  String title=arrived?"Jadwal kedatangan kereta":"Kereta tiba dalam 2 menit";
  String message=arrived?train+" dijadwalkan tiba di "+station+". Bersiap menjemput penumpang.":train+" dijadwalkan tiba di "+station+" dalam 2 menit. Bersiap menuju titik jemput.";
  Intent open=new Intent(context,MainActivity.class);open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  PendingIntent content=PendingIntent.getActivity(context,9002,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  int id=intent.getIntExtra("notification_id",(int)System.currentTimeMillis());
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,CHANNEL_ID):new Notification.Builder(context);
  Notification n=b.setSmallIcon(R.drawable.ic_stat_train).setContentTitle(title).setContentText(message)
   .setStyle(new Notification.BigTextStyle().bigText(message)).setContentIntent(content).setAutoCancel(true)
   .setCategory(Notification.CATEGORY_EVENT).setPriority(Notification.PRIORITY_HIGH).build();
  nm.notify(id,n);Log.i("RailMonitor","Notifikasi ditampilkan: "+train+" / "+station+" / "+kind);
 }
}