package com.koskita.app.ui.screens.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.ui.components.EditIcon
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosListItem
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.SectionHeader
import com.koskita.app.ui.components.StatCard
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosOrangeLight
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosRedLight
import com.koskita.app.ui.theme.KosText
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.OwnerDashboardViewModel
import java.time.LocalTime

@Composable
fun OwnerDashboardScreen(
    onNavigate: (String) -> Unit,
    unreadCount: Int,
    viewModel: OwnerDashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNavigate(Routes.ownerKosForm()) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Tambah Kos") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0)
    ) { padding ->
        if (state.loading) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${Formatters.greeting(LocalTime.now().hour)},",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(state.user?.name.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                        Text("Dashboard Pemilik Kos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onNavigate(Routes.NOTIFICATIONS) }) {
                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifikasi")
                        }
                    }
                }
            }
            item { VerificationStatusCard(state.profile) { onNavigate(Routes.OWNER_VERIFICATION) } }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard("Jumlah kos", "${state.kosList.size}", Icons.Outlined.HomeWork, Modifier.weight(1f))
                        StatCard("Kos terverifikasi", "${state.verifiedKos}", Icons.Filled.Verified, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(
                            "Permintaan survei", "${state.pendingSurveys}", Icons.Filled.EventNote, Modifier.weight(1f),
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = { onNavigate(Routes.OWNER_SURVEYS) }
                        )
                        StatCard("Kamar tersedia", "${state.availableRooms}", Icons.Filled.MeetingRoom, Modifier.weight(1f))
                    }
                }
            }
            val pending = state.surveys.filter { it.status == SurveyStatus.PENDING }
            if (pending.isNotEmpty()) {
                item {
                    SectionHeader("Permintaan survei baru", actionText = "Kelola", onAction = { onNavigate(Routes.OWNER_SURVEYS) })
                }
                items(pending.take(3), key = { "sv_" + it.id }) { survey ->
                    OwnerSurveyCard(survey = survey, compact = true, onClick = { onNavigate(Routes.OWNER_SURVEYS) })
                }
            }
            item { SectionHeader("Kos saya") }
            if (state.kosList.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.HomeWork,
                        title = "Belum ada kos",
                        message = "Tambahkan kos pertama Anda. Admin akan memeriksa data sebelum memberi lencana Terverifikasi.",
                        actionText = if (viewModel.canSeedSample && !viewModel.isUpdating) "Isi 4 kos contoh (sekitar UII)" else null,
                        onAction = viewModel::seedSampleKos
                    )
                }
            }
            items(state.kosList, key = { it.kosId }) { kos ->
                Column {
                    KosListItem(
                        kos = kos,
                        onClick = { onNavigate(Routes.kosDetail(kos.kosId)) },
                        trailing = {
                            IconButton(onClick = { onNavigate(Routes.ownerKosForm(kos.kosId)) }) {
                                Icon(EditIcon, contentDescription = "Edit ${kos.name}")
                            }
                        }
                    )
                    if (kos.rejectionReason.isNotBlank() &&
                        (kos.verificationStatus == VerificationStatus.REJECTED || !kos.isActive)
                    ) {
                        Text(
                            "Catatan admin: ${kos.rejectionReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KosRed,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationStatusCard(profile: OwnerProfile?, onOpen: () -> Unit) {
    when {
        profile == null || !profile.submitted -> Column {
            InfoBanner(
                icon = Icons.Filled.AssignmentInd,
                title = "Lengkapi verifikasi identitas",
                text = "Kirim data diri dan foto KTP. Kos Anda baru bisa mendapat lencana Terverifikasi setelah identitas diverifikasi admin.",
                containerColor = KosOrangeLight, contentColor = KosText
            )
            TextButton(onClick = onOpen) { Text("Verifikasi sekarang") }
        }
        profile.verificationStatus == VerificationStatus.PENDING -> InfoBanner(
            icon = Icons.Filled.HourglassTop,
            title = "Identitas sedang diperiksa",
            text = "Admin KosKita sedang memeriksa dokumen Anda.",
            containerColor = KosOrangeLight, contentColor = KosText
        )
        profile.verificationStatus == VerificationStatus.REJECTED -> Column {
            InfoBanner(
                icon = Icons.Filled.GppMaybe,
                title = "Verifikasi identitas ditolak",
                text = profile.rejectionReason.ifBlank { "Periksa kembali data Anda." },
                containerColor = KosRedLight, contentColor = KosRed
            )
            TextButton(onClick = onOpen) { Text("Kirim ulang dokumen") }
        }
        else -> InfoBanner(
            icon = Icons.Filled.VerifiedUser,
            title = "Identitas terverifikasi",
            text = "Calon penghuni dapat melihat bahwa identitas Anda sudah diperiksa admin."
        )
    }
}
