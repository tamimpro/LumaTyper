package com.example.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.KeyboardLanguage
import com.example.core.model.SmartPasteConfig
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SmartPasteStatus
import com.example.data.db.ClipboardHistoryEntity
import com.example.engine.smartpaste.GraphemeSegmenter
import com.example.ui.theme.BodySansFamily
import com.example.ui.theme.KeyboardThemePalette
import com.example.ui.theme.MonoCodeFamily
import java.util.Locale

@Composable
fun SmartPasteImePanel(
    palette: KeyboardThemePalette,
    language: KeyboardLanguage,
    isSensitiveField: Boolean,
    draftText: String,
    onDraftTextChange: (String) -> Unit,
    onRefreshClipboard: () -> Unit,
    smartPasteConfig: SmartPasteConfig,
    onSelectProfile: (SmartPasteProfile) -> Unit,
    smartPasteState: SmartPasteState,
    estimatedDurationMs: Long,
    clipboardHistory: List<ClipboardHistoryEntity>,
    historyEnabled: Boolean,
    onSelectHistoryItem: (ClipboardHistoryEntity) -> Unit,
    onTogglePinHistory: (ClipboardHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("smart_paste_ime_panel")
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("smart_paste_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to keyboard",
                        tint = palette.chipText
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Smart Paste",
                        color = palette.chipText,
                        fontFamily = BodySansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${language.displayName} · ${smartPasteConfig.effectiveProfile.displayName}",
                        color = palette.accent,
                        fontFamily = BodySansFamily,
                        fontSize = 11.sp
                    )
                }
            }

            if (!isSensitiveField && !smartPasteState.isActive) {
                IconButton(
                    onClick = onRefreshClipboard,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("refresh_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Read latest system clipboard",
                        tint = palette.accent
                    )
                }
            }
        }

        if (isSensitiveField) {
            // Strict privacy shield in password / sensitive fields
            Surface(
                color = palette.chipSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Privacy shield",
                        tint = palette.accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Clipboard Disabled in Sensitive Field",
                            color = palette.chipText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "LumaTyper protects password and private inputs by pausing clipboard reading and Smart Paste here.",
                            color = palette.chipText.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
            return
        }

        AnimatedContent(
            targetState = smartPasteState.isActive || smartPasteState.status == SmartPasteStatus.COMPLETED,
            label = "smart_paste_mode"
        ) { showProgressView ->
            if (showProgressView) {
                SmartPasteActiveProgressView(
                    palette = palette,
                    state = smartPasteState,
                    onPause = onPause,
                    onResume = onResume,
                    onStop = onStop,
                    onRestart = onRestart,
                    onDoneBack = onClose
                )
            } else {
                SmartPastePreviewView(
                    palette = palette,
                    draftText = draftText,
                    onDraftTextChange = onDraftTextChange,
                    config = smartPasteConfig,
                    estimatedDurationMs = estimatedDurationMs,
                    clipboardHistory = clipboardHistory,
                    historyEnabled = historyEnabled,
                    onSelectProfile = onSelectProfile,
                    onSelectHistoryItem = onSelectHistoryItem,
                    onTogglePinHistory = onTogglePinHistory,
                    onDeleteHistoryItem = onDeleteHistoryItem,
                    onStartSmartPaste = onStartSmartPaste,
                    onInstantPaste = onInstantPaste,
                    errorMessage = smartPasteState.errorMessage
                )
            }
        }
    }
}

@Composable
private fun SmartPastePreviewView(
    palette: KeyboardThemePalette,
    draftText: String,
    onDraftTextChange: (String) -> Unit,
    config: SmartPasteConfig,
    estimatedDurationMs: Long,
    clipboardHistory: List<ClipboardHistoryEntity>,
    historyEnabled: Boolean,
    onSelectProfile: (SmartPasteProfile) -> Unit,
    onSelectHistoryItem: (ClipboardHistoryEntity) -> Unit,
    onTogglePinHistory: (ClipboardHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    errorMessage: String?
) {
    val wordCount = GraphemeSegmenter.countWords(draftText)
    val clusterCount = GraphemeSegmenter.segment(draftText).size
    val charCount = draftText.length

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Editable Preview Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp, max = 96.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.chipSurface)
                .border(1.dp, palette.keyBorder, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            if (draftText.isEmpty()) {
                Text(
                    text = "System clipboard is empty. Copy text in any app, then tap Refresh above.",
                    color = palette.chipText.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
            BasicTextField(
                value = draftText,
                onValueChange = onDraftTextChange,
                textStyle = TextStyle(
                    color = palette.chipText,
                    fontFamily = BodySansFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_paste_preview_input")
            )
        }

        // Metrics Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$charCount chars · $wordCount words · $clusterCount units",
                color = palette.chipText.copy(alpha = 0.8f),
                fontFamily = MonoCodeFamily,
                fontSize = 11.sp
            )
            Text(
                text = if (config.effectiveProfile == SmartPasteProfile.INSTANT) {
                    "ETA: Instant"
                } else {
                    "ETA: ${formatDuration(estimatedDurationMs)}"
                },
                color = palette.accent,
                fontFamily = MonoCodeFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }

        // Speed Profile Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmartPasteProfile.entries.forEach { profile ->
                val selected = config.effectiveProfile == profile
                Surface(
                    color = if (selected) palette.actionKeySurface else palette.chipSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.accent else palette.keyBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectProfile(profile) }
                        .testTag("profile_chip_${profile.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = profile.displayName,
                            color = if (selected) palette.actionKeyContent else palette.chipText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (profile == SmartPasteProfile.CUSTOM) {
                                "${config.customWpm} WPM"
                            } else {
                                profile.wpmRangeLabel
                            },
                            color = if (selected) {
                                palette.actionKeyContent.copy(alpha = 0.8f)
                            } else {
                                palette.chipText.copy(alpha = 0.7f)
                            },
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = palette.accent,
                fontSize = 11.sp
            )
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStartSmartPaste,
                enabled = draftText.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.actionKeySurface,
                    contentColor = palette.actionKeyContent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .height(44.dp)
                    .testTag("smart_paste_start_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Start Smart Paste",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            OutlinedButton(
                onClick = onInstantPaste,
                enabled = draftText.isNotEmpty(),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(0.95f)
                    .height(44.dp)
                    .testTag("smart_paste_instant_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Instant",
                    color = palette.chipText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }

        // Optional Local Clipboard History
        if (historyEnabled && clipboardHistory.isNotEmpty()) {
            Text(
                text = "Recent Local Clips",
                color = palette.chipText.copy(alpha = 0.75f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                clipboardHistory.take(8).forEach { entry ->
                    Surface(
                        color = palette.chipSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.keyBorder),
                        modifier = Modifier
                            .width(168.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectHistoryItem(entry) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (entry.isPinned) Icons.Default.PushPin else Icons.Default.ContentPaste,
                                contentDescription = "Pin clip",
                                tint = if (entry.isPinned) palette.accent else palette.chipText.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onTogglePinHistory(entry) }
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = entry.content.replace("\n", " "),
                                color = palette.chipText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete clip",
                                tint = palette.chipText.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { onDeleteHistoryItem(entry.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartPasteActiveProgressView(
    palette: KeyboardThemePalette,
    state: SmartPasteState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onDoneBack: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 120),
        label = "smart_paste_progress"
    )

    Surface(
        color = palette.chipSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (state.status) {
                        SmartPasteStatus.RUNNING -> "Typing naturally…"
                        SmartPasteStatus.PAUSED -> "Paused"
                        SmartPasteStatus.COMPLETED -> "Smart Paste Completed"
                        SmartPasteStatus.STOPPED -> "Stopped"
                        else -> "Smart Paste"
                    },
                    color = palette.chipText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = state.activeProfile.displayName,
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = palette.accent,
                trackColor = palette.keyBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("smart_paste_progress_bar")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${state.charsDone} / ${state.totalChars} chars",
                    color = palette.chipText.copy(alpha = 0.85f),
                    fontFamily = MonoCodeFamily,
                    fontSize = 12.sp
                )
                Text(
                    text = if (state.status == SmartPasteStatus.COMPLETED) {
                        "100%"
                    } else {
                        "Remaining: ${formatDuration(state.estimatedRemainingMs)}"
                    },
                    color = palette.accent,
                    fontFamily = MonoCodeFamily,
                    fontSize = 12.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.status == SmartPasteStatus.RUNNING) {
                    Button(
                        onClick = onPause,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.actionKeySurface,
                            contentColor = palette.actionKeyContent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("smart_paste_pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                } else if (state.status == SmartPasteStatus.PAUSED) {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.actionKeySurface,
                            contentColor = palette.actionKeyContent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("smart_paste_resume_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Resume", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onDoneBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.actionKeySurface,
                            contentColor = palette.actionKeyContent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text("Done", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, palette.keyBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("smart_paste_restart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Restart Smart Paste",
                        tint = palette.chipText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (state.isActive) {
                    OutlinedButton(
                        onClick = onStop,
                        border = BorderStroke(1.dp, palette.accent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("smart_paste_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop Smart Paste",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0s"
    val totalSeconds = (ms / 1000L).coerceAtLeast(1L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes > 0L) {
        String.format(Locale.US, "%dm %02ds", minutes, seconds)
    } else {
        "${seconds}s"
    }
}
