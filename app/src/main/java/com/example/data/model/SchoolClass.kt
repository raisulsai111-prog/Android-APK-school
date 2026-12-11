package com.example.data.model

object SchoolClasses {
    const val UNSPECIFIED = "অনির্ধারিত"

    val ALL: List<String> = listOf(
        "প্লে",
        "নার্সারি",
        "কেজি",
        "প্রথম শ্রেণী",
        "দ্বিতীয় শ্রেণী",
        "তৃতীয় শ্রেণী",
        "চতুর্থ শ্রেণী",
        "পঞ্চম শ্রেণী",
        "ষষ্ঠ শ্রেণী",
        "সপ্তম শ্রেণী",
        "অষ্টম শ্রেণী",
        "নবম শ্রেণী",
        "দশম শ্রেণী"
    )

    fun orderIndex(className: String): Int {
        val clean = className.trim()
        val idx = ALL.indexOf(clean)
        return if (idx >= 0) idx else Int.MAX_VALUE
    }
}
