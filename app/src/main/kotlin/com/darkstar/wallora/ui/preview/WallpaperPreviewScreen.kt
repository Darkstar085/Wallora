package com.darkstar.wallora.ui.preview

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import com.darkstar.wallora.ui.components.PermissionPromptDialog
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.core.content.ContextCompat
import com.darkstar.wallora.R
import com.darkstar.wallora.data.NotificationHelper
import com.darkstar.wallora.data.PreferencesStore
import com.darkstar.wallora.data.WallpaperApplier
import com.darkstar.wallora.data.WallpaperDownloadProgress
import com.darkstar.wallora.data.WallpaperDownloader
import com.darkstar.wallora.data.WallpaperRepository
import com.darkstar.wallora.model.Wallpaper
import com.darkstar.wallora.model.WallpaperTarget
import com.darkstar.wallora.ui.components.LocalImageCacheManager
import com.darkstar.wallora.ui.components.WalloraGlassDialog
import com.darkstar.wallora.ui.components.WallpaperImage
import com.darkstar.wallora.ui.theme.LocalGlassBackdrop
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun WallpaperPreviewScreen(wallpaper: Wallpaper, isFavorite: Boolean, preferences: PreferencesStore, repository: WallpaperRepository, onBack: () -> Unit, onToggleFavorite: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var wallpapers by remember { mutableStateOf(listOf(wallpaper)) }
    var favorite by remember(wallpaper.id, isFavorite) { mutableStateOf(isFavorite) }
    var applying by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(WallpaperDownloadProgress()) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            delay(3000L)
            resultMessage = null
        }
    }
    var showTargetDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showOverlay by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(Unit) { repository.getWallpapers().onSuccess { if (it.isNotEmpty()) wallpapers = it } }
    val pagerState = rememberPagerState(pageCount = { wallpapers.size })
    LaunchedEffect(wallpapers) {
        val target = wallpapers.indexOfFirst { it.id == wallpaper.id }.coerceAtLeast(0)
        if (target != pagerState.currentPage) pagerState.scrollToPage(target)
    }
    val currentWallpaper = wallpapers.getOrElse(pagerState.currentPage) { wallpaper }
    val imageCache = LocalImageCacheManager.current

    DisposableEffect(pagerState.currentPage, wallpapers) {
        val disposables = if (wallpapers.size > 1) {
            listOf(pagerState.currentPage - 1, pagerState.currentPage + 1)
                .filter { it in wallpapers.indices && it != pagerState.currentPage }
                .map { idx -> imageCache.preload(wallpapers[idx].url) }
        } else {
            emptyList()
        }
        onDispose { disposables.forEach { it.dispose() } }
    }

    fun performDownload() {
        if (downloading || WallpaperDownloader.isDownloading(currentWallpaper.id)) return
        downloading = true
        downloadProgress = WallpaperDownloadProgress()
        resultMessage = null
        downloadJob = scope.launch {
            try {
                WallpaperDownloader(context).download(currentWallpaper, preferences.downloadLocationUri) { progress ->
                    downloadProgress = progress
                }.onSuccess { uri ->
                    resultMessage = context.getString(R.string.saved_wallpaper, currentWallpaper.filename)
                    NotificationHelper.showDownloadComplete(context, uri, currentWallpaper.filename)
                }.onFailure { resultMessage = it.message ?: context.getString(R.string.couldnt_download_wallpaper) }
            } catch (_: CancellationException) {
                resultMessage = context.getString(R.string.download_cancelled)
            } finally {
                downloading = false
                downloadJob = null
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
    }

    var showNotificationRationale by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { performDownload() }

    fun downloadWallpaper() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            showNotificationRationale = true
        } else {
            performDownload()
        }
    }

    BackHandler { onBack() }

    fun applyWallpaper(target: WallpaperTarget) {
        if (applying) return
        applying = true
        resultMessage = null
        showTargetDialog = false
        scope.launch {
            WallpaperApplier(context).apply(currentWallpaper.url, target)
                .onSuccess { resultMessage = context.getString(R.string.wallpaper_applied, target.label(context)) }
                .onFailure { resultMessage = it.message ?: context.getString(R.string.couldnt_apply_wallpaper) }
            applying = false
        }
    }

    val previewBackdrop = rememberGlassBackdrop()

    CompositionLocalProvider(LocalGlassBackdrop provides previewBackdrop) {
    Surface(Modifier.fillMaxSize(), color = colorResource(R.color.preview_background)) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(state = pagerState, userScrollEnabled = zoomScale == 1f, modifier = Modifier.fillMaxSize().glassBackdrop(previewBackdrop)) { page ->
                WallpaperImage(
                    wallpapers[page],
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                        .pointerInput(page) {
                            detectTapGestures(
                                onTap = { showOverlay = !showOverlay },
                                onDoubleTap = { zoomScale = if (zoomScale > 1f) 1f else 2f },
                            )
                        },
                    ContentScale.Crop,
                )
            }
            AnimatedVisibility(
                visible = showOverlay,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.fillMaxSize(),
            ) {
            Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(colorResource(R.color.transparent), colorResource(R.color.preview_overlay)))).padding(dimensionResource(R.dimen.preview_content_padding))) {
                Column {
                    val liquidGlass = LocalLiquidGlassEnabled.current
                    val actionBg = if (liquidGlass) androidx.compose.ui.graphics.Color.Transparent else colorResource(R.color.favorite_button_light_scrim)
                    Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.preview_button_spacing)), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { showTargetDialog = true },
                            enabled = !applying && !downloading,
                            colors = if (liquidGlass) {
                                ButtonDefaults.buttonColors(
                                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                    contentColor = colorResource(R.color.preview_text),
                                    disabledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                    disabledContentColor = colorResource(R.color.preview_text).copy(alpha = 0.5f),
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.weight(1f).walloraGlass(glass = Glass.Regular.interactive()),
                        ) { if (applying) CircularProgressIndicator(modifier = Modifier.size(dimensionResource(R.dimen.preview_button_icon_size)), strokeWidth = dimensionResource(R.dimen.progress_stroke_width)) else Text(stringResource(R.string.set_wallpaper)) }
                        IconButton(
                            onClick = { if (downloading) cancelDownload() else downloadWallpaper() },
                            modifier = Modifier.size(dimensionResource(R.dimen.preview_favorite_size)).walloraGlass(CircleShape, Glass.Clear.dimmed().interactive()).background(actionBg, CircleShape),
                        ) {
                            if (downloading) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (downloadProgress.totalBytes > 0L) {
                                        CircularProgressIndicator(
                                            progress = { (downloadProgress.percent / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.size(dimensionResource(R.dimen.preview_button_icon_size) + 8.dp),
                                            strokeWidth = dimensionResource(R.dimen.progress_stroke_width),
                                            color = colorResource(R.color.preview_text),
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(dimensionResource(R.dimen.preview_button_icon_size) + 8.dp),
                                            strokeWidth = dimensionResource(R.dimen.progress_stroke_width),
                                            color = colorResource(R.color.preview_text),
                                        )
                                    }
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cancel_download),
                                        tint = colorResource(R.color.preview_text),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            } else {
                                Icon(Icons.Outlined.Download, contentDescription = stringResource(R.string.download), tint = colorResource(R.color.preview_text))
                            }
                        }
                        IconButton(onClick = { showInfoDialog = true }, modifier = Modifier.size(dimensionResource(R.dimen.preview_favorite_size)).walloraGlass(CircleShape, Glass.Clear.dimmed().interactive()).background(actionBg, CircleShape)) { Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.info), tint = colorResource(R.color.preview_text)) }
                        IconButton(onClick = { favorite = !favorite; onToggleFavorite(currentWallpaper.id) }, modifier = Modifier.size(dimensionResource(R.dimen.preview_favorite_size)).walloraGlass(CircleShape, Glass.Clear.dimmed().interactive()).background(actionBg, CircleShape)) {
                            AnimatedContent(
                                targetState = favorite,
                                transitionSpec = { (fadeIn(tween(180)) + scaleIn(initialScale = 0.82f, animationSpec = tween(180))) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120))) },
                                label = "previewFavIcon",
                            ) { isFav ->
                                Icon(if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = stringResource(R.string.favorite), tint = colorResource(R.color.preview_text))
                            }
                        }
                    }
                    resultMessage?.let { Spacer(Modifier.size(dimensionResource(R.dimen.tiny_spacing))); Text(it, color = colorResource(R.color.preview_text), style = MaterialTheme.typography.bodySmall) }
                }
            }
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(dimensionResource(R.dimen.preview_back_padding)).walloraGlass(CircleShape, Glass.Clear.dimmed().interactive()).background(if (LocalLiquidGlassEnabled.current) androidx.compose.ui.graphics.Color.Transparent else colorResource(R.color.favorite_scrim), CircleShape)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back), tint = colorResource(R.color.preview_text)) }
            }
            }
        }
    }

    if (showTargetDialog) {
        WalloraGlassDialog(onDismiss = { showTargetDialog = false }) {
            Text(stringResource(R.string.set_wallpaper), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(dimensionResource(R.dimen.small_spacing)))
            WallpaperTarget.entries.forEach { target ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { applyWallpaper(target) }
                        .padding(vertical = dimensionResource(R.dimen.settings_dialog_row_padding)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(target.label(context), Modifier.padding(start = dimensionResource(R.dimen.settings_dialog_label_padding)))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = { showTargetDialog = false },
                    border = BorderStroke(0.75.dp, LocalContentColor.current.copy(alpha = 0.28f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalContentColor.current),
                    shape = CircleShape,
                ) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
    if (showInfoDialog) {
        WalloraGlassDialog(onDismiss = { showInfoDialog = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.tiny_spacing))) {
                Text(stringResource(R.string.filename_label, currentWallpaper.filename))
                Text(stringResource(R.string.dimensions_label, currentWallpaper.width, currentWallpaper.height))
                Text(stringResource(R.string.file_size_label, formatBytes(currentWallpaper.fileSizeBytes)))
                Text(stringResource(R.string.format_label, currentWallpaper.format.uppercase(Locale.US)))
            }
            Spacer(Modifier.size(dimensionResource(R.dimen.small_spacing)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = { showInfoDialog = false },
                    border = BorderStroke(0.75.dp, LocalContentColor.current.copy(alpha = 0.28f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalContentColor.current),
                    shape = CircleShape,
                ) { Text(stringResource(R.string.close)) }
            }
        }
    }
    if (showNotificationRationale) {
        PermissionPromptDialog(
            icon = Icons.Outlined.Notifications,
            title = stringResource(R.string.permission_notifications_title),
            description = stringResource(R.string.permission_notifications_desc),
            onAllow = {
                showNotificationRationale = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    performDownload()
                }
            },
            onDismiss = {
                showNotificationRationale = false
                performDownload()
            },
        )
    }
    }
}

private fun formatBytes(bytes: Long): String { if (bytes <= 0) return "Unknown"; if (bytes < 1024) return "$bytes B"; val units = arrayOf("KB", "MB", "GB"); var value = bytes.toDouble(); var index = -1; while (value >= 1024 && index < units.lastIndex) { value /= 1024; index++ }; return String.format(Locale.US, "%.1f %s", value, units[index]) }
private fun WallpaperTarget.label(context: Context): String = when (this) { WallpaperTarget.HOME -> context.getString(R.string.home_screen); WallpaperTarget.LOCK -> context.getString(R.string.lock_screen); WallpaperTarget.BOTH -> context.getString(R.string.home_and_lock_screen) }
