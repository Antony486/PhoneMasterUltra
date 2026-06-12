package com.phonemaster.ultra.admin

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import timber.log.Timber

class PhoneMasterDeviceAdmin : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        Timber.d("Device admin enabled")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        Timber.d("Device admin disabled")
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling Phone Master device admin will remove uninstall protection and security features."
    }

    companion object {
        fun getComponentName(context: Context) =
            ComponentName(context, PhoneMasterDeviceAdmin::class.java)
    }
}

class PhoneMasterDeviceAdminManager(private val context: Context) {

    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = PhoneMasterDeviceAdmin.getComponentName(context)

    val isAdminActive: Boolean
        get() = dpm.isAdminActive(adminComponent)

    fun getActivationIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Phone Master Ultra needs device admin to protect itself from uninstallation and enable advanced security features."
            )
        }

    fun removeAdmin() {
        try {
            dpm.removeActiveAdmin(adminComponent)
        } catch (e: Exception) {
            Timber.e(e, "Failed to remove device admin")
        }
    }

    fun lockScreen() {
        if (isAdminActive) {
            dpm.lockNow()
        }
    }

    fun wipeDevice() {
        if (isAdminActive) {
            dpm.wipeData(0)
        }
    }
}
