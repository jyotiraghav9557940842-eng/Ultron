package com.aj.ultron.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aj.ultron.data.ConnectionState
import com.aj.ultron.data.PendingConfirmation
import com.aj.ultron.ui.theme.ErrorCrimson
import com.aj.ultron.ui.theme.OnlineEmerald
import com.aj.ultron.ui.theme.UltronThemeTokens
import com.aj.ultron.ui.theme.WarningAmber

@Composable
fun UltronBackdrop(content: @Composable () -> Unit) {
    val palette = UltronThemeTokens.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        palette.surface.copy(alpha = 0.92f),
                        palette.background
                    )
                )
            )
    ) {
        // Subtle ambient top-center cyan/violet halo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.primaryAccent.copy(alpha = 0.09f),
                            palette.secondaryAccent.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        radius = 900f
                    )
                )
        )
        content()
    }
}

@Composable
fun HolographicGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = UltronThemeTokens.palette
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (accentBorder) {
        Brush.linearGradient(
            listOf(
                palette.primaryAccent.copy(alpha = 0.65f),
                palette.secondaryAccent.copy(alpha = 0.45f),
                palette.iceAccent.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                palette.primaryAccent.copy(alpha = 0.22f),
                palette.secondaryAccent.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickableModifier),
        color = palette.surfaceGlass,
        shape = shape
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun ConnectionStatusPill(
    connectionState: ConnectionState,
    isNetworkAvailable: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = UltronThemeTokens.palette
    val targetColor = when {
        !isNetworkAvailable -> ErrorCrimson
        connectionState == ConnectionState.CONNECTED -> OnlineEmerald
        connectionState == ConnectionState.CONNECTING || connectionState == ConnectionState.RECONNECTING -> WarningAmber
        connectionState == ConnectionState.FAILED -> ErrorCrimson
        else -> palette.primaryAccent.copy(alpha = 0.75f)
    }
    val dotColor by animateColorAsState(targetValue = targetColor, animationSpec = tween(300), label = "dotColor")

    val label = if (!isNetworkAvailable) "NO NET" else connectionState.label
    val infinite = rememberInfiniteTransition(label = "connPulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(palette.surfaceGlass)
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .alpha(if (connectionState == ConnectionState.CONNECTING || connectionState == ConnectionState.RECONNECTING) pulseAlpha else 1f)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    active: Boolean,
    activeColor: Color = OnlineEmerald
) {
    val palette = UltronThemeTokens.palette
    val color = if (active) activeColor else palette.textSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun ConfirmationActionDialog(
    confirmation: PendingConfirmation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    Dialog(onDismissRequest = onDismiss) {
        HolographicGlassCard(accentBorder = true, cornerRadius = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.primaryAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = confirmation.riskTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryAccent
                    )
                    Text(
                        text = confirmation.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = confirmation.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", color = palette.textSecondary)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        contentColor = palette.background
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(confirmation.actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
