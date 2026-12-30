package com.koskita.app.ui.screens.survey

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.SurveyStatusChip
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosBlue
import com.koskita.app.ui.theme.KosBlueLight
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.StudentSurveysViewModel

@Composable
fun StudentSurveysScreen(
    onNavigate: (String) -> Unit,
    viewModel: StudentSurveysViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val surveys by viewModel.surveys.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Aktivitas Survei", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { onNavigate(Routes.REPORT_HISTORY) }) {
                Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Laporan saya")
            }
        }
        val list = surveys
        when {
            list == null -> LoadingBox()
            list.isEmpty() -> EmptyState(
                icon = Icons.Outlined.EventNote,
                title = "Belum ada jadwal survei",
                message = "Pilih kos lalu tekan \"Jadwalkan Survei\" untuk melihat kamar sebelum membayar.",
                actionText = "Cari kos",
                onAction = { onNavigate(Routes.SEARCH_BASE) }
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    InfoBanner(
                        icon = Icons.Filled.Info,
                        text = "Uang muka (DP) hanya dibayarkan setelah survei selesai dan Anda yakin dengan kondisi kamar. KosKita tidak pernah meminta DP sebelum survei."
                    )
                }
                items(list, key = { it.id }) { survey ->
                    SurveyCard(
                        survey = survey,
                        onOpenKos = { onNavigate(Routes.kosDetail(survey.kosId)) },
                        onReview = { onNavigate(Routes.reviews(survey.kosId)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SurveyCard(survey: SurveyRequest, onOpenKos: () -> Unit, onReview: () -> Unit) {
    Surface(
        onClick = onOpenKos,
        shape = MaterialTheme.shapes.large,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(survey.kosName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                SurveyStatusChip(survey.status)
            }
            IconLine(Icons.Outlined.DateRange, Formatters.surveyDate(survey.date))
            IconLine(Icons.Outlined.Schedule, "${survey.time} WIB")
            if (survey.ownerNote.isNotBlank()) {
                Text(
                    "Catatan pemilik: ${survey.ownerNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (survey.status) {
                SurveyStatus.PENDING -> Text(
                    "Menunggu konfirmasi pemilik.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SurveyStatus.ACCEPTED -> Text(
                    "Datang sesuai jadwal dan periksa kamar secara langsung.",
                    style = MaterialTheme.typography.bodySmall, color = KosGreen
                )
                SurveyStatus.REJECTED -> Text(
                    "Silakan pilih jadwal lain atau kos lain.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SurveyStatus.COMPLETED -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoBanner(
                        icon = Icons.Filled.Info,
                        text = "Survei selesai. Bila sudah yakin, lanjutkan pembayaran DP langsung dengan pemilik dan minta kuitansi resmi.",
                        containerColor = KosBlueLight, contentColor = KosBlue
                    )
                    if (survey.becameTenant) {
                        TextButton(onClick = onReview) { Text("Beri ulasan sebagai penghuni") }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = KosGreen, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
