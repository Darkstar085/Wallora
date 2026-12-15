package com.darkstar.wallora.data

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class UpdateCheckWorker(context: android.content.Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val update = UpdateManager.findLatestUpdate() ?: return Result.success()
        UpdateManager.savePendingUpdate(applicationContext, update)
        val allowed = android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed && !UpdateManager.wasNotified(applicationContext, update.tag)) {
            UpdateNotificationHelper.showUpdateAvailable(applicationContext, update)
            UpdateManager.markNotified(applicationContext, update.tag)
        }
        Result.success()
    } catch (_: Exception) { Result.retry() }
}

class UpdateDownloadWorker(context: android.content.Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    companion object {
        const val KEY_TAG = "tag"
        const val KEY_URL = "url"
        const val KEY_FILE = "file"
        const val KEY_DIGEST = "digest"
    }

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        val fileName = inputData.getString(KEY_FILE) ?: return Result.failure()
        val tag = inputData.getString(KEY_TAG) ?: return Result.failure()
        val expectedDigest = inputData.getString(KEY_DIGEST)
        return try {
            UpdateNotificationHelper.showDownloadProgress(applicationContext, fileName)
            val updatesDir = File(applicationContext.filesDir, "updates").apply { mkdirs() }
            val apk = File(updatesDir, fileName)
            val tempApk = File(updatesDir, "$fileName.tmp")
            download(url, tempApk)
            if (!expectedDigest.isNullOrBlank() && !verifyDigest(tempApk, expectedDigest)) {
                tempApk.delete()
                error("Downloaded update failed integrity verification")
            }
            check(tempApk.renameTo(apk)) { "Could not finalize downloaded update" }
            UpdateNotificationHelper.showUpdateReady(applicationContext, tag, apk)
            Result.success()
        } catch (_: Exception) {
            UpdateNotificationHelper.showDownloadFailed(applicationContext)
            Result.retry()
        }
    }

    private fun download(url: String, destination: File) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.android.package-archive")
            .build()
        NetworkClient.client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Download failed: ${response.code}" }
            val body = response.body ?: error("Download returned an empty response")
            body.byteStream().use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
        }
    }

    private fun verifyDigest(file: File, expected: String): Boolean {
        val expectedHash = expected.substringAfter("sha256:", expected).lowercase()
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) { val read = input.read(buffer); if (read < 0) break; digest.update(buffer, 0, read) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == expectedHash
    }
}