package com.koskita.app.ui.screens.admin

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosImage
import com.koskita.app.ui.components.KosListItem
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.ReasonDialog
import com.koskita.app.ui.components.VerificationStatusChip
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosOrangeLight
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosText
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AdminVerificationViewModel
import com.koskita.app.viewmodel.AppViewModelProvider

private sealed interface RejectTarget {
    data class Owner(val ownerId: String, val name: String) : RejectTarget
    data class KosItem(val kosId: String, val name: String) : RejectTarget
}

@Composable
fun AdminVerificationScreen(
    onNavigate: (String) -> Unit,
    viewModel: AdminVerificationViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var rejectTarget by remember { mutableStateOf<RejectTarget?>(null) }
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
            Text("Verifikasi", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp))
            val pendingOwners = state.owners.count { it.verificationStatus == VerificationStatus.PENDING }
            val pendingKos = state.kos.count { it.verificationStatus == VerificationStatus.PENDING }
            TabRow(selectedTabIndex = tab, containerColor = KosWhite) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pemilik ($pendingOwners)") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Kos ($pendingKos)") })
            }
            when {
                state.loading -> LoadingBox()
                tab == 0 && state.owners.isEmpty() ->
                    EmptyState(Icons.Outlined.CheckCircle, "Tidak ada pengajuan", "Belum ada pemilik yang mengirim dokumen.")
                tab == 1 && state.kos.isEmpty() ->
                    EmptyState(Icons.Outlined.CheckCircle, "Tidak ada kos", "Belum ada kos aktif.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (tab == 0) {
                        items(state.owners, key = { it.ownerId }) { owner ->
                            OwnerVerificationCard(
                                owner = owner,
                                kosCount = state.kosCountByOwner[owner.ownerId] ?: 0,
                                enabled = !viewModel.isWorking,
                                onViewDocument = { viewModel.openDocument(owner.ownerId) },
                                onApprove = { viewModel.verifyOwner(owner.ownerId) },
                                onReject = { rejectTarget = RejectTarget.Owner(owner.ownerId, owner.fullName) }
                            )
                        }
                    } else {
                        items(state.kos, key = { it.kosId }) { kos ->
                            KosVerificationCard(
                                kos = kos,
                                ownerStatus = state.ownerStatusById[kos.ownerId] ?: VerificationStatus.PENDING,
                                enabled = !viewModel.isWorking,
                                onOpen = { onNavigate(Routes.kosDetail(kos.kosId)) },
                                onApprove = { viewModel.verifyKos(kos.kosId) },
                                onReject = { rejectTarget = RejectTarget.KosItem(kos.kosId, kos.name) }
                            )
                        }
                    }
                }
            }
        }
    }

    when (val target = rejectTarget) {
        is RejectTarget.Owner -> ReasonDialog(
            title = "Tolak verifikasi pemilik",
            message = "Alasan akan dikirim ke ${target.name}.",
            confirmText = "Tolak",
            onConfirm = { viewModel.rejectOwner(target.ownerId, it); rejectTarget = null },
            onDismiss = { rejectTarget = null },
            reasonLabel = "Alasan penolakan"
        )
        is RejectTarget.KosItem -> ReasonDialog(
            title = "Tolak verifikasi kos",
            message = "Alasan akan dikirim ke pemilik ${target.name}.",
            confirmText = "Tolak",
            onConfirm = { viewModel.rejectKos(target.kosId, it); rejectTarget = null },
            onDismiss = { rejectTarget = null },
            reasonLabel = "Alasan penolakan"
        )
        null -> Unit
    }

    viewModel.documentUrl?.let { url ->
        AlertDialog(
            onDismissRequest = viewModel::closeDocument,
            title = { Text("Dokumen identitas") },
            text = {
                Column {
                    KosImage(
                        url,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Text(
                        "Dokumen bersifat rahasia. Jangan menyimpan atau membagikannya di luar proses verifikasi.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = { TextButton(onClick = viewModel::closeDocument) { Text("Tutup") } }
        )
    }
}

@Composable
private fun OwnerVerificationCard(
    owner: OwnerProfile,
    kosCount: Int,
    enabled: Boolean,
    onViewDocument: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(owner.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                VerificationStatusChip(owner.verificationStatus)
            }
            InfoRow("Telepon", owner.phone)
            InfoRow("Alamat", owner.address)
            InfoRow("NIK", "•••• •••• •••• ${owner.idNumberLast4}")
            InfoRow("Jumlah kos", "$kosCount")
            InfoRow("Dikirim", Formatters.timestamp(owner.updatedAt))
            if (owner.rejectionReason.isNotBlank()) {
                Text("Alasan sebelumnya: ${owner.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = KosRed)
            }
            TextButton(onClick = onViewDocument) { Text("Lihat dokumen KTP") }
            if (owner.verificationStatus == VerificationStatus.PENDING) {
                HorizontalDivider(color = KosOutline)
                Text(
                    "Periksa: nama di KTP sama dengan nama akun, foto jelas, dan 4 digit NIK cocok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ApproveRejectRow(enabled, onApprove, onReject)
            }
        }
    }
}

@Composable
private fun KosVerificationCard(
    kos: Kos,
    ownerStatus: VerificationStatus,
    enabled: Boolean,
    onOpen: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KosListItem(kos = kos, onClick = onOpen)
        if (kos.verificationStatus == VerificationStatus.PENDING) {
            Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Pemilik", "${kos.ownerName} (${ownerStatus.label})")
                InfoRow("Alamat", kos.address)
                InfoRow(
                    "Koordinat",
                    if (kos.latitude == 0.0 && kos.longitude == 0.0) "Belum diisi"
                    else String.format(Formatters.indonesia, "%.5f, %.5f", kos.latitude, kos.longitude)
                )
                InfoRow("Harga", Formatters.rupiah(kos.price))
                InfoRow("Foto", "${kos.images.size} foto")
                if (ownerStatus != VerificationStatus.VERIFIED) {
                    InfoBanner(
                        icon = Icons.Filled.Warning,
                        text = "Identitas pemilik belum terverifikasi. Verifikasi pemilik terlebih dahulu.",
                        containerColor = KosOrangeLight, contentColor = KosText
                    )
                }
                ApproveRejectRow(enabled && ownerStatus == VerificationStatus.VERIFIED, onApprove, onReject, rejectEnabled = enabled)
            }
        } else if (kos.rejectionReason.isNotBlank()) {
            Text("Catatan: ${kos.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = KosRed)
        }
    }
}

@Composable
private fun ApproveRejectRow(
    enabled: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    rejectEnabled: Boolean = enabled
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onReject, enabled = rejectEnabled, modifier = Modifier.weight(1f)) {
            Text("Tolak", color = KosRed)
        }
        Button(onClick = onApprove, enabled = enabled, modifier = Modifier.weight(1f)) { Text("Setujui") }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row {
        Text(
            label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.35f)
        )
        Text(value.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.65f))
    }
}
