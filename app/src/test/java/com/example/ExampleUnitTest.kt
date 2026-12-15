package com.example

import com.example.data.model.SchoolClasses
import com.example.data.model.Student
import com.example.util.AdmissionNotificationCoordinator
import com.example.util.BengaliFormatters
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `school classes run from play and nursery to class 10`() {
        assertEquals("প্লে", SchoolClasses.ALL.first())
        assertEquals("নার্সারি", SchoolClasses.ALL[1])
        assertEquals("দশম শ্রেণী", SchoolClasses.ALL.last())
        assertTrue(SchoolClasses.orderIndex("প্লে") < SchoolClasses.orderIndex("দশম শ্রেণী"))
    }

    @Test
    fun `bengali digits and mobile normalization work properly`() {
        assertEquals("১২৩৪", BengaliFormatters.toBengaliDigits(1234))
        assertEquals("01711223344", BengaliFormatters.normalizeMobile("+880১৭১১-২২৩৩৪৪"))
        assertTrue(BengaliFormatters.isValidMobile("01711223344"))
        assertTrue(BengaliFormatters.isValidMobile(""))
        assertTrue(BengaliFormatters.isValidMobile("   "))
        assertFalse(BengaliFormatters.isValidMobile("abc"))
        assertFalse(BengaliFormatters.isValidMobile("123"))
    }

    @Test
    fun `admission notification detection notifies new entries and deduplicates seen or old ones`() {
        val baseTime = 1_700_000_000_000L
        val students = listOf(
            Student(
                id = "s_other_new",
                studentName = "তানভীর আহমেদ",
                studentClass = "পঞ্চম শ্রেণী",
                createdByUid = "other_user",
                createdAt = Timestamp(Date(baseTime + 5_000L))
            ),
            Student(
                id = "s_self_new",
                studentName = "নিজের এন্ট্রি",
                studentClass = "ষষ্ঠ শ্রেণী",
                createdByUid = "me_uid",
                createdAt = Timestamp(Date(baseTime + 6_000L))
            ),
            Student(
                id = "s_already_seen",
                studentName = "আগেই দেখা",
                studentClass = "চতুর্থ শ্রেণী",
                createdByUid = "other_user",
                createdAt = Timestamp(Date(baseTime + 4_000L))
            ),
            Student(
                id = "s_old_record",
                studentName = "পুরোনো তথ্য",
                studentClass = "তৃতীয় শ্রেণী",
                createdByUid = "other_user",
                createdAt = Timestamp(Date(baseTime - 300_000L))
            )
        )

        val result = AdmissionNotificationCoordinator.detectNewAdmissions(
            students = students,
            currentUid = "me_uid",
            lastSeenCreatedAtMillis = baseTime,
            recentSeenIds = setOf("s_already_seen")
        )

        assertEquals(setOf("s_other_new", "s_self_new"), result.toNotify.map { it.id }.toSet())
        assertEquals(setOf("s_other_new", "s_self_new"), result.newlySeenIds.toSet())
        assertEquals(baseTime + 6_000L, result.updatedMaxCreatedAtMillis)
    }
}
