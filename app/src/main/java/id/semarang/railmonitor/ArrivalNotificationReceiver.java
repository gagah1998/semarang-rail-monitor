package id.semarang.railmonitor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ArrivalNotificationReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "train_arrivals";

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Kedatangan Kereta", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Pengingat dua menit sebelum dan saat jadwal kedatangan kereta");
            manager.createNotificationChannel(channel);
        }
        String kind = intent.getStringExtra("kind");
        String train = intent.getStringExtra("train");
        String station = intent.getStringExtra("station");
        boolean arrived = "arrived".equals(kind);
        String title = arrived ? "Kereta dijadwalkan sudah sampai!" : "Kereta tiba dalam 2 menit!";
        String message = arrived
            ? train + " di " + station + ". Ayo bersiap menjemput penumpang!"
            : train + " di " + station + ". Bersiap menuju titik jemput penumpang.";
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        int id = intent.getIntExtra("notification_id", (int) System.currentTimeMillis());
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, CHANNEL_ID)
            : new Notification.Builder(context);
        Notification notification = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(new Notification.BigTextStyle().bigText(message))
            .setContentIntent(content)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_EVENT)
            .setPriority(Notification.PRIORITY_HIGH)
            .build();
        manager.notify(id, notification);
    }
}