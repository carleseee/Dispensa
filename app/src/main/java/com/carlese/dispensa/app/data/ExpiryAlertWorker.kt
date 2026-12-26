package com.carlese.dispensa.app.data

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.carlese.dispensa.app.MainActivity
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.repository.DispensaRepository
import com.carlese.dispensa.app.data.repository.GuestSession
import com.carlese.dispensa.app.data.repository.GuestStore
import com.carlese.dispensa.app.data.security.HouseSecurity
import com.carlese.dispensa.app.util.DateUtils
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit

/**
 * Daily background check that notifies the user about products expiring within
 * the configured window (global setting, overridable per product).
 */
class ExpiryAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = AppearanceRepository.getInstance(applicationContext).settings.value
        if (!settings.expiryAlertsEnabled) return Result.success()
        if (FirebaseApp.getApps(applicationContext).isEmpty()) return Result.success()

        val db = FirebaseFirestore.getInstance()
        val guestUid = GuestSession.uidOrNull(applicationContext)
        if (guestUid != null) {
            GuestStore.initialize(applicationContext)
            runCatching { db.disableNetwork() }
        }
        val security = HouseSecurity(applicationContext, db, guestUid = guestUid)
        val repository = DispensaRepository(
            db = db,
            security = security,
            context = applicationContext,
            guestUid = guestUid
        )
        val snapshot = repository.loadActiveHouseItemsForAlerts().getOrNull()
            ?: return Result.success()

        val today = DateUtils.todayEpochDay()
        val globalDays = settings.expiryAlertDays.coerceIn(0, 60)
        val expiring = snapshot.items.filter { item ->
            if (item.expirationEpochDay < today) return@filter false
            val effective = if (item.expiryAlertDays >= 0) item.expiryAlertDays else globalDays
            if (effective <= 0) return@filter false
            val daysLeft = item.expirationEpochDay - today
            daysLeft in 0..effective.toLong()
        }.sortedBy { it.expirationEpochDay }

        if (expiring.isNotEmpty()) {
            postNotification(expiring)
        }
        return Result.success()
    }

    private fun postNotification(items: List<PantryItem>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = applicationContext.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    applicationContext.getString(R.string.expiry_alerts_notification_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val today = DateUtils.todayEpochDay()
        val preview = items.take(5).joinToString(", ") { item ->
            val daysLeft = item.expirationEpochDay - today
            val whenText = when {
                daysLeft <= 0L -> applicationContext.getString(R.string.expiry_alert_today)
                daysLeft == 1L -> applicationContext.getString(R.string.expiry_alert_tomorrow)
                else -> applicationContext.getString(R.string.expiry_alert_in_days, daysLeft.toInt())
            }
            "${item.name} ($whenText)"
        }

        val openIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIF_ID,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_dispensa)
            .setContentTitle(applicationContext.getString(R.string.expiry_alerts_notification_title))
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(NOTIF_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "dispensa_expiry_alerts"
        const val NOTIF_ID = 4201
        private const val UNIQUE_WORK = "dispensa_expiry_alerts_check"

        fun sync(context: Context, enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (!enabled) {
                workManager.cancelUniqueWork(UNIQUE_WORK)
                return
            }
            val request = PeriodicWorkRequestBuilder<ExpiryAlertWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.HOURS)
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
