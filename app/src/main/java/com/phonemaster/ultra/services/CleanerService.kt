package com.phonemaster.ultra.services

import android.app.Service
import android.content.Intent
import android.os.IBinder
import timber.log.Timber

class CleanerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Timber.d("CleanerService started")
        stopSelf()
        return START_NOT_STICKY
    }
}
