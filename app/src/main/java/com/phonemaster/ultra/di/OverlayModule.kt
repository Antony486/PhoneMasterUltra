package com.phonemaster.ultra.di

import com.phonemaster.ultra.ui.screens.applock.AuthOverlayViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

// Extra module for overlay activity ViewModel
val overlayModule = module {
    viewModel { AuthOverlayViewModel(get()) }
}
