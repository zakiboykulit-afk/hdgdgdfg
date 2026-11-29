package com.example.data.system

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.ui.transition.MotionBlurHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

class IconCache(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    // Clamp icon bitmap resolution to crisp density for instant loading and low memory footprint
    private val targetIconPx: Int = (56 * appContext.resources.displayMetrics.density).toInt().coerceIn(96, 192)
    private val iconDensityDpi: Int = when {
        appContext.resources.displayMetrics.densityDpi >= DisplayMetrics.DENSITY_XXHIGH -> DisplayMetrics.DENSITY_XXHIGH
        appContext.resources.displayMetrics.densityDpi >= DisplayMetrics.DENSITY_XHIGH -> DisplayMetrics.DENSITY_XHIGH
        else -> DisplayMetrics.DENSITY_HIGH
    }

    // Cache up to ~250 native app icons in memory (~12MB max)
    private val appIconCache = object : LruCache<String, ImageBitmap>(320) {}
    private val androidBitmapCache = object : LruCache<String, Bitmap>(320) {}
    private val accentColorCache = object : LruCache<String, Int>(320) {}
    private val iconBackgroundCache = object : LruCache<String, IconBackgroundStyle>(320) {}
    private val widgetPreviewCache = object : LruCache<String, ImageBitmap>(120) {}

    fun getCachedIcon(componentKey: String): ImageBitmap? = appIconCache.get(componentKey)

    fun getCachedAndroidBitmap(componentKey: String): Bitmap? = androidBitmapCache.get(componentKey)

    fun getCachedIconBackground(componentKey: String): IconBackgroundStyle? = iconBackgroundCache.get(componentKey)

    fun getOrExtractIconBackground(
        componentKey: String,
        fallbackArgb: Int = IconBackgroundExtractor.DEFAULT_FALLBACK_ARGB
    ): IconBackgroundStyle {
        iconBackgroundCache.get(componentKey)?.let { return it }
        val bmp = androidBitmapCache.get(componentKey)
        val extracted = IconBackgroundExtractor.extractFromBitmap(bmp, fallbackArgb)
        if (bmp != null) {
            iconBackgroundCache.put(componentKey, extracted)
        }
        return extracted
    }

    fun getOrExtractAccentColor(componentKey: String, fallbackArgb: Int): Int {
        accentColorCache.get(componentKey)?.let { return it }
        val bmp = androidBitmapCache.get(componentKey)
        val extracted = MotionBlurHelper.extractAdaptiveAccentArgb(bmp, fallbackArgb)
        if (bmp != null) {
            accentColorCache.put(componentKey, extracted)
        }
        return extracted
    }

    fun loadAndCacheIcon(
        activityInfo: LauncherActivityInfo,
        componentKey: String,
        loadedIconPack: LoadedIconPack? = null,
        customIconResolver: ((componentKey: String, packageName: String, fallbackOriginal: Drawable?, targetPx: Int) -> Bitmap?)? = null
    ): ImageBitmap? {
        appIconCache.get(componentKey)?.let { return it }
        return try {
            val rawDrawable = try {
                activityInfo.getIcon(iconDensityDpi)
            } catch (_: Throwable) {
                null
            }
            val fallbackDrawable = activityInfo.getBadgedIcon(iconDensityDpi)
            val comp = activityInfo.componentName
            val customBitmap = customIconResolver?.invoke(
                componentKey,
                comp.packageName,
                fallbackDrawable,
                targetIconPx
            )
            val packBitmap = customBitmap ?: loadedIconPack?.resolveIconBitmap(
                componentNameFlat = comp.flattenToString(),
                componentNameShort = comp.flattenToShortString(),
                packageName = comp.packageName,
                fallbackOriginal = fallbackDrawable,
                targetPx = targetIconPx
            )
            val bitmap = packBitmap ?: drawableToBitmap(fallbackDrawable, targetIconPx, targetIconPx)
            androidBitmapCache.put(componentKey, bitmap)
            val bgStyle = if (packBitmap != null) {
                IconBackgroundExtractor.extractFromBitmap(packBitmap)
            } else {
                IconBackgroundExtractor.extractFromDrawableAndBitmap(
                    drawable = rawDrawable ?: fallbackDrawable,
                    renderedBitmap = bitmap
                )
            }
            iconBackgroundCache.put(componentKey, bgStyle)
            val imageBitmap = bitmap.asImageBitmap()
            appIconCache.put(componentKey, imageBitmap)
            imageBitmap
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun getOrLoadWidgetPreview(info: AppWidgetProviderInfo, key: String): ImageBitmap? {
        widgetPreviewCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            widgetPreviewCache.get(key)?.let { return@withContext it }
            val drawable = try {
                info.loadPreviewImage(appContext, iconDensityDpi)
                    ?: info.loadIcon(appContext, iconDensityDpi)
                    ?: packageManager.getApplicationIcon(info.provider.packageName)
            } catch (_: Throwable) {
                null
            } ?: return@withContext null

            val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(320) ?: targetIconPx
            val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(220) ?: targetIconPx
            val bmp = drawableToBitmap(drawable, max(w, 64), max(h, 64)).asImageBitmap()
            widgetPreviewCache.put(key, bmp)
            bmp
        }
    }

    fun drawableToImageBitmap(drawable: Drawable, sizePx: Int = targetIconPx): ImageBitmap {
        return drawableToBitmap(drawable, sizePx, sizePx).asImageBitmap()
    }

    fun evictAll() {
        appIconCache.evictAll()
        androidBitmapCache.evictAll()
        accentColorCache.evictAll()
        iconBackgroundCache.evictAll()
    }

    fun evictComponent(componentKey: String) {
        appIconCache.remove(componentKey)
        androidBitmapCache.remove(componentKey)
        accentColorCache.remove(componentKey)
        iconBackgroundCache.remove(componentKey)
    }

    fun evictPackage(packageName: String) {
        val snapshot = appIconCache.snapshot()
        snapshot.keys.forEach { key ->
            if (key.startsWith("$packageName/")) {
                appIconCache.remove(key)
                androidBitmapCache.remove(key)
                accentColorCache.remove(key)
                iconBackgroundCache.remove(key)
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable, width: Int, height: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= width * 1.5 && src.height <= height * 1.5) {
                return src
            }
            return Bitmap.createScaledBitmap(src, width, height, true)
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
