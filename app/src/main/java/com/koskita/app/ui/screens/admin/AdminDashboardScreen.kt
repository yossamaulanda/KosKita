package com.koskita.app.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.SectionHeader
import com.koskita.app.ui.components.StatCard
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.screens.report.ReportCard
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.viewmodel.AdminDashboardViewModel
import com.koskita.app.viewmodel.AppViewModelProvider

@Composable
fun AdminDashboardScreen(
    onNavigate: (String) -> Unit,
    viewModel: AdminDashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    if (stats.loading) {
        LoadingBox()
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dashboard Admin", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Pantau verifikasi dan laporan KosKita",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = KosGreen)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        "Pengguna (${stats.students} mhs, ${stats.owners} pemilik)", "${stats.totalUsers}",
                        Icons.Filled.Group, Modifier.weight(1f), onClick = { onNavigate(Routes.ADMIN_MANAGE) }
                    )
                    StatCard(
                        "Total kos", "${stats.totalKos}", Icons.Outlined.HomeWork, Modifier.weight(1f),
                        onClick = { onNavigate(Routes.ADMIN_MANAGE) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        "Kos menunggu verifikasi", "${stats.kosPending}", Icons.Filled.HourglassTop, Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.tertiary, onClick = { onNavigate(Routes.ADMIN_VERIFICATION) }
                    )
                    StatCard(
                        "Pemilik menunggu verifikasi", "${stats.ownersPending}", Icons.Filled.ManageAccounts, Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.tertiary, onClick = { onNavigate(Routes.ADMIN_VERIFICATION) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        "Laporan masuk", "${stats.reportsPending}", Icons.Filled.Flag, Modifier.weight(1f),
                        accent = KosRed, onClick = { onNavigate(Routes.ADMIN_REPORTS) }
                    )
                    StatCard("Kos terverifikasi", "${stats.kosVerified}", Icons.Filled.Verified, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        "Kos dinonaktifkan", "${stats.kosInactive}", Icons.Filled.Block, Modifier.weight(1f),
                        accent = KosRed, onClick = { onNavigate(Routes.ADMIN_MANAGE) }
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        }
        if (stats.latestReports.isNotEmpty()) {
            item {
                SectionHeader("Laporan terbaru", actionText = "Tindak lanjuti", onAction = { onNavigate(Routes.ADMIN_REPORTS) })
            }
            items(stats.latestReports, key = { it.id }) { ReportCard(it) }
        }
    }
}
