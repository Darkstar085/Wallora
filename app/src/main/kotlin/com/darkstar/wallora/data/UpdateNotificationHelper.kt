package com.darkstar.wallora.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.darkstar.wallora.MainActivity
import com.darkstar.wallora.R
import java.io.File

object UpdateNotificationHelper {
    private const val CHANNEL_ID = "app_updates"
    private const val AVAILABLE_ID = 2001
    private const val DOWNLOAD_ID = 2002
    private const val READY_ID = 2003

    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.update_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.update_channel_description)
                setShowBadge(true)
            },
        )
    }

    fun showUpdateAvailable(context: Context, update: AppUpdate) {
        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply { action = UpdateManager.ACTION_DOWNLOAD_UPDATE; flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = PendingIntent.getActivity(context, AVAILABLE_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        NotificationCompat.Builder(context, CHANNEL_ID).setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.update_notification_available_title))
            .setContentText(context.getString(R.string.update_notification_available_text, update.version))
            .setStyle(NotificationCompat.BigTextStyle().bigText(update.notes.joinToString("\n").ifBlank { context.getString(R.string.update_notification_available_fallback) }))
            .setContentIntent(pending).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_RECOMMENDATION).setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build().also { context.getSystemService(NotificationManager::class.java).notify(AVAILABLE_ID, it) }
    }

    fun showDownloadProgress(context: Context, fileName: String) {
        createChannel(context)
        NotificationCompat.Builder(context, CHANNEL_ID).setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.update_notification_downloading_title))
            .setContentText(fileName).setOngoing(true).setOnlyAlertOnce(true)
            .setProgress(0, 0, true).setCategory(NotificationCompat.CATEGORY_PROGRESS).build()
            .also { context.getSystemService(NotificationManager::class.java).notify(DOWNLOAD_ID, it) }
    }

    fun showUpdateReady(context: Context, tag: String, apk: File) {
        createChannel(context); context.getSystemService(NotificationManager::class.java).cancel(DOWNLOAD_ID)
        val intent = Intent(context, MainActivity::class.java).apply { action = UpdateManager.ACTION_INSTALL_UPDATE; putExtra("update_tag", tag); flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = PendingIntent.getActivity(context, READY_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        NotificationCompat.Builder(context, CHANNEL_ID).setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.update_notification_ready_title))
            .setContentText(context.getString(R.string.update_notification_ready_text))
            .setContentIntent(pending).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_STATUS).setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
            .also { context.getSystemService(NotificationManager::class.java).notify(READY_ID, it) }
    }

    fun showDownloadFailed(context: Context) {
        createChannel(context); context.getSystemService(NotificationManager::class.java).cancel(DOWNLOAD_ID)
        NotificationCompat.Builder(context, CHANNEL_ID).setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.update_notification_failed_title))
            .setContentText(context.getString(R.string.update_notification_failed_text)).setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR).build()
            .also { context.getSystemService(NotificationManager::class.java).notify(READY_ID, it) }
    }
}