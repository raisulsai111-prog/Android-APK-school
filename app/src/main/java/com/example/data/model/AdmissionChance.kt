package com.example.data.model

enum class AdmissionChance(val labelBn: String) {
    CONFIRMED("নিশ্চিত"),
    CONSIDERING("ভেবে দেখবে"),
    NOT_SURE("নিশ্চিত না");

    companion object {
        fun fromRaw(raw: String?): AdmissionChance {
            if (raw.isNullOrBlank()) return NOT_SURE
            return entries.firstOrNull { it.name == raw || it.labelBn == raw } ?: NOT_SURE
        }
    }
}
