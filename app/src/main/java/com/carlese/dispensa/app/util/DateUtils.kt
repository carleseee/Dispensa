package com.carlese.dispensa.app.util

import android.content.Context
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.ExpirationStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DateUtils {
        fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val offsetMillis = cal.timeZone.getOffset(cal.timeInMillis)
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis + offsetMillis)
    }

    fun utcMillisToEpochDay(utcMillis: Long): Long {
        return TimeUnit.MILLISECONDS.toDays(utcMillis)
    }

    fun epochDayToUtcMillis(epochDay: Long): Long {
        return TimeUnit.DAYS.toMillis(epochDay)
    }

    fun formatEpochDay(epochDay: Long): String {
        if (epochDay < 0L) return "Senza scadenza"
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(cal.time)
    }

    fun expirationStatus(epochDay: Long, today: Long = todayEpochDay()): ExpirationStatus {
        if (epochDay < 0L) return ExpirationStatus.NO_DATE
        val diff = epochDay - today
        return when {
            diff < 0L -> ExpirationStatus.EXPIRED
            diff <= 3L -> ExpirationStatus.EXPIRING_SOON
            else -> ExpirationStatus.FRESH
        }
    }

    fun expirationBadgeLabel(context: Context, epochDay: Long, today: Long = todayEpochDay()): String {
        if (epochDay < 0L) return context.getString(R.string.pantry_no_expiry)
        val diff = epochDay - today
        return when {
            diff < -1L -> context.getString(R.string.date_expired_days, (-diff).toInt())
            diff == -1L -> context.getString(R.string.date_expired_yesterday)
            diff == 0L -> context.getString(R.string.date_expires_today)
            diff == 1L -> context.getString(R.string.date_expires_tomorrow)
            diff <= 3L -> context.getString(R.string.date_in_days, diff.toInt())
            diff <= 7L -> context.getString(R.string.date_in_days_with_date, diff.toInt(), formatShort(epochDay))
            else -> formatEpochDay(epochDay)
        }
    }

    private fun formatShort(epochDay: Long): String {
        val formatter = SimpleDateFormat("dd MMM", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(TimeUnit.DAYS.toMillis(epochDay)))
    }

    fun planningDayTitle(context: Context, epochDay: Long, today: Long = todayEpochDay()): String {
        val diff = epochDay - today
        if (diff == 0L) return context.getString(R.string.date_today)
        if (diff == 1L) return context.getString(R.string.date_tomorrow)
        val formatter = SimpleDateFormat("EEE d MMM", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val raw = formatter.format(Date(TimeUnit.DAYS.toMillis(epochDay)))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    fun planningWeekdayShort(epochDay: Long): String {
        val formatter = SimpleDateFormat("EEE", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val raw = formatter.format(Date(TimeUnit.DAYS.toMillis(epochDay)))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    fun planningDayNumber(epochDay: Long): String {
        val formatter = SimpleDateFormat("d", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(TimeUnit.DAYS.toMillis(epochDay)))
    }

    fun formatDayMonth(epochDay: Long): String {
        val formatter = SimpleDateFormat("dd/MM", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(TimeUnit.DAYS.toMillis(epochDay)))
    }

    fun startOfWeek(epochDay: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = (dayOfWeek + 5) % 7
        cal.add(Calendar.DAY_OF_MONTH, -mondayOffset)
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    fun plusDays(epochDay: Long, days: Long): Long = epochDay + days

    fun monthStart(epochDay: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    fun plusMonths(epochDay: Long, months: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
            add(Calendar.MONTH, months)
        }
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    fun daysInMonth(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfMonth(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun weekdayIndexMondayFirst(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        }
        return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    fun monthTitle(epochDay: Long): String {
        val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val raw = formatter.format(Date(TimeUnit.DAYS.toMillis(epochDay)))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    fun weekRangeTitle(epochDay: Long): String {
        val start = startOfWeek(epochDay)
        val end = start + 6
        return formatShort(start) + " – " + formatShort(end)
    }
}
