package com.example

import com.example.data.model.SchoolClasses
import com.example.util.BengaliFormatters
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
}
