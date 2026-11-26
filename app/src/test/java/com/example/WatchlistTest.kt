package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MiniRecapDatabase
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.RoomWatchlistRepository
import com.example.data.TtsSpeaker
import com.example.data.VideoMetadataReader
import com.example.model.BurmeseVoiceProfile
import com.example.model.InputMode
import com.example.model.RecapUiState
import com.example.model.TtsPlaybackState
import com.example.ui.MiniRecapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WatchlistTest {

    private lateinit var database: MiniRecapDatabase
    private lateinit var repository: RoomWatchlistRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Application>()
        val directExecutor = java.util.concurrent.Executor { command -> command.run() }
        database = Room.inMemoryDatabaseBuilder(context, MiniRecapDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(directExecutor)
            .setTransactionExecutor(directExecutor)
            .build()
        repository = RoomWatchlistRepository(database.watchlistDao())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `room repository saves reads and deletes movie notes with title date and summary`() = runTest {
        val savedAt = 1_700_000_000_000L
        val insertedId = repository.saveNote(
            title = "Sample Cinema Clip",
            summary = "မြန်မာစကားပြေ အနှစ်ချုပ် မှတ်စု",
            durationMs = 90_000L,
            savedAtMillis = savedAt,
        )

        val notes = repository.allNotes.first()
        assertEquals(1, notes.size)
        assertEquals(insertedId, notes[0].id)
        assertEquals("Sample Cinema Clip", notes[0].title)
        assertEquals("မြန်မာစကားပြေ အနှစ်ချုပ် မှတ်စု", notes[0].summary)
        assertEquals(savedAt, notes[0].savedAtMillis)

        repository.deleteNote(insertedId)
        val afterDelete = repository.allNotes.first()
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun `viewModel saveCurrentToWatchlist persists recap and updates saved state`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeTts = object : TtsSpeaker {
            override val state: StateFlow<TtsPlaybackState> = MutableStateFlow(TtsPlaybackState())
            override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {}
            override fun stop() {}
            override fun shutdown() {}
        }

        val viewModel = MiniRecapViewModel(
            application = app,
            repository = PlaceholderRecapAiRepository(),
            metadataReader = VideoMetadataReader(app),
            ttsSpeaker = fakeTts,
            watchlistRepository = repository,
        )

        val collectJob1 = backgroundScope.launch { viewModel.watchlistNotes.collect {} }
        val collectJob2 = backgroundScope.launch { viewModel.isCurrentResultSaved.collect {} }

        viewModel.setInputMode(InputMode.URL)
        viewModel.updateVideoUrl("https://example.com/movie-trailer.mp4")
        viewModel.startRecap()
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertTrue(uiState is RecapUiState.Success)
        val result = (uiState as RecapUiState.Success).result
        assertFalse(viewModel.isCurrentResultSaved.value)

        viewModel.saveCurrentToWatchlist()
        advanceUntilIdle()

        assertTrue(viewModel.isCurrentResultSaved.value)
        assertEquals(1, viewModel.watchlistNotes.value.size)
        val savedNote = viewModel.watchlistNotes.value.first()
        assertEquals(result.sourceTitle, savedNote.title)
        assertEquals(result.fullScript, savedNote.summary)
        assertTrue(savedNote.savedAtMillis > 0L)

        // Calling save again should not duplicate the note
        viewModel.saveCurrentToWatchlist()
        advanceUntilIdle()
        assertEquals(1, viewModel.watchlistNotes.value.size)

        // Deleting removes it and updates isCurrentResultSaved
        viewModel.deleteWatchlistNote(savedNote.id)
        advanceUntilIdle()
        assertTrue(viewModel.watchlistNotes.value.isEmpty())
        assertFalse(viewModel.isCurrentResultSaved.value)

        collectJob1.cancel()
        collectJob2.cancel()
    }
}
