package com.example.ui.transition

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream

data class CachedTransitionScreenshot(
    val filePath: String,
    val androidBitmap: Bitmap,
    val imageBitmap: ImageBitmap
)

class AppScreenshotCache {
    private val lock = Any()
    private val cache = LruCache<String, CachedTransitionScreenshot>(10)

    fun get(componentKey: String, expectedPath: String?): CachedTransitionScreenshot? {
        if (expectedPath.isNullOrBlank()) return null
        synchronized(lock) {
            val hit = cache.get(componentKey)
            if (hit != null && hit.filePath == expectedPath && !hit.androidBitmap.isRecycled) {
                return hit
            }
        }
        return null
    }

    fun getOrLoad(componentKey: String, filePath: String?): CachedTransitionScreenshot? {
        if (filePath.isNullOrBlank()) return null
        get(componentKey, filePath)?.let { return it }
        val file = File(filePath)
        if (!file.exists()) return null
        val decoded = decodeSampledFile(file, maxEdgePx = 1440) ?: return null
        val entry = CachedTransitionScreenshot(
            filePath = filePath,
            androidBitmap = decoded,
            imageBitmap = decoded.asImageBitmap()
        )
        synchronized(lock) {
            cache.put(componentKey, entry)
        }
        return entry
    }

    fun put(componentKey: String, filePath: String, bitmap: Bitmap): CachedTransitionScreenshot {
        val entry = CachedTransitionScreenshot(
            filePath = filePath,
            androidBitmap = bitmap,
            imageBitmap = bitmap.asImageBitmap()
        )
        synchronized(lock) {
            cache.put(componentKey, entry)
        }
        return entry
    }

    fun evict(componentKey: String) {
        synchronized(lock) {
            cache.remove(componentKey)
        }
    }

    fun syncWithMap(screenshots: Map<String, String>) {
        synchronized(lock) {
            val snapshotKeys = cache.snapshot().keys.toList()
            for (k in snapshotKeys) {
                val expected = screenshots[k]
                val cur = cache.get(k)
                if (expected.isNullOrBlank() || (cur != null && cur.filePath != expected)) {
                    cache.remove(k)
                }
            }
        }
        for ((key, path) in screenshots) {
            if (get(key, path) == null) {
                getOrLoad(key, path)
            }
        }
    }

    fun saveFromUri(
        context: Context,
        componentKey: String,
        uri: Uri,
        previousPath: String?
    ): String? {
        val dir = File(context.filesDir, "app_screenshots").apply { mkdirs() }
        val decoded = decodeSampledUri(context, uri, maxEdgePx = 1440) ?: return null
        val safeHash = componentKey.hashCode().toUInt().toString(16)
        val ext = if (decoded.hasAlpha()) "png" else "jpg"
        val outFile = File(dir, "ss_${safeHash}_${System.currentTimeMillis()}.$ext")
        val saved = try {
            FileOutputStream(outFile).use { fos ->
                if (ext == "png") {
                    decoded.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    decoded.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
            }
            true
        } catch (_: Throwable) {
            outFile.delete()
            false
        }
        if (!saved) return null

        deleteFileQuietly(previousPath, dir)
        put(componentKey, outFile.absolutePath, decoded)
        return outFile.absolutePath
    }

    fun deleteStoredFile(context: Context, componentKey: String, filePath: String?) {
        evict(componentKey)
        val dir = File(context.filesDir, "app_screenshots")
        deleteFileQuietly(filePath, dir)
    }

    private fun deleteFileQuietly(path: String?, expectedDir: File) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            if (f.exists() && f.parentFile?.canonicalPath == expectedDir.canonicalPath) {
                f.delete()
            }
        } catch (_: Throwable) {
        }
    }

    private fun decodeSampledFile(file: File, maxEdgePx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > maxEdgePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeSampledUri(context: Context, uri: Uri, maxEdgePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width.coerceAtLeast(1)
                    val h = info.size.height.coerceAtLeast(1)
                    val maxDim = maxOf(w, h)
                    if (maxDim > maxEdgePx) {
                        val scale = maxEdgePx.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } catch (_: Throwable) {
            }
        }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > maxEdgePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: Throwable) {
            null
        }
    }
}
