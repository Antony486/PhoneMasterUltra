package com.phonemaster.ultra

import app.cash.turbine.test
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.domain.repository.AppLockRepository
import com.phonemaster.ultra.core.utils.SecurityUtils
import com.phonemaster.ultra.ui.screens.auth.AuthViewModel
import com.phonemaster.ultra.ui.screens.setup.SetupPinViewModel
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
class AuthViewModelTest {

    private lateinit var prefs: PreferencesManager
    private lateinit var appLockRepo: AppLockRepository
    private lateinit var viewModel: AuthViewModel

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        prefs = mockk(relaxed = true)
        appLockRepo = mockk(relaxed = true)
        val hash = SecurityUtils.hashPin("1234")
        every { prefs.isPinSet } returns flowOf(true)
        every { prefs.pinHash }  returns flowOf(hash)
        coEvery { prefs.resetWrongPinCount() } just Runs
        coEvery { prefs.incrementWrongPinCount() } returns 1
        viewModel = AuthViewModel(prefs, appLockRepo)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is loading`() = runTest {
        val freshPrefs = mockk<PreferencesManager>(relaxed = true)
        every { freshPrefs.isPinSet } returns flowOf(false)
        every { freshPrefs.pinHash }  returns flowOf(null)
        // Just checking it initialises without throwing
        val vm = AuthViewModel(freshPrefs, appLockRepo)
        assertNotNull(vm.authState.value)
    }

    @Test
    fun `correct PIN sets isUnlocked to true`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verifyPin("1234")
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.authState.value.isUnlocked)
    }

    @Test
    fun `wrong PIN sets error message`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verifyPin("9999")
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.authState.value.error)
        assertFalse(viewModel.authState.value.isUnlocked)
    }

    @Test
    fun `clearError removes error message`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verifyPin("9999")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.clearError()
        assertNull(viewModel.authState.value.error)
    }

    @Test
    fun `lock sets isUnlocked to false`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verifyPin("1234")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.lock()
        assertFalse(viewModel.authState.value.isUnlocked)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SetupPinViewModelTest {

    private lateinit var prefs: PreferencesManager
    private lateinit var viewModel: SetupPinViewModel

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        prefs = mockk(relaxed = true)
        coEvery { prefs.savePin(any()) } just Runs
        viewModel = SetupPinViewModel(prefs)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is step 1`() {
        assertEquals(1, viewModel.state.value.step)
    }

    @Test
    fun `submitFirst advances to step 2`() {
        viewModel.submitFirst("1234")
        assertEquals(2, viewModel.state.value.step)
        assertEquals("1234", viewModel.state.value.firstPin)
    }

    @Test
    fun `submitFirst rejects PIN shorter than 4 digits`() {
        viewModel.submitFirst("12")
        assertEquals(1, viewModel.state.value.step)
        assertNotNull(viewModel.state.value.error)
    }

    @Test
    fun `mismatched confirm resets to step 1`() {
        viewModel.submitFirst("1234")
        viewModel.submitConfirm("5678")
        assertEquals(1, viewModel.state.value.step)
        assertNotNull(viewModel.state.value.error)
    }

    @Test
    fun `matching confirm saves PIN and sets success`() = runTest {
        viewModel.submitFirst("1234")
        viewModel.submitConfirm("1234")
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.state.value.success)
        coVerify { prefs.savePin(any()) }
    }

    @Test
    fun `clearError removes error`() {
        viewModel.submitFirst("12") // triggers error
        viewModel.clearError()
        assertNull(viewModel.state.value.error)
    }
}
