package com.koskita.app.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Facilities
import com.koskita.app.data.model.KosType
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.KosCard
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.SecondaryButton
import com.koskita.app.ui.components.facilityIcon
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosSurface
import com.koskita.app.utils.SearchFilters
import com.koskita.app.utils.SortOption
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.SearchViewModel

@Composable
fun SearchScreen(
    onNavigate: (String) -> Unit,
    viewModel: SearchViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text("Cari Kos", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Cari kos tanpa takut tertipu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = filters.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nama kos atau lokasi") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showFilter = true }) {
                        BadgedBox(badge = { if (filters.activeCount > 0) Badge { Text("${filters.activeCount}") } }) {
                            Icon(Icons.Filled.Tune, contentDescription = "Filter", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = KosOutline,
                    unfocusedContainerColor = KosSurface,
                    focusedContainerColor = KosSurface
                )
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = filters.verifiedOnly,
                    onClick = { viewModel.setVerifiedOnly(!filters.verifiedOnly) },
                    label = { Text("Terverifikasi") },
                    leadingIcon = { Icon(Icons.Filled.Verified, contentDescription = null) }
                )
                FilterChip(
                    selected = filters.activeCount > 0,
                    onClick = { showFilter = true },
                    label = { Text(if (filters.activeCount > 0) "Filter (${filters.activeCount})" else "Filter") },
                    leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null) }
                )
                Column {
                    FilterChip(
                        selected = filters.sort != SortOption.RECOMMENDED,
                        onClick = { showSort = true },
                        label = { Text(filters.sort.label) },
                        leadingIcon = { Icon(Icons.Filled.Sort, contentDescription = null) }
                    )
                    DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { viewModel.setSort(option); showSort = false },
                                trailingIcon = { if (option == filters.sort) Icon(Icons.Filled.Check, contentDescription = null) }
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = KosOutline)

        when {
            state.loading -> LoadingBox()
            state.results.isEmpty() -> EmptyState(
                icon = Icons.Outlined.SearchOff,
                title = "Kos tidak ditemukan",
                message = "Coba ubah kata kunci atau kurangi filter pencarian.",
                actionText = if (filters.activeCount > 0) "Reset filter" else null,
                onAction = viewModel::resetFilters
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        "${state.results.size} kos ditemukan" +
                            if (filters.verifiedOnly) " • hanya terverifikasi" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(state.results, key = { it.kosId }) { kos ->
                    KosCard(
                        kos = kos,
                        onClick = { onNavigate(Routes.kosDetail(kos.kosId)) },
                        isFavorite = kos.kosId in state.favoriteIds,
                        onToggleFavorite = { viewModel.toggleFavorite(kos.kosId) }
                    )
                }
            }
        }
    }

    if (showFilter) {
        FilterSheet(
            initial = filters,
            areas = state.areas,
            onDismiss = { showFilter = false },
            onApply = { viewModel.applyFilters(it); showFilter = false },
            onReset = { viewModel.resetFilters(); showFilter = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    initial: SearchFilters,
    areas: List<String>,
    onDismiss: () -> Unit,
    onApply: (SearchFilters) -> Unit,
    onReset: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var area by remember { mutableStateOf(initial.area) }
    var minPrice by remember { mutableStateOf(initial.minPrice?.toString().orEmpty()) }
    var maxPrice by remember { mutableStateOf(initial.maxPrice?.toString().orEmpty()) }
    var facilities by remember { mutableStateOf(initial.facilities) }
    var type by remember { mutableStateOf(initial.type) }
    var verifiedOnly by remember { mutableStateOf(initial.verifiedOnly) }
    var availableOnly by remember { mutableStateOf(initial.availableOnly) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Filter pencarian", style = MaterialTheme.typography.titleLarge)

            Text("Lokasi", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                areas.forEach { a ->
                    FilterChip(selected = area == a, onClick = { area = if (area == a) null else a }, label = { Text(a) })
                }
            }

            Text("Harga per bulan (Rp)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minPrice, onValueChange = { minPrice = it.filter(Char::isDigit) },
                    label = { Text("Minimum") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                    value = maxPrice, onValueChange = { maxPrice = it.filter(Char::isDigit) },
                    label = { Text("Maksimum") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.small
                )
            }

            Text("Fasilitas", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Facilities.all.forEach { f ->
                    FilterChip(
                        selected = f in facilities,
                        onClick = { facilities = if (f in facilities) facilities - f else facilities + f },
                        label = { Text(f) },
                        leadingIcon = { Icon(facilityIcon(f), contentDescription = null) }
                    )
                }
            }

            Text("Tipe kos", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KosType.entries.forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = if (type == t) null else t }, label = { Text(t.label) })
                }
            }

            SwitchRow("Hanya kos terverifikasi", verifiedOnly) { verifiedOnly = it }
            SwitchRow("Hanya yang masih ada kamar kosong", availableOnly) { availableOnly = it }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                SecondaryButton(text = "Reset", onClick = onReset, modifier = Modifier.weight(1f))
                PrimaryButton(
                    text = "Terapkan",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        var min = minPrice.toLongOrNull()
                        var max = maxPrice.toLongOrNull()
                        if (min != null && max != null && min > max) { val tmp = min; min = max; max = tmp }
                        onApply(
                            SearchFilters(
                                area = area, minPrice = min, maxPrice = max, facilities = facilities,
                                verifiedOnly = verifiedOnly, availableOnly = availableOnly, type = type
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
