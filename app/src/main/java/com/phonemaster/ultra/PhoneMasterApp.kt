package com.phonemaster.ultra

import android.app.Application
import com.phonemaster.ultra.di.appModule
import com.phonemaster.ultra.di.databaseModule
import com.phonemaster.ultra.di.repositoryModule
import com.phonemaster.ultra.di.useCaseModule
import com.phonemaster.ultra.di.overlayModule
import com.phonemaster.ultra.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import timber.log.Timber

class PhoneMasterApp : Application() {

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.ERROR else Level.NONE)
            androidContext(this@PhoneMasterApp)
            modules(
                appModule,
                databaseModule,
                repositoryModule,
                useCaseModule,
                viewModelModule,
                overlayModule
            )
        }
    }
}
