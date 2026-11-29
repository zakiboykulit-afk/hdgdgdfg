package com.example.data.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

enum class CustomPackStyle(val displayName: String, val subtitle: String) {
    NONE("Per-App Only", "Uses only the custom icons you pick per app"),
    LIQUID_GLASS("Liquid Glass", "Frosted azure glass tiles framing all real apps"),
    MONOCHROME_INK("Monochrome", "High-contrast monochrome icons for every app"),
    DARK_NEON("Matte Dark", "Deep obsidian squircles with luminous edges"),
    PASTEL_MINIMAL("Pastel Paper", "Soft warm card frames around each app"),
    TINT_WASH("Accent Wash", "Custom color frame applied to all real apps");

    companion object {
        fun fromName(raw: String?): CustomPackStyle =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Immutable
data class CustomAppIconEntry(
    val componentKey: String,
    val imagePath: String = "",
    val externalPackPackage: String = "",
    val externalDrawableName: String = "",
    val customBgHex: Long? = null
) {
    val hasCustomIcon: Boolean
        get() = imagePath.isNotBlank() ||
            (externalPackPackage.isNotBlank() && externalDrawableName.isNotBlank()) ||
            customBgHex != null
}

@Immutable
data class CustomIconPackProfile(
    val id: String,
    val name: String,
    val globalStyle: CustomPackStyle = CustomPackStyle.NONE,
    val accentHex: Long = 0xFF3E8BFFL,
    val iconInnerScale: Float = 0.74f,
    val entries: Map<String, CustomAppIconEntry> = emptyMap()
) {
    val customizedCount: Int
        get() = entries.values.count { it.hasCustomIcon }

    fun findEntry(componentKey: String, packageName: String): CustomAppIconEntry? {
        return entries[componentKey]
            ?: entries.values.firstOrNull { it.componentKey.startsWith("$packageName/") }
    }
}

object CustomIconPackSelection {
    const val CUSTOM_PREFIX = "custom:"

    fun isCustomSelection(selectedIconPackPackage: String): Boolean =
        selectedIconPackPackage.startsWith(CUSTOM_PREFIX)

    fun toSelectionKey(packId: String): String = "$CUSTOM_PREFIX$packId"

    fun extractPackId(selectedIconPackPackage: String): String? =
        if (selectedIconPackPackage.startsWith(CUSTOM_PREFIX)) {
            selectedIconPackPackage.removePrefix(CUSTOM_PREFIX).ifBlank { null }
        } else {
            null
        }
}

class CustomIconPackStore(context: Context) {
    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, "custom_icon_packs").apply { mkdirs() }
    private val storeFile = File(rootDir, "packs.json")

    @Synchronized
    fun loadPacks(): List<CustomIconPackProfile> {
        if (!storeFile.exists()) {
            val starter = defaultPackList()
            savePacks(starter)
            return starter
        }
        return try {
            val raw = storeFile.readText()
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "pack_$i" }
                    val name = o.optString("name", "Custom Pack")
                    val style = CustomPackStyle.fromName(o.optString("globalStyle"))
                    val accentHex = o.optLong("accentHex", 0xFF3E8BFFL)
                    val innerScale = o.optDouble("iconInnerScale", 0.74).toFloat().coerceIn(0.50f, 0.95f)
                    val entriesArr = o.optJSONArray("entries") ?: JSONArray()
                    val entryMap = LinkedHashMap<String, CustomAppIconEntry>(entriesArr.length())
                    for (j in 0 until entriesArr.length()) {
                        val eo = entriesArr.optJSONObject(j) ?: continue
                        val ck = eo.optString("componentKey")
                        if (ck.isBlank()) continue
                        val bgVal = if (eo.has("customBgHex") && !eo.isNull("customBgHex")) {
                            eo.optLong("customBgHex")
                        } else {
                            null
                        }
                        val entry = CustomAppIconEntry(
                            componentKey = ck,
                            imagePath = eo.optString("imagePath", ""),
                            externalPackPackage = eo.optString("externalPackPackage", ""),
                            externalDrawableName = eo.optString("externalDrawableName", ""),
                            customBgHex = bgVal
                        )
                        if (entry.hasCustomIcon) {
                            entryMap[ck] = entry
                        }
                    }
                    add(
                        CustomIconPackProfile(
                            id = id,
                            name = name,
                            globalStyle = style,
                            accentHex = accentHex,
                            iconInnerScale = innerScale,
                            entries = entryMap
                        )
                    )
                }
            }
            if (parsed.isEmpty()) defaultPackList().also(::savePacks) else parsed
        } catch (_: Throwable) {
            defaultPackList()
        }
    }

    @Synchronized
    fun savePacks(packs: List<CustomIconPackProfile>) {
        try {
            val arr = JSONArray()
            packs.forEach { pack ->
                val obj = JSONObject().apply {
                    put("id", pack.id)
                    put("name", pack.name)
                    put("globalStyle", pack.globalStyle.name)
                    put("accentHex", pack.accentHex)
                    put("iconInnerScale", pack.iconInnerScale.toDouble())
                    val entriesArr = JSONArray()
                    pack.entries.values.forEach { e ->
                        if (e.hasCustomIcon) {
                            entriesArr.put(
                                JSONObject().apply {
                                    put("componentKey", e.componentKey)
                                    put("imagePath", e.imagePath)
                                    put("externalPackPackage", e.externalPackPackage)
                                    put("externalDrawableName", e.externalDrawableName)
                                    if (e.customBgHex != null) {
                                        put("customBgHex", e.customBgHex)
                                    }
                                }
                            )
                        }
                    }
                    put("entries", entriesArr)
                }
                arr.put(obj)
            }
            storeFile.writeText(arr.toString())
        } catch (_: Throwable) {
        }
    }

    fun savePickedIconFromUri(packId: String, componentKey: String, uri: Uri): String? {
        return try {
            val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            if (rawBytes.isEmpty()) return null

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 512) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return null

            // Center-crop square 192x192 crisp PNG preserving alpha transparency
            val targetSize = 192
            val minSide = min(decoded.width, decoded.height).coerceAtLeast(1)
            val srcLeft = (decoded.width - minSide) / 2
            val srcTop = (decoded.height - minSide) / 2
            val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(
                decoded,
                Rect(srcLeft, srcTop, srcLeft + minSide, srcTop + minSide),
                Rect(0, 0, targetSize, targetSize),
                paint
            )
            if (!decoded.isRecycled) decoded.recycle()

            val packDir = File(rootDir, sanitizeKey(packId)).apply { mkdirs() }
            val outFile = File(packDir, "${sanitizeKey(componentKey)}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                out.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            out.recycle()
            outFile.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    fun deleteEntryFile(path: String) {
        if (path.isBlank()) return
        try {
            val f = File(path)
            if (f.exists() && f.absolutePath.startsWith(rootDir.absolutePath)) {
                f.delete()
            }
        } catch (_: Throwable) {
        }
    }

    fun deletePackDir(packId: String) {
        try {
            val dir = File(rootDir, sanitizeKey(packId))
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        } catch (_: Throwable) {
        }
    }

    fun resolveIconBitmap(
        pack: CustomIconPackProfile,
        componentKey: String,
        packageName: String,
        fallbackOriginal: Drawable?,
        targetPx: Int
    ): Bitmap? {
        val entry = pack.findEntry(componentKey, packageName)
        if (entry != null) {
            if (entry.imagePath.isNotBlank()) {
                decodeCustomFileBitmap(entry.imagePath, targetPx)?.let { return it }
            }
            if (entry.externalPackPackage.isNotBlank() && entry.externalDrawableName.isNotBlank()) {
                IconPackManager.loadSinglePackDrawableBitmap(
                    context = appContext,
                    packageName = entry.externalPackPackage,
                    drawableName = entry.externalDrawableName,
                    targetPx = targetPx
                )?.let { return it }
            }
            if (entry.customBgHex != null && fallbackOriginal != null) {
                return renderStyledAppIcon(
                    fallbackOriginal = fallbackOriginal,
                    style = CustomPackStyle.TINT_WASH,
                    accentHex = entry.customBgHex,
                    innerScale = pack.iconInnerScale,
                    targetPx = targetPx
                )
            }
        }

        if (pack.globalStyle != CustomPackStyle.NONE && fallbackOriginal != null) {
            return renderStyledAppIcon(
                fallbackOriginal = fallbackOriginal,
                style = pack.globalStyle,
                accentHex = pack.accentHex,
                innerScale = pack.iconInnerScale,
                targetPx = targetPx
            )
        }
        return null
    }

    private fun decodeCustomFileBitmap(path: String, targetPx: Int): Bitmap? {
        return try {
            val f = File(path)
            if (!f.exists()) return null
            val raw = BitmapFactory.decodeFile(f.absolutePath) ?: return null
            if (raw.width == targetPx && raw.height == targetPx) return raw
            val scaled = Bitmap.createScaledBitmap(raw, targetPx, targetPx, true)
            if (scaled !== raw && !raw.isRecycled) raw.recycle()
            scaled
        } catch (_: Throwable) {
            null
        }
    }

    private fun renderStyledAppIcon(
        fallbackOriginal: Drawable,
        style: CustomPackStyle,
        accentHex: Long,
        innerScale: Float,
        targetPx: Int
    ): Bitmap {
        val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val w = targetPx.toFloat()
        val corner = w * 0.28f
        val rect = RectF(0f, 0f, w, w)
        val clipPath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val accentInt = accentHex.toInt()
        when (style) {
            CustomPackStyle.LIQUID_GLASS -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w, w,
                        intArrayOf(0xFF5FB4FF.toInt(), 0xFF1F66D1.toInt(), 0xFF0E3474.toInt()),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, bgPaint)
                val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, w * 0.52f,
                        0x55FFFFFF,
                        0x00FFFFFF,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(RectF(0f, 0f, w, w * 0.52f), sheenPaint)
            }
            CustomPackStyle.MONOCHROME_INK -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w, w,
                        intArrayOf(0xFF282B32.toInt(), 0xFF121418.toInt()),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, bgPaint)
            }
            CustomPackStyle.DARK_NEON -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w, w,
                        intArrayOf(0xFF1E222D.toInt(), 0xFF0E1016.toInt()),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, bgPaint)
            }
            CustomPackStyle.PASTEL_MINIMAL -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w, w,
                        intArrayOf(0xFFF6EFE6.toInt(), 0xFFE5DACCL.toInt()),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, bgPaint)
            }
            CustomPackStyle.TINT_WASH -> {
                val darkAccent = blendArgb(accentInt, 0xFF0D1118.toInt(), 0.45f)
                val lightAccent = blendArgb(accentInt, 0xFFFFFFFF.toInt(), 0.22f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w, w,
                        intArrayOf(lightAccent, accentInt, darkAccent),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, bgPaint)
            }
            CustomPackStyle.NONE -> Unit
        }

        // Rasterize real app icon centered inside frame
        val orig = drawableToBitmap(fallbackOriginal, targetPx)
        val scale = innerScale.coerceIn(0.50f, 0.94f)
        val innerPx = (targetPx * scale).toInt().coerceIn(1, targetPx)
        val pad = (targetPx - innerPx) / 2
        val iconDst = RectF(pad.toFloat(), pad.toFloat(), (pad + innerPx).toFloat(), (pad + innerPx).toFloat())

        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (style == CustomPackStyle.MONOCHROME_INK) {
            val cm = ColorMatrix().apply { setSaturation(0f) }
            iconPaint.colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.save()
        val innerCorner = innerPx * 0.24f
        val innerClip = Path().apply { addRoundRect(iconDst, innerCorner, innerCorner, Path.Direction.CW) }
        canvas.clipPath(innerClip)
        canvas.drawBitmap(orig, null, iconDst, iconPaint)
        canvas.restore()

        // Crisp glass rim
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (w * 0.025f).coerceAtLeast(1.5f)
            color = when (style) {
                CustomPackStyle.DARK_NEON -> accentInt
                CustomPackStyle.PASTEL_MINIMAL -> 0x44000000
                else -> 0x48FFFFFF
            }
        }
        canvas.drawRoundRect(
            RectF(1f, 1f, w - 1f, w - 1f),
            corner,
            corner,
            borderPaint
        )
        canvas.restore()
        return out
    }

    private fun drawableToBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val src = drawable.bitmap
            if (src.width == targetPx && src.height == targetPx) return src
            return Bitmap.createScaledBitmap(src, targetPx, targetPx, true)
        }
        val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, targetPx, targetPx)
        drawable.draw(canvas)
        return bmp
    }

    private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = (((c1 ushr 24) and 0xFF) * inv + ((c2 ushr 24) and 0xFF) * t).toInt().coerceIn(0, 255)
        val r = (((c1 ushr 16) and 0xFF) * inv + ((c2 ushr 16) and 0xFF) * t).toInt().coerceIn(0, 255)
        val g = (((c1 ushr 8) and 0xFF) * inv + ((c2 ushr 8) and 0xFF) * t).toInt().coerceIn(0, 255)
        val b = ((c1 and 0xFF) * inv + (c2 and 0xFF) * t).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)

    private fun defaultPackList(): List<CustomIconPackProfile> = listOf(
        CustomIconPackProfile(
            id = "custom_default",
            name = "My Custom Pack",
            globalStyle = CustomPackStyle.NONE,
            accentHex = 0xFF3E8BFFL,
            iconInnerScale = 0.74f,
            entries = emptyMap()
        )
    )
}
