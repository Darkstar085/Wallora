package com.darkstar.wallora.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.darkstar.wallora.BuildConfig
import com.darkstar.wallora.R
import com.darkstar.wallora.data.AppUpdate
import com.darkstar.wallora.data.ImageCacheManager
import com.darkstar.wallora.data.PreferencesStore
import com.darkstar.wallora.data.UpdateManager
import com.darkstar.wallora.model.ThemeMode
import com.darkstar.wallora.ui.components.WalloraGlassDialog
import com.darkstar.wallora.ui.components.WalloraGlassSheet
import com.darkstar.wallora.ui.theme.LocalAccentBrush
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.LocalLiquidGlassPreferred
import com.darkstar.wallora.ui.theme.alphaBorderColor
import com.darkstar.wallora.ui.theme.bouncePress
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsCategory {
    APPEARANCE,
    STORAGE,
    SYSTEM,
    ABOUT,
}

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    preferences: PreferencesStore,
    imageCache: ImageCacheManager,
    onSupportSheetVisibilityChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryTransitionDirection by remember { mutableStateOf(1) }
    fun openCategory(category: SettingsCategory) {
        categoryTransitionDirection = 1
        selectedCategoryName = category.name
    }
    fun closeCategory() {
        categoryTransitionDirection = -1
        selectedCategoryName = null
    }
    val selectedCategory = selectedCategoryName?.let { name ->
        SettingsCategory.entries.firstOrNull { it.name == name }
    }
    var cacheSize by remember { mutableStateOf("...") }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var showNoUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCategory) {
        cacheSize = withContext(Dispatchers.IO) { imageCache.formattedBreakdown() }
    }

    val appIcon = remember {
        context.packageManager
            .getApplicationIcon(context.applicationInfo)
            .toBitmap()
            .asImageBitmap()
    }

    val updateCheckFailedText = stringResource(R.string.update_check_failed)

    fun checkForUpdate() {
        if (checkingUpdate) return
        checkingUpdate = true
        updateMessage = null
        showNoUpdateDialog = false
        scope.launch {
            UpdateManager.checkForUpdate()
                .onSuccess { latest ->
                    update = latest
                    updateMessage = null
                    showNoUpdateDialog = latest == null
                }
                .onFailure { error ->
                    update = null
                    updateMessage = error.message ?: updateCheckFailedText
                    showNoUpdateDialog = true
                }
            checkingUpdate = false
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val persisted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.isSuccess
        if (persisted) {
            preferences.updateDownloadLocationUri(uri.toString())
        }
    }

    val darkTheme = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val notificationsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val unknownAppsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    BackHandler(enabled = selectedCategory != null) {
        closeCategory()
    }

    Box(Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = selectedCategory,
        transitionSpec = {
            if (categoryTransitionDirection > 0) {
                (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(tween(240)) { -it / 5 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(140)))
            }
        },
        label = "wallora_settings_category",
    ) { category ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + dimensionResource(R.dimen.settings_header_vertical_padding),
                    bottom = contentPadding.calculateBottomPadding() + dimensionResource(R.dimen.screen_vertical_padding),
                ),
        ) {
            if (category == null) {
                Column(
                    Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        stringResource(R.string.tab_settings),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.settings_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                SettingsGroupedCard {
                    SettingsHubRow(
                        icon = Icons.Default.Palette,
                        title = stringResource(R.string.appearance),
                        subtitle = stringResource(R.string.hub_appearance_detail),
                        onClick = { openCategory(SettingsCategory.APPEARANCE) },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.Storage,
                        title = stringResource(R.string.storage),
                        subtitle = stringResource(R.string.hub_storage_detail),
                        onClick = { openCategory(SettingsCategory.STORAGE) },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.VerifiedUser,
                        title = stringResource(R.string.system),
                        subtitle = stringResource(R.string.hub_system_detail),
                        onClick = { openCategory(SettingsCategory.SYSTEM) },
                    )
                    SettingsHubRow(
                        icon = Icons.Default.Info,
                        title = stringResource(R.string.about),
                        subtitle = stringResource(R.string.hub_about_detail),
                        onClick = { openCategory(SettingsCategory.ABOUT) },
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { closeCategory() },
                        interactionSource = backInteraction,
                        modifier = Modifier
                            .size(40.dp)
                            .bouncePress(backInteraction)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = categoryTitle(category),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                when (category) {
                    SettingsCategory.APPEARANCE -> AppearanceDetailSection(
                        preferences = preferences,
                        darkTheme = darkTheme,
                    )

                    SettingsCategory.STORAGE -> SettingsGroupedCard {
                        SettingsRow(
                            icon = Icons.Default.Download,
                            title = stringResource(R.string.download_location),
                            subtitle = preferences.downloadLocationUri ?: stringResource(R.string.default_download_location),
                            onClick = { folderPicker.launch(null) },
                        )
                        SettingsRow(
                            icon = Icons.Default.Cached,
                            title = stringResource(R.string.wallpaper_cache),
                            subtitle = cacheSize,
                            onClick = { showClearCacheDialog = true },
                            trailing = {
                                val clearInteraction = remember { MutableInteractionSource() }
                                val liquidPreferred = LocalLiquidGlassPreferred.current
                                val redText = if (darkTheme) Color(0xFFFF5252) else Color(0xFFD32F2F)
                                Surface(
                                    onClick = { showClearCacheDialog = true },
                                    interactionSource = clearInteraction,
                                    shape = CircleShape,
                                    color = if (liquidPreferred) {
                                        if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                    border = if (liquidPreferred) BorderStroke(0.85.dp, alphaBorderColor(darkTheme)) else null,
                                    modifier = Modifier.bouncePress(clearInteraction),
                                ) {
                                    Text(
                                        text = stringResource(R.string.clear),
                                        color = redText,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }
                            },
                        )
                    }

                    SettingsCategory.SYSTEM -> SettingsGroupedCard {
                        SettingsPermissionRow(
                            icon = Icons.Default.Notifications,
                            title = stringResource(R.string.notifications),
                            subtitle = stringResource(R.string.notifications_subtitle),
                            allowed = notificationsAllowed,
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    },
                                )
                            },
                        )
                        SettingsPermissionRow(
                            icon = Icons.Default.Security,
                            title = stringResource(R.string.install_unknown_apps),
                            subtitle = stringResource(R.string.install_unknown_apps_subtitle),
                            allowed = unknownAppsAllowed,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:${context.packageName}"),
                                        ),
                                    )
                                }
                            },
                        )
                    }

                    SettingsCategory.ABOUT -> AboutSettingsSection(
                        appIcon = appIcon,
                        isCheckingUpdates = checkingUpdate,
                        onCheckForUpdates = ::checkForUpdate,
                        onShowSupport = {
                            showSupportSheet = true
                            onSupportSheetVisibilityChanged(true)
                        },
                    )
                }
            }
        }
    }

    if (showNoUpdateDialog) {
        WalloraGlassDialog(onDismiss = { showNoUpdateDialog = false }) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (updateMessage == null) stringResource(R.string.no_update_available_title)
                else stringResource(R.string.update_check_failed),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                updateMessage ?: stringResource(R.string.no_update_available_message, BuildConfig.VERSION_NAME),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showNoUpdateDialog = false }) { Text(stringResource(R.string.ok)) }
            }
        }
    }

    update?.let { latest ->
        if (!checkingUpdate) {
            UpdateAvailableDialog(
                update = latest,
                appIcon = appIcon,
                onDownload = {
                    UpdateManager.savePendingUpdate(context, latest)
                    UpdateManager.enqueueDownload(context, latest)
                    update = null
                },
                onDismiss = { update = null },
            )
        }
    }

    if (showClearCacheDialog) {
        WalloraGlassDialog(onDismiss = { showClearCacheDialog = false }) {
            Text(stringResource(R.string.clear_cache_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.clear_cache_message), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showClearCacheDialog = false }) { Text(stringResource(R.string.cancel)) }
                TextButton(
                    onClick = {
                        showClearCacheDialog = false
                        scope.launch {
                            cacheSize = withContext(Dispatchers.IO) {
                                imageCache.clear()
                                imageCache.formattedBreakdown()
                            }
                        }
                    },
                ) { Text(stringResource(R.string.clear)) }
            }
        }
    }

    if (showSupportSheet) {
        fun openSupportUrl(url: String) {
            showSupportSheet = false
            onSupportSheetVisibilityChanged(false)
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
        }
        WalloraGlassSheet(
            onDismiss = {
                showSupportSheet = false
                onSupportSheetVisibilityChanged(false)
            },
        ) {
            Text(
                text = stringResource(R.string.support_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )
            SettingsGroupedCard {
                SettingsRow(
                    icon = ImageVector.vectorResource(R.drawable.ic_upi),
                    title = stringResource(R.string.support_upi),
                    subtitle = stringResource(R.string.support_upi_detail),
                    onClick = { openSupportUrl("upi://pay?pa=darkstar085@upi&pn=Wallora&cu=INR") },
                )
                SettingsRow(
                    icon = ImageVector.vectorResource(R.drawable.ic_paypal),
                    title = stringResource(R.string.support_paypal),
                    subtitle = stringResource(R.string.support_paypal_detail),
                    onClick = { openSupportUrl("https://paypal.me/Sipun") },
                )
                SettingsRow(
                    icon = ImageVector.vectorResource(R.drawable.ic_kofi),
                    title = stringResource(R.string.support_kofi),
                    subtitle = stringResource(R.string.support_kofi_detail),
                    onClick = { openSupportUrl("https://ko-fi.com/darkstar085") },
                )
            }
        }
    }
    }
}

@Composable
private fun AppearanceDetailSection(
    preferences: PreferencesStore,
    darkTheme: Boolean,
) {
    SettingsGroupedCard {
        Text(
            text = stringResource(R.string.appearance),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
        val pillShape = RoundedCornerShape(50)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = pillShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    ThemeMode.DARK to R.string.dark,
                    ThemeMode.LIGHT to R.string.light,
                    ThemeMode.SYSTEM to R.string.system,
                ).forEach { (mode, labelRes) ->
                    val active = preferences.themeMode == mode
                    val modeInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { preferences.updateThemeMode(mode) },
                        interactionSource = modeInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .bouncePress(modeInteraction)
                            .then(if (active) Modifier.background(LocalAccentBrush.current, RoundedCornerShape(50)) else Modifier),
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = darkTheme) {
            SettingsRow(
                icon = Icons.Default.DarkMode,
                title = stringResource(R.string.pure_black),
                subtitle = stringResource(R.string.pure_black_subtitle),
                trailing = {
                    AppearanceToggle(checked = preferences.pureBlack, onCheckedChange = preferences::updatePureBlack)
                },
            )
        }

        SettingsRow(
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.liquid_glass),
            subtitle = stringResource(R.string.liquid_glass_subtitle),
            trailing = {
                AppearanceToggle(checked = preferences.liquidGlass, onCheckedChange = preferences::updateLiquidGlass)
            },
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingsRow(
                icon = Icons.Default.Palette,
                title = stringResource(R.string.dynamic_colors),
                subtitle = stringResource(R.string.dynamic_colors_subtitle),
                trailing = {
                    AppearanceToggle(checked = preferences.dynamicColors, onCheckedChange = preferences::updateDynamicColors)
                },
            )
        }

        AnimatedVisibility(visible = !preferences.dynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            CustomColorSelector(
                color = Color(preferences.customColor),
                style = preferences.accentStyle,
                gradient = preferences.accentGradient,
                onColorChange = preferences::updateCustomColor,
                onStyleChange = preferences::updateAccentStyle,
                onGradientChange = preferences::updateAccentGradient,
            )
        }
    }
}

@Composable
private fun AppearanceToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val trackShape = RoundedCornerShape(50)
    val trackColor by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.13f),
        label = "appearanceToggleTrack",
    )
    val thumbPosition by animateDpAsState(
        if (checked) 25.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "appearanceToggleThumb",
    )
    Box(
        Modifier
            .size(width = 52.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (checked) 0.45f else 0.55f), CircleShape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier.offset(x = thumbPosition).size(width = 24.dp, height = 22.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 2.dp,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        ) {}
    }
}

@Composable
private fun categoryTitle(category: SettingsCategory): String = when (category) {
    SettingsCategory.APPEARANCE -> stringResource(R.string.appearance)
    SettingsCategory.STORAGE -> stringResource(R.string.storage)
    SettingsCategory.SYSTEM -> stringResource(R.string.system)
    SettingsCategory.ABOUT -> stringResource(R.string.about)
}

@Composable
private fun UpdateAvailableDialog(
    update: AppUpdate,
    appIcon: ImageBitmap,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    WalloraGlassDialog(
        onDismiss = onDismiss,
        modifier = Modifier.heightIn(max = 760.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 14.dp),
                    ) {
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.update_subtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(R.string.update_version_description, update.version),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.your_version), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                                Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Text("→", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.latest_version), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                                Text(update.version, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (update.notes.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.whats_new), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 360.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    update.notes.forEach { note ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("•", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                            Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    ) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.update_preserved_message), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) {
                        Text(stringResource(R.string.not_now), maxLines = 1)
                    }
                    Button(onClick = onDownload, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.Outlined.DownloadForOffline, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.download_now), maxLines = 1)
                    }
                }
        }
    }
}
