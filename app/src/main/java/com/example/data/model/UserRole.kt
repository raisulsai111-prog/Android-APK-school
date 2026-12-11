package com.example.data.model

enum class UserRole(val labelBn: String) {
    CHIEF_ADMIN("প্রধান প্রশাসক"),
    STAFF("অনুমোদিত ব্যবহারকারী");

    companion object {
        fun fromRaw(raw: String?): UserRole {
            return entries.firstOrNull { it.name == raw } ?: STAFF
        }
    }
}
