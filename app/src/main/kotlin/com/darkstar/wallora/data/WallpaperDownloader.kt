package com.darkstar.wallora.data

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.net.toUri
import com.darkstar.wallora.model.Wallpaper
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class WallpaperDownloadProgress(
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val percent: Int = 0,
    val attempt: Int = 1,
)

class WallpaperDownloader(
    private val context: Context,
    private val client: OkHttpClient = NetworkClient.client,
) {
    suspend fun download(
        wallpaper: Wallpaper,
        customTreeUri: String?,
        onProgress: (WallpaperDownloadProgress) -> Unit = {},
    ): Result<Uri> = withContext(Dispatchers.IO) {
        if (!activeDownloads.add(wallpaper.id)) {
            return@withContext Result.failure(IllegalStateException("Download already in progress"))
        }
        val partFile = partFileFor(wallpaper)
        try {
            downloadWithRetries(wallpaper, partFile, onProgress)
            val resolver = context.contentResolver
            val uri = customTreeUri?.let { saveToTree(resolver, it.toUri(), wallpaper, partFile) }
                ?: saveToPictures(resolver, wallpaper, partFile)
                ?: error("Unable to create a download destination")
            partFile.delete()
            Result.success(uri)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Result.failure(error)
        } finally {
            activeDownloads.remove(wallpaper.id)
        }
    }

    private suspend fun downloadWithRetries(
        wallpaper: Wallpaper,
        partFile: File,
        onProgress: (WallpaperDownloadProgress) -> Unit,
    ) {
        partFile.parentFile?.mkdirs()
        var lastError: Throwable? = null
        for (attempt in 1..MAX_RETRIES) {
            currentCoroutineContext().ensureActive()
            try {
                downloadToPartFile(wallpaper.url, partFile, attempt, onProgress)
                return
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: NonRetryableHttpException) {
                throw error
            } catch (error: Throwable) {
                lastError = error
                if (attempt == MAX_RETRIES) break
                delay(RETRY_BACKOFF_MS[attempt - 1])
            }
        }
        throw lastError ?: IOException("Wallpaper download failed")
    }

    private suspend fun downloadToPartFile(
        url: String,
        partFile: File,
        attempt: Int,
        onProgress: (WallpaperDownloadProgress) -> Unit,
    ) {
        val existingBytes = partFile.takeIf { it.isFile }?.length() ?: 0L
        val requestBuilder = Request.Builder().url(url)
        if (existingBytes > 0L) {
            requestBuilder.header("Range", "bytes=$existingBytes-")
        }

        val call = client.newCall(requestBuilder.build())
        try {
            call.execute().use { response ->
                currentCoroutineContext().ensureActive()
                if (response.code == 416 && existingBytes > 0L) {
                    partFile.delete()
                    throw IOException("Range mismatch; retrying from start")
                }
                if (!response.isSuccessful) {
                    if (response.code in 400..499 && response.code != 408 && response.code != 429) {
                        throw NonRetryableHttpException("Wallpaper download failed: HTTP ${response.code}")
                    }
                    throw IOException("Wallpaper download failed: HTTP ${response.code}")
                }

                val isResume = response.code == 206 && existingBytes > 0L
                val body = response.body ?: throw IOException("Wallpaper download returned an empty response")
                val contentLength = body.contentLength()
                val totalBytes = when {
                    isResume && contentLength > 0L -> existingBytes + contentLength
                    !isResume && contentLength > 0L -> contentLength
                    else -> parseContentRangeTotal(response.header("Content-Range"))
                }

                var downloaded = if (isResume) existingBytes else 0L
                if (!isResume && existingBytes > 0L) {
                    partFile.delete()
                }

                onProgress(
                    WallpaperDownloadProgress(
                        bytesDownloaded = downloaded,
                        totalBytes = totalBytes,
                        percent = computePercent(downloaded, totalBytes),
                        attempt = attempt,
                    ),
                )

                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                body.byteStream().use { input ->
                    FileOutputStream(partFile, isResume).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(
                                WallpaperDownloadProgress(
                                    bytesDownloaded = downloaded,
                                    totalBytes = totalBytes,
                                    percent = computePercent(downloaded, totalBytes),
                                    attempt = attempt,
                                ),
                            )
                        }
                        output.flush()
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            call.cancel()
            throw cancelled
        }
    }

    private fun saveToPictures(resolver: ContentResolver, wallpaper: Wallpaper, source: File): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, wallpaper.filename)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType(wallpaper.format))
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wallora")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: error("Unable to open output")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            uri
        } catch (error: Throwable) {
            resolver.delete(uri, null, null)
            throw error
        }
    }

    private fun saveToTree(resolver: ContentResolver, treeUri: Uri, wallpaper: Wallpaper, source: File): Uri? {
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
        val uri = DocumentsContract.createDocument(resolver, documentUri, mimeType(wallpaper.format), wallpaper.filename) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: error("Unable to open output")
            uri
        } catch (error: Throwable) {
            DocumentsContract.deleteDocument(resolver, uri)
            throw error
        }
    }

    private fun partFileFor(wallpaper: Wallpaper): File {
        val safeId = wallpaper.id.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(File(context.cacheDir, PARTS_DIR), "$safeId.part")
    }

    private fun parseContentRangeTotal(header: String?): Long =
        header?.substringAfterLast('/')?.toLongOrNull() ?: -1L

    private fun computePercent(downloaded: Long, total: Long): Int =
        if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0

    private fun mimeType(format: String): String = when (format.lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        else -> "image/*"
    }

    private class NonRetryableHttpException(message: String) : IOException(message)

    companion object {
        private const val PARTS_DIR = "download_parts"
        private const val MAX_RETRIES = 3
        private val RETRY_BACKOFF_MS = longArrayOf(500L, 1200L, 2500L)
        private val activeDownloads = ConcurrentHashMap.newKeySet<String>()

        fun isDownloading(wallpaperId: String): Boolean = wallpaperId in activeDownloads
    }
}
