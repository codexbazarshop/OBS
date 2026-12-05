package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FormatUtils {

    private val takaFormatter = ThreadLocal.withInitial {
        (NumberFormat.getNumberInstance(Locale.US) as NumberFormat).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            isGroupingUsed = true
        }
    }

    private val compactTakaFormatter = ThreadLocal.withInitial {
        (NumberFormat.getNumberInstance(Locale.US) as NumberFormat).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
            isGroupingUsed = true
        }
    }

    private val dateTimeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy, h:mm a", Locale.US)
    }

    private val timeOnlyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("h:mm a", Locale.US)
    }

    private val shortDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM, h:mm a", Locale.US)
    }

    fun formatTaka(amount: Double): String {
        val formatted = takaFormatter.get()?.format(amount) ?: "%.2f".format(Locale.US, amount)
        return "৳ $formatted"
    }

    fun formatTakaCompact(amount: Double): String {
        val formatted = if (amount % 1.0 == 0.0) {
            compactTakaFormatter.get()?.format(amount) ?: amount.toLong().toString()
        } else {
            takaFormatter.get()?.format(amount) ?: "%.2f".format(Locale.US, amount)
        }
        return "৳$formatted"
    }

    fun formatTimestamp(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val todayStart = startOfDayMillis(nowMs)
        return if (timestampMs >= todayStart) {
            "Today, ${timeOnlyFormat.get()?.format(Date(timestampMs)).orEmpty()}"
        } else if (timestampMs >= todayStart - DAY_MS) {
            "Yesterday, ${timeOnlyFormat.get()?.format(Date(timestampMs)).orEmpty()}"
        } else {
            shortDateFormat.get()?.format(Date(timestampMs)).orEmpty()
        }
    }

    fun formatFullTimestamp(timestampMs: Long): String =
        dateTimeFormat.get()?.format(Date(timestampMs)).orEmpty()

    fun startOfDayMillis(timeMs: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun millisUntilNextMidnight(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return (cal.timeInMillis - nowMs).coerceAtLeast(1_000L)
    }

    fun currentDayKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    /**
     * Returns the 7 days of the week starting Saturday (Sat, Sun, Mon, Tue, Wed, Thu, Fri)
     * as requested in the prompt, covering the week containing [nowMs].
     */
    fun currentSaturdayWeek(nowMs: Long = System.currentTimeMillis()): List<WeekDayItem> {
        val cal = Calendar.getInstance().apply { timeInMillis = startOfDayMillis(nowMs) }
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1 .. Sat=7
        val daysSinceSat = if (dow == Calendar.SATURDAY) 0 else dow
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceSat)

        val todayStart = startOfDayMillis(nowMs)
        val labels = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")
        return labels.mapIndexed { index, label ->
            val start = cal.timeInMillis
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            WeekDayItem(
                index = index,
                label = label,
                dayOfMonth = dayOfMonth,
                startMillis = start,
                endMillis = start + DAY_MS,
                isToday = start == todayStart
            )
        }
    }

    fun greetingResType(nowMs: Long = System.currentTimeMillis()): Int {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> 0 // morning
            in 12..16 -> 1 // afternoon
            in 17..20 -> 2 // evening
            else -> 3 // night
        }
    }

    const val HOUR_MS = 60L * 60L * 1000L
    const val DAY_MS = 24L * HOUR_MS
}

data class WeekDayItem(
    val index: Int,
    val label: String,
    val dayOfMonth: Int,
    val startMillis: Long,
    val endMillis: Long,
    val isToday: Boolean
)
