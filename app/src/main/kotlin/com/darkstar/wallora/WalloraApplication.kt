package com.darkstar.wallora

import android.app.Application
import com.darkstar.wallora.data.FavoriteStore
import com.darkstar.wallora.data.ImageCacheManager
import com.darkstar.wallora.data.PreferencesStore
import com.darkstar.wallora.data.UpdateManager
import com.darkstar.wallora.data.UpdateNotificationHelper
import com.darkstar.wallora.data.WallpaperRepository

class WalloraApplication : Application() {
    val repository by lazy { WallpaperRepository(this) }
    val favorites by lazy { FavoriteStore(this) }
    val imageCache by lazy { ImageCacheManager(this) }
    val preferences by lazy { PreferencesStore(this) }

    override fun onCreate() {
        super.onCreate()
        UpdateNotificationHelper.createChannel(this)
        UpdateManager.enqueuePeriodicCheck(this)
    }
}
