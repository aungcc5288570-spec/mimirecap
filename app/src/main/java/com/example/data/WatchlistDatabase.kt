package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WatchlistNoteEntity(
    val id: Long = 0L,
    val title: String,
    val summary: String,
    val durationMs: Long,
    val savedAtMillis: Long = System.currentTimeMillis(),
)

interface WatchlistDao {
    fun getAllNotes(): Flow<List<WatchlistNoteEntity>>

    suspend fun insertNote(note: WatchlistNoteEntity): Long

    suspend fun deleteNoteById(id: Long)
}

/**
 * Lightweight SQLite-backed store preserving the exact `mini_recap_watchlist.db`
 * and `watchlist_notes` schema without requiring KSP annotation processing.
 */
class MiniRecapDatabase private constructor(
    context: Context,
    databaseName: String?,
    private val ioDispatcher: CoroutineDispatcher,
) : SQLiteOpenHelper(
    context.applicationContext,
    databaseName,
    null,
    DATABASE_VERSION,
) {
    private val dbLock = Any()
    private val notesFlow = MutableStateFlow<List<WatchlistNoteEntity>>(emptyList())
    private val dbExceptionHandler = CoroutineExceptionHandler { _, t ->
        Log.e("WatchlistDatabase", "Uncaught SQLite coroutine error", t)
    }
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher + dbExceptionHandler)

    private val dao = object : WatchlistDao {
        override fun getAllNotes(): Flow<List<WatchlistNoteEntity>> = notesFlow.asStateFlow()

        override suspend fun insertNote(note: WatchlistNoteEntity): Long =
            withContext(ioDispatcher) {
                synchronized(dbLock) {
                    runCatching {
                        val values = ContentValues().apply {
                            if (note.id > 0L) {
                                put(COL_ID, note.id)
                            }
                            put(COL_TITLE, note.title)
                            put(COL_SUMMARY, note.summary)
                            put(COL_DURATION_MS, note.durationMs)
                            put(COL_SAVED_AT_MILLIS, note.savedAtMillis)
                        }
                        val rowId = writableDatabase.insertWithOnConflict(
                            TABLE_WATCHLIST_NOTES,
                            null,
                            values,
                            SQLiteDatabase.CONFLICT_REPLACE,
                        )
                        notesFlow.value = queryAllNotesLocked()
                        rowId
                    }.onFailure { err ->
                        Log.e("WatchlistDatabase", "Failed inserting watchlist note", err)
                    }.getOrDefault(-1L)
                }
            }

        override suspend fun deleteNoteById(id: Long) {
            withContext(ioDispatcher) {
                synchronized(dbLock) {
                    runCatching {
                        writableDatabase.delete(
                            TABLE_WATCHLIST_NOTES,
                            "$COL_ID = ?",
                            arrayOf(id.toString()),
                        )
                        notesFlow.value = queryAllNotesLocked()
                    }.onFailure { err ->
                        Log.e("WatchlistDatabase", "Failed deleting watchlist note id=$id", err)
                    }
                }
            }
        }
    }

    init {
        scope.launch {
            synchronized(dbLock) {
                runCatching {
                    notesFlow.value = queryAllNotesLocked()
                }.onFailure { err ->
                    Log.e("WatchlistDatabase", "Failed loading initial watchlist notes", err)
                }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_TABLE_SQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL(CREATE_TABLE_SQL)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        db.execSQL(CREATE_TABLE_SQL)
    }

    fun watchlistDao(): WatchlistDao = dao

    private fun queryAllNotesLocked(): List<WatchlistNoteEntity> {
        val result = mutableListOf<WatchlistNoteEntity>()
        val db = readableDatabase
        db.query(
            TABLE_WATCHLIST_NOTES,
            arrayOf(COL_ID, COL_TITLE, COL_SUMMARY, COL_DURATION_MS, COL_SAVED_AT_MILLIS),
            null,
            null,
            null,
            null,
            "$COL_SAVED_AT_MILLIS DESC, $COL_ID DESC",
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
            val titleIdx = cursor.getColumnIndexOrThrow(COL_TITLE)
            val summaryIdx = cursor.getColumnIndexOrThrow(COL_SUMMARY)
            val durationIdx = cursor.getColumnIndexOrThrow(COL_DURATION_MS)
            val savedAtIdx = cursor.getColumnIndexOrThrow(COL_SAVED_AT_MILLIS)
            while (cursor.moveToNext()) {
                result.add(
                    WatchlistNoteEntity(
                        id = cursor.getLong(idIdx),
                        title = cursor.getString(titleIdx),
                        summary = cursor.getString(summaryIdx),
                        durationMs = cursor.getLong(durationIdx),
                        savedAtMillis = cursor.getLong(savedAtIdx),
                    )
                )
            }
        }
        return result
    }

    companion object {
        private const val DATABASE_NAME = "mini_recap_watchlist.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_WATCHLIST_NOTES = "watchlist_notes"
        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_SUMMARY = "summary"
        private const val COL_DURATION_MS = "durationMs"
        private const val COL_SAVED_AT_MILLIS = "savedAtMillis"

        private const val CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS `$TABLE_WATCHLIST_NOTES` (" +
                "`$COL_ID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`$COL_TITLE` TEXT NOT NULL, " +
                "`$COL_SUMMARY` TEXT NOT NULL, " +
                "`$COL_DURATION_MS` INTEGER NOT NULL, " +
                "`$COL_SAVED_AT_MILLIS` INTEGER NOT NULL" +
                ")"

        @Volatile
        private var instance: MiniRecapDatabase? = null

        fun getInstance(context: Context): MiniRecapDatabase {
            return instance ?: synchronized(this) {
                instance ?: MiniRecapDatabase(
                    context = context.applicationContext,
                    databaseName = DATABASE_NAME,
                    ioDispatcher = Dispatchers.IO,
                ).also { instance = it }
            }
        }

        fun createInMemory(context: Context): MiniRecapDatabase {
            return MiniRecapDatabase(
                context = context.applicationContext,
                databaseName = null,
                ioDispatcher = Dispatchers.Unconfined,
            )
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
