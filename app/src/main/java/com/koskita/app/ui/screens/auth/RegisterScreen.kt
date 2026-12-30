package com.koskita.app.ui.screens.auth

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.RegisterViewModel

@Composable
fun RegisterScreen(
    onRegistered: (User) -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    Scaffold(topBar = { KosTopBar("Buat Akun", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Daftar sebagai", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoleOption(
                    title = "Mahasiswa", subtitle = "Mencari kos", icon = Icons.Filled.School,
                    selected = viewModel.role == UserRole.STUDENT,
                    onClick = { viewModel.role = UserRole.STUDENT },
                    modifier = Modifier.weight(1f)
                )
                RoleOption(
                    title = "Pemilik Kos", subtitle = "Menyewakan kamar", icon = Icons.Filled.HomeWork,
                    selected = viewModel.role == UserRole.OWNER,
                    onClick = { viewModel.role = UserRole.OWNER },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
            KosTextField(
                value = viewModel.name, onValueChange = { viewModel.name = it; viewModel.clearError("name") },
                label = "Nama lengkap", leadingIcon = Icons.Outlined.Person, error = viewModel.errors["name"]
            )
            KosTextField(
                value = viewModel.email, onValueChange = { viewModel.email = it; viewModel.clearError("email") },
                label = "Email", leadingIcon = Icons.Outlined.Email, keyboardType = KeyboardType.Email,
                error = viewModel.errors["email"]
            )
            KosTextField(
                value = viewModel.phone, onValueChange = { viewModel.phone = it; viewModel.clearError("phone") },
                label = "Nomor telepon", leadingIcon = Icons.Outlined.Phone, keyboardType = KeyboardType.Phone,
                placeholder = "081234567890", error = viewModel.errors["phone"]
            )
            KosTextField(
                value = viewModel.password, onValueChange = { viewModel.password = it; viewModel.clearError("password") },
                label = "Password", leadingIcon = Icons.Outlined.Lock, isPassword = true,
                error = viewModel.errors["password"]
            )
            KosTextField(
                value = viewModel.confirmPassword, onValueChange = { viewModel.confirmPassword = it; viewModel.clearError("confirm") },
                label = "Konfirmasi password", leadingIcon = Icons.Outlined.Lock, isPassword = true,
                error = viewModel.errors["confirm"]
            )
            if (viewModel.role == UserRole.OWNER) {
                InfoBanner(
                    icon = Icons.Filled.HomeWork,
                    text = "Setelah mendaftar, lengkapi verifikasi identitas agar kos Anda dapat diperiksa admin dan memperoleh lencana Terverifikasi."
                )
            }
            viewModel.errorMessage?.let {
                InfoBanner(
                    icon = Icons.Filled.ErrorOutline, text = it,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
            PrimaryButton(text = "Daftar", loading = viewModel.isLoading, onClick = { viewModel.register(onRegistered) })
            Row(modifier = Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Text("Sudah punya akun?", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onBack) { Text("Masuk") }
            }
        }
    }
}

@Composable
private fun RoleOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.border(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) KosGreen else KosOutline,
            shape = MaterialTheme.shapes.medium
        ),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) KosGreenLight else KosWhite
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = KosGreen, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
