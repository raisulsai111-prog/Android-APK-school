package com.example.util

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BengaliFormatters {

    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val bengaliMonths = mapOf(
        "01" to "জানুয়ারি",
        "02" to "ফেব্রুয়ারি",
        "03" to "মার্চ",
        "04" to "এপ্রিল",
        "05" to "মে",
        "06" to "জুন",
        "07" to "জুলাই",
        "08" to "আগস্ট",
        "09" to "সেপ্টেম্বর",
        "10" to "অক্টোবর",
        "11" to "নভেম্বর",
        "12" to "ডিসেম্বর"
    )

    fun toBengaliDigits(input: Int): String = toBengaliDigits(input.toString())

    fun toBengaliDigits(input: Long): String = toBengaliDigits(input.toString())

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bengaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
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
        val digitsOnly = buildString {
            for (ch in ascii) {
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
        val normalized = normalizeMobile(input)
        val digitsCount = normalized.count { it.isDigit() }
        return digitsCount in 6..15
    }

    fun normalizeText(input: String): String {
        return input.trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
    }

    fun cleanInput(input: String): String {
        return input.trim().replace(Regex("\\s+"), " ")
    }

    fun formatDateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "সিঙ্ক অপেক্ষমাণ"
        return formatDateTime(date)
    }

    fun formatDateTime(date: Date): String {
        val day = SimpleDateFormat("dd", Locale.US).format(date)
        val monthNum = SimpleDateFormat("MM", Locale.US).format(date)
        val year = SimpleDateFormat("yyyy", Locale.US).format(date)
        val hourMinute = SimpleDateFormat("hh:mm", Locale.US).format(date)
        val hour24 = SimpleDateFormat("HH", Locale.US).format(date).toIntOrNull() ?: 12
        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..15 -> "দুপুর"
            in 16..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val monthBn = bengaliMonths[monthNum] ?: monthNum
        val dayClean = day.trimStart('0').ifEmpty { "0" }
        return "${toBengaliDigits(dayClean)} $monthBn ${toBengaliDigits(year)}, ${toBengaliDigits(hourMinute)} $period"
    }

    fun formatDateOnly(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        val day = SimpleDateFormat("dd", Locale.US).format(date).trimStart('0').ifEmpty { "0" }
        val monthNum = SimpleDateFormat("MM", Locale.US).format(date)
        val year = SimpleDateFormat("yyyy", Locale.US).format(date)
        val monthBn = bengaliMonths[monthNum] ?: monthNum
        return "${toBengaliDigits(day)} $monthBn ${toBengaliDigits(year)}"
    }
}
