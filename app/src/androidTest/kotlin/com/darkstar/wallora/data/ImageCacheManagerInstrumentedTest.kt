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

        cacheManager.clear()
        assertEquals(0L, cacheManager.cacheSizeBytes())
        assertEquals("0 B", cacheManager.formattedSize())
        assertTrue(cacheManager.formattedBreakdown().startsWith("Disk 0 B"))
    }
}
