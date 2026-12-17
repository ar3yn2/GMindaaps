package app.gmaaps.core.ui.compose

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.runtime.remember
import app.gmaaps.core.interfaces.configuration.Config
import app.gmaaps.core.interfaces.profile.ProfileUtil
import app.gmaaps.core.interfaces.utils.DateUtil
import app.gmaaps.core.interfaces.utils.DecimalFormatter
import app.gmaaps.core.keys.BooleanKey
import app.gmaaps.core.keys.StringKey
import app.gmaaps.core.keys.interfaces.Preferences
import app.gmaaps.core.ui.UiMode
import app.gmaaps.core.ui.compose.navigation.DarkElementColors
import app.gmaaps.core.ui.compose.navigation.ElementColors
import app.gmaaps.core.ui.compose.navigation.LightElementColors
import app.gmaaps.core.ui.compose.navigation.LocalElementColors

const val TABLET_MIN_SW_DP = 600

val LocalAapsScale     = compositionLocalOf { 1f }
val LocalPreferences     = compositionLocalOf<Preferences> { error("No Preferences provided") }
val LocalDateUtil        = compositionLocalOf<DateUtil> { error("No DateUtil provided") }
val LocalConfig          = compositionLocalOf<Config> { error("No Config provided") }
val LocalDecimalFormatter = compositionLocalOf<DecimalFormatter> { error("No DecimalFormatter provided") }
val LocalAppIcon         = compositionLocalOf<@Composable (Modifier) -> Unit> { {} }
val LocalMasterReachable = compositionLocalOf { true }
val LocalMasterControlAllowed = compositionLocalOf { true }

/** Whether the user may make changes that need the master *right now*. */
@Composable @ReadOnlyComposable
fun masterEditingEnabled(): Boolean =
    LocalInspectionMode.current || !(LocalConfig.current.AAPSCLIENT && !LocalMasterReachable.current)

val LocalProfileUtil       = compositionLocalOf<ProfileUtil> { error("No ProfileUtil provided") }
val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState> {
    error("No SnackbarHostState provided - wrap caller in a Scaffold that provides LocalSnackbarHostState, or pass the state as a parameter")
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
    content: @Composable () -> Unit,
) {
    val preferences           = LocalPreferences.current
    val darkModeValue         by preferences.observe(StringKey.GeneralDarkMode).collectAsState()
    val uiMode                = UiMode.fromString(darkModeValue)

    // OLED mode: use true black (#000000) background for OLED displays
    val oledMode              by preferences.observe(BooleanKey.GeneralOLED).collectAsState(false)
    val dynamicColorsEnabled  by preferences.observe(BooleanKey.GeneralDynamicColors).collectAsState(true)

    val isDark = when (uiMode) {
        UiMode.LIGHT  -> false
        UiMode.DARK   -> true
        UiMode.SYSTEM -> isSystemInDarkTheme()
    }

    // Dynamic Colors (Material You) on Android 12+ first. Falls back to hardcoded schemes that respect oledMode.
    val dynamicScheme     = if (dynamicColorsEnabled) dynamicColorScheme() else null
    val isDynamicAvailable = dynamicScheme != null

    /** Build dark color scheme with ALL Material 3 tokens - no gray defaults. */
    fun buildDarkColors(dynamic: androidx.compose.material3.ColorScheme?): androidx.compose.material3.ColorScheme {
        // Base colors for fallback when dynamic is null or fields are missing
        val basePrimary     = Color(0xFF6750A4)
        val baseOnPrimary   = Color(0xFFFFFFFF)
        val basePrimaryC    = Color(0xFFEADDFF)
        val baseOnPrimaryC  = Color(0xFF21005D)
        val baseSecondary   = Color(0xFF625B71)
        val baseOnSecondary = Color(0xFFFFFFFF)
        val baseSecondaryC  = Color(0xFFE8DEF8)
        val baseOnSecondaryC= Color(0xFF1D192B)
        val baseTertiary    = Color(0xFF7D5260)
        val baseOnTertiary  = Color(0xFFFFFFFF)
        val baseTertiaryC   = Color(0xFFFFD8E4)
        val baseOnTertiaryC = Color(0xFF31111D)
        val baseBackground  = Color(0xFF1C1B1F)
        val baseSurface     = Color(0xFF1C1B1F)
        val baseError       = Color(0xFFFFB4AB)

        // Apply OLED true-black when enabled and dark
        val bgColor  = if (oledMode && isDark) Color.Black else baseBackground
        val surfColor = if (oledMode && isDark) Color.Black else baseSurface

        return darkColorScheme(
            primary              = dynamic?.primary               ?: basePrimary,
            onPrimary            = dynamic?.onPrimary             ?: baseOnPrimary,
            primaryContainer     = dynamic?.primaryContainer       ?: basePrimaryC,
            onPrimaryContainer   = dynamic?.onPrimaryContainer     ?: baseOnPrimaryC,
            secondary            = dynamic?.secondary              ?: baseSecondary,
            onSecondary          = dynamic?.onSecondary            ?: baseOnSecondary,
            secondaryContainer   = dynamic?.secondaryContainer     ?: baseSecondaryC,
            onSecondaryContainer = dynamic?.onSecondaryContainer   ?: baseOnSecondaryC,
            tertiary             = dynamic?.tertiary               ?: baseTertiary,
            onTertiary           = dynamic?.onTertiary             ?: baseOnTertiary,
            tertiaryContainer    = dynamic?.tertiaryContainer      ?: baseTertiaryC,
            onTertiaryContainer  = dynamic?.onTertiaryContainer    ?: baseOnTertiaryC,
            background           = bgColor,
            surface              = surfColor,
            onSurface            = dynamic?.onSurface              ?: Color(0xFFE6E1E5),
            surfaceVariant       = dynamic?.surfaceVariant          ?: Color(0xFF49454F),
            onSurfaceVariant     = dynamic?.onSurfaceVariant        ?: Color(0xFFCAC4D0),
            outline              = dynamic?.outline                ?: Color(0xFF938F99),
            outlineVariant       = if (oledMode && isDark) Color.Black else (dynamic?.outlineVariant ?: Color(0xFF49454F)),
            inverseSurface       = dynamic?.inverseSurface          ?: Color(0xFFE6E1E5),
            inverseOnSurface     = dynamic?.inverseOnSurface        ?: Color(0xFF322C39),
            inversePrimary       = dynamic?.inversePrimary          ?: Color(0xFFD0BCFF),
            error                = dynamic?.error                   ?: baseError,
            onError              = dynamic?.onError                 ?: Color(0xFF690005),
            errorContainer       = dynamic?.errorContainer           ?: Color(0xFF93000A),
            onErrorContainer     = dynamic?.onErrorContainer         ?: Color(0xFFFFDAD6),
            surfaceDim           = dynamic?.surfaceDim               ?: Color(0xFF1C1B1F),
            surfaceBright        = dynamic?.surfaceBright            ?: Color(0xFF444249),
            scrim                = dynamic?.scrim                   ?: Color(0xFF000000),
            surfaceContainer     = dynamic?.surfaceContainer         ?: Color(0xFF2D2B30),
            surfaceContainerHigh    = dynamic?.surfaceContainerHigh    ?: Color(0xFF343236),
            surfaceContainerLow     = dynamic?.surfaceContainerLow     ?: Color(0xFF252327),
            surfaceContainerLowest  = dynamic?.surfaceContainerLowest  ?: Color(0xFF151418),
            surfaceContainerHighest = dynamic?.surfaceContainerHighest ?: Color(0xFF39373C)
        )
    }

    val lightColors              = if (isDynamicAvailable) dynamicScheme else lightColorScheme()
    val darkColors               = buildDarkColors(dynamicScheme)
    SystemBarAppearance(isDark)

    val scheme                   = if (isDark) darkColors else lightColors
    val profileViewerColors      = if (isDark) DarkProfileHelperColors else LightProfileHelperColors
    val treatmentIconColors      = if (isDark) DarkElementColors else LightElementColors
    val generalColors            = if (isDark) DarkGeneralColors   else LightGeneralColors
    val snackbarColors           = if (isDark) DarkSnackbarColors  else LightSnackbarColors

    // Scale typography up on tablets
    val isTablet                 = smallestScreenWidthDp() >= TABLET_MIN_SW_DP
    val typographyScale          = if (isTablet) 1.5f else 1f
    val scaledMaterialTypography = remember(typographyScale) { Typography().withoutFontPadding().scaled(typographyScale) }

    CompositionLocalProvider(
        LocalProfileHelperColors provides profileViewerColors,
        LocalElementColors         provides treatmentIconColors,
        LocalGeneralColors         provides generalColors,
        LocalSnackbarColors        provides snackbarColors,
        LocalAapsScale             provides typographyScale,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography  = scaledMaterialTypography,
        ) {
            CompositionLocalProvider(
                LocalAapsTypography provides aapsTypography(typographyScale),
                LocalTextStyle provides LocalTextStyle.current.copy(
                    platformStyle = noFontPaddingPlatformStyle(),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim    = LineHeightStyle.Trim.None,
                    ),
                ),
            ) {
                content()
            }
        }
    }
}
