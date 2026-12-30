package com.koskita.app.ui.screens.survey

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Kos
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosImage
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.VerifiedBadge
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.SurveyFormViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayName = DateTimeFormatter.ofPattern("EEE", Formatters.indonesia)
private val monthName = DateTimeFormatter.ofPattern("MMMM yyyy", Formatters.indonesia)

@Composable
fun SurveyFormScreen(
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    viewModel: SurveyFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val kos by viewModel.kos.collectAsStateWithLifecycle()

    Scaffold(topBar = { KosTopBar("Jadwalkan Survei", onBack = onBack) }) { padding ->
        val current = kos
        if (current == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KosSummaryCard(current)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pilih Tanggal Survei", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    (viewModel.selectedDate ?: viewModel.availableDates.first()).format(monthName),
                    style = MaterialTheme.typography.bodyMedium, color = KosGreen
                )
            }
            DateStrip(
                dates = viewModel.availableDates,
                selected = viewModel.selectedDate,
                onSelect = { viewModel.selectedDate = it; viewModel.clearError("date") }
            )
            Text(
                "Tanggal terpilih: " + (viewModel.selectedDate?.let { Formatters.surveyDate(it.toString()) } ?: "-"),
                style = MaterialTheme.typography.bodyMedium
            )
            viewModel.errors["date"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Text("Pilih Jam Kunjungan", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                viewModel.timeSlots.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { slot ->
                            TimeSlot(
                                label = "$slot WIB",
                                selected = viewModel.selectedTime == slot,
                                onClick = { viewModel.selectedTime = slot; viewModel.clearError("time") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            viewModel.errors["time"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Text("Data calon penghuni", style = MaterialTheme.typography.titleMedium)
            KosTextField(
                value = viewModel.visitorName,
                onValueChange = { viewModel.visitorName = it; viewModel.clearError("name") },
                label = "Nama calon penghuni", leadingIcon = Icons.Outlined.Person,
                error = viewModel.errors["name"]
            )
            KosTextField(
                value = viewModel.phone,
                onValueChange = { viewModel.phone = it; viewModel.clearError("phone") },
                label = "Nomor telepon", leadingIcon = Icons.Outlined.Phone,
                keyboardType = KeyboardType.Phone, error = viewModel.errors["phone"]
            )

            InfoBanner(
                icon = Icons.Filled.Shield,
                text = "Survei gratis tanpa biaya. Jangan pernah transfer DP langsung ke rekening pribadi sebelum survei selesai."
            )
            viewModel.errorMessage?.let {
                InfoBanner(
                    icon = Icons.Filled.ErrorOutline, text = it,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
            PrimaryButton("Kirim Permintaan Survei", onClick = viewModel::submit, loading = viewModel.isSubmitting)
            Spacer(Modifier.height(8.dp))
        }
    }

    if (viewModel.success) {
        AlertDialog(
            onDismissRequest = onSubmitted,
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KosGreen) },
            title = { Text("Permintaan terkirim") },
            text = { Text("Status survei Anda: Menunggu konfirmasi pemilik. Pantau di menu Aktivitas Survei.") },
            confirmButton = { TextButton(onClick = onSubmitted) { Text("Lihat status") } }
        )
    }
}

@Composable
fun KosSummaryCard(kos: Kos) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            KosImage(
                kos.images.firstOrNull(),
                modifier = Modifier
                    .size(72.dp)
                    .padding(end = 0.dp)
                    .border(0.5.dp, KosOutline, MaterialTheme.shapes.small)
            )
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (kos.showVerifiedBadge) VerifiedBadge()
                Text(kos.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    listOf(kos.campusDistance, kos.area).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(Formatters.rupiah(kos.price) + "/bln", style = MaterialTheme.typography.titleSmall, color = KosGreen)
            }
        }
    }
}

@Composable
private fun DateStrip(dates: List<LocalDate>, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large)
    ) {
        LazyRow(
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(dates) { date ->
                val isSelected = date == selected
                Surface(
                    onClick = { onSelect(date) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) KosGreen else KosWhite
                ) {
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            date.format(dayName),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) KosGreenLight else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) KosWhite else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeSlot(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) KosGreenLight else KosWhite,
        modifier = modifier
            .height(52.dp)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) KosGreen else KosOutline, MaterialTheme.shapes.medium)
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = if (selected) KosGreen else MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Indikator kecil untuk status bulat. */
@Composable
fun Dot(color: androidx.compose.ui.graphics.Color) {
    Surface(shape = CircleShape, color = color, modifier = Modifier.size(8.dp)) {}
}
