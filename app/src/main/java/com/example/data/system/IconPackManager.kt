package com.example.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.Calendar
import kotlin.math.abs

@Immutable
data class InstalledIconPack(
    val packageName: String,
    val label: String,
    val previewIcon: ImageBitmap? = null,
    val mappedCount: Int = 0,
    val detectedShape: IconPackShapeResult? = null
)

data class ParsedAppFilter(
    val componentToDrawable: Map<String, String> = emptyMap(),
    val packageToDrawable: Map<String, String> = emptyMap(),
    val calendarPrefixes: Map<String, String> = emptyMap(),
    val iconBacks: List<String> = emptyList(),
    val iconMasks: List<String> = emptyList(),
    val iconUpons: List<String> = emptyList(),
    val scaleFactor: Float = 1.0f
)

class LoadedIconPack(
    val packageName: String,
    val label: String,
    private val packResources: Resources,
    private val filter: ParsedAppFilter,
    val detectedShape: IconPackShapeResult = IconPackShapeDetector.detectFromIconPack(
        packResources = packResources,
        packageName = packageName,
        filter = filter,
        maxSamples = 14
    )
) {
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun resolveIconBitmap(
        componentNameFlat: String,
        componentNameShort: String,
        packageName: String,
        fallbackOriginal: Drawable?,
        targetPx: Int
    ): Bitmap? {
        val dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val normalizedFull = normalizeComponentKey(componentNameFlat)
        val normalizedShort = normalizeComponentKey(componentNameShort)

        val calPrefix = filter.calendarPrefixes[normalizedFull]
            ?: filter.calendarPrefixes[normalizedShort]
            ?: filter.calendarPrefixes[normalizedFull.lowercase()]
        val mappedDrawableName = when {
            calPrefix != null -> "${calPrefix}$dayOfMonth"
            else -> filter.componentToDrawable[normalizedFull]
                ?: filter.componentToDrawable[normalizedShort]
                ?: filter.componentToDrawable[normalizedFull.lowercase()]
                ?: filter.packageToDrawable[packageName]
                ?: filter.packageToDrawable[packageName.lowercase()]
        }

        if (mappedDrawableName != null) {
            loadPackBitmap(mappedDrawableName, targetPx)?.let { return it }
        }

        // Composite unmapped original icon cleanly with the icon pack's iconback / iconmask / iconupon / scale!
        val hasMaskOrFrame = filter.iconBacks.isNotEmpty() ||
            filter.iconMasks.isNotEmpty() ||
            filter.iconUpons.isNotEmpty() ||
            abs(filter.scaleFactor - 1f) > 0.02f

        if (hasMaskOrFrame && fallbackOriginal != null) {
            return compositeWithPackFrame(
                fallbackOriginal = fallbackOriginal,
                hashSeed = packageName.hashCode(),
                targetPx = targetPx
            )
        }
        return null
    }

    private fun loadPackBitmap(drawableName: String, targetPx: Int): Bitmap? {
        val clean = drawableName.substringBeforeLast('.')
        val resId = packResources.getIdentifier(clean, "drawable", packageName)
            .takeIf { it != 0 }
            ?: packResources.getIdentifier(clean, "mipmap", packageName)
        if (resId == 0) return null

        val drawable = try {
            ResourcesCompat.getDrawable(packResources, resId, null)
        } catch (_: Throwable) {
            null
        } ?: return null

        return drawableToBitmapScaled(drawable, targetPx, targetPx)
    }

    private fun compositeWithPackFrame(
        fallbackOriginal: Drawable,
        hashSeed: Int,
        targetPx: Int
    ): Bitmap {
        val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val idx = abs(hashSeed)
        val backBmp = if (filter.iconBacks.isNotEmpty()) {
            loadPackBitmap(filter.iconBacks[idx % filter.iconBacks.size], targetPx)
        } else null
        val maskBmp = if (filter.iconMasks.isNotEmpty()) {
            loadPackBitmap(filter.iconMasks[idx % filter.iconMasks.size], targetPx)
        } else null
        val uponBmp = if (filter.iconUpons.isNotEmpty()) {
            loadPackBitmap(filter.iconUpons[idx % filter.iconUpons.size], targetPx)
        } else null

        val scale = filter.scaleFactor.coerceIn(0.55f, 1.15f)
        val fgLayer = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgLayer)
        val origBmp = drawableToBitmapScaled(fallbackOriginal, targetPx, targetPx)
        val scaledSize = (targetPx * scale).toInt().coerceIn(1, targetPx)
        val pad = (targetPx - scaledSize) / 2
        val dst = android.graphics.Rect(pad, pad, pad + scaledSize, pad + scaledSize)
        fgCanvas.drawBitmap(origBmp, null, dst, maskPaint)

        if (maskBmp != null) {
            val mode = detectMaskBlendMode(maskBmp)
            val xferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(mode)
            }
            fgCanvas.drawBitmap(maskBmp, null, android.graphics.Rect(0, 0, targetPx, targetPx), xferPaint)
        }

        if (backBmp != null) {
            canvas.drawBitmap(backBmp, null, android.graphics.Rect(0, 0, targetPx, targetPx), maskPaint)
        }
        canvas.drawBitmap(fgLayer, 0f, 0f, maskPaint)
        if (uponBmp != null) {
            canvas.drawBitmap(uponBmp, null, android.graphics.Rect(0, 0, targetPx, targetPx), maskPaint)
        }
        fgLayer.recycle()
        return out
    }

    private fun detectMaskBlendMode(maskBmp: Bitmap): PorterDuff.Mode {
        val cornerAlpha = (maskBmp.getPixel(0, 0) ushr 24) and 0xFF
        val centerAlpha = (maskBmp.getPixel(maskBmp.width / 2, maskBmp.height / 2) ushr 24) and 0xFF
        // Standard ADW iconmask has an opaque border & transparent center cutout -> DST_OUT erases outside.
        // Silhouette masks have opaque center & transparent corners -> DST_IN preserves center.
        return if (centerAlpha > 128 && cornerAlpha < 128) {
            PorterDuff.Mode.DST_IN
        } else {
            PorterDuff.Mode.DST_OUT
        }
    }
}

object IconPackManager {

    private val ICON_PACK_ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
        "com.anddoes.launcher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.fede.launcher.THEME_ICONPACK",
        "ginlemon.smartlauncher.THEMES"
    )

    private val ICON_PACK_CATEGORIES = listOf(
        "com.anddoes.launcher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.fede.launcher.THEME_ICONPACK"
    )

    fun discoverInstalledIconPacks(
        context: Context,
        previewSizePx: Int = 96
    ): List<InstalledIconPack> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val candidatePackages = linkedSetOf<String>()

        ICON_PACK_ACTIONS.forEach { action ->
            try {
                val intent = Intent(action)
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).forEach { ri ->
                    val pkg = ri.activityInfo?.packageName
                    if (!pkg.isNullOrBlank() && pkg != selfPkg) {
                        candidatePackages.add(pkg)
                    }
                }
            } catch (_: Throwable) {
            }
        }

        ICON_PACK_CATEGORIES.forEach { category ->
            try {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).forEach { ri ->
                    val pkg = ri.activityInfo?.packageName
                    if (!pkg.isNullOrBlank() && pkg != selfPkg) {
                        candidatePackages.add(pkg)
                    }
                }
            } catch (_: Throwable) {
            }
        }

        return candidatePackages.mapNotNull { pkg ->
            try {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { pkg }
                val iconDrawable = pm.getApplicationIcon(appInfo)
                val previewBmp = drawableToBitmapScaled(iconDrawable, previewSizePx, previewSizePx).asImageBitmap()
                val res = pm.getResourcesForApplication(pkg)
                val filter = loadAppFilter(res, pkg)
                val mappedCount = filter.componentToDrawable.size
                val detectedShape = IconPackShapeDetector.detectFromIconPack(
                    packResources = res,
                    packageName = pkg,
                    filter = filter,
                    maxSamples = 8
                )
                InstalledIconPack(
                    packageName = pkg,
                    label = label,
                    previewIcon = previewBmp,
                    mappedCount = mappedCount,
                    detectedShape = detectedShape
                )
            } catch (_: Throwable) {
                null
            }
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    fun loadIconPack(context: Context, packageName: String): LoadedIconPack? {
        if (packageName.isBlank()) return null
        val pm = context.packageManager
        return try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val label = pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { packageName }
            val res = pm.getResourcesForApplication(packageName)
            val filter = loadAppFilter(res, packageName)
            val detectedShape = IconPackShapeDetector.detectFromIconPack(
                packResources = res,
                packageName = packageName,
                filter = filter,
                maxSamples = 14
            )
            LoadedIconPack(
                packageName = packageName,
                label = label,
                packResources = res,
                filter = filter,
                detectedShape = detectedShape
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun loadPackDrawableNames(context: Context, packageName: String, limit: Int = 240): List<String> {
        if (packageName.isBlank()) return emptyList()
        val pm = context.packageManager
        return try {
            val res = pm.getResourcesForApplication(packageName)
            val discovered = LinkedHashSet<String>()
            val xmlId = res.getIdentifier("drawable", "xml", packageName)
            if (xmlId != 0) {
                try {
                    res.getXml(xmlId).use { parser ->
                        parseDrawableCatalogParser(parser, discovered, limit)
                    }
                } catch (_: Throwable) {
                }
            }
            if (discovered.size < limit) {
                for (assetName in listOf("drawable.xml", "theme/drawable.xml")) {
                    try {
                        res.assets.open(assetName).use { stream ->
                            val parser = Xml.newPullParser().apply {
                                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                                setInput(stream, "UTF-8")
                            }
                            parseDrawableCatalogParser(parser, discovered, limit)
                        }
                        if (discovered.isNotEmpty()) break
                    } catch (_: Throwable) {
                    }
                }
            }
            if (discovered.size < limit) {
                val filter = loadAppFilter(res, packageName)
                for (name in filter.componentToDrawable.values) {
                    if (discovered.size >= limit) break
                    discovered.add(name)
                }
            }
            discovered.toList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun loadSinglePackDrawableBitmap(
        context: Context,
        packageName: String,
        drawableName: String,
        targetPx: Int = 144
    ): Bitmap? {
        if (packageName.isBlank() || drawableName.isBlank()) return null
        return try {
            val res = context.packageManager.getResourcesForApplication(packageName)
            val clean = drawableName.substringBeforeLast('.')
            val resId = res.getIdentifier(clean, "drawable", packageName)
                .takeIf { it != 0 }
                ?: res.getIdentifier(clean, "mipmap", packageName)
            if (resId == 0) return null
            val drawable = ResourcesCompat.getDrawable(res, resId, null) ?: return null
            drawableToBitmapScaled(drawable, targetPx, targetPx)
        } catch (_: Throwable) {
            null
        }
    }

    fun loadSinglePackDrawableImageBitmap(
        context: Context,
        packageName: String,
        drawableName: String,
        targetPx: Int = 128
    ): ImageBitmap? = loadSinglePackDrawableBitmap(context, packageName, drawableName, targetPx)?.asImageBitmap()

    private fun parseDrawableCatalogParser(
        parser: XmlPullParser,
        out: MutableSet<String>,
        limit: Int
    ) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && out.size < limit) {
            if (eventType == XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
                val name = parser.getAttributeValue(null, "drawable")
                if (!name.isNullOrBlank()) {
                    out.add(name)
                }
            }
            eventType = parser.next()
        }
    }

    private fun loadAppFilter(res: Resources, pkg: String): ParsedAppFilter {
        val xmlId = res.getIdentifier("appfilter", "xml", pkg)
        if (xmlId != 0) {
            try {
                res.getXml(xmlId).use { parser ->
                    return parseAppFilterXmlParser(parser)
                }
            } catch (_: Throwable) {
            }
        }
        val assetPaths = listOf("appfilter.xml", "theme/appfilter.xml")
        for (path in assetPaths) {
            try {
                res.assets.open(path).use { stream ->
                    return parseAppFilterStream(stream)
                }
            } catch (_: Throwable) {
            }
        }
        return ParsedAppFilter()
    }

    fun parseAppFilterStream(stream: InputStream): ParsedAppFilter {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")
        return parseAppFilterXmlParser(parser)
    }

    fun parseAppFilterXmlParser(parser: XmlPullParser): ParsedAppFilter {
        val componentMap = HashMap<String, String>(512)
        val packageMap = HashMap<String, String>(256)
        val calendarMap = HashMap<String, String>(16)
        val backs = mutableListOf<String>()
        val masks = mutableListOf<String>()
        val upons = mutableListOf<String>()
        var scale = 1.0f

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name?.lowercase()) {
                    "item" -> {
                        val rawComp = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (!rawComp.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            val cleanComp = extractComponentName(rawComp)
                            if (cleanComp.isNotEmpty()) {
                                componentMap[cleanComp] = drawable
                                componentMap[cleanComp.lowercase()] = drawable
                                val pkg = cleanComp.substringBefore('/')
                                if (pkg.isNotEmpty() && pkg !in packageMap) {
                                    packageMap[pkg] = drawable
                                    packageMap[pkg.lowercase()] = drawable
                                }
                            }
                        }
                    }
                    "calendar" -> {
                        val rawComp = parser.getAttributeValue(null, "component")
                        val prefix = parser.getAttributeValue(null, "prefix")
                        if (!rawComp.isNullOrBlank() && !prefix.isNullOrBlank()) {
                            val cleanComp = extractComponentName(rawComp)
                            if (cleanComp.isNotEmpty()) {
                                calendarMap[cleanComp] = prefix
                            }
                        }
                    }
                    "iconback" -> collectImageAttributes(parser, backs)
                    "iconmask" -> collectImageAttributes(parser, masks)
                    "iconupon" -> collectImageAttributes(parser, upons)
                    "scale" -> {
                        val rawFactor = parser.getAttributeValue(null, "factor")
                        rawFactor?.toFloatOrNull()?.let { scale = it.coerceIn(0.45f, 1.3f) }
                    }
                }
            }
            eventType = parser.next()
        }

        return ParsedAppFilter(
            componentToDrawable = componentMap,
            packageToDrawable = packageMap,
            calendarPrefixes = calendarMap,
            iconBacks = backs,
            iconMasks = masks,
            iconUpons = upons,
            scaleFactor = scale
        )
    }

    private fun collectImageAttributes(parser: XmlPullParser, target: MutableList<String>) {
        for (i in 0 until parser.attributeCount) {
            val value = parser.getAttributeValue(i)
            if (!value.isNullOrBlank()) {
                target.add(value)
            }
        }
    }

    fun extractComponentName(raw: String): String {
        val trimmed = raw.trim()
        val inner = if (trimmed.startsWith("ComponentInfo{") && trimmed.endsWith("}")) {
            trimmed.substring("ComponentInfo{".length, trimmed.length - 1)
        } else {
            trimmed
        }
        return normalizeComponentKey(inner)
    }
}

private fun normalizeComponentKey(raw: String): String {
    val slash = raw.indexOf('/')
    if (slash <= 0 || slash >= raw.lastIndex) return raw
    val pkg = raw.substring(0, slash)
    val cls = raw.substring(slash + 1)
    return if (cls.startsWith(".")) "$pkg/$pkg$cls" else "$pkg/$cls"
}

private fun drawableToBitmapScaled(drawable: Drawable, width: Int, height: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        val src = drawable.bitmap
        if (src.width == width && src.height == height) return src
        return Bitmap.createScaledBitmap(src, width, height, true)
    }
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
