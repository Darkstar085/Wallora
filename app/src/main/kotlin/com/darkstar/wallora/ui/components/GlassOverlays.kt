package com.darkstar.wallora.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.alphaBorderColor
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass

@Composable
fun WalloraGlassDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val liquidGlass = LocalLiquidGlassEnabled.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .walloraGlass(shape = shape, glass = Glass.Regular),
            shape = shape,
            color = if (liquidGlass) Color(0xFF0E1016).copy(alpha = 0.56f) else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (liquidGlass) BorderStroke(0.85.dp, Color.White.copy(alpha = 0.24f)) else BorderStroke(0.85.dp, alphaBorderColor()),
            tonalElevation = if (liquidGlass) 0.dp else 6.dp,
        ) {
            val contentColor = if (liquidGlass) Color.White else MaterialTheme.colorScheme.onSurface
            CompositionLocalProvider(
                LocalLiquidGlassEnabled provides false,
                LocalContentColor provides contentColor,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun WalloraGlassSheet(
    onDismiss: () -> Unit,
    bottomClearance: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val liquidGlass = LocalLiquidGlassEnabled.current
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomClearance)
            .zIndex(20f)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .walloraGlass(shape = shape, glass = Glass.Regular.dimmed()),
            shape = shape,
            color = if (liquidGlass) MaterialTheme.colorScheme.surface.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (liquidGlass) null else BorderStroke(0.85.dp, alphaBorderColor()),
            tonalElevation = if (liquidGlass) 0.dp else 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(50)),
                )
                CompositionLocalProvider(LocalLiquidGlassEnabled provides false) {
                    content()
                }
            }
        }
    }
}
