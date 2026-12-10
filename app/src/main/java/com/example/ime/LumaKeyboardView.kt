package com.example.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardPage
import com.example.core.model.KeyboardPanel
import com.example.core.model.KeyboardSettings
import com.example.core.model.ShiftState
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SmartPasteState
import com.example.core.model.SpacebarSwipeMode
import com.example.core.model.SuggestionCandidate
import com.example.data.db.ClipboardHistoryEntity
import com.example.ui.theme.BodySansFamily
import com.example.ui.theme.KeyboardThemeManager
import com.example.ui.theme.KeyboardThemePalette
import com.example.ui.theme.MonoCodeFamily
import kotlinx.coroutines.delay

/**
 * Complete Jetpack Compose keyboard view shared by [LumaTyperImeService] and
 * the in-app Dashboard interactive preview.
 */
@Composable
fun LumaKeyboardView(
    settings: KeyboardSettings,
    shiftState: ShiftState,
    page: KeyboardPage,
    panel: KeyboardPanel,
    composingDisplay: String,
    suggestions: List<SuggestionCandidate>,
    isSensitiveField: Boolean,
    enterActionLabel: String,
    smartPasteDraft: String,
    smartPasteState: SmartPasteState,
    smartPasteEtaMs: Long,
    clipboardHistory: List<ClipboardHistoryEntity>,
    recentEmojis: List<String>,
    reducedMotion: Boolean,
    onCharacterKey: (String) -> Unit,
    onLongPressCharacter: (String) -> Unit,
    onBackspace: () -> Unit,
    onShiftTap: () -> Unit,
    onShiftDoubleTap: () -> Unit,
    onSpaceTap: () -> Unit,
    onEnterTap: () -> Unit,
    onToggleLanguage: () -> Unit,
    onMoveCursor: (dx: Int, dy: Int) -> Unit,
    onPageChange: (KeyboardPage) -> Unit,
    onPanelChange: (KeyboardPanel) -> Unit,
    onSuggestionTap: (SuggestionCandidate) -> Unit,
    onOpenSmartPaste: () -> Unit,
    onSmartPasteDraftChange: (String) -> Unit,
    onRefreshClipboard: () -> Unit,
    onSmartPasteProfileChange: (SmartPasteProfile) -> Unit,
    onStartSmartPaste: () -> Unit,
    onInstantPaste: () -> Unit,
    onPauseSmartPaste: () -> Unit,
    onResumeSmartPaste: () -> Unit,
    onStopSmartPaste: () -> Unit,
    onRestartSmartPaste: () -> Unit,
    onSelectHistoryItem: (ClipboardHistoryEntity) -> Unit,
    onTogglePinHistory: (ClipboardHistoryEntity) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onEmojiSelected: (String) -> Unit,
    onSelectAll: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onVoiceInput: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = remember(settings) { KeyboardThemeManager.resolve(settings) }
    val animate = settings.animationsEnabled && !reducedMotion
    var activeLongPressOptions by remember { mutableStateOf<List<String>>(emptyList()) }

    val baseRowHeight = (46f * settings.keyboardHeightScale).dp
    val keyFontSp = (18f * settings.keyFontSizeScale).sp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.backgroundGradient)
            .testTag("luma_keyboard_root")
    ) {
        // Painted museum / parchment / custom photo backdrop
        KeyboardBackdropLayer(palette = palette)

        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Utility & Suggestion Strip
            KeyboardTopBar(
                palette = palette,
                language = settings.language,
                composingDisplay = composingDisplay,
                suggestions = suggestions,
                isSensitiveField = isSensitiveField,
                activePanel = panel,
                smartPasteActive = smartPasteState.isActive,
                smartPasteProgress = smartPasteState.progress,
                onSuggestionTap = onSuggestionTap,
                onOpenSmartPaste = onOpenSmartPaste,
                onToggleEmoji = {
                    onPanelChange(if (panel == KeyboardPanel.EMOJI) KeyboardPanel.KEYBOARD else KeyboardPanel.EMOJI)
                },
                onToggleEditing = {
                    onPanelChange(if (panel == KeyboardPanel.TEXT_EDITING) KeyboardPanel.KEYBOARD else KeyboardPanel.TEXT_EDITING)
                },
                onVoiceInput = onVoiceInput,
                onOpenSettings = onOpenSettings
            )

            // Long-press character picker overlay strip
            AnimatedVisibility(visible = activeLongPressOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.toolbarSurface)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    activeLongPressOptions.forEach { alt ->
                        Surface(
                            color = palette.keySurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.accent),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onLongPressCharacter(alt)
                                    activeLongPressOptions = emptyList()
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = alt,
                                    color = palette.keyText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Surface(
                        color = palette.specialKeySurface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { activeLongPressOptions = emptyList() }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✕", color = palette.chipText, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Main Body: Keyboard | Smart Paste | Emoji | Editing
            when (panel) {
                KeyboardPanel.SMART_PASTE -> {
                    SmartPasteImePanel(
                        palette = palette,
                        language = settings.language,
                        isSensitiveField = isSensitiveField,
                        draftText = smartPasteDraft,
                        onDraftTextChange = onSmartPasteDraftChange,
                        onRefreshClipboard = onRefreshClipboard,
                        smartPasteConfig = settings.smartPasteConfig,
                        onSelectProfile = onSmartPasteProfileChange,
                        smartPasteState = smartPasteState,
                        estimatedDurationMs = smartPasteEtaMs,
                        clipboardHistory = clipboardHistory,
                        historyEnabled = settings.clipboardHistoryEnabled,
                        onSelectHistoryItem = onSelectHistoryItem,
                        onTogglePinHistory = onTogglePinHistory,
                        onDeleteHistoryItem = onDeleteHistoryItem,
                        onStartSmartPaste = onStartSmartPaste,
                        onInstantPaste = onInstantPaste,
                        onPause = onPauseSmartPaste,
                        onResume = onResumeSmartPaste,
                        onStop = onStopSmartPaste,
                        onRestart = onRestartSmartPaste,
                        onClose = { onPanelChange(KeyboardPanel.KEYBOARD) }
                    )
                }

                KeyboardPanel.EMOJI -> {
                    EmojiPickerPanel(
                        palette = palette,
                        recentEmojis = recentEmojis,
                        onEmojiSelected = onEmojiSelected,
                        onBackspace = onBackspace,
                        onClose = { onPanelChange(KeyboardPanel.KEYBOARD) }
                    )
                }

                KeyboardPanel.TEXT_EDITING -> {
                    TextEditingPanel(
                        palette = palette,
                        isSensitiveField = isSensitiveField,
                        onMoveCursor = onMoveCursor,
                        onSelectAll = onSelectAll,
                        onCut = onCut,
                        onCopy = onCopy,
                        onPaste = onPaste,
                        onClose = { onPanelChange(KeyboardPanel.KEYBOARD) }
                    )
                }

                KeyboardPanel.KEYBOARD -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Optional dedicated Number Row
                        if (settings.showNumberRow && page == KeyboardPage.LETTERS) {
                            val numRow = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                                KeyboardLayouts.banglaNumbersRow
                            } else {
                                KeyboardLayouts.englishNumbersRow
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                numRow.forEach { spec ->
                                    LumaKeyCap(
                                        label = spec.primary,
                                        subHint = spec.hint,
                                        palette = palette,
                                        height = (36f * settings.keyboardHeightScale).dp,
                                        fontSizeSp = (14f * settings.keyFontSizeScale).sp,
                                        animate = animate,
                                        onTap = {
                                            activeLongPressOptions = emptyList()
                                            onCharacterKey(spec.primary)
                                        },
                                        onLongPress = if (spec.longPressOptions.isNotEmpty()) {
                                            { activeLongPressOptions = spec.longPressOptions }
                                        } else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        when (page) {
                            KeyboardPage.LETTERS -> {
                                val rows = KeyboardLayouts.letterRows(settings.language)
                                // Row 1 (10 keys)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rows[0].forEach { spec ->
                                        val display = applyShiftLabel(spec.primary, shiftState)
                                        LumaKeyCap(
                                            label = display,
                                            subHint = if (settings.showNumberRow && settings.language == KeyboardLanguage.ENGLISH) null else spec.hint,
                                            palette = palette,
                                            height = baseRowHeight,
                                            fontSizeSp = keyFontSp,
                                            animate = animate,
                                            onTap = {
                                                activeLongPressOptions = emptyList()
                                                onCharacterKey(display)
                                            },
                                            onLongPress = if (spec.longPressOptions.isNotEmpty()) {
                                                { activeLongPressOptions = spec.longPressOptions }
                                            } else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // Row 2 (9 keys centered with side spacers)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rows[1].forEach { spec ->
                                        val display = applyShiftLabel(spec.primary, shiftState)
                                        LumaKeyCap(
                                            label = display,
                                            subHint = spec.hint,
                                            palette = palette,
                                            height = baseRowHeight,
                                            fontSizeSp = keyFontSp,
                                            animate = animate,
                                            onTap = {
                                                activeLongPressOptions = emptyList()
                                                onCharacterKey(display)
                                            },
                                            onLongPress = if (spec.longPressOptions.isNotEmpty()) {
                                                { activeLongPressOptions = spec.longPressOptions }
                                            } else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // Row 3 (Shift + 7 keys + Backspace)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ShiftKeyCap(
                                        shiftState = shiftState,
                                        palette = palette,
                                        height = baseRowHeight,
                                        onTap = onShiftTap,
                                        onDoubleTap = onShiftDoubleTap,
                                        modifier = Modifier.weight(1.45f)
                                    )
                                    rows[2].forEach { spec ->
                                        val display = applyShiftLabel(spec.primary, shiftState)
                                        LumaKeyCap(
                                            label = display,
                                            subHint = spec.hint,
                                            palette = palette,
                                            height = baseRowHeight,
                                            fontSizeSp = keyFontSp,
                                            animate = animate,
                                            onTap = {
                                                activeLongPressOptions = emptyList()
                                                onCharacterKey(display)
                                            },
                                            onLongPress = if (spec.longPressOptions.isNotEmpty()) {
                                                { activeLongPressOptions = spec.longPressOptions }
                                            } else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    RepeatableBackspaceKey(
                                        palette = palette,
                                        height = baseRowHeight,
                                        onBackspace = onBackspace,
                                        modifier = Modifier.weight(1.45f)
                                    )
                                }
                            }

                            KeyboardPage.SYMBOLS_1, KeyboardPage.SYMBOLS_2 -> {
                                val symRows = if (page == KeyboardPage.SYMBOLS_1) {
                                    KeyboardLayouts.symbolsPage1(settings.language)
                                } else {
                                    KeyboardLayouts.symbolsPage2
                                }
                                symRows.forEachIndexed { rowIndex, row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (rowIndex == 2) {
                                            SpecialLabelKey(
                                                label = if (page == KeyboardPage.SYMBOLS_1) "=\\<" else "123",
                                                palette = palette,
                                                height = baseRowHeight,
                                                onTap = {
                                                    onPageChange(
                                                        if (page == KeyboardPage.SYMBOLS_1) KeyboardPage.SYMBOLS_2 else KeyboardPage.SYMBOLS_1
                                                    )
                                                },
                                                modifier = Modifier.weight(1.4f)
                                            )
                                        }
                                        row.forEach { spec ->
                                            LumaKeyCap(
                                                label = spec.primary,
                                                subHint = null,
                                                palette = palette,
                                                height = baseRowHeight,
                                                fontSizeSp = (16f * settings.keyFontSizeScale).sp,
                                                animate = animate,
                                                onTap = {
                                                    activeLongPressOptions = emptyList()
                                                    onCharacterKey(spec.primary)
                                                },
                                                onLongPress = if (spec.longPressOptions.isNotEmpty()) {
                                                    { activeLongPressOptions = spec.longPressOptions }
                                                } else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowIndex == 2) {
                                            RepeatableBackspaceKey(
                                                palette = palette,
                                                height = baseRowHeight,
                                                onBackspace = onBackspace,
                                                modifier = Modifier.weight(1.4f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Row: ?123 | Comma/Globe | Spacebar (Swipe to Switch Lang) | Period/Dari | Enter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SpecialLabelKey(
                                label = if (page == KeyboardPage.LETTERS) {
                                    if (settings.language == KeyboardLanguage.BANGLA_AVRO) "১২৩" else "?123"
                                } else {
                                    if (settings.language == KeyboardLanguage.BANGLA_AVRO) "অভ্র" else "ABC"
                                },
                                palette = palette,
                                height = baseRowHeight,
                                onTap = {
                                    onPageChange(
                                        if (page == KeyboardPage.LETTERS) KeyboardPage.SYMBOLS_1 else KeyboardPage.LETTERS
                                    )
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("symbols_toggle_key")
                            )

                            SpecialIconKey(
                                icon = Icons.Default.Language,
                                contentDescription = "Switch language",
                                palette = palette,
                                height = baseRowHeight,
                                onTap = onToggleLanguage,
                                modifier = Modifier
                                    .weight(1.05f)
                                    .testTag("language_globe_key")
                            )

                            SpacebarKey(
                                language = settings.language,
                                swipeMode = settings.spacebarSwipeMode,
                                palette = palette,
                                height = baseRowHeight,
                                animate = animate,
                                onTap = onSpaceTap,
                                onSwipeLanguage = onToggleLanguage,
                                onMoveCursorX = { dx -> onMoveCursor(dx, 0) },
                                modifier = Modifier
                                    .weight(4.1f)
                                    .testTag("spacebar_key")
                            )

                            val periodLabel = if (settings.language == KeyboardLanguage.BANGLA_AVRO) "।" else "."
                            LumaKeyCap(
                                label = periodLabel,
                                subHint = ",",
                                palette = palette,
                                height = baseRowHeight,
                                fontSizeSp = (18f * settings.keyFontSizeScale).sp,
                                animate = animate,
                                onTap = { onCharacterKey(periodLabel) },
                                onLongPress = {
                                    activeLongPressOptions = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                                        KeyboardLayouts.punctuationLongPressBangla
                                    } else {
                                        KeyboardLayouts.punctuationLongPressEnglish
                                    }
                                },
                                modifier = Modifier.weight(1.05f)
                            )

                            EnterActionKey(
                                label = enterActionLabel,
                                palette = palette,
                                height = baseRowHeight,
                                onTap = onEnterTap,
                                modifier = Modifier
                                    .weight(1.55f)
                                    .testTag("enter_action_key")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.KeyboardBackdropLayer(palette: KeyboardThemePalette) {
    Box(modifier = Modifier.matchParentSize()) {
        if (palette.customBackgroundUri != null) {
            AsyncImage(
                model = palette.customBackgroundUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.backdropScrim)
            )
        } else if (palette.backgroundDrawableRes != null) {
            Image(
                painter = painterResource(id = palette.backgroundDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.backdropScrim)
            )
        }
    }
}

@Composable
private fun KeyboardTopBar(
    palette: KeyboardThemePalette,
    language: KeyboardLanguage,
    composingDisplay: String,
    suggestions: List<SuggestionCandidate>,
    isSensitiveField: Boolean,
    activePanel: KeyboardPanel,
    smartPasteActive: Boolean,
    smartPasteProgress: Float,
    onSuggestionTap: (SuggestionCandidate) -> Unit,
    onOpenSmartPaste: () -> Unit,
    onToggleEmoji: () -> Unit,
    onToggleEditing: () -> Unit,
    onVoiceInput: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.toolbarSurface)
    ) {
        // Row 1: Action Toolbar + Hero Smart Paste Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Hero Smart Paste / Clipboard Trigger
            Surface(
                color = if (activePanel == KeyboardPanel.SMART_PASTE || smartPasteActive) {
                    palette.actionKeySurface
                } else {
                    palette.accentSoft
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenSmartPaste)
                    .testTag("toolbar_smart_paste_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPasteGo,
                        contentDescription = "Smart Paste & Clipboard",
                        tint = if (activePanel == KeyboardPanel.SMART_PASTE || smartPasteActive) {
                            palette.actionKeyContent
                        } else {
                            palette.accent
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (smartPasteActive) {
                            "Pasting ${(smartPasteProgress * 100).toInt()}%"
                        } else {
                            "Smart Paste"
                        },
                        color = if (activePanel == KeyboardPanel.SMART_PASTE || smartPasteActive) {
                            palette.actionKeyContent
                        } else {
                            palette.chipText
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isSensitiveField) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Private password mode active",
                        tint = palette.accent,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(16.dp)
                    )
                }
                IconButton(
                    onClick = onToggleEmoji,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("toolbar_emoji_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEmotions,
                        contentDescription = "Emoji picker",
                        tint = if (activePanel == KeyboardPanel.EMOJI) palette.accent else palette.chipText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onToggleEditing,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("toolbar_editing_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Cursor and text editing",
                        tint = if (activePanel == KeyboardPanel.TEXT_EDITING) palette.accent else palette.chipText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onVoiceInput,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("toolbar_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice typing",
                        tint = palette.chipText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("toolbar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "LumaTyper settings",
                        tint = palette.chipText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Row 2: Live Suggestion & Avro Transliteration Strip (shown in Keyboard mode)
        if (activePanel == KeyboardPanel.KEYBOARD) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSensitiveField) {
                    Text(
                        text = "Private field — learning & suggestions paused",
                        color = palette.chipText.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                } else {
                    if (language == KeyboardLanguage.BANGLA_AVRO && composingDisplay.isNotEmpty()) {
                        Surface(
                            color = palette.accentSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = composingDisplay,
                                color = palette.accent,
                                fontFamily = MonoCodeFamily,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }

                    suggestions.forEach { candidate ->
                        Surface(
                            color = if (candidate.isPrimary) palette.accentSoft else palette.chipSurface,
                            shape = RoundedCornerShape(9.dp),
                            border = if (candidate.isPrimary) {
                                BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
                            } else {
                                BorderStroke(0.5.dp, palette.keyBorder)
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onSuggestionTap(candidate) }
                                .testTag("suggestion_chip_${candidate.text}")
                        ) {
                            Text(
                                text = candidate.text,
                                color = palette.chipText,
                                fontWeight = if (candidate.isPrimary) FontWeight.Bold else FontWeight.Medium,
                                fontSize = if (candidate.isEmoji) 16.sp else 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LumaKeyCap(
    label: String,
    subHint: String?,
    palette: KeyboardThemePalette,
    height: Dp,
    fontSizeSp: androidx.compose.ui.unit.TextUnit,
    animate: Boolean,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "key_scale"
    )

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .shadow(elevation = if (pressed) 0.dp else 1.5.dp, shape = RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(if (pressed) palette.keyPressedSurface else palette.keySurface)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(palette.keyHighlight, palette.keyBorder)),
                shape = RoundedCornerShape(9.dp)
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap,
                onLongClick = onLongPress
            ),
        contentAlignment = Alignment.Center
    ) {
        if (subHint != null) {
            Text(
                text = subHint,
                color = palette.keySubText,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            color = palette.keyText,
            fontFamily = BodySansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSizeSp,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShiftKeyCap(
    shiftState: ShiftState,
    palette: KeyboardThemePalette,
    height: Dp,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = shiftState != ShiftState.OFF
    val bg = if (active) palette.actionKeySurface else palette.specialKeySurface
    val fg = if (active) palette.actionKeyContent else palette.chipText

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(0.75.dp, palette.keyBorder, RoundedCornerShape(9.dp))
            .combinedClickable(
                onClick = onTap,
                onDoubleClick = onDoubleTap
            )
            .testTag("shift_key"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (shiftState == ShiftState.CAPS_LOCK) {
                Icons.Default.KeyboardCapslock
            } else {
                Icons.Outlined.KeyboardArrowUp
            },
            contentDescription = when (shiftState) {
                ShiftState.OFF -> "Shift off"
                ShiftState.SINGLE -> "Shift active"
                ShiftState.CAPS_LOCK -> "Caps Lock active"
            },
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun RepeatableBackspaceKey(
    palette: KeyboardThemePalette,
    height: Dp,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isHolding by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            delay(380L)
            while (isHolding) {
                onBackspace()
                delay(55L)
            }
        }
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isHolding) palette.keyPressedSurface else palette.specialKeySurface)
            .border(0.75.dp, palette.keyBorder, RoundedCornerShape(9.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onBackspace()
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            }
            .testTag("backspace_key"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Backspace",
            tint = palette.chipText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpacebarKey(
    language: KeyboardLanguage,
    swipeMode: SpacebarSwipeMode,
    palette: KeyboardThemePalette,
    height: Dp,
    animate: Boolean,
    onTap: () -> Unit,
    onSwipeLanguage: () -> Unit,
    onMoveCursorX: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var switchedInGesture by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(height)
            .shadow(1.5.dp, RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(palette.keySurface)
            .border(
                0.75.dp,
                Brush.verticalGradient(listOf(palette.keyHighlight, palette.keyBorder)),
                RoundedCornerShape(9.dp)
            )
            .pointerInput(swipeMode) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(swipeMode) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        switchedInGesture = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag += dragAmount
                        if (swipeMode == SpacebarSwipeMode.SWITCH_LANGUAGE) {
                            if (!switchedInGesture && kotlin.math.abs(accumulatedDrag) > 56f) {
                                switchedInGesture = true
                                onSwipeLanguage()
                            }
                        } else {
                            val step = 28f
                            while (accumulatedDrag >= step) {
                                onMoveCursorX(1)
                                accumulatedDrag -= step
                            }
                            while (accumulatedDrag <= -step) {
                                onMoveCursorX(-1)
                                accumulatedDrag += step
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = language,
            transitionSpec = {
                if (animate) {
                    (slideInHorizontally { it / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 2 } + fadeOut())
                } else {
                    fadeIn() togetherWith fadeOut()
                }
            },
            label = "spacebar_lang_indicator"
        ) { lang ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "‹",
                    color = palette.keySubText.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = lang.spacebarLabel,
                    color = palette.keySubText,
                    fontFamily = BodySansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "›",
                    color = palette.keySubText.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun SpecialLabelKey(
    label: String,
    palette: KeyboardThemePalette,
    height: Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .background(palette.specialKeySurface)
            .border(0.75.dp, palette.keyBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.chipText,
            fontFamily = BodySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun SpecialIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    palette: KeyboardThemePalette,
    height: Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .background(palette.specialKeySurface)
            .border(0.75.dp, palette.keyBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.chipText,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun EnterActionKey(
    label: String,
    palette: KeyboardThemePalette,
    height: Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(height)
            .shadow(1.5.dp, RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(palette.actionKeySurface)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        if (label.isEmpty() || label == "↵") {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                contentDescription = "Enter",
                tint = palette.actionKeyContent,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = label,
                color = palette.actionKeyContent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

private fun applyShiftLabel(raw: String, shiftState: ShiftState): String {
    return if (shiftState == ShiftState.OFF) raw else raw.uppercase()
}
