package com.example.util

import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Date
import java.util.Locale

object BengaliFormatters {

    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val whitespaceRegex = Regex("\\s+")

    private val bengaliMonthsArray = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    fun toBengaliDigits(input: Int): String = toBengaliDigits(input.toString())

    fun toBengaliDigits(input: Long): String = toBengaliDigits(input.toString())

    fun toBengaliDigits(input: String): String {
        if (input.isEmpty()) return input
        var hasAsciiDigit = false
        for (i in 0 until input.length) {
            val ch = input[i]
            if (ch in '0'..'9') {
                hasAsciiDigit = true
                break
            }
        }
        if (!hasAsciiDigit) return input
        val sb = StringBuilder(input.length)
        for (i in 0 until input.length) {
            val ch = input[i]
            if (ch in '0'..'9') {
                sb.append(bengaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toAsciiDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (i in 0 until input.length) {
            val ch = input[i]
            val idx = bengaliDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeMobile(input: String): String {
        val ascii = toAsciiDigits(input.trim())
        val digitsOnly = buildString(ascii.length) {
            for (i in 0 until ascii.length) {
                val ch = ascii[i]
                if (ch.isDigit() || ch == '+') append(ch)
            }
        }
        return when {
            digitsOnly.startsWith("+880") -> "0" + digitsOnly.removePrefix("+880")
            digitsOnly.startsWith("880") && digitsOnly.length == 13 -> "0" + digitsOnly.removePrefix("880")
            else -> digitsOnly
        }
    }

    fun isValidMobile(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return true
        val normalized = normalizeMobile(trimmed)
        var digitsCount = 0
        for (i in 0 until normalized.length) {
            if (normalized[i].isDigit()) digitsCount++
        }
        return digitsCount in 6..15
    }

    fun normalizeText(input: String): String {
        return input.trim()
            .replace(whitespaceRegex, " ")
            .lowercase(Locale.ROOT)
    }

    fun cleanInput(input: String): String {
        return input.trim().replace(whitespaceRegex, " ")
    }

    fun formatDateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "সিঙ্ক অপেক্ষমাণ"
        return formatDateTime(date)
    }

    fun formatDateTime(date: Date): String {
        val cal = Calendar.getInstance()
        cal.time = date
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val hour12Raw = cal.get(Calendar.HOUR)
        val hour12 = if (hour12Raw == 0) 12 else hour12Raw
        val minute = cal.get(Calendar.MINUTE)
        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..15 -> "দুপুর"
            in 16..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val monthBn = bengaliMonthsArray.getOrElse(monthIdx) { (monthIdx + 1).toString() }
        val hourStr = if (hour12 < 10) "0$hour12" else hour12.toString()
        val minStr = if (minute < 10) "0$minute" else minute.toString()
        return "${toBengaliDigits(day)} $monthBn ${toBengaliDigits(year)}, ${toBengaliDigits(hourStr)}:${toBengaliDigits(minStr)} $period"
    }

    fun formatDateOnly(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        val cal = Calendar.getInstance()
        cal.time = date
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        val monthBn = bengaliMonthsArray.getOrElse(monthIdx) { (monthIdx + 1).toString() }
        return "${toBengaliDigits(day)} $monthBn ${toBengaliDigits(year)}"
    }
}
