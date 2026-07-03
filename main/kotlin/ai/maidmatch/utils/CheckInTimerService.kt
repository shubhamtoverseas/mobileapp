package ai.maidmatch.utils

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants.CHECKIN_CHANNEL
import ai.maidmatch.`object`.Constants.CHECKIN_END_TIME
import ai.maidmatch.`object`.Constants.CHECKIN_NOTIFICATION_ID
import ai.maidmatch.`object`.Constants.WARNING_NOTIFICATION_ID
import ai.maidmatch.`object`.Constants.WARNING_SHOWN
import ai.maidmatch.`object`.Constants.WARNING_TIME
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.ui.worker.activities.CheckInActivity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.CountDownTimer
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

class CheckInTimerService : Service() {

    private var timer: CountDownTimer? = null
    private lateinit var notificationManager: NotificationManager
    private lateinit var runningBuilder: NotificationCompat.Builder

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    override fun onCreate() {
        super.onCreate()

        notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        createNotificationChannel()

        // Initialize reusable builder
        runningBuilder = NotificationCompat.Builder(applicationContext, CHECKIN_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notification_white)
            .setContentTitle("Checked in")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        // Must call immediately for a foreground service. Pass the declared type explicitly so
        // Android 14+ binds the service to FOREGROUND_SERVICE_TYPE_SPECIAL_USE (the manifest also
        // declares it + the special-use justification). ServiceCompat no-ops the type on older OS.
        ServiceCompat.startForeground(
            this,
            CHECKIN_NOTIFICATION_ID,
            buildInitialNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        val endTime =
            DataStoreUtils.getLongDataFromPreferences(
                CHECKIN_END_TIME,
                applicationContext
            )

        val remaining = endTime - System.currentTimeMillis()

        if (remaining <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }

        timer?.cancel()

        timer = object : CountDownTimer(remaining, 1000) {

            override fun onTick(millisUntilFinished: Long) {

                updateRunningNotification(millisUntilFinished)

                if (
                    millisUntilFinished <= WARNING_TIME &&
                    !DataStoreUtils.getBooleanDataFromPreferences(
                        WARNING_SHOWN,
                        applicationContext
                    )
                ) {
                    DataStoreUtils.putBooleanDataInPreferences(
                        WARNING_SHOWN,
                        true,
                        applicationContext
                    )
                    showWarningNotification(millisUntilFinished)
                }
            }

            override fun onFinish() {
                stopSelf()
            }
        }.start()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        timer?.cancel()
        notificationManager.cancel(WARNING_NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null

    // ---------------- Notifications ----------------

    private fun buildInitialNotification(): Notification {
        return NotificationCompat.Builder(applicationContext, CHECKIN_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notification_white)
            .setContentTitle("Checked in")
            .setContentText("Timer starting…")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateRunningNotification(millis: Long) {

        val intent = Intent(applicationContext, CheckInActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runningBuilder
            .setContentText(formatMillis(millis))
            .setContentIntent(pendingIntent)

        notificationManager.notify(
            CHECKIN_NOTIFICATION_ID,
            runningBuilder.build()
        )
    }

    private fun showWarningNotification(millisUntilFinished: Long) {

        // Tapping the warning opens the check-in screen (and dismisses it, via setAutoCancel).
        val intent = Intent(applicationContext, CheckInActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val minutesLeft = (WARNING_TIME / 60_000L).toInt()

        notificationManager.notify(
            WARNING_NOTIFICATION_ID, // Fixed: separate ID
            NotificationCompat.Builder(applicationContext, CHECKIN_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_notification_white)
                .setContentTitle(getString(R.string.checkin_warning_title, minutesLeft))
                .setContentText(getString(R.string.checkin_warning_text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVibrate(longArrayOf(0, 400, 200, 400))
                .setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                )
                // Auto-dismiss once the warning is no longer valid: Android removes it after the
                // remaining check-in time elapses (i.e. at auto check-out), even if the process is
                // killed before onDestroy() can cancel it. Not setOngoing, so it can also be swiped.
                .setTimeoutAfter(millisUntilFinished.coerceAtLeast(0L))
                .build()
        )
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHECKIN_CHANNEL,
            "Check-in Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            enableVibration(true)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
            )
        }

        notificationManager.createNotificationChannel(channel)
    }

    private fun formatMillis(millis: Long): String {
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
}