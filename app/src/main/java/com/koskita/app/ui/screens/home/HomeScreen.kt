package com.koskita.app.ui.screens.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Facilities
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosCard
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.SectionHeader
import com.koskita.app.ui.components.facilityIcon
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosSurface
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.HomeViewModel
import java.time.LocalTime

private val priceShortcuts = listOf(1_000_000L, 1_500_000L, 2_000_000L)
private val facilityShortcuts = listOf(Facilities.WIFI, Facilities.AC, Facilities.PRIVATE_BATH, Facilities.MOTOR_PARKING)

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    if (state.loading) {
        LoadingBox()
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${Formatters.greeting(LocalTime.now().hour)}, ${state.userName}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Mau cari kos di mana?", style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(onClick = { onNavigate(Routes.NOTIFICATIONS) }) {
                    BadgedBox(badge = { if (state.unreadCount > 0) Badge { Text("${state.unreadCount}") } }) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifikasi")
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari nama kos, jalan, atau area") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onNavigate(Routes.search(query = query)) }),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = KosOutline,
                    unfocusedContainerColor = KosSurface,
                    focusedContainerColor = KosSurface
                )
            )
        }
        item {
            QuickFilterRow("Lokasi", state.areas) { area ->
                ShortcutChip(area, Icons.Outlined.LocationOn) { onNavigate(Routes.search(area = area)) }
            }
        }
        item {
            QuickFilterRow("Harga", priceShortcuts) { max ->
                ShortcutChip("≤ " + Formatters.shortRupiah(max), Icons.Filled.Payments) {
                    onNavigate(Routes.search(maxPrice = max))
                }
            }
        }
        item {
            QuickFilterRow("Fasilitas", facilityShortcuts) { f ->
                ShortcutChip(f, facilityIcon(f)) { onNavigate(Routes.search(facility = f)) }
            }
        }
        item {
            Column {
                InfoBanner(
                    icon = Icons.Filled.Shield,
                    title = "Survei dulu, baru bayar DP",
                    text = "Jangan transfer uang muka sebelum melihat kamar secara langsung. Laporkan iklan yang meminta DP sebelum survei."
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onNavigate(Routes.reportForm()) }) { Text("Laporkan iklan mencurigakan") }
                }
            }
        }
        item {
            SectionHeader(
                title = "Rekomendasi kos",
                actionText = "${state.verifiedCount} terverifikasi",
                onAction = { onNavigate(Routes.search(verified = true)) }
            )
        }
        if (state.recommended.isEmpty()) {
            item {
                EmptyState(Icons.Outlined.SearchOff, "Belum ada kos", "Kos yang tersedia akan tampil di sini.")
            }
        }
        items(state.recommended, key = { it.kosId }) { kos ->
            KosCard(
                kos = kos,
                onClick = { onNavigate(Routes.kosDetail(kos.kosId)) },
                isFavorite = kos.kosId in state.favoriteIds,
                onToggleFavorite = { viewModel.toggleFavorite(kos.kosId) }
            )
        }
        item {
            TextButton(onClick = { onNavigate(Routes.SEARCH_BASE) }, modifier = Modifier.fillMaxWidth()) {
                Text("Lihat semua kos")
            }
        }
    }
}

@Composable
private fun <T> QuickFilterRow(title: String, values: List<T>, chip: @Composable (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(values) { chip(it) }
        }
    }
}

@Composable
private fun ShortcutChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.padding(start = 2.dp)) },
        shape = MaterialTheme.shapes.large,
        colors = AssistChipDefaults.assistChipColors(leadingIconContentColor = MaterialTheme.colorScheme.primary)
    )
}
