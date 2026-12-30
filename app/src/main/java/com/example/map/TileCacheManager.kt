package com.example.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Fetches and caches CartoDB Dark Matter (dark_all) and Positron (light_all) map tiles
 * (no API key required) with in-memory LRU and on-disk caching for smooth offline-resilient rendering.
 */
class TileCacheManager(context: Context) {
    private val cacheDir = File(context.applicationContext.cacheDir, "carto_tiles").apply {
        mkdirs()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LruCache<String, Bitmap>(96) {}
    private val failedKeys = mutableSetOf<String>()

    fun getFromMemory(z: Int, x: Int, y: Int, isDarkMode: Boolean = true): Bitmap? {
        return memoryCache.get(key(z, x, y, isDarkMode))
    }

    suspend fun loadTile(z: Int, x: Int, y: Int, isDarkMode: Boolean = true): Bitmap? {
        val k = key(z, x, y, isDarkMode)
        memoryCache.get(k)?.let { return it }
        synchronized(failedKeys) {
            if (failedKeys.contains(k)) return null
        }

        val style = if (isDarkMode) "dark_all" else "light_all"
        return withContext(Dispatchers.IO) {
            val diskFile = File(cacheDir, "${style}_${z}_${x}_${y}.png")
            if (diskFile.exists() && diskFile.length() > 0L) {
                BitmapFactory.decodeFile(diskFile.absolutePath)?.let { bmp ->
                    memoryCache.put(k, bmp)
                    return@withContext bmp
                }
            }

            try {
                val subdomain = when ((x + y) and 3) {
                    0 -> "a"
                    1 -> "b"
                    2 -> "c"
                    else -> "d"
                }
                val url = "https://${subdomain}.basemaps.cartocdn.com/$style/$z/$x/$y.png"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "GoonjRadarAndroid/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        synchronized(failedKeys) { failedKeys.add(k) }
                        return@withContext null
                    }
                    val bytes = response.body?.bytes() ?: return@withContext null
                    diskFile.writeBytes(bytes)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                        memoryCache.put(k, bmp)
                    }
                }
            } catch (_: Exception) {
                synchronized(failedKeys) { failedKeys.add(k) }
                null
            }
        }
    }

    fun clearFailedCache() {
        synchronized(failedKeys) { failedKeys.clear() }
    }

    private fun key(z: Int, x: Int, y: Int, isDarkMode: Boolean): String =
        "${if (isDarkMode) "d" else "l"}/$z/$x/$y"
}
