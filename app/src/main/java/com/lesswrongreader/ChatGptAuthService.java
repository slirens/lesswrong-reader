package com.lesswrongreader;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Keeps the loopback OAuth listener running while the system browser is visible. */
public final class ChatGptAuthService extends Service {
    static final String EXTRA_ATTEMPT_ID = "com.lesswrongreader.extra.AUTH_ATTEMPT_ID";
    private static final String CHANNEL_ID = "chatgpt_authorization";
    private static final int NOTIFICATION_ID = 120;
    private static final long NO_ATTEMPT = Long.MIN_VALUE;
    private static final long MAX_WAIT_MS = ChatGptClient.AUTH_TIMEOUT_MS + 60_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private ChatGptClient client;
    private long activeAttempt = NO_ATTEMPT;
    private int latestStartId;
    private Runnable deadline;

    @Override public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "ChatGPT 授权",
                NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        long attemptId = intent == null ? NO_ATTEMPT : intent.getLongExtra(EXTRA_ATTEMPT_ID, NO_ATTEMPT);
        latestStartId = startId;

        try {
            Notification notification = waitingNotification();
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (RuntimeException failure) {
            if (attemptId != NO_ATTEMPT) authClient().cancelForegroundAttempt(attemptId, "receiver_unavailable");
            if (activeAttempt == NO_ATTEMPT) stop(startId);
            return START_NOT_STICKY;
        }

        if (attemptId != NO_ATTEMPT && attemptId != activeAttempt
                && authClient().startForegroundAttempt(attemptId, () -> complete(attemptId))) {
            clearDeadline();
            activeAttempt = attemptId;
            deadline = () -> expire(attemptId);
            main.postDelayed(deadline, MAX_WAIT_MS);
        } else if (activeAttempt == NO_ATTEMPT) {
            stop(startId);
        }
        return START_NOT_STICKY;
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public void onTimeout(int startId) {
        if (startId != latestStartId) return;
        if (activeAttempt != NO_ATTEMPT) expire(activeAttempt);
        else stop(startId);
    }

    @Override public void onTimeout(int startId, int foregroundServiceType) {
        onTimeout(startId);
    }

    @Override public void onDestroy() {
        long attemptId = activeAttempt;
        activeAttempt = NO_ATTEMPT;
        main.removeCallbacksAndMessages(null);
        deadline = null;
        if (attemptId != NO_ATTEMPT) authClient().cancelForegroundAttempt(attemptId, "canceled");
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    private ChatGptClient authClient() {
        if (client == null) client = new ChatGptClient(getApplicationContext());
        return client;
    }

    private Notification waitingNotification() {
        Intent resume = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openReader = PendingIntent.getActivity(this, 0, resume,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .setContentTitle("ChatGPT 授权")
                .setContentText("授权完成后会自动返回 Reader。")
                .setContentIntent(openReader)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .build();
    }

    private void expire(long attemptId) {
        if (activeAttempt != attemptId) return;
        complete(attemptId);
        authClient().cancelForegroundAttempt(attemptId, "expired");
    }

    private void complete(long attemptId) {
        if (activeAttempt != attemptId) return;
        activeAttempt = NO_ATTEMPT;
        clearDeadline();
        stop(latestStartId);
    }

    private void clearDeadline() {
        if (deadline != null) main.removeCallbacks(deadline);
        deadline = null;
    }

    private void stop(int startId) {
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf(startId);
    }
}
