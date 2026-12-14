package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Immutable
@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val studentName: String = "",
    val studentClass: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val areaId: String = "",
    val areaName: String = "",
    val mobileNumber: String = "",
    val admissionChance: String = AdmissionChance.CONSIDERING.name,
    val createdByUid: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedChance(): AdmissionChance = AdmissionChance.fromRaw(admissionChance)
    fun resolvedClass(): String = studentClass.ifBlank { SchoolClasses.UNSPECIFIED }
}
