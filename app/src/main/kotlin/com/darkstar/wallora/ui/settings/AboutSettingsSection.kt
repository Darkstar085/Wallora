package com.darkstar.wallora.ui.settings

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.darkstar.wallora.BuildConfig
import com.darkstar.wallora.R
import com.darkstar.wallora.ui.theme.LocalAccentBrush
import com.darkstar.wallora.ui.theme.bouncePress
import com.darkstar.wallora.ui.theme.walloraGlass
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass

private const val WALLORA_REPOSITORY = "https://github.com/Darkstar085/Wallora"

@Composable
internal fun AboutSettingsSection(
    appIcon: ImageBitmap,
    isCheckingUpdates: Boolean,
    onCheckForUpdates: () -> Unit,
    onShowSupport: () -> Unit,
) {
    val context = LocalContext.current
    val liquidGlass = LocalLiquidGlassEnabled.current
    val cardShape = RoundedCornerShape(24.dp)

    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: Exception) {
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .walloraGlass(shape = cardShape, glass = Glass.Regular),
        shape = cardShape,
        color = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(72.dp),
            ) {
                Image(
                    bitmap = appIcon,
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            ) {
                Text(
                    text = stringResource(R.string.version_value, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.about_dialog_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            val updateInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onCheckForUpdates,
                enabled = !isCheckingUpdates,
                interactionSource = updateInteraction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncePress(updateInteraction)
                    .clip(RoundedCornerShape(50))
                    .background(LocalAccentBrush.current),
            ) {
                if (isCheckingUpdates) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.checking_for_updates))
                } else {
                    Text(stringResource(R.string.check_for_updates), fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.check_updates_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    Spacer(Modifier.height(18.dp))
    Text(
        text = stringResource(R.string.get_involved),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
    )

    SettingsGroupedCard {
        SettingsRow(
            icon = ImageVector.vectorResource(R.drawable.ic_github),
            title = stringResource(R.string.open_source),
            subtitle = stringResource(R.string.source_code_subtitle),
            onClick = { openUrl(WALLORA_REPOSITORY) },
        )
        SettingsRow(
            icon = Icons.Default.BugReport,
            title = stringResource(R.string.contact_developer),
            subtitle = stringResource(R.string.contact_developer_subtitle),
            onClick = { openUrl("https://t.me/Darkstar085") },
        )
        SettingsRow(
            icon = Icons.Default.Favorite,
            title = stringResource(R.string.support_title),
            subtitle = stringResource(R.string.support_subtitle),
            onClick = onShowSupport,
        )
        SettingsRow(
            icon = Icons.Default.Info,
            title = stringResource(R.string.license),
            subtitle = stringResource(R.string.license_subtitle),
            onClick = { openUrl("$WALLORA_REPOSITORY/blob/main/LICENSE") },
        )
    }

    val heartComposition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.love))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.made_with_prefix),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(4.dp))
        LottieAnimation(
            composition = heartComposition,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.made_with_suffix),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
