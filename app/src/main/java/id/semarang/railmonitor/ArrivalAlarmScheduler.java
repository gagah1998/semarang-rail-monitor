package id.semarang.railmonitor;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ArrivalAlarmScheduler {
    private ArrivalAlarmScheduler() {}

    public static void schedule(Context context, String json) {
        try {
            JSONArray jobs = new JSONArray(json);
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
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
                Intent intent = new Intent(context, ArrivalNotificationReceiver.class);
                intent.putExtra("kind", kind);
                intent.putExtra("train", train);
                intent.putExtra("station", station);
                intent.putExtra("notification_id", requestCode);
                PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending);
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending);
                }
            }
        } catch (Exception e) {
            android.util.Log.e("RailMonitor", "Gagal memulihkan alarm kedatangan", e);
        }
    }
}
