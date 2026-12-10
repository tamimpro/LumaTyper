package com.example.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.LumaTyperApplication
import com.example.MainActivity
import com.example.core.model.KeyboardLanguage
import com.example.core.model.KeyboardPage
import com.example.core.model.KeyboardPanel
import com.example.core.model.KeyboardSettings
import com.example.core.model.ShiftState
import com.example.core.model.SmartPasteProfile
import com.example.core.model.SuggestionCandidate
import com.example.data.db.ClipboardHistoryEntity
import com.example.engine.smartpaste.SmartPasteEngine
import com.example.engine.smartpaste.TextCommitTarget
import com.example.ui.theme.LumaTyperTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Genuine native Android InputMethodService for LumaTyper.
 *
 * Hosts Jetpack Compose UI properly by implementing [LifecycleOwner], [ViewModelStoreOwner],
 * and [SavedStateRegistryOwner] and wiring them onto both the IME Window DecorView and ComposeView.
 */
class LumaTyperImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: LumaTyperApplication
    private lateinit var smartPasteEngine: SmartPasteEngine

    // Live keyboard reactive state
    private val settingsState = MutableStateFlow(KeyboardSettings())
    private val clipboardHistoryState = MutableStateFlow<List<ClipboardHistoryEntity>>(emptyList())
    private val recentEmojisState = MutableStateFlow<List<String>>(emptyList())
    private val englishPersonalWords = MutableStateFlow<List<String>>(emptyList())
    private val banglaPersonalWords = MutableStateFlow<List<String>>(emptyList())

    private val shiftState = mutableStateOf(ShiftState.OFF)
    private val pageState = mutableStateOf(KeyboardPage.LETTERS)
    private val panelState = mutableStateOf(KeyboardPanel.KEYBOARD)
    private val composingBuffer = mutableStateOf("")
    private val previousWord = mutableStateOf("")
    private val suggestionsState = mutableStateOf<List<SuggestionCandidate>>(emptyList())
    private val isSensitiveField = mutableStateOf(false)
    private val enterActionLabel = mutableStateOf("↵")
    private val smartPasteDraft = mutableStateOf("")
    private val smartPasteEtaMs = mutableStateOf(0L)

    private var lastSpaceTapTimestamp = 0L
    private var currentImeAction = EditorInfo.IME_ACTION_NONE

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        app = application as LumaTyperApplication
        smartPasteEngine = SmartPasteEngine(serviceScope)

        serviceScope.launch {
            app.settingsRepository.settingsFlow.collect { updated ->
                val langChanged = settingsState.value.language != updated.language
                settingsState.value = updated
                if (langChanged) {
                    commitPendingComposing()
                }
                refreshSuggestions()
                recomputeSmartPasteEta()
            }
        }
        serviceScope.launch {
            app.clipboardRepository.historyFlow.collect { clipboardHistoryState.value = it }
        }
        serviceScope.launch {
            app.database.recentEmojiDao().observeRecent().collect { recentEmojisState.value = it }
        }
        serviceScope.launch {
            app.database.personalWordDao()
                .observeWordsForLanguage(KeyboardLanguage.ENGLISH.code)
                .collect { englishPersonalWords.value = it }
        }
        serviceScope.launch {
            app.database.personalWordDao()
                .observeWordsForLanguage(KeyboardLanguage.BANGLA_AVRO.code)
                .collect { banglaPersonalWords.value = it }
        }
    }

    override fun onCreateInputView(): View {
        attachViewTreeOwnersToWindow()

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@LumaTyperImeService)
            setViewTreeViewModelStoreOwner(this@LumaTyperImeService)
            setViewTreeSavedStateRegistryOwner(this@LumaTyperImeService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val settings by settingsState.collectAsState()
                val pasteState by smartPasteEngine.state.collectAsState()
                val history by clipboardHistoryState.collectAsState()
                val recents by recentEmojisState.collectAsState()

                LumaTyperTheme {
                    LumaKeyboardView(
                        settings = settings,
                        shiftState = shiftState.value,
                        page = pageState.value,
                        panel = panelState.value,
                        composingDisplay = composingBuffer.value,
                        suggestions = suggestionsState.value,
                        isSensitiveField = isSensitiveField.value,
                        enterActionLabel = enterActionLabel.value,
                        smartPasteDraft = smartPasteDraft.value,
                        smartPasteState = pasteState,
                        smartPasteEtaMs = smartPasteEtaMs.value,
                        clipboardHistory = history,
                        recentEmojis = recents,
                        reducedMotion = isReducedMotionEnabled(),
                        onCharacterKey = { key -> handleCharacterKey(key) },
                        onLongPressCharacter = { alt -> handleLongPressKey(alt) },
                        onBackspace = { handleBackspace() },
                        onShiftTap = { handleShiftTap() },
                        onShiftDoubleTap = { handleShiftDoubleTap() },
                        onSpaceTap = { handleSpaceTap() },
                        onEnterTap = { handleEnterTap() },
                        onToggleLanguage = { toggleLanguage() },
                        onMoveCursor = { dx, dy -> moveCursor(dx, dy) },
                        onPageChange = { newPage ->
                            triggerFeedback()
                            pageState.value = newPage
                        },
                        onPanelChange = { newPanel ->
                            triggerFeedback()
                            if (newPanel != KeyboardPanel.SMART_PASTE && smartPasteEngine.state.value.isActive) {
                                // Keep running if user minimizes, or switch panel smoothly
                            }
                            panelState.value = newPanel
                        },
                        onSuggestionTap = { candidate -> handleSuggestionTap(candidate) },
                        onOpenSmartPaste = { openSmartPastePanel() },
                        onSmartPasteDraftChange = { newDraft ->
                            smartPasteDraft.value = newDraft
                            recomputeSmartPasteEta()
                        },
                        onRefreshClipboard = { refreshClipboardIntoDraft() },
                        onSmartPasteProfileChange = { profile ->
                            val updated = settingsState.value.smartPasteConfig.copy(
                                profile = profile,
                                instantPasteOverride = profile == SmartPasteProfile.INSTANT
                            )
                            serviceScope.launch {
                                app.settingsRepository.updateSmartPasteConfig(updated)
                            }
                        },
                        onStartSmartPaste = { startSmartPaste(forceInstant = false) },
                        onInstantPaste = { startSmartPaste(forceInstant = true) },
                        onPauseSmartPaste = { smartPasteEngine.pause() },
                        onResumeSmartPaste = { smartPasteEngine.resume() },
                        onStopSmartPaste = { smartPasteEngine.stop() },
                        onRestartSmartPaste = { startSmartPaste(forceInstant = false) },
                        onSelectHistoryItem = { item ->
                            smartPasteDraft.value = item.content
                            recomputeSmartPasteEta()
                        },
                        onTogglePinHistory = { item ->
                            serviceScope.launch { app.clipboardRepository.togglePin(item) }
                        },
                        onDeleteHistoryItem = { id ->
                            serviceScope.launch { app.clipboardRepository.deleteEntry(id) }
                        },
                        onEmojiSelected = { emoji -> handleEmojiInsert(emoji) },
                        onSelectAll = {
                            triggerFeedback()
                            currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
                        },
                        onCut = {
                            if (!isSensitiveField.value) {
                                triggerFeedback()
                                currentInputConnection?.performContextMenuAction(android.R.id.cut)
                            }
                        },
                        onCopy = {
                            if (!isSensitiveField.value) {
                                triggerFeedback()
                                currentInputConnection?.performContextMenuAction(android.R.id.copy)
                            }
                        },
                        onPaste = {
                            if (!isSensitiveField.value) {
                                triggerFeedback()
                                commitPendingComposing()
                                currentInputConnection?.performContextMenuAction(android.R.id.paste)
                            }
                        },
                        onVoiceInput = { triggerVoiceInput() },
                        onOpenSettings = { openDashboardApp() }
                    )
                }
            }
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        attachViewTreeOwnersToWindow()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        smartPasteEngine.stop()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachViewTreeOwnersToWindow()

        // Cancel any previous Smart Paste safely when switching fields
        if (!restarting) {
            smartPasteEngine.stop()
        }

        composingBuffer.value = ""
        pageState.value = KeyboardPage.LETTERS
        panelState.value = KeyboardPanel.KEYBOARD
        isSensitiveField.value = detectSensitiveField(info)
        currentImeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        enterActionLabel.value = resolveEnterLabel(currentImeAction)

        if (isSensitiveField.value) {
            smartPasteDraft.value = ""
        }

        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        smartPasteEngine.stop()
        composingBuffer.value = ""
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        smartPasteEngine.stop()
        composingBuffer.value = ""
    }

    override fun onDestroy() {
        smartPasteEngine.stop()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun attachViewTreeOwnersToWindow() {
        val decorView = window?.window?.decorView ?: return
        decorView.setViewTreeLifecycleOwner(this)
        decorView.setViewTreeViewModelStoreOwner(this)
        decorView.setViewTreeSavedStateRegistryOwner(this)
    }

    // --- Typing Engine ---

    private fun handleCharacterKey(charText: String) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value

        if (pageState.value != KeyboardPage.LETTERS) {
            commitPendingComposing()
            ic.commitText(charText, 1)
            refreshSuggestions()
            return
        }

        val isWordLetter = charText.length == 1 && (charText[0].isLetter() || charText[0] == '\'')

        if (settings.language == KeyboardLanguage.BANGLA_AVRO && isWordLetter) {
            composingBuffer.value += charText
            val avro = app.avroEngine.transliterateWord(composingBuffer.value)
            ic.setComposingText(avro.primary, 1)
            if (shiftState.value == ShiftState.SINGLE) {
                shiftState.value = ShiftState.OFF
            }
            refreshSuggestions()
            return
        }

        if (settings.language == KeyboardLanguage.ENGLISH && isWordLetter && !isSensitiveField.value) {
            composingBuffer.value += charText
            ic.setComposingText(composingBuffer.value, 1)
            if (shiftState.value == ShiftState.SINGLE) {
                shiftState.value = ShiftState.OFF
            }
            refreshSuggestions()
            return
        }

        // Punctuation / digit / sensitive field direct commit
        commitPendingComposing()
        ic.commitText(charText, 1)
        if (shiftState.value == ShiftState.SINGLE) {
            shiftState.value = ShiftState.OFF
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleLongPressKey(altText: String) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value

        // In Bangla Avro, Roman Avro sequences like "T", "Th", "rri", "sh", "ng" append to Avro buffer
        val isRomanAvroSequence = settings.language == KeyboardLanguage.BANGLA_AVRO &&
            altText.all { it.isLetter() || it == '`' || it == '^' || it == ':' }

        if (isRomanAvroSequence) {
            composingBuffer.value += altText
            val avro = app.avroEngine.transliterateWord(composingBuffer.value)
            ic.setComposingText(avro.primary, 1)
        } else {
            commitPendingComposing()
            ic.commitText(altText, 1)
        }
        refreshSuggestions()
    }

    private fun handleSpaceTap() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value
        val now = System.currentTimeMillis()

        // Double-space intelligent punctuation
        if (composingBuffer.value.isEmpty() &&
            settings.intelligentPunctuation &&
            now - lastSpaceTapTimestamp in 1..420L
        ) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                ic.deleteSurroundingText(1, 0)
                val punct = if (settings.language == KeyboardLanguage.BANGLA_AVRO) "। " else ". "
                ic.commitText(punct, 1)
                lastSpaceTapTimestamp = 0L
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
        }

        commitPendingComposing()
        ic.commitText(" ", 1)
        lastSpaceTapTimestamp = now
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        val settings = settingsState.value

        if (composingBuffer.value.isNotEmpty()) {
            val next = composingBuffer.value.dropLast(1)
            composingBuffer.value = next
            if (next.isEmpty()) {
                ic.commitText("", 1)
            } else {
                val display = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
                    app.avroEngine.transliterateWord(next).primary
                } else {
                    next
                }
                ic.setComposingText(display, 1)
            }
            refreshSuggestions()
            return
        }

        // Delete selection or previous grapheme/codepoint cleanly
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(8, 0)?.toString()
            if (!before.isNullOrEmpty()) {
                val lastCodePoint = Character.codePointBefore(before, before.length)
                ic.deleteSurroundingText(Character.charCount(lastCodePoint), 0)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            }
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleEnterTap() {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        commitPendingComposing()

        val handledAction = when (currentImeAction) {
            EditorInfo.IME_ACTION_SEARCH,
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_NEXT,
            EditorInfo.IME_ACTION_DONE -> ic.performEditorAction(currentImeAction)
            else -> false
        }
        if (!handledAction) {
            ic.commitText("\n", 1)
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleSuggestionTap(candidate: SuggestionCandidate) {
        val ic = currentInputConnection ?: return
        triggerFeedback()

        if (candidate.isEmoji) {
            commitPendingComposing()
            ic.commitText(candidate.text, 1)
            serviceScope.launch { app.recordRecentEmoji(candidate.text) }
        } else {
            ic.commitText(candidate.text + " ", 1)
            previousWord.value = candidate.text
            learnWordIfAllowed(candidate.text)
            composingBuffer.value = ""
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun commitPendingComposing() {
        val ic = currentInputConnection ?: return
        val raw = composingBuffer.value
        if (raw.isEmpty()) return

        val settings = settingsState.value
        val finalWord = when (settings.language) {
            KeyboardLanguage.BANGLA_AVRO -> app.avroEngine.transliterateWord(raw).primary
            KeyboardLanguage.ENGLISH -> app.suggestionEngine.autoCorrectEnglishWord(
                word = raw,
                autocorrectEnabled = settings.autocorrectEnabled && !isSensitiveField.value
            )
        }
        ic.commitText(finalWord, 1)
        previousWord.value = finalWord
        learnWordIfAllowed(finalWord)
        composingBuffer.value = ""
    }

    private fun handleShiftTap() {
        triggerFeedback()
        shiftState.value = when (shiftState.value) {
            ShiftState.OFF -> ShiftState.SINGLE
            ShiftState.SINGLE, ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    private fun handleShiftDoubleTap() {
        triggerFeedback()
        shiftState.value = ShiftState.CAPS_LOCK
    }

    private fun toggleLanguage() {
        triggerFeedback()
        commitPendingComposing()
        val next = settingsState.value.language.toggle()
        serviceScope.launch {
            app.settingsRepository.setLanguage(next)
        }
    }

    private fun handleEmojiInsert(emoji: String) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        commitPendingComposing()
        ic.commitText(emoji, 1)
        serviceScope.launch { app.recordRecentEmoji(emoji) }
    }

    private fun moveCursor(dx: Int, dy: Int) {
        val ic = currentInputConnection ?: return
        triggerFeedback()
        commitPendingComposing()
        val keyCode = when {
            dx < 0 -> KeyEvent.KEYCODE_DPAD_LEFT
            dx > 0 -> KeyEvent.KEYCODE_DPAD_RIGHT
            dy < 0 -> KeyEvent.KEYCODE_DPAD_UP
            dy > 0 -> KeyEvent.KEYCODE_DPAD_DOWN
            else -> return
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    // --- Smart Paste & Clipboard ---

    private fun openSmartPastePanel() {
        triggerFeedback()
        commitPendingComposing()
        if (panelState.value == KeyboardPanel.SMART_PASTE) {
            panelState.value = KeyboardPanel.KEYBOARD
            return
        }
        panelState.value = KeyboardPanel.SMART_PASTE
        if (!isSensitiveField.value && !smartPasteEngine.state.value.isActive) {
            refreshClipboardIntoDraft()
        }
    }

    private fun refreshClipboardIntoDraft() {
        if (isSensitiveField.value) return
        val clip = app.clipboardRepository.readSystemClipboardNow()
        val text = clip.text
        if (!text.isNullOrEmpty()) {
            smartPasteDraft.value = text
            recomputeSmartPasteEta()
            val settings = settingsState.value
            serviceScope.launch {
                app.clipboardRepository.recordToHistoryIfAllowed(
                    text = text,
                    historyEnabled = settings.clipboardHistoryEnabled,
                    historyLimit = settings.clipboardHistoryLimit,
                    isSensitiveClip = clip.isSensitive,
                    isSensitiveField = isSensitiveField.value
                )
            }
        }
    }

    private fun startSmartPaste(forceInstant: Boolean) {
        if (isSensitiveField.value) return
        val text = smartPasteDraft.value
        if (text.isEmpty()) return

        commitPendingComposing()
        val baseConfig = settingsState.value.smartPasteConfig
        val config = if (forceInstant) {
            baseConfig.copy(profile = SmartPasteProfile.INSTANT, instantPasteOverride = true)
        } else {
            baseConfig
        }

        val target = TextCommitTarget { chunk ->
            val ic: InputConnection = currentInputConnection ?: return@TextCommitTarget false
            if (isSensitiveField.value) return@TextCommitTarget false
            ic.commitText(chunk, 1)
        }
        smartPasteEngine.start(text = text, config = config, target = target)
    }

    private fun recomputeSmartPasteEta() {
        smartPasteEtaMs.value = smartPasteEngine.estimateDurationMs(
            text = smartPasteDraft.value,
            config = settingsState.value.smartPasteConfig
        )
    }

    // --- Voice Input, Settings, Helpers ---

    private fun triggerVoiceInput() {
        triggerFeedback()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm == null) {
            Toast.makeText(this, "Voice input is unavailable on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        // Look for an enabled Android voice IME subtype (e.g., Google Voice Typing)
        val voiceIme = imm.enabledInputMethodList.firstOrNull { imi ->
            imm.getEnabledInputMethodSubtypeList(imi, true).any { it.mode.equals("voice", ignoreCase = true) }
        }
        if (voiceIme != null) {
            val token = window?.window?.attributes?.token
            if (token != null) {
                @Suppress("DEPRECATION")
                imm.setInputMethod(token, voiceIme.id)
                return
            }
        }
        Toast.makeText(
            this,
            "Enable Google Voice Typing in Android Input Settings to use voice input.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun openDashboardApp() {
        triggerFeedback()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun refreshSuggestions() {
        if (isSensitiveField.value) {
            suggestionsState.value = emptyList()
            return
        }
        val settings = settingsState.value
        val personal = if (settings.language == KeyboardLanguage.BANGLA_AVRO) {
            banglaPersonalWords.value
        } else {
            englishPersonalWords.value
        }
        suggestionsState.value = app.suggestionEngine.suggest(
            language = settings.language,
            composingWord = composingBuffer.value,
            previousWord = previousWord.value,
            personalWords = personal,
            autocorrectEnabled = settings.autocorrectEnabled,
            nextWordEnabled = settings.nextWordSuggestions
        )
    }

    private fun updateAutoCapitalization() {
        val settings = settingsState.value
        if (!settings.autoCapitalization ||
            settings.language != KeyboardLanguage.ENGLISH ||
            shiftState.value == ShiftState.CAPS_LOCK
        ) {
            return
        }
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        val shouldCap = before.isEmpty() ||
            before.endsWith("\n") ||
            before.endsWith(". ") ||
            before.endsWith("! ") ||
            before.endsWith("? ")
        if (shouldCap) {
            shiftState.value = ShiftState.SINGLE
        }
    }

    private fun learnWordIfAllowed(word: String) {
        val settings = settingsState.value
        if (isSensitiveField.value || !settings.personalDictionaryLearning) return
        if (word.length < 2) return
        serviceScope.launch {
            app.recordLearnedWord(word, settings.language.code)
        }
    }

    private fun detectSensitiveField(info: EditorInfo?): Boolean {
        if (info == null) return false
        val inputType = info.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isPassword = when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
        val noPersonalized = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        return isPassword || noPersonalized
    }

    private fun resolveEnterLabel(action: Int): String = when (action) {
        EditorInfo.IME_ACTION_SEARCH -> "Search"
        EditorInfo.IME_ACTION_GO -> "Go"
        EditorInfo.IME_ACTION_SEND -> "Send"
        EditorInfo.IME_ACTION_NEXT -> "Next"
        EditorInfo.IME_ACTION_DONE -> "Done"
        else -> "↵"
    }

    private fun triggerFeedback() {
        val settings = settingsState.value
        if (settings.soundEnabled) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.45f)
        }
        if (settings.hapticEnabled) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(12L)
                }
            }
        }
    }

    private fun isReducedMotionEnabled(): Boolean {
        val scale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        return scale == 0f
    }
}
