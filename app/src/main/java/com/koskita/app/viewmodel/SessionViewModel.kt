package com.koskita.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.User
import com.koskita.app.di.AppContainer
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Status sesi global: pengguna aktif dan onboarding. */
class SessionViewModel(private val container: AppContainer) : ViewModel() {
    val currentUser: StateFlow<User?> = container.authRepository.currentUser
    val isReady: StateFlow<Boolean> = container.authRepository.isReady

    val onboardingSeen: Boolean get() = container.preferences.onboardingSeen

    fun completeOnboarding() {
        container.preferences.onboardingSeen = true
    }

    fun logout() {
        viewModelScope.launch { container.authRepository.logout() }
    }
}
