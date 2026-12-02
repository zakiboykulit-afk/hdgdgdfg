package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.customization.AppFontOption

val GoogleSansFamily = FontFamily(
    Font(R.font.google_sans, FontWeight.Normal),
    Font(R.font.google_sans, FontWeight.Medium),
    Font(R.font.google_sans, FontWeight.SemiBold),
    Font(R.font.google_sans, FontWeight.Bold)
)

val GoogleSansTextFamily = FontFamily(
    Font(R.font.google_sans_text, FontWeight.Normal),
    Font(R.font.google_sans_text, FontWeight.Medium),
    Font(R.font.google_sans_text, FontWeight.SemiBold),
    Font(R.font.google_sans_text, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val OutfitFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val RobotoCondensedFamily = FontFamily(
    Font(R.font.roboto_condensed, FontWeight.Normal),
    Font(R.font.roboto_condensed, FontWeight.Medium),
    Font(R.font.roboto_condensed, FontWeight.SemiBold),
    Font(R.font.roboto_condensed, FontWeight.Bold),
    Font(R.font.roboto_condensed, FontWeight.ExtraBold)
)

val AntonioFamily = FontFamily(
    Font(R.font.antonio, FontWeight.Normal),
    Font(R.font.antonio, FontWeight.Medium),
    Font(R.font.antonio, FontWeight.SemiBold),
    Font(R.font.antonio, FontWeight.Bold),
    Font(R.font.antonio, FontWeight.ExtraBold)
)

fun fontFamilyFor(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.GOOGLE_SANS -> GoogleSansFamily
    AppFontOption.PLUS_JAKARTA -> PlusJakartaSansFamily
    AppFontOption.INTER -> InterFamily
    AppFontOption.OUTFIT -> OutfitFamily
    AppFontOption.SPACE_GROTESK -> SpaceGroteskFamily
    AppFontOption.PLAYFAIR -> PlayfairDisplayFamily
    AppFontOption.JETBRAINS_MONO -> JetBrainsMonoFamily
    AppFontOption.CONDENSED_TALL -> RobotoCondensedFamily
    AppFontOption.ANTONIO -> AntonioFamily
}

fun buildTypography(
    fontOption: AppFontOption = AppFontOption.GOOGLE_SANS,
    fontScale: Float = 1.0f,
    weightBias: Int = 0
): Typography {
    val displayFamily = fontFamilyFor(fontOption)
    val bodyFamily = when (fontOption) {
        AppFontOption.GOOGLE_SANS -> GoogleSansTextFamily
        AppFontOption.PLAYFAIR -> InterFamily // Pair serif display with clean readable body
        else -> displayFamily
    }
    val s = fontScale.coerceIn(0.85f, 1.25f)

    fun weightFor(base: FontWeight): FontWeight {
        return when (weightBias) {
            1 -> when (base) {
                FontWeight.Normal -> FontWeight.Medium
                FontWeight.Medium -> FontWeight.SemiBold
                else -> FontWeight.Bold
            }
            2 -> when (base) {
                FontWeight.Normal -> FontWeight.SemiBold
                else -> FontWeight.Bold
            }
            else -> base
        }
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = weightFor(FontWeight.Normal),
            fontSize = (48f * s).sp,
            lineHeight = (54f * s).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = weightFor(FontWeight.SemiBold),
            fontSize = (26f * s).sp,
            lineHeight = (32f * s).sp,
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = weightFor(FontWeight.SemiBold),
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = weightFor(FontWeight.Medium),
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = weightFor(FontWeight.Normal),
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = weightFor(FontWeight.Normal),
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = weightFor(FontWeight.Normal),
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = weightFor(FontWeight.SemiBold),
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = weightFor(FontWeight.Medium),
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = weightFor(FontWeight.Medium),
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.2.sp
        )
    )
}

val Typography = buildTypography()
