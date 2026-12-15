package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AdmissionChance
import com.example.data.model.Student

object AdmissionNotificationHelper {

    const val CHANNEL_ID = "student_admissions_channel_v2"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_STUDENT_ID = "extra_student_id"
    const val TAB_STUDENT_LIST = "STUDENT_LIST"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val soundUri = Settings.System.DEFAULT_NOTIFICATION_URI
                val audioAttributes = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableLights(true)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
                    setSound(soundUri, audioAttributes)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areNotificationsAllowed(context: Context): Boolean {
        return hasPostNotificationsPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showNewAdmissionNotification(context: Context, student: Student): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        if (!areNotificationsAllowed(appContext)) return false

        val studentName = student.studentName.ifBlank { "নতুন শিক্ষার্থী" }
        val className = student.resolvedClass()
        val areaName = student.areaName.ifBlank { "অনির্ধারিত" }
        val chanceLabel = student.resolvedChance().labelBn

        val shortSummary = "$studentName • শ্রেণি: $className"
        val expandedDetails = buildString {
            append("শিক্ষার্থীর নাম: $studentName\n")
            append("শ্রেণি: $className\n")
            append("এলাকা: $areaName\n")
            append("ভর্তি সম্ভাবনা: $chanceLabel")
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_STUDENT_LIST)
            putExtra(EXTRA_STUDENT_ID, student.id)
        }
        val requestCode = student.id.hashCode().takeIf { it != 0 } ?: 1001
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = decodeLargeIcon(appContext)

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setColor(0xFF0B1F3A.toInt())
            .setContentTitle("নতুন শিক্ষার্থী ভর্তি হয়েছে!")
            .setContentText(shortSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedDetails))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        return try {
            NotificationManagerCompat.from(appContext).notify(requestCode, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showSummaryAdmissionsNotification(
        context: Context,
        count: Int,
        latestStudent: Student
    ): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        if (!areNotificationsAllowed(appContext)) return false

        val countBn = BengaliFormatters.toBengaliDigits(count)
        val latestName = latestStudent.studentName.ifBlank { "নতুন শিক্ষার্থী" }
        val latestClass = latestStudent.resolvedClass()

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_STUDENT_LIST)
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            SUMMARY_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = decodeLargeIcon(appContext)

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_school)
            .setColor(0xFF0B1F3A.toInt())
            .setContentTitle("$countBn জন নতুন শিক্ষার্থী ভর্তি হয়েছে!")
            .setContentText("সর্বশেষ: $latestName ($latestClass)")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "মোট $countBn জন নতুন শিক্ষার্থী ভর্তি তালিকায় যুক্ত হয়েছে।\nসর্বশেষ: $latestName • শ্রেণি: $latestClass"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        return try {
            NotificationManagerCompat.from(appContext).notify(SUMMARY_NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showTestNotification(context: Context): Boolean {
        val sample = Student(
            id = "test_preview_${System.currentTimeMillis()}",
            studentName = "তানভীর আহমেদ (নমুনা)",
            studentClass = "পঞ্চম শ্রেণী",
            areaName = "বাজার পাড়া",
            admissionChance = AdmissionChance.CONFIRMED.name
        )
        return showNewAdmissionNotification(context, sample)
    }

    private fun decodeLargeIcon(context: Context): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 4
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.school_logo, opts)
        } catch (_: Exception) {
            null
        }
    }

    private const val SUMMARY_NOTIFICATION_ID = 70001
}
