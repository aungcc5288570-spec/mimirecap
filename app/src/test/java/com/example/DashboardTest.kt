package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MiniRecapDatabase
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.RoomWatchlistRepository
import com.example.data.TtsSpeaker
import com.example.data.VideoMetadataReader
import com.example.model.AppLanguage
import com.example.model.BurmeseVoiceProfile
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.model.InputMode
import com.example.model.RecapUiState
import com.example.model.TtsPlaybackState
import com.example.ui.MiniRecapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executor

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardTest {

    private lateinit var database: MiniRecapDatabase
    private lateinit var repository: RoomWatchlistRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Application>()
        val directExecutor = Executor { it.run() }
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
    fun `dashboard controls update server language tabs and tool workflows`() = runTest {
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

        assertEquals(DashboardTab.HOME, viewModel.selectedTab.value)
        assertEquals("Server 1", viewModel.selectedServer.value)
        assertEquals(AppLanguage.MM, viewModel.appLanguage.value)
        assertNull(viewModel.activeTool.value)

        viewModel.selectServer("Server 2")
        viewModel.setLanguage(AppLanguage.EN)
        viewModel.selectTab(DashboardTab.PROJECTS)
        assertEquals("Server 2", viewModel.selectedServer.value)
        assertEquals(AppLanguage.EN, viewModel.appLanguage.value)
        assertEquals(DashboardTab.PROJECTS, viewModel.selectedTab.value)

        // Opening News Video switches to Home workspace with TEXT input mode
        viewModel.openTool(DashboardTool.NEWS_VIDEO)
        assertEquals(DashboardTab.HOME, viewModel.selectedTab.value)
        assertEquals(DashboardTool.NEWS_VIDEO, viewModel.activeTool.value)
        assertEquals(InputMode.TEXT, viewModel.inputMode.value)

        viewModel.updateTextInput("Breaking local tech update in Yangon")
        viewModel.startRecap()
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertTrue(uiState is RecapUiState.Success)
        val result = (uiState as RecapUiState.Success).result
        assertEquals(DashboardTool.NEWS_VIDEO, result.toolUsed)
        assertTrue(result.paragraphs.isNotEmpty())

        viewModel.closeToolWorkspace()
        assertNull(viewModel.activeTool.value)
    }
}
