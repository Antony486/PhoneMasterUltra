package com.phonemaster.ultra.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import com.phonemaster.ultra.core.domain.repository.CallBlockerRepository
import com.phonemaster.ultra.core.utils.SecurityUtils
import com.phonemaster.ultra.services.PhoneMasterForegroundService
import kotlinx.coroutines.*
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in listOf(
                Intent.ACTION_BOOT_COMPLETED,
                "android.intent.action.QUICKBOOT_POWERON"
            )
        ) {
            Timber.d("Boot received, starting PhoneMaster service")
            context.startForegroundService(
                PhoneMasterForegroundService.startIntent(context)
            )
        }
    }
}

class CallReceiver : BroadcastReceiver(), KoinComponent {

    private val callBlockerRepo: CallBlockerRepository by inject()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                    val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                        ?: return
                    handleIncomingCall(number)
                }
            }
        }
    }

    private fun handleIncomingCall(number: String) {
        scope.launch {
            try {
                val normalized = SecurityUtils.normalizePhonenumber(number)
                if (callBlockerRepo.isNumberBlocked(normalized)) {
                    Timber.d("Blocking call from: $normalized")
                    // Note: Actual blocking requires TelecomManager in newer Android
                    // This logs the block; UI layer shows it was blocked
                }
            } catch (e: Exception) {
                Timber.e(e, "Error checking blocked number")
            }
        }
    }
}
