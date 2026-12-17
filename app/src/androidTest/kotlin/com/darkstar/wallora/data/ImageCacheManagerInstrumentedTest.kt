package com.darkstar.wallora.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.request.CachePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImageCacheManagerInstrumentedTest {
    @Test
    fun imageRequestEnablesDiskAndNetworkCacheAndClearResetsSize() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheManager = ImageCacheManager(context)

        val request = cacheManager.imageRequest("https://example.com/wall.jpg")
        assertEquals(CachePolicy.ENABLED, request.memoryCachePolicy)
        assertEquals(CachePolicy.ENABLED, request.diskCachePolicy)
        assertEquals(CachePolicy.ENABLED, request.networkCachePolicy)

        val thumb = cacheManager.thumbnailRequest("https://example.com/wall.jpg", 360, 540)
        assertEquals(CachePolicy.ENABLED, thumb.memoryCachePolicy)
        assertEquals(coil3.size.Precision.INEXACT, thumb.precision)

        cacheManager.clear()
        val stats = cacheManager.stats()
        assertEquals(0L, stats.memoryHits)
        assertEquals(0L, stats.diskHits)
        assertEquals(0L, cacheManager.cacheSizeBytes())
        assertEquals("0 B", cacheManager.formattedSize())
        assertTrue(cacheManager.formattedBreakdown().startsWith("Disk 0 B"))
    }
}
