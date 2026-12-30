package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.round

object CairoTime {
    // Standard IANA identifier for Egypt local time (Cairo)
    val timeZone: TimeZone = TimeZone.getTimeZone("Africa/Cairo")
    private val arabicLocale = Locale.forLanguageTag("ar-EG")
    private val latinLocale = Locale.US

    fun nowMillis(): Long = System.currentTimeMillis()

    fun calendar(millis: Long = nowMillis()): Calendar =
        Calendar.getInstance(timeZone).apply { timeInMillis = millis }

    fun formatDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("dd/MM/yyyy - hh:mm a", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
            .replace("AM", "ص")
            .replace("PM", "م")
    }

    fun formatFullArabicDateTime(millis: Long): String {
        val dayFmt = SimpleDateFormat("EEEE، d MMMM yyyy", arabicLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        val timeFmt = SimpleDateFormat("hh:mm:ss a", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        val timeStr = timeFmt.format(Date(millis))
            .replace("AM", "ص")
            .replace("PM", "م")
        return "${dayFmt.format(Date(millis))} • $timeStr"
    }

    fun formatDate(millis: Long): String {
        val fmt = SimpleDateFormat("dd/MM/yyyy", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val fmt = SimpleDateFormat("dd/MM", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        val fmt = SimpleDateFormat("hh:mm a", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
            .replace("AM", "ص")
            .replace("PM", "م")
    }

    fun formatClockSeconds(millis: Long): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
            .replace("AM", "ص")
            .replace("PM", "م")
    }

    fun formatArabicDayHeader(millis: Long): String {
        val fmt = SimpleDateFormat("EEEE d MMMM yyyy", arabicLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatMonthKey(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatMonthLabel(millis: Long): String {
        val fmt = SimpleDateFormat("MMM yyyy", arabicLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatYearKey(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatDayKey(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun formatCompactInvoiceDate(millis: Long): String {
        val fmt = SimpleDateFormat("yyyyMMdd", latinLocale).apply {
            timeZone = this@CairoTime.timeZone
        }
        return fmt.format(Date(millis))
    }

    fun startOfDay(millis: Long = nowMillis()): Long = calendar(millis).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun endOfDay(millis: Long = nowMillis()): Long = calendar(millis).apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    fun startOfWeek(millis: Long = nowMillis()): Long = calendar(millis).apply {
        // Egyptian business week starts Saturday
        val currentDay = get(Calendar.DAY_OF_WEEK)
        val diff = when (currentDay) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
        add(Calendar.DAY_OF_YEAR, -diff)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun startOfMonth(millis: Long = nowMillis()): Long = calendar(millis).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun startOfYear(millis: Long = nowMillis()): Long = calendar(millis).apply {
        set(Calendar.MONTH, Calendar.JANUARY)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

object MoneyFormat {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    private val moneyFormatter = DecimalFormat("#,##0.##", symbols)
    private val moneyTwoDecimals = DecimalFormat("#,##0.00", symbols)
    private val qtyFormatter = DecimalFormat("#,##0.###", symbols)

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    fun formatEgp(amount: Double, showDecimals: Boolean = true): String {
        val clean = if (abs(amount) < 0.005) 0.0 else amount
        val text = if (showDecimals) moneyTwoDecimals.format(clean) else moneyFormatter.format(clean)
        return "$text ج.م"
    }

    fun formatCompact(amount: Double): String {
        val clean = if (abs(amount) < 0.005) 0.0 else amount
        return "${moneyFormatter.format(clean)} ج.م"
    }

    fun formatNumber(value: Double): String {
        val clean = if (abs(value) < 0.0005) 0.0 else value
        return qtyFormatter.format(clean)
    }

    fun formatPercent(value: Double): String {
        return "${moneyFormatter.format(value)}%"
    }

    fun parseDoubleOrNull(input: String): Double? {
        val normalized = input
            .trim()
            .replace("٠", "0").replace("١", "1").replace("٢", "2")
            .replace("٣", "3").replace("٤", "4").replace("٥", "5")
            .replace("٦", "6").replace("٧", "7").replace("٨", "8")
            .replace("٩", "9")
            .replace("٫", ".")
            .replace(",", "")
        if (normalized.isEmpty()) return null
        return normalized.toDoubleOrNull()
    }

    fun parseDoubleOrZero(input: String): Double = parseDoubleOrNull(input) ?: 0.0
}

object AppConstants {
    val PRODUCT_CATEGORIES = listOf(
        "بروفايل UPVC",
        "مواسير PVC",
        "وصلات وأكواع PVC",
        "زجاج",
        "اكسسوارات ومقابض",
        "مفصلات وأقفال",
        "كاوتش وعزل",
        "سيليكون وفوم",
        "مسامير ومثبتات",
        "حديد تسليح داخل القطاع",
        "أخرى"
    )

    val MEASUREMENT_UNITS = listOf(
        "متر",
        "قطعة",
        "كيلو",
        "علبة",
        "لفة",
        "لوح",
        "متر مربع",
        "طقم",
        "عود",
        "كيس"
    )

    val EXPENSE_CATEGORIES = listOf(
        "نقل ومواصلات",
        "شحن وتوصيل",
        "عمالة ومصنعية",
        "إيجار",
        "كهرباء ومياه",
        "صيانة ومعدات",
        "اتصالات وإنترنت",
        "مصروفات أخرى"
    )
}
