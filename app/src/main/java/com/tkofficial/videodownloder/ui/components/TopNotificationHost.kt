package com.tkofficial.videodownloder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import kotlinx.coroutines.delay

/**
 * Theme-matched floating top notification banner that consumes a standard Material [SnackbarHostState].
 * Replaces bottom white default snackbars across the entire app so every message matches the active theme.
 */
@Composable
fun TopNotificationHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVaTokens.current
    val currentData: SnackbarData? = hostState.currentSnackbarData
    var cachedData by remember { mutableStateOf<SnackbarData?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(currentData) {
        if (currentData != null) {
            cachedData = currentData
            visible = true
        } else {
            visible = false
            delay(220L)
            cachedData = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible && cachedData != null,
            enter = slideInVertically(tween(if (tokens.reduceMotion) 0 else 220)) { -it } +
                fadeIn(tween(if (tokens.reduceMotion) 0 else 180)),
            exit = slideOutVertically(tween(if (tokens.reduceMotion) 0 else 180)) { -it } +
                fadeOut(tween(if (tokens.reduceMotion) 0 else 150))
        ) {
            val data = cachedData ?: return@AnimatedVisibility
            val msg = data.visuals.message
            val lower = msg.lowercase()
            val (accent, icon) = when {
                lower.contains("fail") || lower.contains("error") || lower.contains("invalid") ||
                    lower.contains("denied") || lower.contains("blocked") || lower.contains("couldn't") ||
                    lower.contains("unable") || lower.contains("wrong") ->
                    tokens.danger to Icons.Rounded.ErrorOutline
                lower.contains("warn") || lower.contains("already") || lower.contains("wait") ||
                    lower.contains("empty") || lower.contains("missing") || lower.contains("limit") ->
                    tokens.warning to Icons.Rounded.WarningAmber
                lower.contains("saved") || lower.contains("done") || lower.contains("success") ||
                    lower.contains("completed") || lower.contains("copied") || lower.contains("queued") ||
                    lower.contains("scheduled") || lower.contains("restored") || lower.contains("deleted") ||
                    lower.contains("moved") || lower.contains("exported") || lower.contains("updated") ->
                    tokens.success to Icons.Rounded.CheckCircle
                else ->
                    tokens.primaryAccent to Icons.Rounded.Info
            }

            val shape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = accent.copy(alpha = 0.25f),
                        spotColor = accent.copy(alpha = 0.35f)
                    )
                    .clip(shape)
                    .background(tokens.cardSurface.copy(alpha = 0.98f))
                    .border(1.2.dp, accent.copy(alpha = 0.55f), shape)
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    .testTag("top_notification_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { data.performAction() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { data.dismiss() }
                        .testTag("top_notification_dismiss"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.btn_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
