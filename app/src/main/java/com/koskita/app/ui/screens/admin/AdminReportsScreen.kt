package com.koskita.app.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportStatus
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.ReasonDialog
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.screens.report.ReportCard
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.viewmodel.AdminReportsViewModel
import com.koskita.app.viewmodel.AppViewModelProvider

private enum class ReportAction { REJECT, RESOLVE, DEACTIVATE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReportsScreen(
    onNavigate: (String) -> Unit,
    viewModel: AdminReportsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showOpenOnly by rememberSaveable { mutableStateOf(true) }
    var pending by remember { mutableStateOf<Pair<Report, ReportAction>?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.actionMessage) {
        viewModel.actionMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    val reports = if (showOpenOnly) {
        state.reports.filter { it.status == ReportStatus.PENDING || it.status == ReportStatus.REVIEWED }
    } else state.reports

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
                Text("Laporan Pengguna", style = MaterialTheme.typography.headlineMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = showOpenOnly, onClick = { showOpenOnly = true }, label = { Text("Perlu tindakan") })
                    FilterChip(selected = !showOpenOnly, onClick = { showOpenOnly = false }, label = { Text("Semua") })
                }
            }
            when {
                state.loading -> LoadingBox()
                reports.isEmpty() -> EmptyState(Icons.Outlined.CheckCircle, "Tidak ada laporan", "Semua laporan sudah ditindaklanjuti.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reports, key = { it.id }) { report ->
                        val kos = state.kosById[report.kosId]
                        ReportCard(report) {
                            if (report.status == ReportStatus.PENDING || report.status == ReportStatus.REVIEWED) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onNavigate(Routes.kosDetail(report.kosId)) }) { Text("Periksa kos") }
                                    if (report.status == ReportStatus.PENDING) {
                                        TextButton(onClick = { viewModel.markReviewed(report.id) }, enabled = !viewModel.isWorking) {
                                            Text("Tandai ditinjau")
                                        }
                                    }
                                    if (kos?.isActive == true) {
                                        TextButton(onClick = { pending = report to ReportAction.DEACTIVATE }, enabled = !viewModel.isWorking) {
                                            Text("Nonaktifkan iklan", color = KosRed)
                                        }
                                    }
                                    TextButton(onClick = { pending = report to ReportAction.RESOLVE }, enabled = !viewModel.isWorking) {
                                        Text("Selesaikan")
                                    }
                                    TextButton(onClick = { pending = report to ReportAction.REJECT }, enabled = !viewModel.isWorking) {
                                        Text("Tolak laporan")
                                    }
                                }
                            } else if (kos != null && !kos.isActive) {
                                Text("Iklan sudah dinonaktifkan.", style = MaterialTheme.typography.bodySmall, color = KosRed)
                            }
                        }
                    }
                }
            }
        }
    }

    pending?.let { (report, action) ->
        when (action) {
            ReportAction.DEACTIVATE -> ReasonDialog(
                title = "Nonaktifkan iklan palsu",
                message = "${report.kosName} akan disembunyikan dari pencarian dan laporan ditandai selesai.",
                confirmText = "Nonaktifkan",
                onConfirm = { viewModel.deactivateAndResolve(report, it); pending = null },
                onDismiss = { pending = null },
                reasonLabel = "Alasan"
            )
            ReportAction.RESOLVE -> ReasonDialog(
                title = "Selesaikan laporan",
                message = "Tuliskan tindak lanjut yang telah dilakukan.",
                confirmText = "Simpan",
                onConfirm = { viewModel.resolve(report.id, it); pending = null },
                onDismiss = { pending = null },
                reasonLabel = "Catatan tindak lanjut"
            )
            ReportAction.REJECT -> ReasonDialog(
                title = "Tolak laporan",
                message = "Laporan dinilai tidak terbukti.",
                confirmText = "Tolak",
                onConfirm = { viewModel.reject(report.id, it); pending = null },
                onDismiss = { pending = null },
                reasonLabel = "Alasan"
            )
        }
    }
}
