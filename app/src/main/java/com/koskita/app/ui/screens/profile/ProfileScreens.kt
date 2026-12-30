package com.koskita.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.UserRole
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.NeutralChip
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    onNavigate: (String) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }
    val u = user ?: return
    val unread = notifications.count { !it.isRead }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(KosGreenLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(u.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = KosGreen)
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(u.name, style = MaterialTheme.typography.titleLarge)
                Text(u.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(u.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                NeutralChip(u.role.label)
            }
        }
        Spacer(Modifier.height(4.dp))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = KosWhite,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, KosOutline, MaterialTheme.shapes.large)
        ) {
            Column {
                MenuRow(Icons.Outlined.Edit, "Edit profil") { onNavigate(Routes.EDIT_PROFILE) }
                MenuRow(Icons.Outlined.Lock, "Ubah password") { onNavigate(Routes.CHANGE_PASSWORD) }
                MenuRow(Icons.Outlined.Notifications, if (unread > 0) "Notifikasi ($unread baru)" else "Notifikasi") {
                    onNavigate(Routes.NOTIFICATIONS)
                }
                when (u.role) {
                    UserRole.STUDENT -> MenuRow(Icons.AutoMirrored.Outlined.Assignment, "Riwayat laporan") {
                        onNavigate(Routes.REPORT_HISTORY)
                    }
                    UserRole.OWNER -> MenuRow(Icons.Outlined.Badge, "Verifikasi identitas") {
                        onNavigate(Routes.OWNER_VERIFICATION)
                    }
                    UserRole.ADMIN -> Unit
                }
                MenuRow(Icons.AutoMirrored.Filled.Logout, "Keluar", tint = KosRed, showArrow = false) { confirmLogout = true }
            }
        }
        Text(
            "KosKita v1.0 • Cari kos tanpa takut tertipu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Keluar dari akun?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    viewModel.logout()
                    onLoggedOut()
                }) { Text("Keluar", color = KosRed) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    showArrow: Boolean = true,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = KosWhite, shape = MaterialTheme.shapes.large) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (tint == MaterialTheme.colorScheme.onSurface) KosGreen else tint)
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint, modifier = Modifier.weight(1f))
            if (showArrow) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.resetForms() }
    Scaffold(topBar = { KosTopBar("Edit Profil", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KosTextField(
                value = user?.email.orEmpty(), onValueChange = {}, label = "Email",
                enabled = false
            )
            KosTextField(
                viewModel.name, { viewModel.name = it; viewModel.clearError("name") },
                label = "Nama lengkap", leadingIcon = Icons.Outlined.Person, error = viewModel.errors["name"]
            )
            KosTextField(
                viewModel.phone, { viewModel.phone = it; viewModel.clearError("phone") },
                label = "Nomor telepon", leadingIcon = Icons.Outlined.Phone,
                keyboardType = KeyboardType.Phone, error = viewModel.errors["phone"]
            )
            FormFeedback(viewModel.errorMessage, if (viewModel.success) "Profil berhasil diperbarui." else null)
            PrimaryButton("Simpan", onClick = viewModel::saveProfile, loading = viewModel.isSaving)
        }
    }
}

@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(Unit) { viewModel.resetForms() }
    Scaffold(topBar = { KosTopBar("Ubah Password", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KosTextField(
                viewModel.oldPassword, { viewModel.oldPassword = it; viewModel.clearError("old") },
                label = "Password lama", leadingIcon = Icons.Outlined.Lock, isPassword = true, error = viewModel.errors["old"]
            )
            KosTextField(
                viewModel.newPassword, { viewModel.newPassword = it; viewModel.clearError("new") },
                label = "Password baru", leadingIcon = Icons.Outlined.Lock, isPassword = true, error = viewModel.errors["new"]
            )
            KosTextField(
                viewModel.confirmPassword, { viewModel.confirmPassword = it; viewModel.clearError("confirm") },
                label = "Konfirmasi password baru", leadingIcon = Icons.Outlined.Lock, isPassword = true,
                error = viewModel.errors["confirm"]
            )
            Text(
                "Minimal 8 karakter dan mengandung huruf serta angka.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FormFeedback(viewModel.errorMessage, if (viewModel.success) "Password berhasil diubah." else null)
            PrimaryButton("Ubah Password", onClick = viewModel::changePassword, loading = viewModel.isSaving)
        }
    }
}

@Composable
private fun FormFeedback(error: String?, success: String?) {
    error?.let {
        InfoBanner(
            icon = Icons.Filled.ErrorOutline, text = it,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.error
        )
    }
    success?.let { InfoBanner(icon = Icons.Filled.CheckCircle, text = it) }
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    LaunchedEffect(notifications.size) {
        if (notifications.any { !it.isRead }) viewModel.markNotificationsRead()
    }
    Scaffold(topBar = { KosTopBar("Notifikasi", onBack = onBack) }) { padding ->
        if (notifications.isEmpty()) {
            EmptyState(
                Icons.Outlined.NotificationsNone, "Belum ada notifikasi",
                "Status survei, verifikasi, dan laporan akan muncul di sini.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { n ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (n.isRead) KosWhite else KosGreenLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, KosOutline, MaterialTheme.shapes.medium)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.message, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                Formatters.timestamp(n.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
