package app.lovecyuza;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONArray;

import java.util.concurrent.TimeUnit;

/** Фоновая проверка юзов из списка слежки. Когда юз свободен, шлёт 5 уведомлений. */
public class WatchWorker extends Worker {

    static final String PREFS = "lovec";
    private static final String CHANNEL = "yuz_free";
    private static final int COUNT = 5;

    public WatchWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        try {
            JSONArray watch = new JSONArray(sp.getString("watch", "[]"));
            JSONArray keep = new JSONArray();
            JSONArray found = new JSONArray(sp.getString("found", "[]"));
            for (int i = 0; i < watch.length(); i++) {
                String name = watch.getString(i);
                if ("free".equals(Prober.probe(name))) {
                    found.put(name);
                    notifyFree(ctx, name);
                } else {
                    keep.put(name);
                }
                Thread.sleep(700);
            }
            sp.edit().putString("watch", keep.toString()).putString("found", found.toString()).apply();
            if (keep.length() == 0) {
                schedule(ctx, false);
            }
        } catch (Exception ignored) {
        }
        return Result.success();
    }

    static void notifyFree(Context ctx, String name) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL, "Юз освободился", NotificationManager.IMPORTANCE_HIGH);
        nm.createNotificationChannel(channel);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        for (int i = 1; i <= COUNT; i++) {
            Notification n = new Notification.Builder(ctx, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notify)
                    .setContentTitle("Юз @" + name + " свободен (" + i + "/" + COUNT + ")")
                    .setContentText("Скорее регистрируй: открой приложение и нажми «Занять этот юз».")
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build();
            nm.notify(Math.abs(name.hashCode() % 100000) * 10 + i, n);
        }
    }

    static void schedule(Context ctx, boolean on) {
        WorkManager wm = WorkManager.getInstance(ctx);
        if (on) {
            PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(WatchWorker.class, 15, TimeUnit.MINUTES)
                    .setConstraints(new Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build();
            wm.enqueueUniquePeriodicWork("watch", ExistingPeriodicWorkPolicy.KEEP, req);
        } else {
            wm.cancelUniqueWork("watch");
        }
    }

    static void runOnce(Context ctx) {
        WorkManager.getInstance(ctx).enqueue(new OneTimeWorkRequest.Builder(WatchWorker.class).build());
    }
}
