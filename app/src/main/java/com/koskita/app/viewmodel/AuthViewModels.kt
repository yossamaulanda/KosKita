package com.koskita.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.utils.Validators
import com.koskita.app.utils.userMessage
import kotlinx.coroutines.launch

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var emailError by mutableStateOf<String?>(null)
        private set
    var passwordError by mutableStateOf<String?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun onEmailChange(value: String) { email = value; emailError = null; errorMessage = null }
    fun onPasswordChange(value: String) { password = value; passwordError = null; errorMessage = null }

    fun login(onSuccess: (User) -> Unit) {
        emailError = Validators.email(email)
        passwordError = Validators.loginPassword(password)
        if (emailError != null || passwordError != null) return
        viewModelScope.launch {
            isLoading = true
            auth.login(email.trim(), password)
                .onSuccess(onSuccess)
                .onFailure { errorMessage = it.userMessage() }
            isLoading = false
        }
    }
}

class RegisterViewModel(private val auth: AuthRepository) : ViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var role by mutableStateOf(UserRole.STUDENT)

    var errors by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearError(field: String) {
        errors = errors - field
        errorMessage = null
    }

    fun register(onSuccess: (User) -> Unit) {
        val e = mutableMapOf<String, String>()
        Validators.name(name)?.let { e["name"] = it }
        Validators.email(email)?.let { e["email"] = it }
        Validators.phone(phone)?.let { e["phone"] = it }
        Validators.password(password)?.let { e["password"] = it }
        Validators.confirmPassword(password, confirmPassword)?.let { e["confirm"] = it }
        errors = e
        if (e.isNotEmpty()) return
        viewModelScope.launch {
            isLoading = true
            auth.register(name, email, phone, password, role)
                .onSuccess(onSuccess)
                .onFailure { errorMessage = it.userMessage() }
            isLoading = false
        }
    }
}
