<<<<<<< HEAD
﻿package app.gmaaps.core.ui.compose
=======
package app.gmaaps.core.ui.compose
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.LineHeightStyle
import app.gmaaps.core.interfaces.configuration.Config
import app.gmaaps.core.interfaces.profile.ProfileUtil
import app.gmaaps.core.interfaces.utils.DateUtil
import app.gmaaps.core.interfaces.utils.DecimalFormatter
<<<<<<< HEAD
=======
import app.gmaaps.core.keys.BooleanKey
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
import app.gmaaps.core.keys.StringKey
import app.gmaaps.core.keys.interfaces.Preferences
import app.gmaaps.core.ui.UiMode
import app.gmaaps.core.ui.compose.navigation.DarkElementColors
import app.gmaaps.core.ui.compose.navigation.ElementColors
import app.gmaaps.core.ui.compose.navigation.LightElementColors
import app.gmaaps.core.ui.compose.navigation.LocalElementColors

const val TABLET_MIN_SW_DP = 600

val LocalAapsScale = compositionLocalOf { 1f }
val LocalPreferences = compositionLocalOf<Preferences> { error("No Preferences provided") }
val LocalDateUtil = compositionLocalOf<DateUtil> { error("No DateUtil provided") }
val LocalConfig = compositionLocalOf<Config> { error("No Config provided") }
val LocalDecimalFormatter = compositionLocalOf<DecimalFormatter> { error("No DecimalFormatter provided") }

val LocalAppIcon = compositionLocalOf<@Composable (Modifier) -> Unit> { {} }
val LocalMasterReachable = compositionLocalOf { true }
val LocalMasterControlAllowed = compositionLocalOf { true }

/** Whether the user may make changes that need the master *right now*. On a master always `true` (no gating). On a client, `true` only while [LocalMasterReachable] is `true`. */
@Composable @ReadOnlyComposable
fun masterEditingEnabled(): Boolean =
    LocalInspectionMode.current || !(LocalConfig.current.AAPSCLIENT && !LocalMasterReachable.current)

val LocalProfileUtil = compositionLocalOf<ProfileUtil> { error("No ProfileUtil provided") }

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState> {
    error("No SnackbarHostState provided — wrap caller in a Scaffold that provides LocalSnackbarHostState, or pass the state as a parameter")
}

object AapsTheme {

    val profileHelperColors: ProfileHelperColors
        @Composable @ReadOnlyComposable get() = LocalProfileHelperColors.current

    val elementColors: ElementColors
        @Composable @ReadOnlyComposable get() = LocalElementColors.current

    val generalColors: GeneralColors
        @Composable @ReadOnlyComposable get() = LocalGeneralColors.current

    val snackbarColors: SnackbarColors
        @Composable @ReadOnlyComposable get() = LocalSnackbarColors.current

    val typography: AapsTypography
        @Composable @ReadOnlyComposable get() = LocalAapsTypography.current

    val spacing: AapsSpacing get() = AapsSpacing
}

@Composable
fun AapsTheme(
    content: @Composable () -> Unit
) {
    val preferences = LocalPreferences.current
    val darkModeValue by preferences.observe(StringKey.GeneralDarkMode).collectAsState()
    val uiMode = UiMode.fromString(darkModeValue)

    // OLED mode: use true black (#000000) background for OLED displays
    val oledMode by preferences.observe(BooleanKey.GeneralOLED).collectAsState(false)
    
    val isDark = when (uiMode) {
        UiMode.LIGHT  -> false
        UiMode.DARK   -> true
        UiMode.SYSTEM -> isSystemInDarkTheme()
    }

    val lightColors = lightColorScheme()

    // Create OLED-specific dark scheme with black surface (#000000) if enabled and in dark mode
    val darkColors = if (oledMode && isDark) {
        darkColorScheme(
            primary = Color(0xFFBB86FC), onPrimary = Color(0xFF000000),
            primaryContainer = Color.Black, onPrimaryContainer = Color(0xFFBB86FC),
            secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF000000),
            secondaryContainer = Color.Black, onSecondaryContainer = Color(0xFFE8DEF8),
            tertiary = Color(0xFFE0B9CE), onTertiary = Color(0xFF000000),
            tertiaryContainer = Color.Black, onTertiaryContainer = Color(0xFFFFD9EC),
            background = Color.Black, surface = Color.Black, onSurface = Color(0xFFE6E1E5),
            surfaceVariant = Color.Black, onSurfaceVariant = Color(0xFFCAC4D0),
            outline = Color(0xFF938F99), outlineVariant = Color.Black,
            inverseSurface = Color(0xFFE6E1E5), inversePrimary = Color(0xFF6750A4),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
        )
    } else {
        darkColorScheme(secondaryContainer = Color(0xFF635F6A))
    }

    SystemBarAppearance(isDark)

    val scheme = if (isDark) darkColors else lightColors
    val profileViewerColors = if (isDark) DarkProfileHelperColors else LightProfileHelperColors
    val treatmentIconColors = if (isDark) DarkElementColors else LightElementColors
    val generalColors = if (isDark) DarkGeneralColors else LightGeneralColors
    val snackbarColors = if (isDark) DarkSnackbarColors else LightSnackbarColors

    // Scale typography up on tablets. Orientation-independent (smallest-width signal).
    val isTablet = smallestScreenWidthDp() >= TABLET_MIN_SW_DP
    val typographyScale = if (isTablet) 1.5f else 1f
    val scaledMaterialTypography = remember(typographyScale) { Typography().withoutFontPadding().scaled(typographyScale) }

    CompositionLocalProvider(
        LocalProfileHelperColors provides profileViewerColors,
        LocalElementColors provides treatmentIconColors,
        LocalGeneralColors provides generalColors,
        LocalSnackbarColors provides snackbarColors,
        LocalAapsScale provides typographyScale,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = scaledMaterialTypography,
        ) {
            CompositionLocalProvider(
                LocalAapsTypography provides aapsTypography(typographyScale),
                LocalTextStyle provides LocalTextStyle.current.copy(
                    platformStyle = noFontPaddingPlatformStyle(),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.None
                    )
                ),
                content = content
            )
        }
    }
}

<<<<<<< HEAD
=======

>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
