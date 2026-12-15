package com.example.util

import android.content.Context
import com.example.data.model.Student
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class NewAdmissionsDetectionResult(
    val toNotify: List<Student>,
    val newlySeenIds: List<String>,
    val updatedMaxCreatedAtMillis: Long
)

object AdmissionNotificationCoordinator {

    private val mutex = Mutex()

    internal fun detectNewAdmissions(
        students: List<Student>,
        currentUid: String,
        lastSeenCreatedAtMillis: Long,
        recentSeenIds: Set<String>
    ): NewAdmissionsDetectionResult {
        val cutoffMillis = if (lastSeenCreatedAtMillis > 0L) {
            (lastSeenCreatedAtMillis - CLOCK_GRACE_MS).coerceAtLeast(0L)
        } else {
            0L
        }

        val unseen = students.filter { student ->
            if (student.id.isBlank() || student.id in recentSeenIds) {
                false
            } else {
                val createdAtMs = student.createdAt?.toDate()?.time
                createdAtMs == null || createdAtMs > cutoffMillis
            }
        }

        val maxCreatedAt = maxOf(
            lastSeenCreatedAtMillis,
            students.mapNotNull { it.createdAt?.toDate()?.time }.maxOrNull() ?: 0L
        )

        return NewAdmissionsDetectionResult(
            toNotify = unseen,
            newlySeenIds = unseen.map { it.id },
            updatedMaxCreatedAtMillis = maxCreatedAt
        )
    }

    suspend fun processStudents(
        context: Context,
        currentUid: String,
        students: List<Student>
    ) {
        if (currentUid.isBlank()) return
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val prefsRepo = NotificationPreferences(appContext)

            mutex.withLock {
                val prefs = prefsRepo.getSnapshot()

                // First-time baseline for this signed-in account: seed existing records without spamming
                if (prefs.baselineUid != currentUid || !prefs.baselineInitialized) {
                    val maxCreatedAt = students.mapNotNull { it.createdAt?.toDate()?.time }.maxOrNull() ?: 0L
                    val seedIds = students.mapNotNull { it.id.takeIf(String::isNotBlank) }.take(500).toSet()
                    prefsRepo.saveBaseline(
                        uid = currentUid,
                        lastSeenCreatedAtMillis = maxCreatedAt,
                        recentSeenIds = seedIds
                    )
                    return@withLock
                }

                val detection = detectNewAdmissions(
                    students = students,
                    currentUid = currentUid,
                    lastSeenCreatedAtMillis = prefs.lastSeenCreatedAtMillis,
                    recentSeenIds = prefs.recentSeenIds
                )

                if (detection.newlySeenIds.isEmpty() &&
                    detection.updatedMaxCreatedAtMillis <= prefs.lastSeenCreatedAtMillis
                ) {
                    return@withLock
                }

                if (prefs.notificationsEnabled && detection.toNotify.isNotEmpty()) {
                    if (detection.toNotify.size <= MAX_INDIVIDUAL_NOTIFICATIONS) {
                        detection.toNotify.forEach { student ->
                            AdmissionNotificationHelper.showNewAdmissionNotification(appContext, student)
                        }
                    } else {
                        val latest = detection.toNotify.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                            ?: detection.toNotify.first()
                        AdmissionNotificationHelper.showSummaryAdmissionsNotification(
                            context = appContext,
                            count = detection.toNotify.size,
                            latestStudent = latest
                        )
                    }
                }

                prefsRepo.recordSeenStudents(
                    uid = currentUid,
                    lastSeenCreatedAtMillis = detection.updatedMaxCreatedAtMillis,
                    newlySeenIds = detection.newlySeenIds
                )
            }
        }
    }

    private const val CLOCK_GRACE_MS = 120_000L
    private const val MAX_INDIVIDUAL_NOTIFICATIONS = 5
}
