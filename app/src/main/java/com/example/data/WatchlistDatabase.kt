package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "watchlist_notes")
data class WatchlistNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val summary: String,
    val durationMs: Long,
    val savedAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist_notes ORDER BY savedAtMillis DESC, id DESC")
    fun getAllNotes(): Flow<List<WatchlistNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: WatchlistNoteEntity): Long

    @Query("DELETE FROM watchlist_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}

@Database(
    entities = [WatchlistNoteEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MiniRecapDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao

    companion object {
        @Volatile
        private var instance: MiniRecapDatabase? = null

        fun getInstance(context: Context): MiniRecapDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiniRecapDatabase::class.java,
                    "mini_recap_watchlist.db",
                ).build().also { instance = it }
            }
        }
    }
}

interface WatchlistRepository {
    val allNotes: Flow<List<WatchlistNoteEntity>>
    suspend fun saveNote(
        title: String,
        summary: String,
        durationMs: Long,
        savedAtMillis: Long = System.currentTimeMillis(),
    ): Long

    suspend fun deleteNote(id: Long)
}

class RoomWatchlistRepository(
    private val dao: WatchlistDao,
) : WatchlistRepository {
    override val allNotes: Flow<List<WatchlistNoteEntity>> = dao.getAllNotes()

    override suspend fun saveNote(
        title: String,
        summary: String,
        durationMs: Long,
        savedAtMillis: Long,
    ): Long {
        return dao.insertNote(
            WatchlistNoteEntity(
                title = title,
                summary = summary,
                durationMs = durationMs,
                savedAtMillis = savedAtMillis,
            )
        )
    }

    override suspend fun deleteNote(id: Long) {
        dao.deleteNoteById(id)
    }
}
