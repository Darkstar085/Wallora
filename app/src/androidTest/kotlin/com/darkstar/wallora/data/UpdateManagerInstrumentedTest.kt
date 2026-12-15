package com.darkstar.wallora.data

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import com.darkstar.wallora.BuildConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class UpdateManagerInstrumentedTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        UpdateManager.clearPendingUpdate(context)
        context.getSharedPreferences("app_updates", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        UpdateManager.clearPendingUpdate(context)
        context.getSharedPreferences("app_updates", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun pendingUpdateIsReturnedWhenNewerAndClearedWhenNotNewer() {
        val newer = AppUpdate(
            tag = "v99.0",
            version = "99.0",
            name = "Wallora 99.0",
            notes = listOf("New features"),
            downloadUrl = "https://example.com/wallora.apk",
            fileName = "Wallora_v99.0.apk",
            size = 1024L,
            digest = null,
            releaseDate = "Dec 15, 2026",
        )
        UpdateManager.savePendingUpdate(context, newer)
        assertEquals("99.0", UpdateManager.getPendingUpdate(context)?.version)

        val current = newer.copy(tag = "v${BuildConfig.VERSION_NAME}", version = BuildConfig.VERSION_NAME)
        UpdateManager.savePendingUpdate(context, current)
        assertNull(UpdateManager.getPendingUpdate(context))
    }

    @Test
    fun downloadedUpdateRequiresNonEmptyApkAndClearDeletesIt() {
        val update = AppUpdate(
            tag = "v99.0",
            version = "99.0",
            name = "Wallora 99.0",
            notes = emptyList(),
            downloadUrl = "https://example.com/wallora.apk",
            fileName = "Wallora_v99.0.apk",
            size = 5L,
            digest = null,
            releaseDate = null,
        )
        UpdateManager.savePendingUpdate(context, update)
        assertNull(UpdateManager.getDownloadedUpdate(context))

        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, update.fileName)
        apkFile.writeBytes(byteArrayOf(1, 2, 3, 4))
        assertNotNull(UpdateManager.getDownloadedUpdate(context))

        UpdateManager.clearPendingUpdate(context)
        assertFalse(apkFile.exists())
        assertNull(UpdateManager.getPendingUpdate(context))
    }

    @Test
    fun notificationChannelAndNotifiedFlagWork() {
        UpdateNotificationHelper.createChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(nm.getNotificationChannel("app_updates"))

        assertFalse(UpdateManager.wasNotified(context, "v99.0"))
        UpdateManager.markNotified(context, "v99.0")
        assertTrue(UpdateManager.wasNotified(context, "v99.0"))
    }

    @Test
    fun enqueuePeriodicCheckSchedulesWork() {
        UpdateManager.enqueuePeriodicCheck(context)
        val infos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork("release_update_check")
            .get()
        assertTrue(infos.isNotEmpty())
    }
}
