package com.tkofficial.videodownloder.ui.themes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.tkofficial.videodownloder.models.IconStyle
import com.tkofficial.videodownloder.models.NavStyle
import com.tkofficial.videodownloder.models.ThemeConfig
import com.tkofficial.videodownloder.models.ThemePreset
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaIconButton
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaPrimaryButton
import com.tkofficial.videodownloder.ui.components.VaStatusChip
import com.tkofficial.videodownloder.ui.components.vaBouncePress
import com.tkofficial.videodownloder.ui.profile.ProfileViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStudioScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val realCompletedCount by viewModel.completedDownloadsCount.collectAsStateWithLifecycle(0)
    val realTotalBytes by viewModel.totalDownloadedBytes.collectAsStateWithLifecycle(0L)
    var draft by remember { mutableStateOf(settings.themeConfig) }
    fun applyImmediate(next: ThemeConfig) {
        draft = next
        viewModel.updateSettings { it.copy(themeConfig = next) }
    }

    val accentSwatches = remember {
        listOf(
            null,
            0xFF2563EB,
            0xFF6366F1,
            0xFF0EA5E9,
            0xFF10B981,
            0xFFEC4899,
            0xFFF97316,
            0xFFFACC15,
            0xFF14B8A6
        )
    }
    val bgSwatches = remember {
        listOf(
            null,
            0xFFFFFFFF,
            0xFFF6F8FC,
            0xFFF1F5F9,
            0xFF0A0F1E,
            0xFF000000,
            0xFF07151A,
            0xFF1A0F16
        )
    }
    val cardSwatches = remember {
        listOf(
            null,
            0xFFFFFFFF,
            0xFFF8FAFC,
            0xFFEEF2F9,
            0xFF131C33,
            0xFF0B0E17,
            0xFF0E232B,
            0xFF281722
        )
    }

    DownloaderVaTheme(
        config = draft,
        batterySaver = settings.batterySaverMode,
        lowEndMode = settings.lowEndDeviceMode,
        highContrast = settings.highContrastLabels
    ) {
        val tokens = LocalVaTokens.current
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.menu_themes),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = if (draft.followSystem) {
                                    stringResource(R.string.theme_follow_system)
                                } else {
                                    val p = runCatching { ThemePreset.valueOf(draft.preset) }.getOrDefault(ThemePreset.LIGHT)
                                    stringResource(p.labelRes)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        VaIconButton(onClick = onBack, modifier = Modifier.testTag("theme_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
                )
            },
            bottomBar = {
                Surface(
                    color = tokens.cardSurface,
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, tokens.borderSubtle.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VaOutlinedButton(
                            onClick = {
                                draft = ThemeConfig()
                                viewModel.resetThemeConfig()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("theme_reset_button"),
                            shape = RoundedCornerShape(tokens.smallRadius)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_reset))
                        }
                        VaPrimaryButton(
                            text = stringResource(R.string.btn_save),
                            onClick = { viewModel.saveThemeConfig(draft) { onBack() } },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("theme_save_button")
                        )
                    }
                }
            },
            containerColor = tokens.background
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Full-width Live Mini App Preview
                item {
                    LiveMiniAppPreviewCard(
                        draft = draft,
                        tokens = tokens,
                        userDisplayName = settings.userDisplayName,
                        completedCount = realCompletedCount,
                        totalDataLabel = com.tkofficial.videodownloder.utilities.FormatUtils.formatBytes(realTotalBytes),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 2-Column Visual Preset Grid (all 8 presets, no clipping!)
                item {
                    VaCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.theme_presets_title),
                            tint = tokens.primaryAccent
                        )
                        Spacer(Modifier.height(10.dp))
                        val rows = remember { ThemePreset.entries.chunked(2) }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { preset ->
                                        val isSelected = !draft.followSystem && draft.preset == preset.name
                                        PresetGridTile(
                                            preset = preset,
                                            selected = isSelected,
                                            radius = tokens.smallRadius,
                                            onClick = {
                                                applyImmediate(
                                                    draft.copy(
                                                        preset = preset.name,
                                                        followSystem = false,
                                                        customBackgroundHex = null,
                                                        customCardHex = null
                                                    )
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("theme_preset_${preset.name.lowercase(Locale.US)}")
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(tokens.smallRadius),
                            color = tokens.elevatedSurface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.theme_follow_system),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = draft.followSystem,
                                    onCheckedChange = { applyImmediate(draft.copy(followSystem = it)) }
                                )
                            }
                        }
                    }
                }

                // Color Override Pickers (48.dp touch targets + luminance checkmarks)
                item {
                    VaCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.theme_accent_override),
                            tint = tokens.secondaryAccent
                        )
                        Spacer(Modifier.height(6.dp))
                        ColorSwatchRow(accentSwatches, draft.customAccentHex, tokens.primaryAccent) {
                            applyImmediate(draft.copy(customAccentHex = it))
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.theme_bg_override),
                            style = MaterialTheme.typography.titleSmall
                        )
                        ColorSwatchRow(bgSwatches, draft.customBackgroundHex, tokens.primaryAccent) {
                            applyImmediate(draft.copy(customBackgroundHex = it))
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.theme_card_override),
                            style = MaterialTheme.typography.titleSmall
                        )
                        ColorSwatchRow(cardSwatches, draft.customCardHex, tokens.primaryAccent) {
                            applyImmediate(draft.copy(customCardHex = it))
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.theme_icon_override),
                            style = MaterialTheme.typography.titleSmall
                        )
                        ColorSwatchRow(accentSwatches, draft.customIconHex, tokens.primaryAccent) {
                            applyImmediate(draft.copy(customIconHex = it))
                        }
                    }
                }

                // Geometry, Glow, Typography & Motion Sliders
                item {
                    VaCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeaderRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.theme_gradients),
                            tint = tokens.tertiaryAccent
                        )
                        Spacer(Modifier.height(6.dp))
                        LabeledSwitchRow(
                            label = stringResource(R.string.theme_gradients),
                            checked = draft.enableGradients,
                            onCheckedChange = { applyImmediate(draft.copy(enableGradients = it)) }
                        )
                        Spacer(Modifier.height(6.dp))

                        LabeledSliderRow(
                            label = stringResource(R.string.theme_glow, (draft.glowIntensity * 100).toInt()),
                            badge = "${(draft.glowIntensity * 100).toInt()}%",
                            value = draft.glowIntensity,
                            valueRange = 0f..1f,
                            accent = tokens.primaryAccent,
                            onValueChange = { draft = draft.copy(glowIntensity = it) },
                            onValueChangeFinished = { applyImmediate(draft) }
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.theme_radius, draft.borderRadiusDp.toInt()),
                            badge = "${draft.borderRadiusDp.toInt()}dp",
                            value = draft.borderRadiusDp,
                            valueRange = 8f..28f,
                            accent = tokens.primaryAccent,
                            onValueChange = { draft = draft.copy(borderRadiusDp = it) },
                            onValueChangeFinished = { applyImmediate(draft) }
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.theme_shadow, (draft.shadowIntensity * 100).toInt()),
                            badge = "${(draft.shadowIntensity * 100).toInt()}%",
                            value = draft.shadowIntensity,
                            valueRange = 0f..1f,
                            accent = tokens.primaryAccent,
                            onValueChange = { draft = draft.copy(shadowIntensity = it) },
                            onValueChangeFinished = { applyImmediate(draft) }
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.theme_font_scale, String.format(Locale.US, "%.2f", draft.fontScale)),
                            badge = String.format(Locale.US, "%.2fx", draft.fontScale),
                            value = draft.fontScale.coerceIn(0.85f, 1.20f),
                            valueRange = 0.85f..1.20f,
                            accent = tokens.primaryAccent,
                            onValueChange = { draft = draft.copy(fontScale = it) },
                            onValueChangeFinished = { applyImmediate(draft) }
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.theme_anim_speed, String.format(Locale.US, "%.1f", draft.animationSpeed)),
                            badge = String.format(Locale.US, "%.1fx", draft.animationSpeed),
                            value = draft.animationSpeed,
                            valueRange = 0.5f..2.0f,
                            accent = tokens.primaryAccent,
                            onValueChange = { draft = draft.copy(animationSpeed = it) },
                            onValueChangeFinished = { applyImmediate(draft) }
                        )

                        Spacer(Modifier.height(4.dp))
                        LabeledSwitchRow(
                            label = stringResource(R.string.theme_reduce_motion),
                            checked = draft.reduceMotion,
                            onCheckedChange = { applyImmediate(draft.copy(reduceMotion = it)) }
                        )
                    }
                }

                // Navigation & Icon Style Segmented Pickers
                item {
                    VaCard(modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.theme_nav_style), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NavStyle.entries.forEach { ns ->
                                val isSel = draft.navStyle == ns.name
                                SegmentedChoiceTile(
                                    label = stringResource(ns.labelRes),
                                    selected = isSel,
                                    accent = tokens.primaryAccent,
                                    radius = tokens.smallRadius,
                                    onClick = { applyImmediate(draft.copy(navStyle = ns.name)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.theme_icon_style), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconStyle.entries.forEach { ic ->
                                val isSel = draft.iconStyle == ic.name
                                SegmentedChoiceTile(
                                    label = stringResource(ic.labelRes),
                                    selected = isSel,
                                    accent = tokens.primaryAccent,
                                    radius = tokens.smallRadius,
                                    onClick = { applyImmediate(draft.copy(iconStyle = ic.name)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun LiveMiniAppPreviewCard(
    draft: ThemeConfig,
    tokens: VaTokens,
    userDisplayName: String,
    completedCount: Int,
    totalDataLabel: String,
    modifier: Modifier = Modifier
) {
    val navStyle = runCatching { NavStyle.valueOf(draft.navStyle) }.getOrDefault(NavStyle.PILL)
    val onBg = MaterialTheme.colorScheme.onBackground
    val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant
    val smallR = tokens.smallRadius.coerceAtMost(14.dp)
    val cardR = tokens.cardRadius.coerceAtMost(20.dp)

    VaCard(
        modifier = modifier,
        highlighted = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.theme_live_preview),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Exact live preview of VD Player Home screen",
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceVar,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VaStatusChip("${draft.borderRadiusDp.toInt()}dp", tokens.primaryAccent)
        }

        Spacer(Modifier.height(10.dp))

        // Exact coded replica of VD Player Home screen
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(cardR),
            color = tokens.background,
            border = BorderStroke(1.dp, tokens.borderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Exact HomeHeaderRow replica
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.heroGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = onBg,
                                maxLines = 1
                            )
                            Text(
                                text = userDisplayName.ifBlank { "VD Player" },
                                style = MaterialTheme.typography.labelSmall,
                                color = onSurfaceVar,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            Icons.Rounded.Search,
                            Icons.Rounded.Notifications,
                            Icons.Rounded.Person,
                            Icons.Rounded.Settings
                        ).forEach { ic ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(tokens.elevatedSurface)
                                    .border(0.75.dp, tokens.primaryAccent.copy(alpha = 0.42f), RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(ic, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }

                // 2. Exact Smart Downloader Hero Card replica
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(cardR))
                        .background(tokens.cardSurface)
                        .border(1.dp, tokens.primaryAccent.copy(alpha = 0.55f), RoundedCornerShape(cardR))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.smart_downloader_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.smart_downloader_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = onSurfaceVar,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Single Link / Batch Links segmented toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(smallR))
                            .background(tokens.background.copy(alpha = 0.65f))
                            .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(smallR))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                                .clip(RoundedCornerShape((smallR - 2.dp).coerceAtLeast(5.dp)))
                                .background(tokens.heroGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.mode_single_link),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier.weight(1f).height(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.mode_batch_links),
                                style = MaterialTheme.typography.labelSmall,
                                color = onSurfaceVar,
                                maxLines = 1
                            )
                        }
                    }

                    // URL Input Field with Paste Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clip(RoundedCornerShape(smallR))
                            .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(smallR))
                            .padding(start = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.url_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = onSurfaceVar.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(tokens.primaryAccent.copy(alpha = 0.16f))
                                .border(0.75.dp, tokens.primaryAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(12.dp))
                        }
                    }

                    // Full-width Analyze Link CTA Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clip(RoundedCornerShape(smallR))
                            .background(tokens.heroGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = stringResource(R.string.btn_process_link),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 3. Exact Quick Access 4 Tiles replica
                Text(
                    text = stringResource(R.string.section_quick_access),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = onBg
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val qaItems = listOf(
                        Triple(stringResource(R.string.qa_video_dl), Icons.Rounded.VideoFile, tokens.primaryAccent),
                        Triple(stringResource(R.string.qa_audio_dl), Icons.Rounded.AudioFile, tokens.tertiaryAccent),
                        Triple(stringResource(R.string.qa_image_dl), Icons.Rounded.Image, tokens.secondaryAccent),
                        Triple(stringResource(R.string.qa_file_manager), Icons.Rounded.Folder, tokens.iconTint)
                    )
                    qaItems.forEach { (label, icon, tint) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(smallR))
                                .background(tokens.cardSurface)
                                .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(smallR))
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(tint.copy(alpha = 0.16f))
                                    .border(0.75.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 4. Exact Recent Activity & Stats 4 Blocks replica
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(smallR))
                        .background(tokens.cardSurface)
                        .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(smallR))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.section_recent_activity),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val stats = listOf(
                            Triple(stringResource(R.string.stat_active), "0", tokens.primaryAccent),
                            Triple(stringResource(R.string.stat_queued), "0", tokens.warning),
                            Triple(stringResource(R.string.stat_completed), completedCount.toString(), tokens.success),
                            Triple(stringResource(R.string.stat_total_data), totalDataLabel, tokens.tertiaryAccent)
                        )
                        stats.forEach { (lbl, valText, color) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(color.copy(alpha = if (tokens.isDark) 0.16f else 0.11f))
                                    .border(0.75.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .padding(vertical = 5.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(valText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1)
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = onSurfaceVar, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // 5. Exact Bottom Navigation Bar replica (responds live to NavStyle!)
                val navShape = RoundedCornerShape(if (navStyle == NavStyle.FLOATING) 16.dp else 10.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (navStyle == NavStyle.FLOATING) 6.dp else 0.dp)
                        .clip(navShape)
                        .background(if (navStyle == NavStyle.MINIMAL) tokens.background else tokens.cardSurface)
                        .let { m ->
                            if (navStyle == NavStyle.MINIMAL) m
                            else m.border(0.75.dp, tokens.borderSubtle, navShape)
                        }
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    val navItems = listOf(
                        stringResource(R.string.nav_home) to Icons.Rounded.Home,
                        stringResource(R.string.nav_gallery) to Icons.Rounded.PhotoLibrary,
                        stringResource(R.string.nav_player) to Icons.Rounded.PlayCircle,
                        stringResource(R.string.nav_browser) to Icons.Rounded.Public,
                        stringResource(R.string.nav_profile) to Icons.Rounded.Person
                    )
                    navItems.forEachIndexed { idx, (lbl, icon) ->
                        val active = idx == 0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (active && navStyle != NavStyle.MINIMAL) tokens.primaryAccent.copy(alpha = 0.18f)
                                        else Color.Transparent
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (active) tokens.primaryAccent else onSurfaceVar,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) tokens.primaryAccent else onSurfaceVar,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetGridTile(
    preset: ThemePreset,
    selected: Boolean,
    radius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = remember(preset) { previewPaletteForPreset(preset) }
    val borderColor by animateColorAsState(
        targetValue = if (selected) preview.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
        animationSpec = tween(160),
        label = "preset_border"
    )
    val interaction = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(radius)
    val heroBrush = remember(preview) {
        Brush.horizontalGradient(listOf(preview.primary, preview.secondary, preview.tertiary))
    }
    val softLine = preview.onBg.copy(alpha = if (preview.isDark) 0.18f else 0.12f)
    val subtleText = preview.onBg.copy(alpha = if (preview.isDark) 0.58f else 0.52f)
    val cardBorder = preview.primary.copy(alpha = if (preview.isDark) 0.35f else 0.22f)

    Surface(
        modifier = modifier
            .vaBouncePress(interaction, 0.96f)
            .clip(tileShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = tileShape,
        color = preview.background,
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 6.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Coded miniature VD Player Home Screen
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(preview.background)
                    .padding(horizontal = 7.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Mini Top Bar: Logo + Title + action icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(heroBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(preview.onBg.copy(alpha = 0.85f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(subtleText.copy(alpha = 0.55f))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(preview.card)
                                    .border(0.5.dp, cardBorder, RoundedCornerShape(3.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == 1) preview.tertiary else preview.primary)
                                )
                            }
                        }
                    }
                }

                // Mini Smart Downloader Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(preview.card)
                        .border(0.75.dp, preview.primary.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                        .padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(preview.onCard.copy(alpha = 0.85f))
                    )
                    // Single / Batch toggle pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(preview.elevated)
                            .padding(1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(heroBrush)
                        )
                        Spacer(Modifier.weight(1f))
                    }
                    // URL input box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.5.dp))
                            .border(0.5.dp, softLine, RoundedCornerShape(3.5.dp))
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(subtleText.copy(alpha = 0.45f))
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(preview.primary.copy(alpha = 0.25f))
                        )
                    }
                    // Analyze Link CTA button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(heroBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }
                }

                // Mini Quick Access 4 Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val tileTints = listOf(preview.primary, preview.tertiary, preview.secondary, preview.primary)
                    tileTints.forEach { tint ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(preview.card)
                                .border(0.5.dp, softLine, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(tint.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(tint)
                                )
                            }
                        }
                    }
                }

                // Mini Recent Activity & Stats 4 Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(preview.card)
                        .border(0.5.dp, softLine, RoundedCornerShape(5.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val statColors = listOf(
                        preview.primary,
                        Color(0xFFF59E0B),
                        Color(0xFF22C55E),
                        preview.tertiary
                    )
                    statColors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(2.5.dp))
                                .background(c.copy(alpha = if (preview.isDark) 0.20f else 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(8.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(c)
                            )
                        }
                    }
                }

                // Mini Bottom Nav Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(preview.card)
                        .border(0.5.dp, softLine, RoundedCornerShape(5.dp))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(5) { idx ->
                        Box(
                            modifier = Modifier
                                .width(if (idx == 0) 14.dp else 7.dp)
                                .height(if (idx == 0) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 0) preview.primary.copy(alpha = 0.24f) else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.5.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) preview.primary else subtleText.copy(alpha = 0.55f))
                            )
                        }
                    }
                }
            }

            // Preset Footer Bar with Name, Color Dots & Selected Checkmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(preview.card)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(preset.labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = preview.onCard,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (selected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = preview.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(preview.primary))
                        Box(Modifier.size(7.dp).clip(CircleShape).background(preview.secondary))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    swatches: List<Long?>,
    selected: Long?,
    accent: Color,
    onSelect: (Long?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        swatches.forEach { hex ->
            val isSel = selected == hex
            val fillColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant
            val checkTint = if (fillColor.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
            val interaction = remember { MutableInteractionSource() }

            // Enforce 48.dp touch target around 34.dp visual swatch
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .vaBouncePress(interaction, 0.9f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        onClick = { onSelect(hex) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSel) 36.dp else 32.dp)
                        .clip(CircleShape)
                        .background(fillColor)
                        .border(
                            width = if (isSel) 2.5.dp else 1.dp,
                            color = if (isSel) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (hex == null) {
                        Text(
                            text = stringResource(R.string.theme_auto),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else if (isSel) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun LabeledSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    badge: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            valueRange = valueRange,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.18f)
            )
        )
    }
}

@Composable
private fun SegmentedChoiceTile(
    label: String,
    selected: Boolean,
    accent: Color,
    radius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(radius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(radius),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
