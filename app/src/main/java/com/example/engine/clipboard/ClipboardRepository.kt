package com.example.engine.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.example.data.db.ClipboardHistoryDao
import com.example.data.db.ClipboardHistoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Privacy-respecting clipboard manager.
 *
 * - Reads Android's system [ClipboardManager.getPrimaryClip] ONLY when explicitly
 *   invoked by a user action (tapping Clipboard / Smart Paste in the active IME or Dashboard).
 * - Never listens in the background or silently harvests clipboard contents.
 * - Respects Android 13+ EXTRA_IS_SENSITIVE flags: sensitive clipboard entries are
 *   never saved to optional local clipboard history.
 * - Optional local clipboard history is stored exclusively on-device in Room.
 */
class ClipboardRepository(
    private val context: Context,
    private val dao: ClipboardHistoryDao
) {
    private val systemClipboard: ClipboardManager?
        get() = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    val historyFlow: Flow<List<ClipboardHistoryEntity>> = dao.observeAll()

    data class SystemClipRead(
        val text: String?,
        val isSensitive: Boolean = false
    )

    /**
     * Reads the latest text on the Android system clipboard on explicit user request.
     * Supports text copied from any third-party app (Chrome, Facebook, Messenger, Notes, etc.),
     * including multiline Bangla Unicode and emojis.
     */
    fun readSystemClipboardNow(): SystemClipRead {
        val cm = systemClipboard ?: return SystemClipRead(null)
        if (!cm.hasPrimaryClip()) return SystemClipRead(null)
        val clip = try {
            cm.primaryClip
        } catch (_: SecurityException) {
            null
        } ?: return SystemClipRead(null)
        if (clip.itemCount <= 0) return SystemClipRead(null)

        val isSensitive = isClipMarkedSensitive(clip.description)
        val rawText = clip.getItemAt(0)?.coerceToText(context)?.toString()
        return SystemClipRead(
            text = rawText?.takeIf { it.isNotEmpty() },
            isSensitive = isSensitive
        )
    }

    /**
     * Writes text to the system clipboard (used by Copy / Cut toolbar actions or dashboard tester).
     */
    fun writeSystemClipboard(text: String, label: String = "LumaTyper") {
        val cm = systemClipboard ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    /**
     * Saves a non-sensitive clip to local Room history if the user has history enabled.
     */
    suspend fun recordToHistoryIfAllowed(
        text: String,
        historyEnabled: Boolean,
        historyLimit: Int,
        isSensitiveClip: Boolean,
        isSensitiveField: Boolean
    ) {
        if (!historyEnabled || isSensitiveClip || isSensitiveField) return
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        val existing = dao.findByContent(text)
        if (existing != null) {
            dao.upsert(existing.copy(timestamp = System.currentTimeMillis()))
        } else {
            dao.upsert(ClipboardHistoryEntity(content = text, timestamp = System.currentTimeMillis()))
        }
        dao.trimToLimit(historyLimit.coerceIn(5, 100))
    }

    suspend fun togglePin(entry: ClipboardHistoryEntity) {
        dao.setPinned(entry.id, !entry.isPinned)
    }

    suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }

    private fun isClipMarkedSensitive(description: ClipDescription?): Boolean {
        val extras: PersistableBundle = description?.extras ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)
        } else {
            extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
        }
    }
}
