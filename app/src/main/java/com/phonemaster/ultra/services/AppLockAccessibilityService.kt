package com.phonemaster.ultra.services

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.phonemaster.ultra.core.domain.repository.AppLockRepository
import com.phonemaster.ultra.ui.screens.applock.AppLockOverlayActivity
import kotlinx.coroutines.*
import org.koin.android.ext.android.inject
import timber.log.Timber

class AppLockAccessibilityService : AccessibilityService() {

    private val appLockRepo: AppLockRepository by inject()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var lastPackage = ""
    private var lockedPackages = emptySet<String>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        Timber.d("AppLock accessibility service connected")
        loadLockedPackages()
    }

    private fun loadLockedPackages() {
        scope.launch {
            appLockRepo.getAllLockedPackages().let {
                lockedPackages = it.toSet()
            }
            // Reload periodically
            while (isActive) {
                delay(5_000)
                try {
                    lockedPackages = appLockRepo.getAllLockedPackages().toSet()
                } catch (e: Exception) {
                    Timber.e(e)
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName == packageName || packageName == lastPackage) return

        if (lockedPackages.contains(packageName)) {
            lastPackage = packageName
            showLockScreen(packageName)
        }
    }

    private fun showLockScreen(packageName: String) {
        try {
            val intent = Intent(this, AppLockOverlayActivity::class.java).apply {
                putExtra(AppLockOverlayActivity.EXTRA_PACKAGE_NAME, packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
        } catch (e: Exception) {
            Timber.e(e, "Failed to show lock screen")
        }
    }

    override fun onInterrupt() {
        Timber.d("AppLock service interrupted")
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
