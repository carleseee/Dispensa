package com.carlese.dispensa.app.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.carlese.dispensa.app.MainActivity
import com.carlese.dispensa.app.R

/** Local notification shown when another person joins the active house. */
object MemberNotifications {
    private const val CHANNEL_ID = "dispensa_members"
    private const val NOTIFICATION_ID = 7300

    fun notify(context: Context, memberName: String, houseName: String) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.member_joined_notification_channel),
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }

        val text = context.getString(
            R.string.member_joined_notification_text,
            memberName,
            houseName
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            // Clear the current task so tapping the notification always opens
            // the app on the pantry (first) page, not the last visited tab.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            memberName.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_dispensa)
            .setContentTitle(context.getString(R.string.member_joined_notification_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        manager.notify(NOTIFICATION_ID + (memberName.hashCode() and 0x7fffffff) % 1000, notification)
    }
}
