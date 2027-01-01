package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

data class EthDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val monthName: String
)

data class ParsedSerial(
    val raw: String,
    val prefix: String,
    val digits: String,
    val padLen: Int,
    val num: Int
)

object EthDateUtils {
    val ET_MONTHS = listOf(
        "መስከረም", "ጥቅምት", "ኅዳር", "ታኅሣሥ", "ጥር", "የካቲት",
        "መጋቢት", "ሚያዝያ", "ግንቦት", "ሰኔ", "ሐምሌ", "ነሐሴ", "ጷጉሜን"
    )

    private const val DAY_MS = 86_400_000L

    private fun startJdn(year: Int): Long =
        1724221L + 365L * (year - 1) + floor(year / 4.0).toLong()

    fun isEthLeapYear(ethYear: Int): Boolean = ((ethYear + 1) % 4 == 0)

    fun maxDaysInMonth(ethYear: Int, ethMonth: Int): Int =
        if (ethMonth == 13) if (isEthLeapYear(ethYear)) 6 else 5 else 30

    fun gregorianToEth(year: Int, month: Int, day: Int): EthDate {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
        }
        val jdn = floor(cal.timeInMillis.toDouble() / DAY_MS).toLong() + 2440588L
        var ethYear = floor((4.0 * (jdn - 1724221L) + 1463.0) / 1461.0).toInt()
        while (startJdn(ethYear + 1) <= jdn) ethYear++
        while (startJdn(ethYear) > jdn) ethYear--
        val diff = (jdn - startJdn(ethYear)).toInt()
        val ethMonth = (diff / 30) + 1
        val ethDay = (diff % 30) + 1
        return EthDate(
            year = ethYear,
            month = ethMonth,
            day = ethDay,
            monthName = ET_MONTHS.getOrElse(ethMonth - 1) { "" }
        )
    }

    fun ethToGregorianIso(ethYear: Int, ethMonth: Int, ethDay: Int): String {
        val jdn = startJdn(ethYear) + (ethMonth - 1) * 30L + (ethDay - 1)
        val utcMs = (jdn - 2440588L) * DAY_MS
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMs
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun isoToEthDate(isoStr: String?): EthDate {
        val s = isoStr?.trim().orEmpty()
        val match = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(s)
        return if (match != null) {
            gregorianToEth(
                match.groupValues[1].toInt(),
                match.groupValues[2].toInt(),
                match.groupValues[3].toInt()
            )
        } else {
            val cal = Calendar.getInstance()
            gregorianToEth(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }

    fun toEtDateStr(isoStr: String?): String {
        if (isoStr.isNullOrBlank()) return ""
        val match = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(isoStr.trim()) ?: return isoStr
        val et = gregorianToEth(
            match.groupValues[1].toInt(),
            match.groupValues[2].toInt(),
            match.groupValues[3].toInt()
        )
        return "${et.monthName} ${et.day} ${et.year} ዓ.ም."
    }

    fun toEtDateTimeStr(timestampMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val et = gregorianToEth(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val hh = String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY))
        val mm = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
        return "${et.monthName} ${et.day} ${et.year} ዓ.ም. $hh:$mm"
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun isoDaysAgo(days: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -days)
        }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun todayEtLabel(): String = toEtDateStr(todayIso())

    fun currentEtYearMonth(): String {
        val et = isoToEthDate(todayIso())
        return "${et.monthName} ${et.year} ዓ.ም."
    }

    fun daysBetween(startIso: String?, endIso: String? = null): Int {
        if (startIso.isNullOrBlank()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return try {
            val start = sdf.parse(startIso.take(10)) ?: return 0
            val end = if (!endIso.isNullOrBlank()) {
                sdf.parse(endIso.take(10)) ?: return 0
            } else {
                sdf.parse(todayIso()) ?: Date()
            }
            val diff = ((end.time - start.time) / DAY_MS).toInt()
            if (diff > 0) diff else 0
        } catch (_: Exception) {
            0
        }
    }

    fun fmtMoney(amount: Long): String =
        NumberFormat.getNumberInstance(Locale.US).format(amount)

    fun fmtMoney(amount: Int): String = fmtMoney(amount.toLong())

    fun parseSerial(raw: String?): ParsedSerial? {
        val str = raw?.trim().orEmpty()
        if (str.isEmpty()) return null
        val match = Regex("""^(.*?)(\d+)$""").find(str) ?: return null
        val prefix = match.groupValues[1]
        val digits = match.groupValues[2]
        val num = digits.toIntOrNull() ?: return null
        return ParsedSerial(
            raw = str,
            prefix = prefix,
            digits = digits,
            padLen = digits.length,
            num = num
        )
    }

    fun formatSheetNo(prefix: String, padLen: Int, n: Int): String {
        val numStr = if (padLen > 0) n.toString().padStart(padLen, '0') else n.toString()
        return prefix + numStr
    }

    fun sanitizeText(value: String?): String =
        value.orEmpty().replace(Regex("""[<>"`]"""), "")
}
