package com.koskita.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.AppNotification
import com.koskita.app.data.model.User
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.utils.Validators
import com.koskita.app.utils.userMessage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val auth: AuthRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    val user: StateFlow<User?> = auth.currentUser
    val notifications: StateFlow<List<AppNotification>> =
        auth.currentUser.forUser(emptyList()) { notificationRepository.observe(it.id) }
            .stateInVm(viewModelScope, emptyList())

    // ---- Edit profil ----
    var name by mutableStateOf(auth.currentUser.value?.name.orEmpty())
    var phone by mutableStateOf(auth.currentUser.value?.phone.orEmpty())

    // ---- Ubah password ----
    var oldPassword by mutableStateOf("")
    var newPassword by mutableStateOf("")
    var confirmPassword by mutableStateOf("")

    var errors by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var isSaving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var success by mutableStateOf(false)
        private set

    fun clearError(key: String) {
        errors = errors - key
        errorMessage = null
    }

    fun resetForms() {
        name = auth.currentUser.value?.name.orEmpty()
        phone = auth.currentUser.value?.phone.orEmpty()
        oldPassword = ""; newPassword = ""; confirmPassword = ""
        errors = emptyMap(); errorMessage = null; success = false
    }

    fun saveProfile() {
        val e = mutableMapOf<String, String>()
        Validators.name(name)?.let { e["name"] = it }
        Validators.phone(phone)?.let { e["phone"] = it }
        errors = e
        if (e.isNotEmpty()) return
        viewModelScope.launch {
            isSaving = true
            auth.updateProfile(name, phone)
                .onSuccess { success = true }
                .onFailure { errorMessage = it.userMessage() }
            isSaving = false
        }
    }

    fun changePassword() {
        val e = mutableMapOf<String, String>()
        if (oldPassword.isEmpty()) e["old"] = "Password lama wajib diisi"
        Validators.password(newPassword)?.let { e["new"] = it }
        Validators.confirmPassword(newPassword, confirmPassword)?.let { e["confirm"] = it }
        errors = e
        if (e.isNotEmpty()) return
        viewModelScope.launch {
            isSaving = true
            auth.changePassword(oldPassword, newPassword)
                .onSuccess { success = true }
                .onFailure { errorMessage = it.userMessage() }
            isSaving = false
        }
    }

    fun markNotificationsRead() {
        val id = auth.currentUser.value?.id ?: return
        viewModelScope.launch { notificationRepository.markAllRead(id) }
    }

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }
}
