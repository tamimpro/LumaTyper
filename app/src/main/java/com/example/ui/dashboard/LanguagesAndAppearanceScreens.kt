package com.example.ui.dashboard

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AvroResult
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardPage
import com.example.core.model.KeyboardPanel
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType
import com.example.core.model.ShiftState
import com.example.core.model.SmartPasteState
import com.example.core.model.SpacebarSwipeMode
import com.example.core.model.SuggestionCandidate
import com.example.ime.LumaKeyboardView
import com.example.ui.theme.MonoCodeFamily
import kotlin.math.roundToInt

@Composable
fun LanguagesSettingsScreen(
    settings: KeyboardSettings,
    onSelectLanguage: (KeyboardLanguage) -> Unit,
    onSpacebarModeChange: (SpacebarSwipeMode) -> Unit,
    onAutoCapChange: (Boolean) -> Unit,
    onIntelligentPunctChange: (Boolean) -> Unit,
    onAutocorrectChange: (Boolean) -> Unit,
    onNextWordChange: (Boolean) -> Unit,
    transliterateSentence: (String) -> String,
    transliterateWord: (String) -> AvroResult,
    modifier: Modifier = Modifier
) {
    var avroInput by remember { mutableStateOf("ami bangla bhalobashi, kemon acho? prithibi") }
    val avroOutput = remember(avroInput) { transliterateSentence(avroInput) }
    val lastWord = remember(avroInput) {
        avroInput.trim().split(Regex("\\s+")).lastOrNull().orEmpty()
    }
    val wordAlternatives = remember(lastWord) {
        if (lastWord.isNotEmpty()) transliterateWord(lastWord) else AvroResult("", emptyList())
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Languages & Bangla Avro", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Switch seamlessly between English QWERTY and Bangla Avro Phonetic via spacebar swipe or the globe key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Language Selector
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Active Keyboard Language", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KeyboardLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                Surface(
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("lang_card_${lang.code}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = lang.shortBadge,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Bangla Avro Phonetic Tester
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Bangla Avro Phonetic Tester", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "ami" to "আমি",
                                "bangla" to "বাংলা",
                                "kemon acho" to "কেমন আছো",
                                "bhalobashi" to "ভালোবাসি",
                                "prithibi" to "পৃথিবী",
                                "shikkha" to "শিক্ষা",
                                "brriShTi" to "বৃষ্টি"
                            ).forEach { (roman, _) ->
                                FilterChip(
                                    selected = avroInput == roman,
                                    onClick = { avroInput = roman },
                                    label = { Text(roman, fontFamily = MonoCodeFamily, fontSize = 12.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = avroInput,
                            onValueChange = { avroInput = it },
                            label = { Text("Type Roman Avro Phonetic") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("avro_tester_input")
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Bangla Unicode Output",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = avroOutput,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.testTag("avro_tester_output")
                                )
                                if (wordAlternatives.alternatives.isNotEmpty()) {
                                    Text(
                                        text = "Alternatives for \"$lastWord\": ${wordAlternatives.alternatives.joinToString(" · ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Avro Tips: Use T/D/N/Sh for ট/ড/ণ/ষ, O for ও-কার (ো), rri for ঋ/ৃ, Z for য-ফলা (্য), w after consonant for ব-ফলা (্ব), ng for ং, and '.' for দাড়ি (।). Clean-room Kotlin engine inspired by the open OmicronLab Avro Phonetic specification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Spacebar Swipe & Typing Intelligence
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Switching & Typing Intelligence", style = MaterialTheme.typography.titleMedium)

                        Text(
                            text = "Spacebar Horizontal Swipe Gesture",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpacebarSwipeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.spacebarSwipeMode == mode,
                                    onClick = { onSpacebarModeChange(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        SettingSwitchRow(
                            title = "Autocorrect",
                            subtitle = "Automatically correct common English typos on space",
                            checked = settings.autocorrectEnabled,
                            onCheckedChange = onAutocorrectChange
                        )
                        SettingSwitchRow(
                            title = "Next-Word Predictions",
                            subtitle = "Context-aware suggestions in English and Bangla",
                            checked = settings.nextWordSuggestions,
                            onCheckedChange = onNextWordChange
                        )
                        SettingSwitchRow(
                            title = "Auto-Capitalization",
                            subtitle = "Capitalize the first letter of each English sentence",
                            checked = settings.autoCapitalization,
                            onCheckedChange = onAutoCapChange
                        )
                        SettingSwitchRow(
                            title = "Intelligent Punctuation",
                            subtitle = "Double-tap space to insert '.' (English) or '।' (Bangla)",
                            checked = settings.intelligentPunctuation,
                            onCheckedChange = onIntelligentPunctChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsScreen(
    settings: KeyboardSettings,
    onThemeSelect: (KeyboardThemeType) -> Unit,
    onCustomColorsSelect: (bg: Long, key: Long, accent: Long, text: Long) -> Unit,
    onCustomBackgroundUriChange: (String?) -> Unit,
    onCustomOverlayOpacityChange: (Float) -> Unit,
    onHeightScaleChange: (Float) -> Unit,
    onFontSizeScaleChange: (Float) -> Unit,
    onNumberRowChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onTogglePreviewLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var previewShift by remember { mutableStateOf(ShiftState.OFF) }
    var previewPage by remember { mutableStateOf(KeyboardPage.LETTERS) }
    var previewPanel by remember { mutableStateOf(KeyboardPanel.KEYBOARD) }

    // Zero-permission Android Photo Picker for custom keyboard artwork
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI still works for active session
            }
            onThemeSelect(KeyboardThemeType.CUSTOM)
            onCustomBackgroundUriChange(uri.toString())
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Themes & Classic Artwork", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Museum-inspired canvases, tactile depth, and legible keys crafted for effortless typing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Interactive Keyboard Preview!
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LumaKeyboardView(
                        settings = settings,
                        shiftState = previewShift,
                        page = previewPage,
                        panel = previewPanel,
                        composingDisplay = if (settings.language == KeyboardLanguage.BANGLA_AVRO) "bangla" else "",
                        suggestions = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                            listOf(
                                SuggestionCandidate("বাংলা", isPrimary = true),
                                SuggestionCandidate("বাঙলা"),
                                SuggestionCandidate("বাংলাদেশ")
                            )
                        } else {
                            listOf(
                                SuggestionCandidate("LumaTyper", isPrimary = true),
                                SuggestionCandidate("beautiful"),
                                SuggestionCandidate("Smart Paste")
                            )
                        },
                        isSensitiveField = false,
                        enterActionLabel = "↵",
                        smartPasteDraft = "Preview: আমি বাংলা ভালোবাসি ✨",
                        smartPasteState = SmartPasteState(),
                        smartPasteEtaMs = 4000L,
                        clipboardHistory = emptyList(),
                        recentEmojis = listOf("❤️", "😊", "🇧🇩", "✨", "🖋️"),
                        reducedMotion = false,
                        onCharacterKey = {},
                        onLongPressCharacter = {},
                        onBackspace = {},
                        onShiftTap = {
                            previewShift = if (previewShift == ShiftState.OFF) ShiftState.SINGLE else ShiftState.OFF
                        },
                        onShiftDoubleTap = { previewShift = ShiftState.CAPS_LOCK },
                        onSpaceTap = {},
                        onEnterTap = {},
                        onToggleLanguage = onTogglePreviewLanguage,
                        onMoveCursor = { _, _ -> },
                        onPageChange = { previewPage = it },
                        onPanelChange = { previewPanel = it },
                        onSuggestionTap = {},
                        onOpenSmartPaste = {
                            previewPanel = if (previewPanel == KeyboardPanel.SMART_PASTE) {
                                KeyboardPanel.KEYBOARD
                            } else {
                                KeyboardPanel.SMART_PASTE
                            }
                        },
                        onSmartPasteDraftChange = {},
                        onRefreshClipboard = {},
                        onSmartPasteProfileChange = {},
                        onStartSmartPaste = {},
                        onInstantPaste = {},
                        onPauseSmartPaste = {},
                        onResumeSmartPaste = {},
                        onStopSmartPaste = {},
                        onRestartSmartPaste = {},
                        onSelectHistoryItem = {},
                        onTogglePinHistory = {},
                        onDeleteHistoryItem = {},
                        onEmojiSelected = {},
                        onSelectAll = {},
                        onCut = {},
                        onCopy = {},
                        onPaste = {},
                        onVoiceInput = {},
                        onOpenSettings = {}
                    )
                }
            }

            // Theme Gallery
            item {
                Text("Select Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyboardThemeType.entries.forEach { theme ->
                        val selected = settings.themeType == theme
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onThemeSelect(theme) }
                                .testTag("theme_option_${theme.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ThemeSwatchDot(theme = theme, customAccent = settings.customAccentColor)
                                    Column {
                                        Text(theme.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            theme.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom Colors & Background Picker
            if (settings.themeType == KeyboardThemeType.CUSTOM) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Custom Palette & Backdrop", style = MaterialTheme.typography.titleMedium)

                            val curatedPalettes = listOf(
                                Triple("Prussian Gold", 0xFF1A2535L, 0xFF2A3B52L) to Pair(0xFFD4AF37L, 0xFFF7F1E5L),
                                Triple("Emerald Botanical", 0xFF132620L, 0xFF213C33L) to Pair(0xFF9AC99EL, 0xFFF2F7F4L),
                                Triple("Burgundy Velvet", 0xFF2A141CL, 0xFF42212DL) to Pair(0xFFE5A482L, 0xFFFCF3EFL),
                                Triple("Warm Sandstone", 0xFFEDE2CEL, 0xFFFFFBF2L) to Pair(0xFF9E4B3BL, 0xFF261E16L)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                curatedPalettes.forEach { (meta, accentAndText) ->
                                    val (name, bg, key) = meta
                                    val (accent, text) = accentAndText
                                    Surface(
                                        color = Color(bg),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.5.dp, Color(accent)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onCustomColorsSelect(bg, key, accent, text) }
                                    ) {
                                        Text(
                                            text = name,
                                            color = Color(text),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_custom_bg_button")
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Choose Photo Backdrop")
                                }
                                if (settings.customBackgroundUri != null) {
                                    OutlinedButton(onClick = { onCustomBackgroundUriChange(null) }) {
                                        Text("Remove")
                                    }
                                }
                            }

                            if (settings.customBackgroundUri != null) {
                                LabeledSlider(
                                    label = "Readability Scrim",
                                    valueLabel = "${(settings.customOverlayOpacity * 100).roundToInt()}%",
                                    value = settings.customOverlayOpacity,
                                    range = 0.15f..0.80f,
                                    onValueChange = onCustomOverlayOpacityChange
                                )
                            }
                        }
                    }
                }
            }

            // Layout, Sizing, Animations & Feedback
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Dimensions & Tactile Feedback", style = MaterialTheme.typography.titleMedium)

                        LabeledSlider(
                            label = "Keyboard Height",
                            valueLabel = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                            value = settings.keyboardHeightScale,
                            range = 0.85f..1.20f,
                            onValueChange = onHeightScaleChange
                        )
                        LabeledSlider(
                            label = "Key Letter Size",
                            valueLabel = "${(settings.keyFontSizeScale * 100).roundToInt()}%",
                            value = settings.keyFontSizeScale,
                            range = 0.85f..1.20f,
                            onValueChange = onFontSizeScaleChange
                        )
                        SettingSwitchRow(
                            title = "Dedicated Number Row",
                            subtitle = "Show 1–0 (or ১–০) permanently above the letter keys",
                            checked = settings.showNumberRow,
                            onCheckedChange = onNumberRowChange
                        )
                        SettingSwitchRow(
                            title = "Lightweight Animations",
                            subtitle = "Smooth key scaling and language switch transitions (respects system reduced motion)",
                            checked = settings.animationsEnabled,
                            onCheckedChange = onAnimationsChange
                        )
                        SettingSwitchRow(
                            title = "Haptic Key Vibration",
                            subtitle = "Subtle tactile pulse on keypress",
                            checked = settings.hapticEnabled,
                            onCheckedChange = onHapticChange
                        )
                        SettingSwitchRow(
                            title = "Keypress Sound",
                            subtitle = "Soft system click sound when typing",
                            checked = settings.soundEnabled,
                            onCheckedChange = onSoundChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchDot(theme: KeyboardThemeType, customAccent: Long) {
    val (bg, ring) = when (theme) {
        KeyboardThemeType.CLASSIC_ART -> Color(0xFF223346) to Color(0xFFD4AF37)
        KeyboardThemeType.MIDNIGHT -> Color(0xFF0E1522) to Color(0xFFDFB553)
        KeyboardThemeType.PARCHMENT -> Color(0xFFF3EBD8) to Color(0xFF8C3D2E)
        KeyboardThemeType.MINIMAL -> Color(0xFFF4F5F7) to Color(0xFF1F354D)
        KeyboardThemeType.CUSTOM -> Color(0xFF28364A) to Color(customAccent)
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bg)
            .border(3.dp, ring, CircleShape)
    )
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
