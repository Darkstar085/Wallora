package com.darkstar.wallora.data

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class WallpaperRepositoryInstrumentedTest {
    private val repository by lazy {
        WallpaperRepository(ApplicationProvider.getApplicationContext<Context>())
    }

    @Test
    fun parsesValidWallpapersAndSkipsMalformedEntries() {
        val json = """
            {
              "version": 1,
              "wallpapers": [
                {
                  "id": "abc123",
                  "title": "Abstract Wave",
                  "category": "Abstract",
                  "width": 1080,
                  "height": 2400,
                  "format": "webp",
                  "path": "Mobile/Abstract/abstract-abc123.webp",
                  "url": "https://example.com/abstract-abc123.webp",
                  "file_size_bytes": 12345
                },
                {
                  "id": "broken"
                }
              ]
            }
        """.trimIndent()

        val result = repository.parse(json)
        assertEquals(1, result.size)
        val item = result.first()
        assertEquals("abc123", item.id)
        assertEquals("abstract-abc123.webp", item.filename)
        assertEquals(12345L, item.fileSizeBytes)
        assertNull(item.addedAt)
    }

    @Test
    fun rejectsCatalogWithOnlyInvalidEntries() {
        val json = """{"version": 1, "wallpapers": [{"id": "missing_fields"}]}"""
        assertThrows(IllegalStateException::class.java) {
            repository.parse(json)
        }
    }

    private fun isolatedContext(): Pair<Context, File> {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(base.cacheDir, "repo_test_${System.nanoTime()}").apply { mkdirs() }
        val wrapper = object : ContextWrapper(base) {
            override fun getFilesDir(): File = tempDir
        }
        return wrapper to tempDir
    }

    @Test
    fun fallsBackToDiskCacheWhenNetworkFails() = runBlocking {
        val (context, tempDir) = isolatedContext()
        try {
        val cacheFile = File(context.filesDir, "wallpapers.json")
        cacheFile.writeText(
            """
                {
                  "version": 1,
                  "wallpapers": [
                    {
                      "id": "cached-1",
                      "title": "Cached Wall",
                      "category": "Minimal",
                      "width": 1080,
                      "height": 1920,
                      "format": "jpg",
                      "path": "Mobile/Minimal/minimal-cached1.jpg",
                      "url": "https://example.com/minimal-cached1.jpg"
                    }
                  ]
                }
            """.trimIndent()
        )
        val offlineClient = OkHttpClient.Builder()
            .addInterceptor { throw IOException("offline") }
            .build()
        val offlineRepo = WallpaperRepository(context, offlineClient)

        val result = offlineRepo.getWallpapers(forceRefresh = true)
        assertTrue(result.isSuccess)
        assertEquals(listOf("cached-1"), result.getOrThrow().map { it.id })
        } finally { tempDir.deleteRecursively() }
    }

    @Test
    fun sessionWallpapersDoNotReloadOrReshuffleAcrossCalls() = runBlocking {
        val (context, tempDir) = isolatedContext()
        try {
        val entries = (1..12).joinToString(",") { i ->
            """{"id":"w$i","title":"Wall $i","category":"Abstract","width":1080,"height":1920,"format":"jpg","path":"Mobile/Abstract/w$i.jpg","url":"https://example.com/w$i.jpg"}"""
        }
        File(context.filesDir, "wallpapers.json").writeText("""{"version":1,"wallpapers":[$entries]}""")
        var networkCalls = 0
        val countingOfflineClient = OkHttpClient.Builder()
            .addInterceptor {
                networkCalls++
                throw IOException("offline")
            }
            .build()
        val repo = WallpaperRepository(context, countingOfflineClient)

        val first = repo.getSessionWallpapers().getOrThrow().map { it.id }
        val second = repo.getSessionWallpapers().getOrThrow().map { it.id }
        assertEquals(0, networkCalls)
        assertEquals(first, second)
        assertEquals(first, repo.peekSessionWallpapers()?.map { it.id })

        val refreshed = repo.getSessionWallpapers(forceRefresh = true).getOrThrow().map { it.id }
        assertEquals(1, networkCalls)
        assertEquals(first.toSet(), refreshed.toSet())
        } finally { tempDir.deleteRecursively() }
    }
}
