package com.koskita.app.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.User
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.LogoMark
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.LoginViewModel

@Composable
fun LoginScreen(
    onLoggedIn: (User) -> Unit,
    onRegister: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        LogoMark(64.dp)
        Spacer(Modifier.height(8.dp))
        Text("Masuk ke KosKita", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Cari kos tanpa takut tertipu.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        KosTextField(
            value = viewModel.email, onValueChange = viewModel::onEmailChange,
            label = "Email", leadingIcon = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email, error = viewModel.emailError
        )
        KosTextField(
            value = viewModel.password, onValueChange = viewModel::onPasswordChange,
            label = "Password", leadingIcon = Icons.Outlined.Lock,
            isPassword = true, error = viewModel.passwordError
        )
        viewModel.errorMessage?.let {
            InfoBanner(
                icon = Icons.Filled.ErrorOutline, text = it,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(text = "Masuk", loading = viewModel.isLoading, onClick = { viewModel.login(onLoggedIn) })
        Row(modifier = Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Text("Belum punya akun?", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRegister) { Text("Daftar") }
        }
    }
}
