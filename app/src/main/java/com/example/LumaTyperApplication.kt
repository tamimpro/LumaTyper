package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.db.LumaTyperDatabase
import com.example.data.db.PersonalWordEntity
import com.example.data.db.RecentEmojiEntity
import com.example.data.prefs.SettingsRepository
import com.example.engine.avro.AvroPhoneticEngine
import com.example.engine.clipboard.ClipboardRepository
import com.example.engine.suggestion.SuggestionEngine

class LumaTyperApplication : Application() {

    lateinit var database: LumaTyperDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var clipboardRepository: ClipboardRepository
        private set
    lateinit var avroEngine: AvroPhoneticEngine
        private set
    lateinit var suggestionEngine: SuggestionEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            LumaTyperDatabase::class.java,
            "lumatyper_local.db"
        ).fallbackToDestructiveMigration(true).build()

        settingsRepository = SettingsRepository(applicationContext)
        clipboardRepository = ClipboardRepository(applicationContext, database.clipboardHistoryDao())
        avroEngine = AvroPhoneticEngine()
        suggestionEngine = SuggestionEngine(avroEngine)
    }

    suspend fun recordLearnedWord(word: String, languageCode: String) {
        val cleaned = word.trim()
        if (cleaned.length < 2 || cleaned.length > 48) return
        val dao = database.personalWordDao()
        val existing = dao.getWord(cleaned)
        dao.upsert(
            PersonalWordEntity(
                word = cleaned,
                languageCode = languageCode,
                frequency = (existing?.frequency ?: 0) + 1,
                lastUsed = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordRecentEmoji(emoji: String) {
        val dao = database.recentEmojiDao()
        val existing = dao.find(emoji)
        dao.upsert(
            RecentEmojiEntity(
                emoji = emoji,
                usageCount = (existing?.usageCount ?: 0) + 1,
                lastUsed = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAllLocalUserData() {
        database.clipboardHistoryDao().clearAll()
        database.personalWordDao().clearAll()
        database.recentEmojiDao().clearAll()
    }
}
