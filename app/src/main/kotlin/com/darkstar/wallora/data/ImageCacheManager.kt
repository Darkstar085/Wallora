package com.darkstar.wallora.data

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import java.io.File
import java.util.Locale
import okio.Path.Companion.toPath

class ImageCacheManager(
    private val context: Context,
) {
    private val diskCache: DiskCache by lazy {
        DiskCache.Builder()
            .directory(context.cacheDir.resolve(CACHE_DIRECTORY).absolutePath.toPath())
            .maxSizeBytes(MAX_CACHE_SIZE_BYTES)
            .build()
    }

    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache(diskCache)
            .build()
    }

    fun diskCacheSizeBytes(): Long = diskCache.size

    fun memoryCacheSizeBytes(): Long = imageLoader.memoryCache?.size ?: 0L

    fun cacheSizeBytes(): Long = diskCacheSizeBytes() + catalogCacheFile().takeIf { it.isFile }?.length().let { it ?: 0L }

    fun clear() {
        imageLoader.memoryCache?.clear()
        diskCache.clear()
        catalogCacheFile().delete()
    }

    fun imageRequest(url: String): ImageRequest = ImageRequest.Builder(context)
        .data(url)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .build()

    fun formattedSize(): String = formatBytes(cacheSizeBytes())

    fun formattedBreakdown(): String =
        "Disk ${formatBytes(cacheSizeBytes())} · RAM ${formatBytes(memoryCacheSizeBytes())}"

    private fun catalogCacheFile(): File = File(context.filesDir, "wallpapers.json")

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB")
        var value = bytes.toDouble()
        var unitIndex = -1
        while (value >= 1024 && unitIndex < units.lastIndex) {
            value /= 1024
            unitIndex++
        }
        return String.format(Locale.US, "%.1f %s", value, units[unitIndex])
    }

    companion object {
        private const val CACHE_DIRECTORY = "wallpaper_image_cache"
        private const val MAX_CACHE_SIZE_BYTES = 150L * 1024 * 1024
    }
}
