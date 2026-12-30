package com.koskita.app.ui.screens.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportCategory
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosImage
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.ReportStatusChip
import com.koskita.app.ui.components.SecondaryButton
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosOrangeLight
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosText
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.ReportViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportFormScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: ReportViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val kosOptions by viewModel.kosOptions.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.evidenceUri = uri.toString()
    }
    val selectedKos = kosOptions.firstOrNull { it.kosId == viewModel.selectedKosId }

    Scaffold(
        topBar = {
            KosTopBar("Laporkan Kos", onBack = onBack) {
                IconButton(onClick = onOpenHistory) {
                    Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = "Riwayat laporan")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InfoBanner(
                icon = Icons.Filled.GppMaybe,
                text = "Laporan Anda membantu mahasiswa lain terhindar dari penipuan. Identitas pelapor tidak ditampilkan ke pemilik.",
                containerColor = KosOrangeLight, contentColor = KosText
            )

            Text("Kos yang dilaporkan", style = MaterialTheme.typography.titleSmall)
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = selectedKos?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    placeholder = { Text("Pilih kos") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    isError = viewModel.errors["kos"] != null,
                    supportingText = viewModel.errors["kos"]?.let { { Text(it) } },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    kosOptions.forEach { kos ->
                        DropdownMenuItem(
                            text = { Text("${kos.name} — ${kos.area}") },
                            onClick = {
                                viewModel.selectedKosId = kos.kosId
                                viewModel.clearError("kos")
                                expanded = false
                            }
                        )
                    }
                }
            }

            Text("Kategori laporan", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportCategory.entries.forEach { c ->
                    FilterChip(
                        selected = viewModel.category == c,
                        onClick = { viewModel.category = c; viewModel.clearError("category") },
                        label = { Text(c.label) }
                    )
                }
            }
            viewModel.errors["category"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            KosTextField(
                value = viewModel.description,
                onValueChange = { viewModel.description = it; viewModel.clearError("description") },
                label = "Deskripsi laporan",
                placeholder = "Ceritakan apa yang mencurigakan (min. 20 karakter)",
                singleLine = false, minLines = 4,
                error = viewModel.errors["description"]
            )

            Text("Bukti gambar (opsional)", style = MaterialTheme.typography.titleSmall)
            val evidence = viewModel.evidenceUri
            if (evidence != null) {
                Box {
                    KosImage(
                        evidence,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    IconButton(onClick = { viewModel.evidenceUri = null }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Surface(shape = MaterialTheme.shapes.extraLarge, color = KosWhite) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus bukti", modifier = Modifier.padding(4.dp))
                        }
                    }
                }
            } else {
                SecondaryButton(
                    text = "Pilih gambar dari galeri",
                    icon = Icons.Filled.AddPhotoAlternate,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
            }

            viewModel.errorMessage?.let {
                InfoBanner(
                    icon = Icons.Filled.ErrorOutline, text = it,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
            PrimaryButton("Kirim Laporan", onClick = viewModel::submit, loading = viewModel.isSubmitting)
        }
    }

    if (viewModel.success) {
        AlertDialog(
            onDismissRequest = onOpenHistory,
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KosGreen) },
            title = { Text("Laporan terkirim") },
            text = { Text("Terima kasih. Admin KosKita akan meninjau laporan Anda.") },
            confirmButton = { TextButton(onClick = onOpenHistory) { Text("Lihat riwayat") } }
        )
    }
}

@Composable
fun ReportHistoryScreen(
    onBack: () -> Unit,
    onNewReport: () -> Unit,
    viewModel: ReportViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    Scaffold(topBar = { KosTopBar("Riwayat Laporan", onBack = onBack) }) { padding ->
        val list = history
        when {
            list == null -> LoadingBox(Modifier.padding(padding))
            list.isEmpty() -> EmptyState(
                icon = Icons.Outlined.Flag,
                title = "Belum ada laporan",
                message = "Laporkan iklan kos yang mencurigakan agar admin dapat menindaklanjuti.",
                actionText = "Buat laporan",
                onAction = onNewReport,
                modifier = Modifier.padding(padding)
            )
            else -> LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.id }) { ReportCard(it) }
            }
        }
    }
}

@Composable
fun ReportCard(report: Report, actions: @Composable () -> Unit = {}) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(report.kosName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        report.category.label + " • " + Formatters.timestamp(report.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ReportStatusChip(report.status)
            }
            Text(report.description, style = MaterialTheme.typography.bodyMedium)
            if (report.evidenceUrl.startsWith("http") || report.evidenceUrl.startsWith("content") || report.evidenceUrl.startsWith("data:")) {
                KosImage(
                    report.evidenceUrl,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(MaterialTheme.shapes.small)
                )
            } else if (report.evidenceUrl.isNotBlank()) {
                Text("Bukti gambar terlampir", style = MaterialTheme.typography.bodySmall, color = KosGreen)
            }
            if (report.adminNote.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "Tindak lanjut admin: ${report.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KosGreen
                )
            }
            actions()
        }
    }
}
