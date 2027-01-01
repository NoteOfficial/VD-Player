package com.tkofficial.videodownloder.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.tkofficial.videodownloder.engine.CookieHealthReport
import com.tkofficial.videodownloder.models.DownloaderEngineMode
import com.tkofficial.videodownloder.ui.components.VaButton
import com.tkofficial.videodownloder.ui.components.VaCard
import com.tkofficial.videodownloder.ui.components.VaOutlinedButton
import com.tkofficial.videodownloder.ui.components.VaTextButton
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens

@Composable
fun DownloaderEngineModeCard(
    currentMode: DownloaderEngineMode,
    onSelectMode: (DownloaderEngineMode) -> Unit,
    onCleanCache: () -> Unit
) {
    val tokens = LocalVaTokens.current
    val isLocal = currentMode == DownloaderEngineMode.LOCAL_ENGINE

    VaCard(highlighted = true) {
        Text(stringResource(R.string.engine_mode_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.engine_mode_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLocal) {
                VaButton(
                    onClick = { onSelectMode(DownloaderEngineMode.LOCAL_ENGINE) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("engine_mode_local_btn")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.engine_mode_local_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                VaOutlinedButton(
                    onClick = { onSelectMode(DownloaderEngineMode.API_LINK) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("engine_mode_api_btn")
                ) {
                    Icon(Icons.Rounded.Api, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.engine_mode_api_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                VaOutlinedButton(
                    onClick = { onSelectMode(DownloaderEngineMode.LOCAL_ENGINE) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("engine_mode_local_btn")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.engine_mode_local_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                VaButton(
                    onClick = { onSelectMode(DownloaderEngineMode.API_LINK) },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("engine_mode_api_btn")
                ) {
                    Icon(Icons.Rounded.Api, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.engine_mode_api_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(tokens.success, CircleShape)
            )
            Text(
                text = if (isLocal) {
                    stringResource(R.string.engine_mode_local_active)
                } else {
                    stringResource(R.string.engine_mode_api_active)
                },
                style = MaterialTheme.typography.labelMedium,
                color = tokens.success
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.engine_compliance_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isLocal) {
            Spacer(Modifier.height(10.dp))
            VaOutlinedButton(
                onClick = onCleanCache,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("engine_clean_cache_btn")
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.engine_clean_cache_btn))
            }
        }
    }
}

@Composable
fun CookieVaultCard(
    profileLabel: String,
    health: CookieHealthReport,
    onSaveLabel: (String) -> Unit,
    onSignInCapture: (url: String, domain: String) -> Unit,
    onImportFile: () -> Unit,
    onPasteCookies: () -> Unit,
    onVerify: () -> Unit,
    onClear: () -> Unit,
    onExportDiagnostics: () -> Unit
) {
    val tokens = LocalVaTokens.current
    var expanded by remember { mutableStateOf(false) }
    var showPlatformPicker by remember { mutableStateOf(false) }
    var labelDraft by remember(profileLabel) { mutableStateOf(profileLabel) }

    VaCard(lightweight = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable { expanded = !expanded }
                .testTag("cookie_vault_toggle_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(20.dp))
                Column {
                    Text(stringResource(R.string.cookie_vault_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$profileLabel • ${health.maskedSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = tokens.iconTint
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.cookie_vault_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it },
                    label = { Text(stringResource(R.string.cookie_vault_profile_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        VaTextButton(onClick = { onSaveLabel(labelDraft) }) {
                            Text(stringResource(R.string.btn_save))
                        }
                    }
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = health.facebookReady, onClick = onVerify, label = { Text("Facebook") })
                    FilterChip(selected = health.instagramReady, onClick = onVerify, label = { Text("Instagram") })
                    FilterChip(selected = health.tiktokReady, onClick = onVerify, label = { Text("TikTok") })
                    FilterChip(selected = health.youtubeReady, onClick = onVerify, label = { Text("YouTube") })
                }

                VaButton(
                    onClick = { showPlatformPicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cookie_vault_signin_btn")
                ) {
                    Text(stringResource(R.string.cookie_vault_sign_in_btn))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaOutlinedButton(
                        onClick = onImportFile,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.cookie_vault_import_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    VaOutlinedButton(
                        onClick = onPasteCookies,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.cookie_vault_paste_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaOutlinedButton(
                        onClick = onVerify,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.cookie_vault_verify_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    VaOutlinedButton(
                        onClick = onClear,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.cookie_vault_clear_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                VaTextButton(
                    onClick = onExportDiagnostics,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.cookie_vault_diag_btn))
                }
            }
        }
    }

    if (showPlatformPicker) {
        val targets = listOf(
            Triple("Facebook", "https://m.facebook.com/login/", ".facebook.com"),
            Triple("Instagram", "https://www.instagram.com/accounts/login/", ".instagram.com"),
            Triple("TikTok", "https://www.tiktok.com/login", ".tiktok.com"),
            Triple("YouTube", "https://accounts.google.com/ServiceLogin?service=youtube", ".youtube.com")
        )
        AlertDialog(
            onDismissRequest = { showPlatformPicker = false },
            title = { Text(stringResource(R.string.cookie_vault_pick_platform)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    targets.forEach { (name, url, domain) ->
                        VaOutlinedButton(
                            onClick = {
                                showPlatformPicker = false
                                onSignInCapture(url, domain)
                            },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(name)
                        }
                    }
                }
            },
            confirmButton = {
                VaTextButton(onClick = { showPlatformPicker = false }) {
                    Text(stringResource(R.string.cookie_vault_close))
                }
            }
        )
    }
}
