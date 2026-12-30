package com.koskita.app.ui.screens.owner

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.ReasonDialog
import com.koskita.app.ui.components.SurveyStatusChip
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.OwnerDashboardViewModel

private val tabs = listOf("Menunggu", "Diterima", "Riwayat")

@Composable
fun OwnerSurveysScreen(
    viewModel: OwnerDashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    var rejectTarget by remember { mutableStateOf<SurveyRequest?>(null) }
    var completeTarget by remember { mutableStateOf<SurveyRequest?>(null) }

    LaunchedEffect(viewModel.actionMessage) {
        viewModel.actionMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    val list = when (tab) {
        0 -> state.surveys.filter { it.status == SurveyStatus.PENDING }
        1 -> state.surveys.filter { it.status == SurveyStatus.ACCEPTED }
        else -> state.surveys.filter { it.status == SurveyStatus.REJECTED || it.status == SurveyStatus.COMPLETED }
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
            Text("Permintaan Survei", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp))
            TabRow(selectedTabIndex = tab, containerColor = KosWhite) {
                tabs.forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                }
            }
            if (list.isEmpty()) {
                EmptyState(Icons.Outlined.EventNote, "Tidak ada data", "Belum ada permintaan survei pada tab ini.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { survey ->
                        OwnerSurveyCard(
                            survey = survey,
                            enabled = !viewModel.isUpdating,
                            onAccept = {
                                viewModel.updateSurvey(survey.id, SurveyStatus.ACCEPTED, "Silakan datang sesuai jadwal.")
                            },
                            onReject = { rejectTarget = survey },
                            onComplete = { completeTarget = survey }
                        )
                    }
                }
            }
        }
    }

    rejectTarget?.let { s ->
        ReasonDialog(
            title = if (s.status == SurveyStatus.PENDING) "Tolak permintaan survei" else "Batalkan survei",
            message = "Calon penghuni akan menerima alasan ini.",
            confirmText = "Kirim",
            onConfirm = { reason ->
                viewModel.updateSurvey(s.id, SurveyStatus.REJECTED, reason)
                rejectTarget = null
            },
            onDismiss = { rejectTarget = null }
        )
    }

    completeTarget?.let { s ->
        var becameTenant by remember { mutableStateOf(false) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { completeTarget = null },
            title = { Text("Tandai survei selesai") },
            text = {
                Column {
                    Text("Survei ${s.visitorName} untuk ${s.kosName} sudah dilakukan?")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = becameTenant, onCheckedChange = { becameTenant = it })
                        Text("Calon menjadi penghuni kos (dapat memberi ulasan)")
                    }
                    KosTextField(value = note, onValueChange = { note = it }, label = "Catatan (opsional)")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateSurvey(s.id, SurveyStatus.COMPLETED, note, becameTenant)
                    completeTarget = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { completeTarget = null }) { Text("Batal") } }
        )
    }
}

@Composable
fun OwnerSurveyCard(
    survey: SurveyRequest,
    compact: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
    onAccept: () -> Unit = {},
    onReject: () -> Unit = {},
    onComplete: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(survey.visitorName, style = MaterialTheme.typography.titleMedium)
                    Text(survey.kosName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SurveyStatusChip(survey.status)
            }
            Text("${Formatters.surveyDate(survey.date)} • ${survey.time} WIB", style = MaterialTheme.typography.bodyMedium)
            Text("Telepon: ${survey.phone}", style = MaterialTheme.typography.bodySmall)
            if (survey.ownerNote.isNotBlank() && !compact) {
                Text("Catatan: ${survey.ownerNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (survey.status == SurveyStatus.COMPLETED && survey.becameTenant) {
                Text("Menjadi penghuni", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (!compact) {
                when (survey.status) {
                    SurveyStatus.PENDING -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onReject, enabled = enabled, modifier = Modifier.weight(1f)) {
                            Text("Tolak", color = KosRed)
                        }
                        Button(onClick = onAccept, enabled = enabled, modifier = Modifier.weight(1f)) { Text("Terima") }
                    }
                    SurveyStatus.ACCEPTED -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onReject, enabled = enabled, modifier = Modifier.weight(1f)) {
                            Text("Batalkan", color = KosRed)
                        }
                        Button(onClick = onComplete, enabled = enabled, modifier = Modifier.weight(1f)) { Text("Tandai selesai") }
                    }
                    else -> Unit
                }
            }
        }
    }
}
