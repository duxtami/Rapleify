package com.duxtami.rapleify.ui.theme

import android.app.Activity
import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.duxtami.rapleify.data.model.AppFont
import com.duxtami.rapleify.data.model.AppTheme
import com.duxtami.rapleify.data.model.ThemeMode

@Immutable
data class SemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color
)

private val LightSemantic = SemanticColors(
    success = StatusGreenLight,
    successContainer = StatusGreenContainerLight,
    warning = StatusAmberLight,
    warningContainer = StatusAmberContainerLight,
    danger = StatusRedLight,
    dangerContainer = StatusRedContainerLight,
    info = InfoBlueLight,
    infoContainer = InfoBlueContainerLight
)

private val DarkSemantic = SemanticColors(
    success = StatusGreenDark,
    successContainer = StatusGreenContainerDark,
    warning = StatusAmberDark,
    warningContainer = StatusAmberContainerDark,
    danger = StatusRedDark,
    dangerContainer = StatusRedContainerDark,
    info = InfoBlueDark,
    infoContainer = InfoBlueContainerDark
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemantic }
internal val LocalAppTheme = staticCompositionLocalOf { AppTheme.IOS }

private val LightColors = lightColorScheme(
    primary = InkPrimaryLight,
    onPrimary = OnInkPrimaryLight,
    primaryContainer = InkContainerLight,
    onPrimaryContainer = OnInkContainerLight,
    secondary = MutedSecondaryLight,
    onSecondary = OnMutedSecondaryLight,
    secondaryContainer = InfoBlueContainerLight,
    onSecondaryContainer = InfoBlueLight,
    tertiary = InfoBlueLight,
    onTertiary = OnInkPrimaryLight,
    tertiaryContainer = InfoBlueContainerLight,
    onTertiaryContainer = InfoBlueLight,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceContainerHighLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = TransparentOutline,
    outlineVariant = TransparentOutline
)

private val DarkColors = darkColorScheme(
    primary = InkPrimaryDark,
    onPrimary = OnInkPrimaryDark,
    primaryContainer = InkContainerDark,
    onPrimaryContainer = OnInkContainerDark,
    secondary = MutedSecondaryDark,
    onSecondary = OnMutedSecondaryDark,
    secondaryContainer = InfoBlueContainerDark,
    onSecondaryContainer = InfoBlueDark,
    tertiary = InfoBlueDark,
    onTertiary = OnInkPrimaryDark,
    tertiaryContainer = InfoBlueContainerDark,
    onTertiaryContainer = InfoBlueDark,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainerHighDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = TransparentOutline,
    outlineVariant = TransparentOutline
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val MaterialShapes = Shapes()

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color(0xFF050505),
    surfaceContainerLow = Color(0xFF0C0C0C),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF191919),
    surfaceContainerHighest = Color(0xFF232323)
)

@Composable
fun RapleifyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appTheme: AppTheme = AppTheme.IOS,
    appFont: AppFont = appTheme.defaultFont,
    customTypeface: Typeface? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val amoled = themeMode == ThemeMode.AMOLED

    val context = LocalContext.current
    val colorScheme = remember(context, appTheme, darkTheme, amoled) {
        val base = when {
            appTheme == AppTheme.IOS -> if (darkTheme) DarkColors else LightColors
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> darkColorScheme()
            else -> lightColorScheme()
        }
        if (amoled) base.toAmoled() else base
    }
    val semantics = if (darkTheme) DarkSemantic else LightSemantic

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val typography = remember(appFont, customTypeface) {
        when (appFont) {
            AppFont.IOS -> lastWaveTypography()
            AppFont.GOOGLE_SANS -> rapleifyTypography(GoogleSansFlex)
            AppFont.INTER -> rapleifyTypography(Inter)
            AppFont.CUSTOM -> customTypeface?.let { rapleifyTypography(FontFamily(it)) } ?: lastWaveTypography()
        }
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semantics,
        LocalAppTheme provides appTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = if (appTheme == AppTheme.IOS) ExpressiveShapes else MaterialShapes,
            content = content
        )
    }
}
