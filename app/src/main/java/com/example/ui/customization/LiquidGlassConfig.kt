package com.example.ui.customization

import androidx.compose.runtime.Immutable
import org.json.JSONObject

/**
 * Resolved real-time glass shader & fallback optics parameters (all normalized 0f..1f).
 */
@Immutable
data class ResolvedLiquidGlass(
    val transparency: Float,
    val blur: Float,
    val refraction: Float,
    val highlight: Float,
    val refractionHeight: Float,
    val vibrancy: Float,
    val depth: Float,
    val depthEnabled: Boolean
)

/**
 * Persistent configuration for the HyperOS / Material You 'Liquid Glass' customization screen,
 * applied globally in real time across the Home Screen dock, app folders, and Lock Screen widgets.
 */
@Immutable
data class LiquidGlassConfig(
    val isAdvancedMode: Boolean = false,
    // Easy mode controls (0f..1f -> 0%..100%)
    val easyTransparency: Float = 0.28f,
    val easyBlur: Float = 0.55f,
    val enableDepth: Boolean = true,
    // Advanced mode granular controls (0f..1f -> 0%..100%)
    val refraction: Float = 0.48f,
    val blur: Float = 0.55f,
    val highlight: Float = 0.65f,
    val refractionHeight: Float = 0.42f,
    val vibrancy: Float = 0.52f,
    val depth: Float = 0.60f
) {
    /**
     * Resolves active glass parameters regardless of whether Easy or Advanced mode is selected.
     */
    fun resolveEffective(): ResolvedLiquidGlass {
        return if (!isAdvancedMode) {
            val t = easyTransparency.coerceIn(0f, 1f)
            val b = easyBlur.coerceIn(0f, 1f)
            val d = if (enableDepth) 0.65f else 0f
            ResolvedLiquidGlass(
                transparency = t,
                blur = b,
                refraction = if (enableDepth) (0.36f + b * 0.28f).coerceIn(0f, 1f) else 0f,
                highlight = (0.48f + t * 0.25f).coerceIn(0f, 1f),
                refractionHeight = if (enableDepth) 0.42f else 0f,
                vibrancy = (0.42f + (1f - t) * 0.25f).coerceIn(0f, 1f),
                depth = d,
                depthEnabled = enableDepth
            )
        } else {
            val d = depth.coerceIn(0f, 1f)
            val r = refraction.coerceIn(0f, 1f)
            ResolvedLiquidGlass(
                transparency = (0.18f + (1f - blur.coerceIn(0f, 1f)) * 0.25f + vibrancy.coerceIn(0f, 1f) * 0.22f)
                    .coerceIn(0.12f, 0.85f),
                blur = blur.coerceIn(0f, 1f),
                refraction = r,
                highlight = highlight.coerceIn(0f, 1f),
                refractionHeight = refractionHeight.coerceIn(0f, 1f),
                vibrancy = vibrancy.coerceIn(0f, 1f),
                depth = d,
                depthEnabled = d > 0.01f || r > 0.01f
            )
        }
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("isAdvancedMode", isAdvancedMode)
        put("easyTransparency", easyTransparency.toDouble())
        put("easyBlur", easyBlur.toDouble())
        put("enableDepth", enableDepth)
        put("refraction", refraction.toDouble())
        put("blur", blur.toDouble())
        put("highlight", highlight.toDouble())
        put("refractionHeight", refractionHeight.toDouble())
        put("vibrancy", vibrancy.toDouble())
        put("depth", depth.toDouble())
    }

    companion object {
        val DEFAULT = LiquidGlassConfig()

        fun fromJsonObject(obj: JSONObject?): LiquidGlassConfig {
            if (obj == null) return DEFAULT
            return LiquidGlassConfig(
                isAdvancedMode = obj.optBoolean("isAdvancedMode", false),
                easyTransparency = obj.optDouble("easyTransparency", 0.28).toFloat().coerceIn(0f, 1f),
                easyBlur = obj.optDouble("easyBlur", 0.55).toFloat().coerceIn(0f, 1f),
                enableDepth = obj.optBoolean("enableDepth", true),
                refraction = obj.optDouble("refraction", 0.48).toFloat().coerceIn(0f, 1f),
                blur = obj.optDouble("blur", 0.55).toFloat().coerceIn(0f, 1f),
                highlight = obj.optDouble("highlight", 0.65).toFloat().coerceIn(0f, 1f),
                refractionHeight = obj.optDouble("refractionHeight", 0.42).toFloat().coerceIn(0f, 1f),
                vibrancy = obj.optDouble("vibrancy", 0.52).toFloat().coerceIn(0f, 1f),
                depth = obj.optDouble("depth", 0.60).toFloat().coerceIn(0f, 1f)
            )
        }
    }
}
