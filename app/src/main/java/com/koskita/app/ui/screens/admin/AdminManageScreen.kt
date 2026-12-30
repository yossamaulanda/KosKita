package com.koskita.app.ui.screens.admin

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.ui.components.KosListItem
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.NeutralChip
import com.koskita.app.ui.components.ReasonDialog
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.viewmodel.AdminManageViewModel
import com.koskita.app.viewmodel.AppViewModelProvider

@Composable
fun AdminManageScreen(
    onNavigate: (String) -> Unit,
    viewModel: AdminManageViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var deactivateKos by remember { mutableStateOf<Kos?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.actionMessage) {
        viewModel.actionMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Kelola Data", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text(if (tab == 0) "Cari nama atau email" else "Cari nama kos") },
                    singleLine = true, modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = MaterialTheme.shapes.medium
                )
            }
            TabRow(selectedTabIndex = tab, containerColor = KosWhite) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pengguna (${state.users.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Kos (${state.kos.size})") })
            }
            if (state.loading) {
                LoadingBox()
                return@Scaffold
            }
            val q = query.trim().lowercase()
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tab == 0) {
                    val users = state.users.filter {
                        q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q)
                    }
                    items(users, key = { it.id }) { user ->
                        UserRow(user, enabled = !viewModel.isWorking) { active -> viewModel.setUserActive(user, active) }
                    }
                } else {
                    val kosList = state.kos.filter { q.isEmpty() || it.name.lowercase().contains(q) }
                    items(kosList, key = { it.kosId }) { kos ->
                        KosListItem(
                            kos = kos,
                            onClick = { onNavigate(Routes.kosDetail(kos.kosId)) },
                            trailing = {
                                Switch(
                                    checked = kos.isActive,
                                    enabled = !viewModel.isWorking,
                                    onCheckedChange = { active ->
                                        if (active) viewModel.setKosActive(kos, true, "") else deactivateKos = kos
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    deactivateKos?.let { kos ->
        ReasonDialog(
            title = "Nonaktifkan ${kos.name}",
            message = "Iklan tidak akan tampil di pencarian mahasiswa.",
            confirmText = "Nonaktifkan",
            onConfirm = { viewModel.setKosActive(kos, false, it); deactivateKos = null },
            onDismiss = { deactivateKos = null }
        )
    }
}

@Composable
private fun UserRow(user: User, enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.medium)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user.name, style = MaterialTheme.typography.titleSmall)
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                NeutralChip(user.role.label + if (!user.isActive) " • nonaktif" else "")
            }
            // Admin tidak dapat dinonaktifkan dari aplikasi.
            if (user.role != UserRole.ADMIN) {
                Switch(checked = user.isActive, onCheckedChange = onToggle, enabled = enabled)
            }
        }
    }
}
