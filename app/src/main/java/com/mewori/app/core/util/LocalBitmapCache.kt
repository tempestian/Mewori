package com.mewori.app.core.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LocalBitmapCache {

    private val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
        .toInt()
        .coerceIn(8 * 1024, 32 * 1024)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    suspend fun loadSampled(path: String, maxDimension: Int): Bitmap? {
        val key = "$path@$maxDimension"
        cache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while ((bounds.outWidth / sample) > maxDimension || (bounds.outHeight / sample) > maxDimension) {
                    sample *= 2
                }
                val decoded = BitmapFactory.decodeFile(
                    path,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
                if (decoded != null) {
                    cache.put(key, decoded)
                }
                decoded
            }.getOrNull()
        }
    }

    fun evictPath(path: String) {
        if (path.isBlank()) return
        val prefix = "$path@"
        cache.snapshot().keys.forEach { key ->
            if (key.startsWith(prefix)) {
                cache.remove(key)
            }
        }
    }

    fun evictAll() {
        cache.evictAll()
    }

    fun trimMemory(level: Int) {
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            cache.evictAll()
        } else {
            cache.trimToSize(maxKb / 2)
        }
    }
}
