package com.duxtami.rapleify

import com.duxtami.rapleify.data.CustomFontStore
import com.duxtami.rapleify.data.FontTooLargeException
import com.duxtami.rapleify.data.model.AppFont
import com.duxtami.rapleify.data.model.IconStyle
import com.duxtami.rapleify.data.model.RapleifyPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.io.InputStream

class AppearanceTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun savedStylesRoundTripAndOldInstallsKeepDefaults() {
        for (style in IconStyle.entries) assertEquals(style, IconStyle.fromKey(style.key))
        for (font in AppFont.entries) assertEquals(font, AppFont.fromKey(font.key))
        val defaults = RapleifyPreferences()
        for (key in listOf(null, "unknown")) {
            assertEquals(defaults.iconStyle, IconStyle.fromKey(key))
            assertEquals(defaults.appFont, AppFont.fromKey(key))
        }
        assertEquals(AppFont.GOOGLE_SANS, AppFont.CUSTOM.availableOrDefault(false))
        assertEquals(AppFont.CUSTOM, AppFont.CUSTOM.availableOrDefault(true))
        assertEquals(AppFont.INTER, AppFont.INTER.availableOrDefault(false))
    }

    // Substitute a deterministic decoder for Android's Typeface.Builder in local JVM tests.
    private fun store() = CustomFontStore(folder.root) { file ->
        file.readBytes().drop(4).toByteArray().decodeToString().takeIf { it.isNotEmpty() }
    }

    @Test
    fun loadReplaceAndRemoveSurviveReopening() {
        assertNull(store().load())
        val ttf = byteArrayOf(0, 1, 0, 0) + "First".toByteArray()
        assertEquals("First", store().replace(ttf.inputStream()))
        assertEquals("First", store().load())
        assertEquals("Second", store().replace("OTTOSecond".byteInputStream()))
        assertEquals("Second", store().load())
        store().remove()
        assertNull(store().load())
        assertEquals(0, folder.root.listFiles()!!.size)
    }

    @Test
    fun invalidOrInterruptedImportsKeepThePreviousFile() {
        store().replace("OTTOValid".byteInputStream())
        assertThrows(IllegalArgumentException::class.java) { store().replace("invalid".byteInputStream()) }
        assertThrows(IllegalArgumentException::class.java) { store().replace("OTTO".byteInputStream()) }
        assertThrows(IOException::class.java) { store().replace("".byteInputStream()) }
        val oversize = object : InputStream() {
            override fun read() = 0
            override fun read(b: ByteArray, off: Int, len: Int) = len
        }
        assertThrows(FontTooLargeException::class.java) { store().replace(oversize) }
        assertEquals("Valid", store().load())
        assertEquals(1, folder.root.listFiles()!!.size)
    }
}
