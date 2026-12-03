package id.semarang.railmonitor;
import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.graphics.Color;
import android.widget.Toast;
import android.util.Log;

public class MainActivity extends Activity {
 private static final int REQUEST_NOTIFICATIONS=41;
 private static final String CHANNEL_ID="train_arrivals_v2";
 private static final String PREFS="rail_monitor";
 private WebView web;
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().setStatusBarColor(Color.rgb(10,15,24));
  getWindow().setNavigationBarColor(Color.rgb(10,15,24));
  createNotificationChannel();
  web=new WebView(this); web.setBackgroundColor(Color.rgb(10,15,24));
  WebSettings settings=web.getSettings(); settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
  web.addJavascriptInterface(new RailBridge(),"AndroidRail");
  web.loadUrl("file:///android_asset/index.html"); setContentView(web);
 }
 @Override protected void onResume(){
  super.onResume();
  if(getSharedPreferences(PREFS,MODE_PRIVATE).getBoolean("pending_activation",false)&&hasNotificationPermission()){
   activateNotifications();
   return;
  }
  if(web!=null)web.postDelayed(()->web.evaluateJavascript("if(typeof scheduleDeviceNotifications==='function'){lastSchedulePayload='';scheduleDeviceNotifications();}",null),900);
 }
 private boolean hasNotificationPermission(){
  return Build.VERSION.SDK_INT<33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
 }
 private void createNotificationChannel(){
  if(Build.VERSION.SDK_INT>=26){
   NotificationManager nm=getSystemService(NotificationManager.class);
   if(nm.getNotificationChannel(CHANNEL_ID)==null){
    NotificationChannel ch=new NotificationChannel(CHANNEL_ID,"Pengingat Kedatangan Kereta",NotificationManager.IMPORTANCE_HIGH);
    ch.setDescription("Pengingat dua menit sebelum dan saat jadwal kedatangan kereta");
    ch.enableVibration(true); ch.setShowBadge(true); nm.createNotificationChannel(ch);
   }
  }
 }
 private void openAppNotificationSettings(){
  try{
   Intent i=new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS); i.putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()); startActivity(i);
  }catch(Exception e){
   Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS); i.setData(Uri.parse("package:"+getPackageName())); startActivity(i);
  }
 }
 private void showActivationNotification(){
  if(!hasNotificationPermission()){Toast.makeText(this,"Izin notifikasi belum diberikan.",Toast.LENGTH_LONG).show();return;}
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(!nm.areNotificationsEnabled()){Toast.makeText(this,"Notifikasi aplikasi masih diblokir. Aktifkan di pengaturan.",Toast.LENGTH_LONG).show();openAppNotificationSettings();return;}
  createNotificationChannel();
  if(Build.VERSION.SDK_INT>=26){
   NotificationChannel ch=nm.getNotificationChannel(CHANNEL_ID);
   if(ch==null||ch.getImportance()==NotificationManager.IMPORTANCE_NONE){
    Toast.makeText(this,"Kanal notifikasi diblokir. Aktifkan kanal Pengingat Kedatangan Kereta.",Toast.LENGTH_LONG).show();openAppNotificationSettings();return;
   }
  }
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL_ID):new Notification.Builder(this);
  nm.notify(9001,b.setSmallIcon(R.drawable.ic_stat_train).setContentTitle("Notifikasi kedatangan aktif")
   .setContentText("Pengingat kereta sudah diaktifkan di perangkat ini.").setAutoCancel(true)
   .setPriority(Notification.PRIORITY_HIGH).setCategory(Notification.CATEGORY_STATUS).build());
  Toast.makeText(this,"Notifikasi berhasil diaktifkan.",Toast.LENGTH_SHORT).show();
 }
 private void openExactAlarmSettingsIfNeeded(){
  if(Build.VERSION.SDK_INT>=31){
   AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
   if(!am.canScheduleExactAlarms()){
    Toast.makeText(this,"Aktifkan 'Izinkan alarm & pengingat' agar notifikasi tepat waktu.",Toast.LENGTH_LONG).show();
    try{Intent i=new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);i.setData(Uri.parse("package:"+getPackageName()));startActivity(i);}
    catch(Exception e){Log.e("RailMonitor","Gagal membuka pengaturan alarm tepat",e);}
   }
  }
 }
 private void activateNotifications(){
  getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean("pending_activation",false).apply();
  createNotificationChannel(); showActivationNotification();
  if(hasNotificationPermission()){
   if(web!=null)web.post(()->web.evaluateJavascript("if(typeof scheduleDeviceNotifications==='function')scheduleDeviceNotifications();",null));
   openExactAlarmSettingsIfNeeded();
  }
 }
 private void requestNotificationPermissionOrSettings(){
  if(Build.VERSION.SDK_INT<33||hasNotificationPermission()){activateNotifications();return;}
  boolean asked=getSharedPreferences(PREFS,MODE_PRIVATE).getBoolean("notification_permission_asked",false);
  boolean explain=shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS);
  if(!asked||explain){
   getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean("notification_permission_asked",true).putBoolean("pending_activation",true).apply();
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},REQUEST_NOTIFICATIONS);
  }else{
   getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean("pending_activation",true).apply();
   Toast.makeText(this,"Izin notifikasi pernah ditolak. Aktifkan dari Pengaturan aplikasi.",Toast.LENGTH_LONG).show();openAppNotificationSettings();
  }
 }
 @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
  super.onRequestPermissionsResult(requestCode,permissions,results);
  if(requestCode==REQUEST_NOTIFICATIONS){
   if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)activateNotifications();
   else {
    getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean("pending_activation",false).apply();
    Toast.makeText(this,"Izin notifikasi ditolak. Pengingat tidak dapat ditampilkan sebelum izin diaktifkan.",Toast.LENGTH_LONG).show();
   }
  }
 }
 private void scheduleTestNotification(){
  if(!hasNotificationPermission()){
   Toast.makeText(this,"Izin notifikasi belum aktif.",Toast.LENGTH_LONG).show();return;
  }
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(!nm.areNotificationsEnabled()){
   Toast.makeText(this,"Notifikasi aplikasi diblokir di pengaturan.",Toast.LENGTH_LONG).show();return;
  }
  try{
   long at=System.currentTimeMillis()+30000L;
   org.json.JSONArray batch=new org.json.JSONArray();
   org.json.JSONObject job=new org.json.JSONObject();
   job.put("kind","soon");job.put("train","TES PENGINGAT");job.put("station","Semarang Poncol");
   batch.put(job);
   int code=90031;
   Intent intent=new Intent(this,ArrivalNotificationReceiver.class);
   intent.setAction("id.semarang.railmonitor.TEST_ALARM");
   intent.putExtra("batch_json",batch.toString());intent.putExtra("notification_id",code);
   PendingIntent pi=PendingIntent.getBroadcast(this,code,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
   if(Build.VERSION.SDK_INT>=31&&am.canScheduleExactAlarms()){
    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
   }else{
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
   }
   Toast.makeText(this,"Tes alarm dijadwalkan 30 detik lagi.",Toast.LENGTH_LONG).show();
   Log.i("RailMonitor","TEST alarm dijadwalkan pada "+at+" exact="+(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms()));
  }catch(Exception e){
   Log.e("RailMonitor","Gagal menjadwalkan tes alarm",e);
   Toast.makeText(this,"Gagal menjadwalkan tes alarm: "+e.getMessage(),Toast.LENGTH_LONG).show();
  }
 }
 private class RailBridge{
  @JavascriptInterface public void enableNotifications(){runOnUiThread(()->requestNotificationPermissionOrSettings());}
  @JavascriptInterface public void scheduleTestNotification(){runOnUiThread(()->MainActivity.this.scheduleTestNotification());}
  @JavascriptInterface public String getNotificationStatus(){
   try{
    boolean exact=Build.VERSION.SDK_INT<31||((AlarmManager)getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
    NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
    String channel="not-applicable";
    if(Build.VERSION.SDK_INT>=26){
     NotificationChannel ch=nm.getNotificationChannel(CHANNEL_ID);
     channel=ch==null?"missing":String.valueOf(ch.getImportance());
    }
    String jobs=getSharedPreferences(PREFS,MODE_PRIVATE).getString("pending_jobs","[]");
    org.json.JSONArray arr=new org.json.JSONArray(jobs);
    long now=System.currentTimeMillis(),next=Long.MAX_VALUE;String name="",station="";
    for(int i=0;i<arr.length();i++){
     org.json.JSONObject j=arr.getJSONObject(i);long at=j.optLong("at",0);
     if(at>now&&at<next){next=at;name=j.optString("train");station=j.optString("station");}
    }
    org.json.JSONObject out=new org.json.JSONObject();
    out.put("permission",hasNotificationPermission());out.put("appEnabled",nm.areNotificationsEnabled());
    out.put("channelImportance",channel);out.put("exactAlarm",exact);
    out.put("pendingJobs",arr.length());out.put("nextAt",next==Long.MAX_VALUE?0:next);
    out.put("nextTrain",name);out.put("nextStation",station);out.put("now",now);
    return out.toString();
   }catch(Exception e){return "{\"error\":\""+e.getMessage()+"\"}";}
  }
  @JavascriptInterface public void scheduleNotifications(String json){
   try{
    getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("pending_jobs",json).apply();
    int count=ArrivalAlarmScheduler.schedule(MainActivity.this,json);
    Log.i("RailMonitor","Alarm kedatangan dijadwalkan: "+count);
   }catch(Exception e){Log.e("RailMonitor","Gagal menjadwalkan notifikasi",e);}
  }
 }
}