package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.model.Student
import com.example.util.AdmissionNotificationCoordinator
import com.example.util.NotificationPreferences
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class AdmissionSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = try {
            NotificationPreferences(applicationContext).getSnapshot()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read notification prefs", e)
            return Result.success()
        }

        if (!prefs.notificationsEnabled || !prefs.baselineInitialized) {
            return Result.success()
        }

        if (FirebaseApp.getApps(applicationContext).isEmpty()) {
            return Result.success()
        }

        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return Result.success()

        if (currentUser.uid != prefs.baselineUid) {
            return Result.success()
        }

        return try {
            val databaseId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val sinceMillis = (prefs.lastSeenCreatedAtMillis - QUERY_LOOKBACK_MS).coerceAtLeast(0L)
            val snapshot = db.collection("students")
                .whereGreaterThan("createdAt", Timestamp(Date(sinceMillis)))
                .get()
                .await()

            val newCandidates = snapshot.toObjects(
                Student::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (newCandidates.isNotEmpty()) {
                AdmissionNotificationCoordinator.processStudents(
                    context = applicationContext,
                    currentUid = currentUser.uid,
                    students = newCandidates
                )
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                e.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
            ) {
                Log.w(TAG, "Background sync skipped due to auth/rules state: ${e.code}")
                Result.success()
            } else {
                Log.w(TAG, "Transient Firestore error in background sync", e)
                Result.retry()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Background sync failed", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "AdmissionSyncWorker"
        private const val UNIQUE_WORK_NAME = "rafiqraju_admission_background_sync"
        private const val QUERY_LOOKBACK_MS = 120_000L

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<AdmissionSyncWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
