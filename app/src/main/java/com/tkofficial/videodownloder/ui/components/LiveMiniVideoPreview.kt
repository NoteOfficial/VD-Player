package com.tkofficial.videodownloder.ui.components

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.tkofficial.videodownloder.core.FastMediaThumb
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens

/**
 * Displays a live TextureView-backed video preview when a video is playing in background/mini mode,
 * with instant fallback to cached artwork or theme icon for audio tracks.
 */
@OptIn(UnstableApi::class)
@Composable
fun LiveMiniVideoPreview(
    player: Player?,
    isVideo: Boolean,
    mediaUri: String,
    albumArtUri: String?,
    title: String,
    modifier: Modifier = Modifier,
    thumbSizePx: Int = 200,
    useAlbumIcon: Boolean = false,
    iconSize: Dp = 20.dp,
    fitMode: Boolean = false
) {
    val tokens = LocalVaTokens.current
    val context = LocalContext.current

    Box(
        modifier = modifier.background(if (isVideo) Color.Black else tokens.elevatedSurface),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (useAlbumIcon) Icons.Rounded.Album else Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = if (useAlbumIcon) Color.White.copy(alpha = 0.85f) else tokens.iconTint,
            modifier = Modifier.size(iconSize)
        )

        val hasArtworkOrMedia = mediaUri.isNotBlank() || !albumArtUri.isNullOrBlank()
        if (hasArtworkOrMedia) {
            val req = remember(mediaUri, albumArtUri, isVideo, thumbSizePx) {
                ImageRequest.Builder(context)
                    .data(
                        FastMediaThumb(
                            uriString = mediaUri.ifBlank { albumArtUri.orEmpty() },
                            isVideo = isVideo,
                            isAudio = !isVideo,
                            fallbackArtUri = albumArtUri
                        )
                    )
                    .allowRgb565(true)
                    .size(thumbSizePx)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = title,
                contentScale = if (fitMode) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isVideo && player != null) {
            AndroidView(
                factory = { ctx ->
                    val parent = android.widget.FrameLayout(ctx)
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_mini_player_texture, parent, false) as PlayerView
                    view.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    view.useController = false
                    view.resizeMode = if (fitMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                    view.setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    view.player = player
                    view
                },
                update = { view ->
                    view.resizeMode = if (fitMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                    if (view.player !== player) {
                        view.player = player
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
