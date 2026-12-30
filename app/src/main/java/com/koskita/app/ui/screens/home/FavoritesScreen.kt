package com.koskita.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.KosCard
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.FavoritesViewModel

@Composable
fun FavoritesScreen(
    onNavigate: (String) -> Unit,
    viewModel: FavoritesViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Text("Favorit", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp))
        val list = favorites
        when {
            list == null -> LoadingBox()
            list.isEmpty() -> EmptyState(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Belum ada kos favorit",
                message = "Tekan ikon hati pada kartu kos untuk menyimpannya di sini.",
                actionText = "Cari kos",
                onAction = { onNavigate(Routes.SEARCH_BASE) }
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(list, key = { it.kosId }) { kos ->
                    KosCard(
                        kos = kos,
                        onClick = { onNavigate(Routes.kosDetail(kos.kosId)) },
                        isFavorite = true,
                        onToggleFavorite = { viewModel.remove(kos.kosId) }
                    )
                }
            }
        }
    }
}
