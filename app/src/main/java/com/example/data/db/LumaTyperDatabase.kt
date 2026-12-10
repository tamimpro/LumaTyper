package com.example.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "clipboard_history")
data class ClipboardHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)

@Entity(tableName = "personal_words")
data class PersonalWordEntity(
    @PrimaryKey val word: String,
    val languageCode: String,
    val frequency: Int = 1,
    val lastUsed: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_emojis")
data class RecentEmojiEntity(
    @PrimaryKey val emoji: String,
    val usageCount: Int = 1,
    val lastUsed: Long = System.currentTimeMillis()
)

@Dao
interface ClipboardHistoryDao {
    @Query("SELECT * FROM clipboard_history ORDER BY isPinned DESC, timestamp DESC")
    fun observeAll(): Flow<List<ClipboardHistoryEntity>>

    @Query("SELECT * FROM clipboard_history WHERE content = :content LIMIT 1")
    suspend fun findByContent(content: String): ClipboardHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ClipboardHistoryEntity)

    @Query("UPDATE clipboard_history SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_history")
    suspend fun clearAll()

    @Query(
        """
        DELETE FROM clipboard_history
        WHERE isPinned = 0 AND id NOT IN (
            SELECT id FROM clipboard_history ORDER BY isPinned DESC, timestamp DESC LIMIT :limit
        )
        """
    )
    suspend fun trimToLimit(limit: Int)
}

@Dao
interface PersonalWordDao {
    @Query("SELECT * FROM personal_words ORDER BY frequency DESC, lastUsed DESC")
    fun observeAll(): Flow<List<PersonalWordEntity>>

    @Query("SELECT word FROM personal_words WHERE languageCode = :lang ORDER BY frequency DESC, lastUsed DESC LIMIT 120")
    fun observeWordsForLanguage(lang: String): Flow<List<String>>

    @Query("SELECT * FROM personal_words WHERE word = :word LIMIT 1")
    suspend fun getWord(word: String): PersonalWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PersonalWordEntity)

    @Query("DELETE FROM personal_words WHERE word = :word")
    suspend fun deleteWord(word: String)

    @Query("DELETE FROM personal_words")
    suspend fun clearAll()
}

@Dao
interface RecentEmojiDao {
    @Query("SELECT emoji FROM recent_emojis ORDER BY lastUsed DESC, usageCount DESC LIMIT 32")
    fun observeRecent(): Flow<List<String>>

    @Query("SELECT * FROM recent_emojis WHERE emoji = :emoji LIMIT 1")
    suspend fun find(emoji: String): RecentEmojiEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentEmojiEntity)

    @Query("DELETE FROM recent_emojis")
    suspend fun clearAll()
}

@Database(
    entities = [
        ClipboardHistoryEntity::class,
        PersonalWordEntity::class,
        RecentEmojiEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LumaTyperDatabase : RoomDatabase() {
    abstract fun clipboardHistoryDao(): ClipboardHistoryDao
    abstract fun personalWordDao(): PersonalWordDao
    abstract fun recentEmojiDao(): RecentEmojiDao
}
