package com.duxtami.rapleify

import androidx.compose.ui.text.font.FontWeight
import com.duxtami.rapleify.data.CustomFontStore
import com.duxtami.rapleify.data.FontTooLargeException
import com.duxtami.rapleify.data.model.AppFont
import com.duxtami.rapleify.data.model.IconStyle
import com.duxtami.rapleify.data.model.RapleifyPreferences
import com.duxtami.rapleify.ui.theme.AppSymbol
import com.duxtami.rapleify.ui.theme.forTab
import com.duxtami.rapleify.ui.theme.Inter
import com.duxtami.rapleify.ui.theme.lastWaveTypography
import com.duxtami.rapleify.ui.theme.rapleifyTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun savedStylesRoundTripAndMissingKeysUseIosStyles() {
        for (style in IconStyle.entries) assertEquals(style, IconStyle.fromKey(style.key))
        for (font in AppFont.entries) assertEquals(font, AppFont.fromKey(font.key))
        val defaults = RapleifyPreferences()
        assertEquals(IconStyle.CUPERTINO, defaults.iconStyle)
        assertEquals("cupertino", IconStyle.CUPERTINO.key)
        assertEquals(AppFont.IOS, defaults.appFont)
        assertEquals(IconStyle.MATERIAL, IconStyle.fromKey("material"))
        assertEquals(AppFont.INTER, AppFont.fromKey("inter"))
        assertEquals(AppFont.GOOGLE_SANS, AppFont.fromKey("google_sans"))
        for (key in listOf(null, "unknown")) {
            assertEquals(defaults.iconStyle, IconStyle.fromKey(key))
            assertEquals(defaults.appFont, AppFont.fromKey(key))
        }
        assertEquals(defaults.appFont, AppFont.CUSTOM.availableOrDefault(false))
        assertEquals(AppFont.CUSTOM, AppFont.CUSTOM.availableOrDefault(true))
        assertEquals(AppFont.INTER, AppFont.INTER.availableOrDefault(false))
    }

    @Test
    fun iosTypographyKeepsTextMetricsAndPlainListRows() {
        val original = rapleifyTypography(Inter)
        val ios = lastWaveTypography()
        assertEquals(original.headlineLarge.fontSize, ios.headlineLarge.fontSize)
        assertEquals(original.headlineLarge.lineHeight, ios.headlineLarge.lineHeight)
        assertEquals(FontWeight(760), ios.headlineLarge.fontWeight)
        assertEquals(FontWeight(720), ios.headlineMedium.fontWeight)
        assertEquals(FontWeight(700), ios.titleLarge.fontWeight)
        assertNotEquals(Inter, ios.headlineLarge.fontFamily)
        assertNotEquals(Inter, ios.labelSmall.fontFamily)
        assertEquals(Inter, ios.titleMedium.fontFamily)
        assertEquals(Inter, ios.bodyMedium.fontFamily)
    }

    @Test
    fun everySymbolHasItsOwnCupertinoDrawable() {
        val drawables = AppSymbol.entries.map { it.cupertino }
        assertEquals(drawables.size, drawables.distinct().size)
        for (id in drawables) assertNotEquals(0, id)
    }

    @Test
    fun onlyCupertinoTabsKeepFilledShapesWhenInactive() {
        for ((outline, filled) in listOf(
            AppSymbol.HomeOutline to AppSymbol.Home,
            AppSymbol.TuneOutline to AppSymbol.Tune,
            AppSymbol.SecurityOutline to AppSymbol.Security
        )) {
            assertEquals(filled, outline.forTab(IconStyle.CUPERTINO))
            assertEquals(filled, filled.forTab(IconStyle.CUPERTINO))
            assertEquals(outline, outline.forTab(IconStyle.MATERIAL))
            assertEquals(filled, filled.forTab(IconStyle.MATERIAL))
        }
    }

    @Test
    fun cupertinoHasSeparateFilledAndOutlineDrawables() {
        assertEquals(R.drawable.ic_cupertino_home, AppSymbol.Home.cupertino)
        assertEquals(R.drawable.ic_cupertino_home_outline, AppSymbol.HomeOutline.cupertino)
        assertEquals(R.drawable.ic_cupertino_tune, AppSymbol.Tune.cupertino)
        assertEquals(R.drawable.ic_cupertino_tune_outline, AppSymbol.TuneOutline.cupertino)
        assertEquals(R.drawable.ic_cupertino_shield, AppSymbol.Security.cupertino)
        assertEquals(R.drawable.ic_cupertino_shield_outline, AppSymbol.SecurityOutline.cupertino)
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
