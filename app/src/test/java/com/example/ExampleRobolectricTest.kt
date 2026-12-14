package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches school name in Bengali`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("রফিকরাজু ক্যাডেট স্কুল", appName)
    }

    @Test
    fun `hind siliguri font resources resolve`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(context.resources.getResourceName(R.font.hind_siliguri).contains("hind_siliguri"))
        assertTrue(context.resources.getResourceName(R.font.hind_siliguri_medium).contains("hind_siliguri_medium"))
        assertTrue(context.resources.getResourceName(R.font.hind_siliguri_semibold).contains("hind_siliguri_semibold"))
        assertTrue(context.resources.getResourceName(R.font.hind_siliguri_bold).contains("hind_siliguri_bold"))
        assertTrue(context.resources.getResourceName(R.font.hind_siliguri_family).contains("hind_siliguri_family"))
    }

    @Test
    fun `theme mode mapping supports system light and dark`() {
        assertEquals(com.example.util.AppThemeMode.SYSTEM, com.example.util.AppThemeMode.fromRaw(null))
        assertEquals(com.example.util.AppThemeMode.LIGHT, com.example.util.AppThemeMode.fromRaw("light"))
        assertEquals(com.example.util.AppThemeMode.DARK, com.example.util.AppThemeMode.fromRaw("DARK"))
    }
}
