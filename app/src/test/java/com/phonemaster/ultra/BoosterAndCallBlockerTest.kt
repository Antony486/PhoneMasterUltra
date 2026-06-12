package com.phonemaster.ultra

import app.cash.turbine.test
import com.phonemaster.ultra.core.domain.model.BlockedNumber
import com.phonemaster.ultra.core.domain.model.MemoryInfo
import com.phonemaster.ultra.core.domain.model.RunningProcess
import com.phonemaster.ultra.core.domain.repository.CallBlockerRepository
import com.phonemaster.ultra.core.domain.repository.MemoryRepository
import com.phonemaster.ultra.ui.screens.booster.BoosterPhase
import com.phonemaster.ultra.ui.screens.booster.BoosterViewModel
import com.phonemaster.ultra.ui.screens.callBlocker.CallBlockerViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallBlockerViewModelTest {

    private lateinit var repo: CallBlockerRepository
    private lateinit var viewModel: CallBlockerViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val sampleNumbers = listOf(
        BlockedNumber(1L, "+254700000001", "Spam Caller"),
        BlockedNumber(2L, "+254700000002", null),
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repo = mockk(relaxed = true)
        every { repo.getBlockedNumbers() } returns flowOf(sampleNumbers)
        viewModel = CallBlockerViewModel(repo)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads blocked numbers from repo`() = runTest {
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.blockedNumbers.size)
    }

    @Test
    fun `showAddDialog sets flag`() {
        viewModel.showAddDialog()
        assertTrue(viewModel.state.value.showAddDialog)
    }

    @Test
    fun `hideAddDialog clears flag and input`() {
        viewModel.showAddDialog()
        viewModel.setNumber("123")
        viewModel.hideAddDialog()
        assertFalse(viewModel.state.value.showAddDialog)
        assertTrue(viewModel.state.value.newNumber.isEmpty())
    }

    @Test
    fun `setNumber updates state`() {
        viewModel.setNumber("+254712345678")
        assertEquals("+254712345678", viewModel.state.value.newNumber)
    }

    @Test
    fun `setName updates state`() {
        viewModel.setName("Test Name")
        assertEquals("Test Name", viewModel.state.value.newName)
    }

    @Test
    fun `addNumber calls repo blockNumber`() = runTest {
        viewModel.setNumber("+254799999999")
        viewModel.setName("Scammer")
        viewModel.addNumber()
        advanceUntilIdle()
        coVerify { repo.blockNumber(any()) }
    }

    @Test
    fun `addNumber does nothing for blank number`() = runTest {
        viewModel.setNumber("   ")
        viewModel.addNumber()
        advanceUntilIdle()
        coVerify(exactly = 0) { repo.blockNumber(any()) }
    }

    @Test
    fun `removeNumber calls repo unblockById`() = runTest {
        viewModel.removeNumber(1L)
        advanceUntilIdle()
        coVerify { repo.unblockById(1L) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BoosterViewModelTest {

    private lateinit var repo: MemoryRepository
    private lateinit var viewModel: BoosterViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val memInfo = MemoryInfo(
        totalRam     = 8L * 1024 * 1024 * 1024,
        availableRam = 2L * 1024 * 1024 * 1024,
        usedRam      = 6L * 1024 * 1024 * 1024,
        usedPercent  = 0.75f,
        runningApps  = 15,
    )

    private val processes = listOf(
        RunningProcess(1, "com.example.app1", "App One", 50_000L),
        RunningProcess(2, "com.example.app2", "App Two", 30_000L),
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repo = mockk(relaxed = true)
        coEvery { repo.getMemoryInfo() } returns memInfo
        coEvery { repo.getRunningProcesses() } returns processes
        coEvery { repo.boostMemory() } returns (256L * 1024 * 1024)
        viewModel = BoosterViewModel(repo)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads memory info on init`() = runTest {
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.memoryInfo)
        assertEquals(0.75f, viewModel.state.value.memoryInfo!!.usedPercent)
    }

    @Test
    fun `loads running processes on init`() = runTest {
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.processes.size)
    }

    @Test
    fun `boost transitions to DONE`() = runTest {
        advanceUntilIdle()
        viewModel.boost()
        advanceUntilIdle()
        assertEquals(BoosterPhase.DONE, viewModel.state.value.phase)
    }

    @Test
    fun `boost sets freed bytes`() = runTest {
        advanceUntilIdle()
        viewModel.boost()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.freedBytes > 0)
    }

    @Test
    fun `reset returns to IDLE`() = runTest {
        advanceUntilIdle()
        viewModel.boost()
        advanceUntilIdle()
        viewModel.reset()
        assertEquals(BoosterPhase.IDLE, viewModel.state.value.phase)
        assertEquals(0L, viewModel.state.value.freedBytes)
    }

    @Test
    fun `killProcess calls repo`() = runTest {
        advanceUntilIdle()
        viewModel.killProcess("com.example.app1")
        advanceUntilIdle()
        coVerify { repo.killProcess("com.example.app1") }
    }
}
