package com.example.data.repository

import com.example.data.model.AdmissionChance
import com.example.data.model.Area
import com.example.data.model.Student
import com.example.util.BackupPayload
import com.example.util.BengaliFormatters
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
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

data class WriteOutcome(
    val syncedImmediately: Boolean,
    val messageBn: String
)

data class RestoreSummary(
    val addedAreas: Int,
    val addedStudents: Int,
    val skippedDuplicates: Int,
    val syncedImmediately: Boolean
)

class AdmissionsRepository(
    private val dbProvider: () -> FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        db: FirebaseFirestore,
        auth: FirebaseAuth = Firebase.auth
    ) : this(dbProvider = { db }, auth = auth)

    private val db: FirebaseFirestore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { dbProvider() }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("অনুমোদিত গুগল অ্যাকাউন্টে লগইন থাকা আবশ্যক।")
    }

    fun observeAreas(): Flow<List<Area>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("areas")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Area::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "areas")
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    fun observeStudents(): Flow<List<Student>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("students")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Student::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "students")
                    }
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    suspend fun addArea(
        rawName: String,
        existingAreas: List<Area>,
        isOnline: Boolean
    ): Result<WriteOutcome> {
        val cleanName = BengaliFormatters.cleanInput(rawName)
        if (cleanName.isBlank() || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("১ থেকে ৮০ অক্ষরের মধ্যে এলাকার নাম লিখুন।"))
        }
        val normalized = BengaliFormatters.normalizeText(cleanName)
        if (existingAreas.any { it.normalizedName == normalized || BengaliFormatters.normalizeText(it.name) == normalized }) {
            return Result.failure(IllegalArgumentException("‘$cleanName’ এলাকাটি ইতিমধ্যেই তালিকায় রয়েছে।"))
        }

        var path = "areas"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("areas").document()
            path = docRef.path

            val payload = mapOf(
                "name" to cleanName,
                "normalizedName" to normalized,
                "createdByUid" to uid,
                "updatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val task = docRef.set(payload)
            if (isOnline) {
                val synced = withTimeoutOrNull(900L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = if (synced) "নতুন এলাকা সংরক্ষিত হয়েছে।"
                        else "অফলাইনে সংরক্ষিত হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.CREATE, path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে সংরক্ষিত হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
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

    suspend fun updateArea(
        areaId: String,
        rawName: String,
        existingAreas: List<Area>,
        isOnline: Boolean
    ): Result<WriteOutcome> {
        val cleanName = BengaliFormatters.cleanInput(rawName)
        if (areaId.isBlank() || cleanName.isBlank() || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("সঠিক এলাকার নাম লিখুন।"))
        }
        val normalized = BengaliFormatters.normalizeText(cleanName)
        if (existingAreas.any { it.id != areaId && (it.normalizedName == normalized || BengaliFormatters.normalizeText(it.name) == normalized) }) {
            return Result.failure(IllegalArgumentException("‘$cleanName’ নামে আরেকটি এলাকা ইতিমধ্যেই রয়েছে।"))
        }

        val docRef = db.collection("areas").document(areaId)
        return try {
            val uid = requireUserId()
            val task = docRef.update(
                mapOf(
                    "name" to cleanName,
                    "normalizedName" to normalized,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (isOnline) {
                val synced = withTimeoutOrNull(900L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = if (synced) "এলাকার নাম হালনাগাদ হয়েছে।"
                        else "অফলাইনে হালনাগাদ হয়েছে — সংযোগ ফিরলে সিঙ্ক হবে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.UPDATE, docRef.path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে হালনাগাদ হয়েছে — সংযোগ ফিরলে সিঙ্ক হবে।"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }

    suspend fun deleteArea(areaId: String, isOnline: Boolean): Result<WriteOutcome> {
        if (areaId.isBlank()) {
            return Result.failure(IllegalArgumentException("এলাকার তথ্য পাওয়া যায়নি।"))
        }
        val docRef = db.collection("areas").document(areaId)
        return try {
            requireUserId()
            // Deleting an area does NOT touch existing student records so historical data remains intact
            val task = docRef.delete()
            if (isOnline) {
                val synced = withTimeoutOrNull(900L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = "এলাকা মুছে ফেলা হয়েছে। পুরোনো শিক্ষার্থীর তথ্য অক্ষত রয়েছে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.DELETE, docRef.path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে মুছে ফেলা হয়েছে — সংযোগ ফিরলে সিঙ্ক হবে।"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }

    suspend fun addStudent(
        studentNameInput: String,
        studentClassInput: String,
        fatherNameInput: String,
        motherNameInput: String,
        areaId: String,
        areaNameInput: String,
        mobileInput: String,
        chance: AdmissionChance,
        existingStudents: List<Student>,
        isOnline: Boolean
    ): Result<WriteOutcome> {
        val studentName = BengaliFormatters.cleanInput(studentNameInput)
        val studentClass = BengaliFormatters.cleanInput(studentClassInput)
        val fatherName = BengaliFormatters.cleanInput(fatherNameInput)
        val motherName = BengaliFormatters.cleanInput(motherNameInput)
        val areaName = BengaliFormatters.cleanInput(areaNameInput)
        val normalizedMobile = BengaliFormatters.normalizeMobile(mobileInput)

        val validationError = validateStudentFields(
            studentName, studentClass, fatherName, motherName, areaName, mobileInput, normalizedMobile
        )
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        // Same mobile number may belong to multiple students (e.g., siblings);
        // only guard against accidentally adding the exact same student record twice.
        val isDuplicate = existingStudents.any { existing ->
            BengaliFormatters.normalizeText(existing.studentName) == BengaliFormatters.normalizeText(studentName) &&
                BengaliFormatters.normalizeText(existing.fatherName) == BengaliFormatters.normalizeText(fatherName) &&
                BengaliFormatters.normalizeText(existing.motherName) == BengaliFormatters.normalizeText(motherName) &&
                BengaliFormatters.normalizeText(existing.resolvedClass()) == BengaliFormatters.normalizeText(studentClass)
        }
        if (isDuplicate) {
            return Result.failure(
                IllegalArgumentException("এই শিক্ষার্থীর তথ্য ইতিমধ্যেই তালিকায় সংরক্ষিত আছে।")
            )
        }

        var path = "students"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("students").document()
            path = docRef.path
            val payload = mapOf(
                "studentName" to studentName,
                "studentClass" to studentClass,
                "fatherName" to fatherName,
                "motherName" to motherName,
                "areaId" to areaId.take(128),
                "areaName" to areaName,
                "mobileNumber" to normalizedMobile,
                "admissionChance" to chance.name,
                "createdByUid" to uid,
                "updatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val task = docRef.set(payload)
            if (isOnline) {
                val synced = withTimeoutOrNull(900L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = if (synced) "শিক্ষার্থীর তথ্য ক্লাউডে সংরক্ষিত হয়েছে।"
                        else "অফলাইনে সংরক্ষিত হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.CREATE, path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে সংরক্ষিত হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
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

    suspend fun updateStudent(
        studentId: String,
        studentNameInput: String,
        studentClassInput: String,
        fatherNameInput: String,
        motherNameInput: String,
        areaId: String,
        areaNameInput: String,
        mobileInput: String,
        chance: AdmissionChance,
        existingStudents: List<Student>,
        isOnline: Boolean
    ): Result<WriteOutcome> {
        if (studentId.isBlank()) {
            return Result.failure(IllegalArgumentException("শিক্ষার্থীর আইডি পাওয়া যায়নি।"))
        }
        val studentName = BengaliFormatters.cleanInput(studentNameInput)
        val studentClass = BengaliFormatters.cleanInput(studentClassInput)
        val fatherName = BengaliFormatters.cleanInput(fatherNameInput)
        val motherName = BengaliFormatters.cleanInput(motherNameInput)
        val areaName = BengaliFormatters.cleanInput(areaNameInput)
        val normalizedMobile = BengaliFormatters.normalizeMobile(mobileInput)

        val validationError = validateStudentFields(
            studentName, studentClass, fatherName, motherName, areaName, mobileInput, normalizedMobile
        )
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val docRef = db.collection("students").document(studentId)
        return try {
            val uid = requireUserId()
            // Partial update preserving immutable createdAt & createdByUid
            val task = docRef.update(
                mapOf(
                    "studentName" to studentName,
                    "studentClass" to studentClass,
                    "fatherName" to fatherName,
                    "motherName" to motherName,
                    "areaId" to areaId.take(128),
                    "areaName" to areaName,
                    "mobileNumber" to normalizedMobile,
                    "admissionChance" to chance.name,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (isOnline) {
                val synced = withTimeoutOrNull(900L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = if (synced) "শিক্ষার্থীর তথ্য হালনাগাদ হয়েছে।"
                        else "অফলাইনে হালনাগাদ হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.UPDATE, docRef.path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে হালনাগাদ হয়েছে — সংযোগ ফিরলে ক্লাউডে সিঙ্ক হবে।"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }

    suspend fun deleteStudent(studentId: String, isOnline: Boolean): Result<WriteOutcome> {
        if (studentId.isBlank()) {
            return Result.failure(IllegalArgumentException("শিক্ষার্থীর তথ্য পাওয়া যায়নি।"))
        }
        val docRef = db.collection("students").document(studentId)
        return try {
            requireUserId()
            val task = docRef.delete()
            if (isOnline) {
                val synced = withTimeoutOrNull(900L) {
                    task.await()
                    true
                } ?: false
                Result.success(
                    WriteOutcome(
                        syncedImmediately = synced,
                        messageBn = "শিক্ষার্থীর তথ্য মুছে ফেলা হয়েছে।"
                    )
                )
            } else {
                task.addOnFailureListener { handleFirestoreError(it, OperationType.DELETE, docRef.path) }
                Result.success(
                    WriteOutcome(
                        syncedImmediately = false,
                        messageBn = "অফলাইনে মুছে ফেলা হয়েছে — সংযোগ ফিরলে সিঙ্ক হবে।"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }

    suspend fun restoreBackup(
        payload: BackupPayload,
        existingAreas: List<Area>,
        existingStudents: List<Student>,
        isOnline: Boolean
    ): Result<RestoreSummary> {
        return try {
            val uid = requireUserId()
            val seenAreaNames = existingAreas
                .map { BengaliFormatters.normalizeText(it.name) }
                .toMutableSet()
            val seenAreaIds = existingAreas.map { it.id }.toMutableSet()

            val seenStudentKeys = existingStudents
                .map {
                    listOf(
                        BengaliFormatters.normalizeText(it.studentName),
                        BengaliFormatters.normalizeText(it.fatherName),
                        BengaliFormatters.normalizeText(it.motherName),
                        BengaliFormatters.normalizeText(it.resolvedClass())
                    ).joinToString("|")
                }
                .toMutableSet()
            val seenStudentIds = existingStudents.map { it.id }.toMutableSet()

            val pendingWrites = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            var addedAreas = 0
            var addedStudents = 0
            var skippedDuplicates = 0

            for (area in payload.areas) {
                val norm = BengaliFormatters.normalizeText(area.name)
                if (norm in seenAreaNames || (area.id.isNotBlank() && area.id in seenAreaIds)) {
                    skippedDuplicates++
                    continue
                }
                seenAreaNames.add(norm)
                val docRef = if (area.id.isNotBlank()) {
                    db.collection("areas").document(area.id)
                } else {
                    db.collection("areas").document()
                }
                seenAreaIds.add(docRef.id)
                pendingWrites.add(
                    docRef to mapOf(
                        "name" to area.name.take(80),
                        "normalizedName" to norm.take(80),
                        "createdByUid" to uid,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                addedAreas++
            }

            for (student in payload.students) {
                val normMobile = BengaliFormatters.normalizeMobile(student.mobileNumber)
                val studentKey = listOf(
                    BengaliFormatters.normalizeText(student.studentName),
                    BengaliFormatters.normalizeText(student.fatherName),
                    BengaliFormatters.normalizeText(student.motherName),
                    BengaliFormatters.normalizeText(student.studentClass)
                ).joinToString("|")
                if (studentKey in seenStudentKeys ||
                    (student.id.isNotBlank() && student.id in seenStudentIds)
                ) {
                    skippedDuplicates++
                    continue
                }
                seenStudentKeys.add(studentKey)
                val docRef = if (student.id.isNotBlank()) {
                    db.collection("students").document(student.id)
                } else {
                    db.collection("students").document()
                }
                seenStudentIds.add(docRef.id)
                pendingWrites.add(
                    docRef to mapOf(
                        "studentName" to student.studentName.take(100),
                        "studentClass" to student.studentClass.take(40).ifBlank { "অনির্ধারিত" },
                        "fatherName" to student.fatherName.take(100),
                        "motherName" to student.motherName.take(100),
                        "areaId" to student.areaId.take(128),
                        "areaName" to student.areaName.take(80),
                        "mobileNumber" to normMobile.take(20),
                        "admissionChance" to student.admissionChance.name,
                        "createdByUid" to uid,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                addedStudents++
            }

            // Commit in chunks of 400 (Firestore batch limit is 500)
            var allSynced = isOnline
            for (chunk in pendingWrites.chunked(400)) {
                val batch = db.batch()
                for ((ref, map) in chunk) {
                    batch.set(ref, map)
                }
                val task = batch.commit()
                if (isOnline) {
                    val synced = withTimeoutOrNull(6000L) {
                        task.await()
                        true
                    } ?: false
                    if (!synced) allSynced = false
                } else {
                    allSynced = false
                    task.addOnFailureListener { handleFirestoreError(it, OperationType.WRITE, "backup_restore") }
                }
            }

            Result.success(
                RestoreSummary(
                    addedAreas = addedAreas,
                    addedStudents = addedStudents,
                    skippedDuplicates = skippedDuplicates,
                    syncedImmediately = allSynced
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "backup_restore")
            Result.failure(Exception(friendlyBengaliError(e), e))
        }
    }

    private fun validateStudentFields(
        studentName: String,
        studentClass: String,
        fatherName: String,
        motherName: String,
        areaName: String,
        rawMobileInput: String,
        normalizedMobile: String
    ): String? {
        if (studentName.isBlank() || studentName.length > 100) {
            return "শিক্ষার্থীর সঠিক নাম লিখুন।"
        }
        if (studentClass.isBlank() || studentClass.length > 40) {
            return "শিক্ষার্থীর শ্রেণি নির্বাচন করুন।"
        }
        if (fatherName.isBlank() || fatherName.length > 100) {
            return "পিতার সঠিক নাম লিখুন।"
        }
        if (motherName.isBlank() || motherName.length > 100) {
            return "মাতার সঠিক নাম লিখুন।"
        }
        if (areaName.isBlank() || areaName.length > 80) {
            return "এলাকার নাম নির্বাচন করুন।"
        }
        if (rawMobileInput.isNotBlank() && !BengaliFormatters.isValidMobile(rawMobileInput)) {
            return "সঠিক মোবাইল নম্বর লিখুন (৬-১৫ অঙ্ক) অথবা খালি রাখুন।"
        }
        if (normalizedMobile.isNotEmpty() && !BengaliFormatters.isValidMobile(normalizedMobile)) {
            return "সঠিক মোবাইল নম্বর লিখুন (৬-১৫ অঙ্ক) অথবা খালি রাখুন।"
        }
        return null
    }
}
