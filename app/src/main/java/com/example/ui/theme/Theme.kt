package com.example.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.example.ui.customization.AppFontOption
import com.example.ui.customization.AppLanguage
import com.example.ui.customization.ThemeAccentPalette
import com.example.ui.customization.ThemeMode
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppLocale
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.SYSTEM_DEFAULT_LOCALE
import com.example.ui.i18n.appStringsFor
import java.util.Locale

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = DarkOnSurface,
    onSurface = DarkOnSurface,
    onSurfaceVariant = DarkOnSurfaceVariant
)

private val LightColorScheme = lightColorScheme(
    primary = SlatePrimary,
    onPrimary = SlateOnPrimary,
    primaryContainer = SlatePrimaryContainer,
    onPrimaryContainer = SlateOnPrimaryContainer,
    secondary = SageSecondary,
    onSecondary = SageOnSecondary,
    secondaryContainer = SageSecondaryContainer,
    onSecondaryContainer = SageOnSecondaryContainer,
    tertiary = SandTertiary,
    onTertiary = SandOnTertiary,
    tertiaryContainer = SandTertiaryContainer,
    onTertiaryContainer = SandOnTertiaryContainer,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    onBackground = LightOnSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant
)

private fun customLightPalette(accent: ThemeAccentPalette): ColorScheme = when (accent) {
    ThemeAccentPalette.WARM_TERRACOTTA -> lightColorScheme(
        primary = Color(0xFF9E5A40),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDBD0),
        onPrimaryContainer = Color(0xFF391408),
        secondary = Color(0xFF77574D),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFDBD0),
        onSecondaryContainer = Color(0xFF2C150E),
        tertiary = Color(0xFF6B5E2F),
        background = Color(0xFFFAF6F3),
        surface = Color(0xFFFCF8F5),
        surfaceVariant = Color(0xFFEDE2DC),
        onSurface = Color(0xFF201A18),
        onSurfaceVariant = Color(0xFF53433E)
    )
    ThemeAccentPalette.OCEAN_STEEL -> lightColorScheme(
        primary = Color(0xFF2E5C76),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCDE5F7),
        onPrimaryContainer = Color(0xFF0A2433),
        secondary = Color(0xFF4F616E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD2E5F4),
        onSecondaryContainer = Color(0xFF0C1E29),
        tertiary = Color(0xFF5E597D),
        background = Color(0xFFF5F8FA),
        surface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFFE0E7ED),
        onSurface = Color(0xFF171C20),
        onSurfaceVariant = Color(0xFF41484E)
    )
    ThemeAccentPalette.BOTANIC_FOREST -> lightColorScheme(
        primary = Color(0xFF3E6B53),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC4EED0),
        onPrimaryContainer = Color(0xFF092114),
        secondary = Color(0xFF516358),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD4E8D9),
        onSecondaryContainer = Color(0xFF0F1F16),
        tertiary = Color(0xFF3D6473),
        background = Color(0xFFF5F9F6),
        surface = Color(0xFFF8FBF8),
        surfaceVariant = Color(0xFFE0E9E2),
        onSurface = Color(0xFF171D19),
        onSurfaceVariant = Color(0xFF414943)
    )
    ThemeAccentPalette.LAVENDER_DUSK -> lightColorScheme(
        primary = Color(0xFF65558F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF211047),
        secondary = Color(0xFF625B71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8),
        onSecondaryContainer = Color(0xFF1E192B),
        tertiary = Color(0xFF7D5260),
        background = Color(0xFFF9F7FC),
        surface = Color(0xFFFCF9FF),
        surfaceVariant = Color(0xFFE7E0EC),
        onSurface = Color(0xFF1C1B1F),
        onSurfaceVariant = Color(0xFF49454E)
    )
    ThemeAccentPalette.MONOCHROME -> lightColorScheme(
        primary = Color(0xFF3A3C3E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE2E4E6),
        onPrimaryContainer = Color(0xFF161718),
        secondary = Color(0xFF5D5F61),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE6E8EA),
        onSecondaryContainer = Color(0xFF1A1C1E),
        tertiary = Color(0xFF747678),
        background = Color(0xFFF8F8F8),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE8E8E8),
        onSurface = Color(0xFF191919),
        onSurfaceVariant = Color(0xFF494949)
    )
    else -> LightColorScheme
}

private fun customDarkPalette(accent: ThemeAccentPalette): ColorScheme = when (accent) {
    ThemeAccentPalette.WARM_TERRACOTTA -> darkColorScheme(
        primary = Color(0xFFFFB59D),
        onPrimary = Color(0xFF5A210F),
        primaryContainer = Color(0xFF7D3822),
        onPrimaryContainer = Color(0xFFFFDBD0),
        secondary = Color(0xFFE7BDB0),
        onSecondary = Color(0xFF442A22),
        secondaryContainer = Color(0xFF5D4037),
        onSecondaryContainer = Color(0xFFFFDBD0),
        tertiary = Color(0xFFD8C68D),
        background = Color(0xFF1A1412),
        surface = Color(0xFF211A18),
        surfaceVariant = Color(0xFF3A2F2B),
        onSurface = Color(0xFFEDE0DC),
        onSurfaceVariant = Color(0xFFD0C0BA)
    )
    ThemeAccentPalette.OCEAN_STEEL -> darkColorScheme(
        primary = Color(0xFF9ACBE8),
        onPrimary = Color(0xFF00344A),
        primaryContainer = Color(0xFF174B66),
        onPrimaryContainer = Color(0xFFCDE5F7),
        secondary = Color(0xFFB6C9D8),
        onSecondary = Color(0xFF21323E),
        secondaryContainer = Color(0xFF384956),
        onSecondaryContainer = Color(0xFFD2E5F4),
        tertiary = Color(0xFFC6C1EA),
        background = Color(0xFF111619),
        surface = Color(0xFF171D21),
        surfaceVariant = Color(0xFF2B343A),
        onSurface = Color(0xFFE1E6EA),
        onSurfaceVariant = Color(0xFFBCC4CA)
    )
    ThemeAccentPalette.BOTANIC_FOREST -> darkColorScheme(
        primary = Color(0xFFA2D2B4),
        onPrimary = Color(0xFF0D3722),
        primaryContainer = Color(0xFF26513A),
        onPrimaryContainer = Color(0xFFC4EED0),
        secondary = Color(0xFFB8CCB9),
        onSecondary = Color(0xFF243429),
        secondaryContainer = Color(0xFF3A4B3F),
        onSecondaryContainer = Color(0xFFD4E8D9),
        tertiary = Color(0xFFA3CDDE),
        background = Color(0xFF111713),
        surface = Color(0xFF171E19),
        surfaceVariant = Color(0xFF2A342D),
        onSurface = Color(0xFFE1E7E2),
        onSurfaceVariant = Color(0xFFBBC5BD)
    )
    ThemeAccentPalette.LAVENDER_DUSK -> darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B),
        onPrimaryContainer = Color(0xFFEADDFF),
        secondary = Color(0xFFCCC2DC),
        onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458),
        onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8),
        background = Color(0xFF141218),
        surface = Color(0xFF1B1920),
        surfaceVariant = Color(0xFF312E38),
        onSurface = Color(0xFFE6E1E5),
        onSurfaceVariant = Color(0xFFC9C4D0)
    )
    ThemeAccentPalette.MONOCHROME -> darkColorScheme(
        primary = Color(0xFFD8DADC),
        onPrimary = Color(0xFF18191A),
        primaryContainer = Color(0xFF343638),
        onPrimaryContainer = Color(0xFFECEEEF),
        secondary = Color(0xFFB8BABC),
        onSecondary = Color(0xFF202224),
        secondaryContainer = Color(0xFF3B3D3F),
        onSecondaryContainer = Color(0xFFE2E4E6),
        tertiary = Color(0xFF9EA0A2),
        background = Color(0xFF0E0F10),
        surface = Color(0xFF151618),
        surfaceVariant = Color(0xFF27292B),
        onSurface = Color(0xFFEAEAEA),
        onSurfaceVariant = Color(0xFFBCBCBC)
    )
    else -> DarkColorScheme
}

private class LocalizedResourcesContext(
    base: Context,
    private val resContext: Context
) : ContextWrapper(base) {
    override fun getResources(): Resources = resContext.resources
}

@Composable
fun FolioHomeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: ThemeAccentPalette = ThemeAccentPalette.DYNAMIC_YOU,
    fontOption: AppFontOption = AppFontOption.GOOGLE_SANS,
    fontScale: Float = 1.0f,
    fontWeightBias: Int = 0,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val resolvedLocale = remember(appLanguage) {
        appLanguage.toLocale(SYSTEM_DEFAULT_LOCALE)
    }

    SideEffect {
        if (Locale.getDefault() != resolvedLocale) {
            Locale.setDefault(resolvedLocale)
        }
    }

    val localizedConfiguration = remember(baseConfiguration, resolvedLocale) {
        Configuration(baseConfiguration).apply {
            setLocale(resolvedLocale)
            setLocales(LocaleList(resolvedLocale))
        }
    }
    val localizedContext = remember(baseContext, localizedConfiguration, appLanguage) {
        if (appLanguage == AppLanguage.SYSTEM) {
            baseContext
        } else {
            val resCtx = baseContext.createConfigurationContext(localizedConfiguration)
            LocalizedResourcesContext(baseContext, resCtx)
        }
    }
    val appStrings = remember(appLanguage) {
        appStringsFor(appLanguage, SYSTEM_DEFAULT_LOCALE)
    }

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        accentPalette == ThemeAccentPalette.DYNAMIC_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(baseContext) else dynamicLightColorScheme(baseContext)
        }
        darkTheme -> customDarkPalette(accentPalette)
        else -> customLightPalette(accentPalette)
    }

    val typography = remember(fontOption, fontScale, fontWeightBias) {
        buildTypography(fontOption = fontOption, fontScale = fontScale, weightBias = fontWeightBias)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
        LocalAppLanguage provides appLanguage,
        LocalAppLocale provides resolvedLocale,
        LocalAppStrings provides appStrings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
