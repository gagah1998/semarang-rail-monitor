package id.semarang.railmonitor;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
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
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int REQUEST_NOTIFICATIONS = 41;
    private WebView web;
    private static final String CHANNEL_ID = "train_arrivals";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(10, 15, 24));
        getWindow().setNavigationBarColor(Color.rgb(10, 15, 24));
        createNotificationChannel();
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(10, 15, 24));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        web.addJavascriptInterface(new RailBridge(), "AndroidRail");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Rebuild alarms after returning from Android notification/exact-alarm settings.
        if (web != null) {
            web.postDelayed(() -> web.evaluateJavascript("if (typeof scheduleDeviceNotifications === 'function') scheduleDeviceNotifications();", null), 700);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Kedatangan Kereta", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Pengingat dua menit sebelum dan saat jadwal kedatangan kereta");
            channel.enableVibration(true);
            manager.createNotificationChannel(channel);
        }
    }

    private void showTestNotification() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (!manager.areNotificationsEnabled()) {
            Toast.makeText(this, "Notifikasi aplikasi diblokir. Aktifkan di Pengaturan > Notifikasi aplikasi.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel activeChannel = manager.getNotificationChannel(CHANNEL_ID);
            if (activeChannel == null || activeChannel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                Toast.makeText(this, "Kanal notifikasi Kedatangan Kereta sedang diblokir. Aktifkan di pengaturan notifikasi aplikasi.", Toast.LENGTH_LONG).show();
                return;
            }
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        Notification notification = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Notifikasi Semarang Rail Monitor aktif")
            .setContentText("Pengingat kedatangan kereta sudah diaktifkan.")
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_HIGH)
            .build();
        manager.notify(9001, notification);
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (!am.canScheduleExactAlarms()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception ignored) {
                    Toast.makeText(this, "Izinkan alarm dan pengingat di Pengaturan Android", Toast.LENGTH_LONG).show();
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                createNotificationChannel();
                showTestNotification();
                if (web != null) web.post(() -> web.evaluateJavascript("scheduleDeviceNotifications()", null));
                openExactAlarmSettings();
            } else {
                Toast.makeText(this, "Izin notifikasi belum diberikan. Aktifkan dari Pengaturan aplikasi.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private class RailBridge {
        @JavascriptInterface
        public void enableNotifications() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
                } else {
                    createNotificationChannel();
                    showTestNotification();
                    if (web != null) web.post(() -> web.evaluateJavascript("scheduleDeviceNotifications()", null));
                    openExactAlarmSettings();
                }
                Toast.makeText(MainActivity.this, "Memeriksa izin notifikasi dan mengaktifkan pengingat.", Toast.LENGTH_LONG).show();
            });
        }

        @JavascriptInterface
        public void scheduleNotifications(String json) {
            try {
                JSONArray jobs = new JSONArray(json);
                AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
                long now = System.currentTimeMillis();
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject job = jobs.getJSONObject(i);
                    long at = job.getLong("at");
                    if (at <= now + 5000) continue;
                    String kind = job.getString("kind");
                    String train = job.getString("train");
                    String station = job.getString("station");
                    String key = kind + "|" + train + "|" + station + "|" + at;
                    int requestCode = key.hashCode() & 0x7fffffff;
                    Intent intent = new Intent(MainActivity.this, ArrivalNotificationReceiver.class);
                    intent.putExtra("kind", kind);
                    intent.putExtra("train", train);
                    intent.putExtra("station", station);
                    intent.putExtra("notification_id", requestCode);
                    PendingIntent pending = PendingIntent.getBroadcast(MainActivity.this, requestCode, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending);
                    } else {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending);
                    }
                }
            } catch (Exception e) {
                android.util.Log.e("RailMonitor", "Gagal menjadwalkan notifikasi", e);
            }
        }
    }
}