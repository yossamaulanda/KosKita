package com.koskita.app.ui.screens.review

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.RatingInput
import com.koskita.app.ui.components.RatingStars
import com.koskita.app.ui.screens.detail.ReviewItem
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.ReviewViewModel

@Composable
fun ReviewsScreen(
    onBack: () -> Unit,
    viewModel: ReviewViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val kos by viewModel.kos.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.submitted) {
        if (viewModel.submitted) {
            snackbar.showSnackbar("Terima kasih! Ulasan Anda telah dipublikasikan.")
            viewModel.consumeSubmitted()
        }
    }

    Scaffold(
        topBar = { KosTopBar("Ulasan Penghuni", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val list = reviews
        if (list == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(kos?.name.orEmpty(), style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val avg = if (list.isEmpty()) 0.0 else list.map { it.rating }.average()
                        Text(String.format(Formatters.indonesia, "%.1f", avg), style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(8.dp))
                        RatingStars(avg, size = 22.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("${list.size} ulasan", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { ReviewFormSection(viewModel) }
            item { HorizontalDivider(color = KosOutline) }
            if (list.isEmpty()) {
                item {
                    Text(
                        "Belum ada ulasan untuk kos ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(list, key = { it.id }) { review ->
                Column {
                    ReviewItem(review)
                    HorizontalDivider(color = KosOutline)
                }
            }
        }
    }
}

@Composable
private fun ReviewFormSection(viewModel: ReviewViewModel) {
    val eligibility = viewModel.eligibility
    when {
        eligibility == null -> Unit
        !eligibility.canReview -> InfoBanner(
            icon = Icons.Filled.Lock,
            title = "Ulasan khusus penghuni",
            text = eligibility.reason
        )
        else -> Surface(
            shape = MaterialTheme.shapes.large,
            color = KosWhite,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, KosOutline, MaterialTheme.shapes.large)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tulis ulasan Anda", style = MaterialTheme.typography.titleMedium)
                Text(eligibility.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RatingInput(value = viewModel.rating, onChange = { viewModel.rating = it })
                KosTextField(
                    value = viewModel.comment,
                    onValueChange = { viewModel.comment = it },
                    label = "Ceritakan pengalaman tinggal Anda",
                    singleLine = false, minLines = 3
                )
                Text(
                    "Nama Anda ditampilkan tersamar (contoh: \"Rina L.\").",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                viewModel.errorMessage?.let {
                    InfoBanner(
                        icon = Icons.Filled.ErrorOutline, text = it,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                }
                PrimaryButton("Kirim Ulasan", onClick = viewModel::submit, loading = viewModel.isSubmitting)
            }
        }
    }
}
