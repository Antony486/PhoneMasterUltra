package com.phonemaster.ultra.di

import androidx.room.Room
import com.phonemaster.ultra.admin.PhoneMasterDeviceAdminManager
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.data.local.PhoneMasterDatabase
import com.phonemaster.ultra.core.data.repository.*
import com.phonemaster.ultra.core.domain.repository.*
import com.phonemaster.ultra.ui.screens.antiTheft.AntiTheftViewModel
import com.phonemaster.ultra.ui.screens.applock.AppLockViewModel
import com.phonemaster.ultra.ui.screens.appManager.AppManagerViewModel
import com.phonemaster.ultra.ui.screens.auth.AuthViewModel
import com.phonemaster.ultra.ui.screens.battery.BatteryViewModel
import com.phonemaster.ultra.ui.screens.booster.BoosterViewModel
import com.phonemaster.ultra.ui.screens.callBlocker.CallBlockerViewModel
import com.phonemaster.ultra.ui.screens.cleaner.CleanerViewModel
import com.phonemaster.ultra.ui.screens.dataUsage.DataUsageViewModel
import com.phonemaster.ultra.ui.screens.home.HomeViewModel
import com.phonemaster.ultra.ui.screens.monitor.MonitorViewModel
import com.phonemaster.ultra.ui.screens.privacy.PrivacyVaultViewModel
import com.phonemaster.ultra.ui.screens.screenTime.ScreenTimeViewModel
import com.phonemaster.ultra.ui.screens.security.SecurityViewModel
import com.phonemaster.ultra.ui.screens.settings.SettingsViewModel
import com.phonemaster.ultra.ui.screens.setup.SetupPinViewModel
import com.phonemaster.ultra.ui.screens.storage.StorageViewModel
import com.phonemaster.ultra.ui.screens.wifi.WifiViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { PreferencesManager(androidContext()) }
    single { PhoneMasterDeviceAdminManager(androidContext()) }
}

val databaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            PhoneMasterDatabase::class.java,
            PhoneMasterDatabase.DATABASE_NAME,
        ).fallbackToDestructiveMigration().build()
    }
    single { get<PhoneMasterDatabase>().appLockDao() }
    single { get<PhoneMasterDatabase>().blockedNumberDao() }
    single { get<PhoneMasterDatabase>().vaultFileDao() }
    single { get<PhoneMasterDatabase>().screenTimeLimitDao() }
}

val repositoryModule = module {
    single<AppLockRepository>    { AppLockRepositoryImpl(get()) }
    single<CallBlockerRepository>{ CallBlockerRepositoryImpl(get()) }
    single<VaultRepository>      { VaultRepositoryImpl(get()) }
    single<StorageRepository>    { StorageRepositoryImpl(androidContext()) }
    single<CleanerRepository>    { CleanerRepositoryImpl(androidContext()) }
    single<BatteryRepository>    { BatteryRepositoryImpl(androidContext()) }
    single<MemoryRepository>     { MemoryRepositoryImpl(androidContext()) }
    single<DataUsageRepository>  { DataUsageRepositoryImpl(androidContext()) }
    single<WifiRepository>       { WifiRepositoryImpl(androidContext()) }
    single<AppRepository>        { AppRepositoryImpl(androidContext()) }
    single<ScreenTimeRepository> { ScreenTimeRepositoryImpl(androidContext(), get()) }
    single<SecurityRepository>   { SecurityRepositoryImpl(androidContext()) }
}

val useCaseModule = module {
    // Use cases can be added here as the app grows
}

val viewModelModule = module {
    viewModel { AuthViewModel(get(), get()) }
    viewModel { SetupPinViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { AppLockViewModel(get(), get()) }
    viewModel { CleanerViewModel(get()) }
    viewModel { BatteryViewModel(get(), get()) }
    viewModel { StorageViewModel(get()) }
    viewModel { BoosterViewModel(get()) }
    viewModel { PrivacyVaultViewModel(get(), get(), androidContext()) }
    viewModel { CallBlockerViewModel(get()) }
    viewModel { WifiViewModel(get()) }
    viewModel { DataUsageViewModel(get()) }
    viewModel { AppManagerViewModel(get(), androidContext()) }
    viewModel { ScreenTimeViewModel(get()) }
    viewModel { SecurityViewModel(get(), get()) }
    viewModel { AntiTheftViewModel(get(), get()) }
    viewModel { MonitorViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get()) }
}
