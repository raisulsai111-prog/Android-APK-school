package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.AdmissionChance
import com.example.data.model.Area
import com.example.data.model.SchoolClasses
import com.example.data.model.Student
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupAreaItem(
    val id: String,
    val name: String
)

data class BackupStudentItem(
    val id: String,
    val studentName: String,
    val studentClass: String,
    val fatherName: String,
    val motherName: String,
    val areaId: String,
    val areaName: String,
    val mobileNumber: String,
    val admissionChance: AdmissionChance
)

data class BackupPayload(
    val areas: List<BackupAreaItem>,
    val students: List<BackupStudentItem>
)

object BackupManager {

    fun suggestedBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "রফিকরাজু_ভর্তি_ব্যাকআপ_$stamp.json"
    }

    fun buildBackupJson(areas: List<Area>, students: List<Student>): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("school", "রফিকরাজু ক্যাডেট স্কুল")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val areaArray = JSONArray()
        for (area in areas) {
            val obj = JSONObject()
            obj.put("id", area.id)
            obj.put("name", area.name)
            areaArray.put(obj)
        }
        root.put("areas", areaArray)

        val studentArray = JSONArray()
        for (student in students) {
            val obj = JSONObject()
            obj.put("id", student.id)
            obj.put("studentName", student.studentName)
            obj.put("studentClass", student.resolvedClass())
            obj.put("fatherName", student.fatherName)
            obj.put("motherName", student.motherName)
            obj.put("areaId", student.areaId)
            obj.put("areaName", student.areaName)
            obj.put("mobileNumber", student.mobileNumber)
            obj.put("admissionChance", student.resolvedChance().name)
            studentArray.put(obj)
        }
        root.put("students", studentArray)

        return root.toString(2)
    }

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        areas: List<Area>,
        students: List<Student>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = buildBackupJson(areas, students)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@withContext Result.failure(IllegalStateException("ব্যাকআপ ফাইল সংরক্ষণ করা যায়নি"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<BackupPayload> = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: return@withContext Result.failure(IllegalStateException("ব্যাকআপ ফাইল পড়া যায়নি"))

            if (raw.length > 5_000_000) {
                return@withContext Result.failure(IllegalArgumentException("ব্যাকআপ ফাইলটি অতিরিক্ত বড়"))
            }

            val root = JSONObject(raw)
            val areaList = mutableListOf<BackupAreaItem>()
            val areaArr = root.optJSONArray("areas") ?: JSONArray()
            for (i in 0 until areaArr.length()) {
                val item = areaArr.optJSONObject(i) ?: continue
                val name = BengaliFormatters.cleanInput(item.optString("name")).take(80)
                if (name.isNotBlank()) {
                    val id = sanitizeDocId(item.optString("id"))
                    areaList.add(BackupAreaItem(id = id, name = name))
                }
            }

            val studentList = mutableListOf<BackupStudentItem>()
            val studentArr = root.optJSONArray("students") ?: JSONArray()
            for (i in 0 until studentArr.length()) {
                val item = studentArr.optJSONObject(i) ?: continue
                val studentName = BengaliFormatters.cleanInput(item.optString("studentName")).take(100)
                val studentClass = BengaliFormatters.cleanInput(item.optString("studentClass"))
                    .take(40)
                    .ifBlank { SchoolClasses.UNSPECIFIED }
                val fatherName = BengaliFormatters.cleanInput(item.optString("fatherName")).take(100)
                val motherName = BengaliFormatters.cleanInput(item.optString("motherName")).take(100)
                val areaName = BengaliFormatters.cleanInput(item.optString("areaName")).take(80)
                val mobileRaw = BengaliFormatters.normalizeMobile(item.optString("mobileNumber")).take(20)
                val chance = AdmissionChance.fromRaw(item.optString("admissionChance"))

                if (studentName.isNotBlank() &&
                    fatherName.isNotBlank() &&
                    motherName.isNotBlank() &&
                    areaName.isNotBlank() &&
                    (mobileRaw.isEmpty() || BengaliFormatters.isValidMobile(mobileRaw))
                ) {
                    studentList.add(
                        BackupStudentItem(
                            id = sanitizeDocId(item.optString("id")),
                            studentName = studentName,
                            studentClass = studentClass,
                            fatherName = fatherName,
                            motherName = motherName,
                            areaId = sanitizeDocId(item.optString("areaId")),
                            areaName = areaName,
                            mobileNumber = mobileRaw,
                            admissionChance = chance
                        )
                    )
                }
            }

            if (areaList.isEmpty() && studentList.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("ব্যাকআপ ফাইলে কোনো বৈধ তথ্য পাওয়া যায়নি"))
            }

            Result.success(BackupPayload(areas = areaList, students = studentList))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        return cleaned.take(128)
    }
}
