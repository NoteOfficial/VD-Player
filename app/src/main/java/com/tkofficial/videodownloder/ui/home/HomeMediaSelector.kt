package com.tkofficial.videodownloder.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.tkofficial.videodownloder.models.AnalyzedMedia
import com.tkofficial.videodownloder.models.MediaCategory
import com.tkofficial.videodownloder.models.MediaFormatOption
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaPrimaryButton
import com.tkofficial.videodownloder.ui.components.VaStatusChip
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import com.tkofficial.videodownloder.utilities.FormatUtils

private enum class SelectorMediaTab { VIDEO, PICTURE, AUDIO }
private enum class PicturePickMode { SINGLE, MULTI, ALL }

private fun classifyOptionTab(option: MediaFormatOption): SelectorMediaTab {
    val mime = option.mimeType.lowercase()
    return when {
        mime.startsWith("image/") || option.id.startsWith("img::") -> SelectorMediaTab.PICTURE
        mime.startsWith("audio/") -> SelectorMediaTab.AUDIO
        else -> SelectorMediaTab.VIDEO
    }
}

private fun extractPreviewUrl(option: MediaFormatOption, fallbackThumb: String?): String? {
    return when {
        option.id.startsWith("img::") -> option.id.removePrefix("img::").takeIf { it.isNotBlank() }
        else -> fallbackThumb
    }
}

@Composable
internal fun AnalyzedMediaPreview(
    media: AnalyzedMedia,
    isStarting: Boolean,
    onDownloadOption: (MediaFormatOption) -> Unit,
    onDownloadMultiple: (List<MediaFormatOption>) -> Unit,
    onScheduleOption: (MediaFormatOption) -> Unit
) {
    val tokens = LocalVaTokens.current
    val context = LocalContext.current

    val videoOptions = remember(media.sourceUrl, media.options) {
        media.options
            .filter { classifyOptionTab(it) == SelectorMediaTab.VIDEO }
            .groupBy { opt ->
                val ext = opt.mimeType.substringAfter('/', "mp4").lowercase()
                "${opt.quality.trim().uppercase()}|$ext"
            }
            .values
            .map { group ->
                group.maxByOrNull { opt ->
                    val sizeBonus = if (opt.estimatedBytes > 0L) 1L else 0L
                    val mp4Bonus = if (opt.mimeType.contains("mp4", true)) 2L else 0L
                    (sizeBonus * 10L + mp4Bonus)
                } ?: group.first()
            }
    }
    val pictureOptions = remember(media.sourceUrl, media.options) {
        media.options.filter { classifyOptionTab(it) == SelectorMediaTab.PICTURE }
    }
    val audioOptions = remember(media.sourceUrl, media.options) {
        media.options
            .filter { classifyOptionTab(it) == SelectorMediaTab.AUDIO }
            .distinctBy { opt ->
                val ext = opt.mimeType.substringAfter('/', "m4a").lowercase()
                "${opt.quality.trim().uppercase()}|$ext"
            }
    }

    val availableTabs = remember(videoOptions, pictureOptions, audioOptions) {
        buildList {
            if (videoOptions.isNotEmpty()) add(SelectorMediaTab.VIDEO)
            if (pictureOptions.isNotEmpty()) add(SelectorMediaTab.PICTURE)
            if (audioOptions.isNotEmpty()) add(SelectorMediaTab.AUDIO)
        }
    }

    val initialTab = remember(media.sourceUrl, availableTabs) {
        when {
            media.mediaCategory == MediaCategory.IMAGE && SelectorMediaTab.PICTURE in availableTabs -> SelectorMediaTab.PICTURE
            media.mediaCategory == MediaCategory.AUDIO && SelectorMediaTab.AUDIO in availableTabs -> SelectorMediaTab.AUDIO
            SelectorMediaTab.VIDEO in availableTabs -> SelectorMediaTab.VIDEO
            else -> availableTabs.firstOrNull() ?: SelectorMediaTab.VIDEO
        }
    }

    var activeTab by remember(media.sourceUrl) { mutableStateOf(initialTab) }
    var selectedVideoId by remember(media.sourceUrl) { mutableStateOf(videoOptions.firstOrNull()?.id) }
    var selectedAudioId by remember(media.sourceUrl) { mutableStateOf(audioOptions.firstOrNull()?.id) }
    var pictureMode by remember(media.sourceUrl) { mutableStateOf(PicturePickMode.SINGLE) }
    var selectedPictureIds by remember(media.sourceUrl) {
        mutableStateOf(pictureOptions.firstOrNull()?.id?.let { setOf(it) } ?: emptySet())
    }

    val selectedVideo = videoOptions.firstOrNull { it.id == selectedVideoId } ?: videoOptions.firstOrNull()
    val selectedAudio = audioOptions.firstOrNull { it.id == selectedAudioId } ?: audioOptions.firstOrNull()
    val selectedPictures = remember(pictureOptions, pictureMode, selectedPictureIds) {
        when (pictureMode) {
            PicturePickMode.ALL -> pictureOptions
            PicturePickMode.SINGLE -> pictureOptions.firstOrNull { it.id in selectedPictureIds }
                ?.let { listOf(it) } ?: pictureOptions.take(1)
            PicturePickMode.MULTI -> pictureOptions.filter { it.id in selectedPictureIds }
        }
    }

    VaCard(highlighted = true, contentPadding = PaddingValues(14.dp)) {
        // Preview Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(14.dp),
                        spotColor = tokens.primaryAccent
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.elevatedSurface)
                    .border(1.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (activeTab) {
                        SelectorMediaTab.VIDEO -> Icons.Rounded.VideoFile
                        SelectorMediaTab.AUDIO -> Icons.Rounded.AudioFile
                        SelectorMediaTab.PICTURE -> Icons.Rounded.Image
                    },
                    contentDescription = null,
                    tint = tokens.iconTint
                )
                if (!media.thumbnailUrl.isNullOrBlank()) {
                    val thumbReq = remember(media.thumbnailUrl) {
                        ImageRequest.Builder(context)
                            .data(media.thumbnailUrl)
                            .allowRgb565(true)
                            .size(280)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = thumbReq,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    media.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    media.platform,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val badgeQuality = when (activeTab) {
                        SelectorMediaTab.VIDEO -> selectedVideo?.quality ?: "HD"
                        SelectorMediaTab.AUDIO -> selectedAudio?.quality ?: "Audio"
                        SelectorMediaTab.PICTURE -> "${selectedPictures.size}/${pictureOptions.size}"
                    }
                    VaStatusChip(label = badgeQuality, color = tokens.primaryAccent)
                    if (activeTab == SelectorMediaTab.VIDEO) {
                        VaStatusChip(label = stringResource(R.string.label_with_audio), color = tokens.success)
                    } else if (activeTab == SelectorMediaTab.AUDIO) {
                        VaStatusChip(label = "M4A / MP3", color = tokens.tertiaryAccent)
                    }
                }
            }
        }

        // Animated Media Type Switcher (Video / Picture / Audio)
        if (availableTabs.size > 1) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.smallRadius))
                    .background(tokens.background.copy(alpha = 0.65f))
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(tokens.smallRadius))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableTabs.forEach { tab ->
                    val count = when (tab) {
                        SelectorMediaTab.VIDEO -> videoOptions.size
                        SelectorMediaTab.PICTURE -> pictureOptions.size
                        SelectorMediaTab.AUDIO -> audioOptions.size
                    }
                    val icon = when (tab) {
                        SelectorMediaTab.VIDEO -> Icons.Rounded.VideoFile
                        SelectorMediaTab.PICTURE -> Icons.Rounded.Image
                        SelectorMediaTab.AUDIO -> Icons.Rounded.AudioFile
                    }
                    val label = when (tab) {
                        SelectorMediaTab.VIDEO -> stringResource(R.string.media_tab_video)
                        SelectorMediaTab.PICTURE -> stringResource(R.string.media_tab_picture)
                        SelectorMediaTab.AUDIO -> stringResource(R.string.media_tab_audio)
                    }
                    MediaTabPill(
                        label = "$label ($count)",
                        icon = icon,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("media_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Animated Option Body per Media Category
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(130)) + scaleOut(targetScale = 0.97f, animationSpec = tween(130)))
            },
            label = "media_tab_content"
        ) { tab ->
            when (tab) {
                SelectorMediaTab.VIDEO -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_choose_video_quality),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.primaryAccent
                        )
                        videoOptions.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { opt ->
                                    QualityOptionTile(
                                        title = opt.quality,
                                        subtitle = buildString {
                                            append(if (opt.mimeType.contains("webm")) "WEBM" else "MP4")
                                            if (opt.estimatedBytes > 0L) {
                                                append(" • ")
                                                append(FormatUtils.formatBytes(opt.estimatedBytes))
                                            } else {
                                                append(" • ")
                                                append(stringResource(R.string.label_with_audio))
                                            }
                                        },
                                        icon = Icons.Rounded.VolumeUp,
                                        selected = selectedVideo?.id == opt.id,
                                        onClick = { selectedVideoId = opt.id },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quality_video_${opt.quality.lowercase()}")
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                SelectorMediaTab.AUDIO -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_choose_audio_quality),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.tertiaryAccent
                        )
                        audioOptions.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { opt ->
                                    val fmt = if (opt.mimeType.contains("mp4") || opt.mimeType.contains("m4a")) "M4A" else "MP3"
                                    QualityOptionTile(
                                        title = opt.quality.replace("Audio ", "").ifBlank { "Best" },
                                        subtitle = if (opt.estimatedBytes > 0L) {
                                            "$fmt • ${FormatUtils.formatBytes(opt.estimatedBytes)}"
                                        } else {
                                            "$fmt • HQ"
                                        },
                                        icon = Icons.Rounded.GraphicEq,
                                        selected = selectedAudio?.id == opt.id,
                                        accentColor = tokens.tertiaryAccent,
                                        onClick = { selectedAudioId = opt.id },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                SelectorMediaTab.PICTURE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.label_choose_photos),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.secondaryAccent
                        )
                        // Single / Select Multi / All Photos Mode Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                PicturePickMode.SINGLE to stringResource(R.string.pic_mode_single),
                                PicturePickMode.MULTI to stringResource(R.string.pic_mode_multi),
                                PicturePickMode.ALL to stringResource(R.string.pic_mode_all)
                            ).forEach { (mode, label) ->
                                ModeHighlightChip(
                                    label = label,
                                    selected = pictureMode == mode,
                                    onClick = {
                                        pictureMode = mode
                                        when (mode) {
                                            PicturePickMode.SINGLE -> {
                                                val keep = selectedPictureIds.firstOrNull() ?: pictureOptions.firstOrNull()?.id
                                                selectedPictureIds = keep?.let { setOf(it) } ?: emptySet()
                                            }
                                            PicturePickMode.MULTI -> {
                                                if (selectedPictureIds.isEmpty()) {
                                                    selectedPictureIds = pictureOptions.firstOrNull()?.id?.let { setOf(it) } ?: emptySet()
                                                }
                                            }
                                            PicturePickMode.ALL -> {
                                                selectedPictureIds = pictureOptions.map { it.id }.toSet()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pic_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        // 3-Column Photo Preview Picker Grid
                        pictureOptions.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { opt ->
                                    val isSelected = pictureMode == PicturePickMode.ALL || opt.id in selectedPictureIds
                                    PhotoPickTile(
                                        option = opt,
                                        thumbUrl = extractPreviewUrl(opt, media.thumbnailUrl),
                                        selected = isSelected,
                                        onClick = {
                                            when (pictureMode) {
                                                PicturePickMode.SINGLE -> selectedPictureIds = setOf(opt.id)
                                                PicturePickMode.MULTI -> {
                                                    selectedPictureIds = if (opt.id in selectedPictureIds) {
                                                        selectedPictureIds - opt.id
                                                    } else {
                                                        selectedPictureIds + opt.id
                                                    }
                                                }
                                                PicturePickMode.ALL -> {
                                                    pictureMode = PicturePickMode.MULTI
                                                    selectedPictureIds = pictureOptions.map { it.id }.toSet() - opt.id
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        media.analysisNotes?.let { note ->
            Spacer(Modifier.height(8.dp))
            Text(note, style = MaterialTheme.typography.bodySmall, color = tokens.warning)
        }

        Spacer(Modifier.height(14.dp))

        // Primary Download CTA
        val downloadLabel = when (activeTab) {
            SelectorMediaTab.VIDEO -> stringResource(R.string.btn_download_now)
            SelectorMediaTab.AUDIO -> stringResource(R.string.btn_download_audio)
            SelectorMediaTab.PICTURE -> when (pictureMode) {
                PicturePickMode.ALL -> stringResource(R.string.btn_download_all_photos, pictureOptions.size)
                PicturePickMode.MULTI -> stringResource(R.string.btn_download_selected, selectedPictures.size)
                PicturePickMode.SINGLE -> stringResource(R.string.btn_download_photo)
            }
        }
        val canDownload = when (activeTab) {
            SelectorMediaTab.VIDEO -> selectedVideo != null
            SelectorMediaTab.AUDIO -> selectedAudio != null
            SelectorMediaTab.PICTURE -> selectedPictures.isNotEmpty()
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            VaPrimaryButton(
                text = if (isStarting) stringResource(R.string.download_starting_anim) else downloadLabel,
                icon = Icons.Rounded.Download,
                enabled = !isStarting && canDownload,
                onClick = {
                    when (activeTab) {
                        SelectorMediaTab.VIDEO -> selectedVideo?.let(onDownloadOption)
                        SelectorMediaTab.AUDIO -> selectedAudio?.let(onDownloadOption)
                        SelectorMediaTab.PICTURE -> onDownloadMultiple(selectedPictures)
                    }
                },
                modifier = Modifier.weight(1f),
                testTag = "confirm_download_btn"
            )
            val scheduleCandidate = when (activeTab) {
                SelectorMediaTab.VIDEO -> selectedVideo
                SelectorMediaTab.AUDIO -> selectedAudio
                SelectorMediaTab.PICTURE -> selectedPictures.firstOrNull()
            }
            if (scheduleCandidate != null && !(activeTab == SelectorMediaTab.PICTURE && selectedPictures.size > 1)) {
                VaOutlinedButton(
                    onClick = { onScheduleOption(scheduleCandidate) },
                    enabled = !isStarting,
                    border = BorderStroke(1.2.dp, tokens.primaryAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(tokens.smallRadius)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.btn_schedule_download),
                        tint = tokens.primaryAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVaTokens.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !tokens.reduceMotion) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "media_tab_scale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(if (tokens.reduceMotion) 0 else 180),
        label = "media_tab_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) tokens.tertiaryAccent.copy(alpha = 0.7f) else Color.Transparent,
        animationSpec = tween(if (tokens.reduceMotion) 0 else 180),
        label = "media_tab_border"
    )
    val shape = RoundedCornerShape((tokens.smallRadius - 2.dp).coerceAtLeast(8.dp))

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                if (!tokens.reduceMotion) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .let { m ->
                if (selected) {
                    m.shadow(elevation = 6.dp, shape = shape, spotColor = tokens.primaryAccent)
                } else m
            }
            .clip(shape)
            .background(
                brush = if (selected) tokens.heroGradient else Brush.linearGradient(
                    listOf(Color.Transparent, Color.Transparent)
                ),
                shape = shape
            )
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QualityOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalVaTokens.current.primaryAccent
) {
    val tokens = LocalVaTokens.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !tokens.reduceMotion) 1.025f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "quality_tile_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.22f) else tokens.elevatedSurface.copy(alpha = 0.72f),
        animationSpec = tween(if (tokens.reduceMotion) 0 else 180),
        label = "quality_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else tokens.borderSubtle.copy(alpha = 0.55f),
        animationSpec = tween(if (tokens.reduceMotion) 0 else 180),
        label = "quality_tile_border"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .graphicsLayer {
                if (!tokens.reduceMotion) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .let { m ->
                if (selected) m.shadow(elevation = 8.dp, shape = shape, spotColor = accentColor) else m
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (selected) tokens.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AnimatedVisibility(visible = selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeHighlightChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVaTokens.current
    val bg by animateColorAsState(
        targetValue = if (selected) tokens.primaryAccent.copy(alpha = 0.24f) else tokens.elevatedSurface.copy(alpha = 0.65f),
        animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
        label = "pic_mode_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) tokens.primaryAccent else tokens.borderSubtle.copy(alpha = 0.6f),
        animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
        label = "pic_mode_border"
    )
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(bg, shape)
            .border(if (selected) 1.5.dp else 1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) tokens.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PhotoPickTile(
    option: MediaFormatOption,
    thumbUrl: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVaTokens.current
    val context = LocalContext.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !tokens.reduceMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "photo_tile_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) tokens.primaryAccent else tokens.borderSubtle.copy(alpha = 0.5f),
        animationSpec = tween(if (tokens.reduceMotion) 0 else 160),
        label = "photo_tile_border"
    )
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                if (!tokens.reduceMotion) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .clip(shape)
            .background(tokens.elevatedSurface)
            .border(if (selected) 2.2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        if (!thumbUrl.isNullOrBlank()) {
            val req = remember(thumbUrl) {
                ImageRequest.Builder(context)
                    .data(thumbUrl)
                    .allowRgb565(true)
                    .size(260)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = option.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.Image,
                contentDescription = option.label,
                tint = tokens.iconTint,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        // Quality tag bottom-left
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text(
                text = option.quality,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
        // Animated selection checkmark top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) tokens.primaryAccent else Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
