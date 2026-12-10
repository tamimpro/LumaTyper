package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesLumaTyper() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LumaTyper", appName)
    }

    @Test
    fun systemClipboardPreservesBanglaUnicodeMultilineAndEmojis() {
        val app = ApplicationProvider.getApplicationContext<LumaTyperApplication>()
        val sample = "আমি বাংলা ভালোবাসি 🇧🇩✨\nকেমন আছো?\nপৃথিবী সুন্দর 👨‍👩‍👧‍👦"

        app.clipboardRepository.writeSystemClipboard(sample, "TestClip")
        val read = app.clipboardRepository.readSystemClipboardNow()

        assertEquals(sample, read.text)
        assertFalse(read.isSensitive)
    }
}
