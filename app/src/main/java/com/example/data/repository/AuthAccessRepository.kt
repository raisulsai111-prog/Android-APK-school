package com.example.data.repository

import com.example.data.model.AccessState
import com.example.data.model.AuthorizedUser
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class AuthAccessRepository(
    private val dbProvider: () -> FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        db: FirebaseFirestore,
        auth: FirebaseAuth = Firebase.auth
    ) : this(dbProvider = { db }, auth = auth)

    private val db: FirebaseFirestore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { dbProvider() }

    private fun requireSignedInUser(): FirebaseUser {
        return auth.currentUser
            ?: throw IllegalStateException("ব্যবহারকারীকে অবশ্যই গুগল অ্যাকাউন্ট দিয়ে লগইন থাকতে হবে।")
    }

    suspend fun resolveOrBootstrapAccess(): AccessState {
        val user = auth.currentUser
            ?: return AccessState.Error("লগইন সেশন পাওয়া যায়নি। অনুগ্রহ করে আবার প্রবেশ করুন।")

        val rawEmail = user.email?.trim()?.lowercase(Locale.ROOT)
        if (rawEmail.isNullOrBlank()) {
            return AccessState.Error("আপনার গুগল অ্যাকাউন্টে ইমেইল ঠিকানা পাওয়া যায়নি।")
        }

        val displayName = (user.displayName ?: "").trim().take(100)
        val accessControlRef = db.collection("app_settings").document("access_control")
        val authUserRef = db.collection("authorized_users").document(rawEmail)

        return try {
            val accessSnap = accessControlRef.get().await()
            if (!accessSnap.exists()) {
                // First-ever user atomically becomes Chief Admin
                val batch = db.batch()
                batch.set(
                    accessControlRef,
                    mapOf(
                        "chiefAdminUid" to user.uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    authUserRef,
                    mapOf(
                        "email" to rawEmail,
                        "displayName" to displayName,
                        "role" to UserRole.CHIEF_ADMIN.name,
                        "uid" to user.uid,
                        "addedByUid" to user.uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                return AccessState.Authorized(
                    uid = user.uid,
                    email = rawEmail,
                    displayName = displayName,
                    role = UserRole.CHIEF_ADMIN
                )
            }

            val chiefAdminUid = accessSnap.getString("chiefAdminUid").orEmpty()
            val userSnap = authUserRef.get().await()
            if (!userSnap.exists()) {
                return AccessState.Unauthorized(
                    email = rawEmail,
                    displayName = displayName
                )
            }

            val authorizedUser = userSnap.toObject(
                AuthorizedUser::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return AccessState.Unauthorized(email = rawEmail, displayName = displayName)

            val resolvedRole = if (chiefAdminUid == user.uid || authorizedUser.resolvedRole() == UserRole.CHIEF_ADMIN) {
                UserRole.CHIEF_ADMIN
            } else {
                UserRole.STAFF
            }

            // Link UID / refresh displayName if needed
            if (authorizedUser.uid.isBlank() || (displayName.isNotBlank() && authorizedUser.displayName.isBlank())) {
                try {
                    authUserRef.update(
                        mapOf(
                            "uid" to user.uid,
                            "displayName" to (displayName.ifBlank { authorizedUser.displayName }),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.UPDATE, authUserRef.path)
                }
            }

            AccessState.Authorized(
                uid = user.uid,
                email = rawEmail,
                displayName = displayName.ifBlank { authorizedUser.displayName },
                role = resolvedRole
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "app_settings/access_control")
            AccessState.Error(friendlyBengaliError(e))
        }
    }

    fun observeAuthorizedUsers(): Flow<List<AuthorizedUser>> = flow {
        val user = requireSignedInUser()
        val uid = user.uid
        emitAll(
            db.collection("authorized_users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuthorizedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<AuthorizedUser> {
                            if (it.resolvedRole() == UserRole.CHIEF_ADMIN) 0 else 1
                        }.thenBy { it.email }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "authorized_users")
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    suspend fun addAuthorizedUser(
        emailInput: String,
        displayNameInput: String,
        isOnline: Boolean
    ): Result<WriteOutcome> {
        val cleanEmail = emailInput.trim().lowercase(Locale.ROOT)
        val cleanName = displayNameInput.trim().replace(Regex("\\s+"), " ").take(100)
        val emailRegex = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")
        if (!emailRegex.matches(cleanEmail) || cleanEmail.length > 128) {
            return Result.failure(IllegalArgumentException("সঠিক গুগল ইমেইল ঠিকানা লিখুন।"))
        }

        var path = "authorized_users/$cleanEmail"
        return try {
            val admin = requireSignedInUser()
            val docRef = db.collection("authorized_users").document(cleanEmail)
            path = docRef.path

            val existingSnap = withTimeoutOrNull(1800L) {
                docRef.get().await()
            }
            if (existingSnap?.exists() == true) {
                return Result.failure(IllegalArgumentException("এই ইমেইলটি ইতিমধ্যেই অনুমোদিত তালিকায় আছে।"))
            }

            val task = docRef.set(
                mapOf(
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "role" to UserRole.STAFF.name,
                    "uid" to "",
                    "addedByUid" to admin.uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (isOnline) {
                val synced = withTimeoutOrNull(2500L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = if (synced) "অনুমোদিত গুগল অ্যাকাউন্ট যুক্ত করা হয়েছে।"
                        else "অফলাইনে যুক্ত হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.CREATE, path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে যুক্ত হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }

    suspend fun removeAuthorizedUser(
        emailKey: String,
        emailFallback: String = "",
        isOnline: Boolean = true
    ): Result<WriteOutcome> {
        val targetDocId = emailKey.trim().ifBlank { emailFallback.trim().lowercase(Locale.ROOT) }
        if (targetDocId.isBlank()) {
            return Result.failure(IllegalArgumentException("ব্যবহারকারীর অ্যাকাউন্ট তথ্য পাওয়া যায়নি।"))
        }
        var path = "authorized_users/$targetDocId"
        return try {
            val admin = requireSignedInUser()
            val adminEmail = admin.email?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (targetDocId.lowercase(Locale.ROOT) == adminEmail) {
                return Result.failure(IllegalArgumentException("প্রধান প্রশাসক নিজের অ্যাকাউন্ট বাতিল করতে পারবেন না।"))
            }
            val docRef = db.collection("authorized_users").document(targetDocId)
            path = docRef.path
            val task = docRef.delete()
            if (isOnline) {
                val synced = withTimeoutOrNull(2500L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = if (synced) "ব্যবহারকারীর অনুমোদন বাতিল করা হয়েছে।"
                        else "অফলাইনে বাতিল করা হয়েছে — সংযোগ ফিরলে সিঙ্ক হবে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.DELETE, path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে বাতিল করা হয়েছে — সংযোগ ফিরলে সিঙ্ক হবে।"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }
}
