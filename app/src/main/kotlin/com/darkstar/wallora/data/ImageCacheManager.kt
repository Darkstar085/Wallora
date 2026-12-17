package com.darkstar.wallora.data

import android.content.Context
import android.os.SystemClock
import coil3.EventListener
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import coil3.size.Precision
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import okio.Path.Companion.toPath

data class CacheStats(
    val memoryHits: Long,
    val diskHits: Long,
    val networkLoads: Long,
    val decodeCount: Long,
    val avgDecodeTimeMs: Double,
    val hitRatePercent: Float,
    val diskCacheBytes: Long,
    val memoryCacheBytes: Long,
)

class ImageCacheManager(
    private val context: Context,
) {
    private val memoryHits = AtomicLong(0L)
    private val diskHits = AtomicLong(0L)
    private val networkLoads = AtomicLong(0L)
    private val decodeCount = AtomicLong(0L)
    private val totalDecodeTimeMs = AtomicLong(0L)
    private val decodeStartTimes = ConcurrentHashMap<ImageRequest, Long>()

    private val diskCache: DiskCache by lazy {
        DiskCache.Builder()
            .directory(context.cacheDir.resolve(CACHE_DIRECTORY).absolutePath.toPath())
            .maxSizeBytes(MAX_CACHE_SIZE_BYTES)
            .build()
    }

    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { NetworkClient.client }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache(diskCache)
            .eventListener(object : EventListener() {
                override fun decodeStart(request: ImageRequest, decoder: Decoder, options: Options) {
                    decodeStartTimes[request] = SystemClock.elapsedRealtime()
                }

                override fun decodeEnd(
                    request: ImageRequest,
                    decoder: Decoder,
                    options: Options,
                    result: DecodeResult?,
                ) {
                    val start = decodeStartTimes.remove(request) ?: return
                    decodeCount.incrementAndGet()
                    totalDecodeTimeMs.addAndGet((SystemClock.elapsedRealtime() - start).coerceAtLeast(0L))
                }

                override fun onSuccess(request: ImageRequest, result: SuccessResult) {
                    decodeStartTimes.remove(request)
                    when (result.dataSource) {
                        DataSource.MEMORY_CACHE, DataSource.MEMORY -> memoryHits.incrementAndGet()
                        DataSource.DISK -> diskHits.incrementAndGet()
                        DataSource.NETWORK -> networkLoads.incrementAndGet()
                    }
                }

                override fun onCancel(request: ImageRequest) {
                    decodeStartTimes.remove(request)
                }

                override fun onError(request: ImageRequest, result: coil3.request.ErrorResult) {
                    decodeStartTimes.remove(request)
                }
            })
            .build()
    }

    fun diskCacheSizeBytes(): Long = diskCache.size

    fun memoryCacheSizeBytes(): Long = imageLoader.memoryCache?.size ?: 0L

    fun cacheSizeBytes(): Long = diskCacheSizeBytes() + catalogCacheFile().takeIf { it.isFile }?.length().let { it ?: 0L }

    fun stats(): CacheStats {
        val mem = memoryHits.get()
        val disk = diskHits.get()
        val net = networkLoads.get()
        val total = mem + disk + net
        val decodes = decodeCount.get()
        return CacheStats(
            memoryHits = mem,
            diskHits = disk,
            networkLoads = net,
            decodeCount = decodes,
            avgDecodeTimeMs = if (decodes > 0L) totalDecodeTimeMs.get().toDouble() / decodes else 0.0,
            hitRatePercent = if (total > 0L) ((mem + disk) * 100f) / total else 0f,
            diskCacheBytes = diskCacheSizeBytes(),
            memoryCacheBytes = memoryCacheSizeBytes(),
        )
    }

    fun clear() {
        imageLoader.memoryCache?.clear()
        diskCache.clear()
        catalogCacheFile().delete()
        memoryHits.set(0L)
        diskHits.set(0L)
        networkLoads.set(0L)
        decodeCount.set(0L)
        totalDecodeTimeMs.set(0L)
        decodeStartTimes.clear()
    }

    fun imageRequest(url: String): ImageRequest = ImageRequest.Builder(context)
        .data(url)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .build()

    fun thumbnailRequest(url: String, widthPx: Int, heightPx: Int): ImageRequest = ImageRequest.Builder(context)
        .data(url)
        .size(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1))
        .precision(Precision.INEXACT)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .build()

    fun preload(url: String): Disposable = imageLoader.enqueue(imageRequest(url))

    fun preloadThumbnail(url: String, widthPx: Int, heightPx: Int): Disposable =
        imageLoader.enqueue(thumbnailRequest(url, widthPx, heightPx))

    fun formattedSize(): String = formatBytes(cacheSizeBytes())

    fun formattedBreakdown(): String {
        val s = stats()
        val total = s.memoryHits + s.diskHits + s.networkLoads
        val base = "Disk ${formatBytes(cacheSizeBytes())} · RAM ${formatBytes(memoryCacheSizeBytes())}"
        return if (total > 0L) "$base · ${s.hitRatePercent.toInt()}% hits" else base
    }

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
