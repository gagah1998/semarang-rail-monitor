package id.semarang.railmonitor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            String jobs = context.getSharedPreferences("rail_monitor", Context.MODE_PRIVATE)
                .getString("pending_jobs", null);
            if (jobs != null) ArrivalAlarmScheduler.schedule(context, jobs);
        }
    }
}
