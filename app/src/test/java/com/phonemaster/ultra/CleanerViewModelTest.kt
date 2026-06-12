package com.phonemaster.ultra

import app.cash.turbine.test
import com.phonemaster.ultra.core.domain.model.JunkCategory
import com.phonemaster.ultra.core.domain.model.JunkFile
import com.phonemaster.ultra.core.domain.repository.CleanerRepository
import com.phonemaster.ultra.ui.screens.cleaner.CleanerPhase
import com.phonemaster.ultra.ui.screens.cleaner.CleanerViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CleanerViewModelTest {

    private lateinit var repo: CleanerRepository
    private lateinit var viewModel: CleanerViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val sampleFiles = listOf(
        JunkFile("/cache/file1.tmp", "file1.tmp", 1024L, JunkCategory.CACHE),
        JunkFile("/cache/file2.log", "file2.log", 2048L, JunkCategory.LOG),
        JunkFile("/downloads/app.apk", "app.apk", 5000L, JunkCategory.APK),
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repo = mockk()
        coEvery { repo.scanJunk() } returns sampleFiles
        coEvery { repo.deleteJunkFiles(any()) } returns sampleFiles.sumOf { it.sizeBytes }
        viewModel = CleanerViewModel(repo)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial phase is IDLE`() {
        assertEquals(CleanerPhase.IDLE, viewModel.state.value.phase)
    }

    @Test
    fun `scan transitions to RESULTS with files`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        assertEquals(CleanerPhase.RESULTS, viewModel.state.value.phase)
        assertEquals(3, viewModel.state.value.junkFiles.size)
    }

    @Test
    fun `scan pre-selects all files`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        assertEquals(3, viewModel.state.value.selectedFiles.size)
    }

    @Test
    fun `toggleFile deselects a selected file`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.toggleFile("/cache/file1.tmp")
        assertFalse(viewModel.state.value.selectedFiles.contains("/cache/file1.tmp"))
    }

    @Test
    fun `toggleFile re-selects a deselected file`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.toggleFile("/cache/file1.tmp") // deselect
        viewModel.toggleFile("/cache/file1.tmp") // re-select
        assertTrue(viewModel.state.value.selectedFiles.contains("/cache/file1.tmp"))
    }

    @Test
    fun `toggleAll false clears selection`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.toggleAll(false)
        assertTrue(viewModel.state.value.selectedFiles.isEmpty())
    }

    @Test
    fun `toggleAll true selects everything`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.toggleAll(false)
        viewModel.toggleAll(true)
        assertEquals(3, viewModel.state.value.selectedFiles.size)
    }

    @Test
    fun `clean transitions to DONE`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.clean()
        advanceUntilIdle()
        assertEquals(CleanerPhase.DONE, viewModel.state.value.phase)
    }

    @Test
    fun `clean reports freed bytes`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.clean()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.freedBytes > 0)
    }

    @Test
    fun `reset returns to IDLE`() = runTest {
        viewModel.scan()
        advanceUntilIdle()
        viewModel.clean()
        advanceUntilIdle()
        viewModel.reset()
        assertEquals(CleanerPhase.IDLE, viewModel.state.value.phase)
        assertTrue(viewModel.state.value.junkFiles.isEmpty())
    }

    @Test
    fun `scan handles repository error gracefully`() = runTest {
        coEvery { repo.scanJunk() } throws RuntimeException("IO error")
        viewModel.scan()
        advanceUntilIdle()
        assertEquals(CleanerPhase.IDLE, viewModel.state.value.phase)
        assertNotNull(viewModel.state.value.error)
    }
}
