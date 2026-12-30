package com.koskita.app.ui.screens.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.Review
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.ui.components.EmptyState
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosImage
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.NeutralChip
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.RatingStars
import com.koskita.app.ui.components.SecondaryButton
import com.koskita.app.ui.components.SectionHeader
import com.koskita.app.ui.components.StatusChip
import com.koskita.app.ui.components.VerifiedBadge
import com.koskita.app.ui.components.facilityIcon
import com.koskita.app.ui.navigation.Routes
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosOrangeLight
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosText
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.KosDetailViewModel
import kotlinx.coroutines.launch

@Composable
fun KosDetailScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    viewModel: KosDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kos = state.kos
    val isStudent = state.viewerRole == UserRole.STUDENT

    Scaffold(
        topBar = {
            KosTopBar("Detail Kos", onBack = onBack) {
                if (isStudent && kos != null) {
                    IconButton(onClick = viewModel::toggleFavorite) {
                        Icon(
                            if (state.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (state.isFavorite) "Hapus dari favorit" else "Simpan ke favorit",
                            tint = if (state.isFavorite) KosGreen else KosText
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (isStudent && kos != null && kos.isActive) {
                Surface(shadowElevation = 8.dp, color = KosWhite) {
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SecondaryButton(
                            text = "Laporkan", icon = Icons.Filled.Flag, contentColor = KosRed,
                            onClick = { onNavigate(Routes.reportForm(kos.kosId)) }
                        )
                        PrimaryButton(
                            text = "Jadwalkan Survei", icon = Icons.Filled.EventAvailable,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(Routes.surveyForm(kos.kosId)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            kos == null -> EmptyState(
                Icons.Filled.Block, "Kos tidak ditemukan", "Iklan mungkin telah dihapus.",
                modifier = Modifier.padding(padding)
            )
            else -> DetailContent(
                kos = kos,
                reviews = state.reviews,
                modifier = Modifier.padding(padding),
                onSeeReviews = { onNavigate(Routes.reviews(kos.kosId)) }
            )
        }
    }
}

@Composable
private fun DetailContent(
    kos: Kos,
    reviews: List<Review>,
    modifier: Modifier,
    onSeeReviews: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Gallery(kos)
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!kos.isActive) {
                InfoBanner(
                    icon = Icons.Filled.Block, text = "Iklan ini dinonaktifkan admin dan tidak dapat dipesan.",
                    containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = KosRed
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kos.showVerifiedBadge) {
                    VerifiedBadge()
                } else {
                    StatusChip("Belum terverifikasi", KosOrangeLight, KosText)
                }
                NeutralChip(
                    "Kos ${kos.type.label} • " +
                        if (kos.availableRooms > 0) "Sisa ${kos.availableRooms} kamar" else "Penuh"
                )
            }
            Text(kos.name, style = MaterialTheme.typography.headlineSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = KosGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    kos.address + if (kos.campusDistance.isNotBlank()) " (${kos.campusDistance})" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Formatters.rupiah(kos.price), style = MaterialTheme.typography.headlineMedium,
                    color = KosGreen, fontWeight = FontWeight.Bold
                )
                Text(" / bulan", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (kos.latitude != 0.0 || kos.longitude != 0.0) {
                TextButton(onClick = {
                    val uri = Uri.parse("geo:${kos.latitude},${kos.longitude}?q=${kos.latitude},${kos.longitude}(${Uri.encode(kos.name)})")
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (e: ActivityNotFoundException) {
                        // Tidak ada aplikasi peta di perangkat.
                    }
                }) {
                    Icon(Icons.Filled.Map, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Lihat lokasi di peta")
                }
            }

            HorizontalDivider(color = KosOutline)
            Text("Fasilitas Kamar & Bersama", style = MaterialTheme.typography.titleMedium)
            FacilityGrid(kos.facilities)

            HorizontalDivider(color = KosOutline)
            Text("Deskripsi", style = MaterialTheme.typography.titleMedium)
            Text(kos.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Ketersediaan: ${kos.availableRooms} dari ${kos.totalRooms} kamar kosong",
                style = MaterialTheme.typography.bodyMedium,
                color = if (kos.availableRooms > 0) KosGreen else KosRed
            )

            HorizontalDivider(color = KosOutline)
            OwnerCard(kos)

            InfoBanner(
                icon = Icons.Filled.Shield,
                title = "Tips aman",
                text = "Survei gratis tanpa biaya. Jangan pernah transfer DP ke rekening pribadi sebelum melihat kamar dan bertemu pemilik secara langsung."
            )

            HorizontalDivider(color = KosOutline)
            SectionHeader(
                title = "Ulasan penghuni (${reviews.size})",
                actionText = "Lihat semua",
                onAction = onSeeReviews
            )
            if (reviews.isEmpty()) {
                Text(
                    "Belum ada ulasan dari penghuni.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(String.format(Formatters.indonesia, "%.1f", kos.rating), style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(8.dp))
                    RatingStars(kos.rating, size = 20.dp)
                }
                reviews.take(2).forEach { ReviewItem(it) }
            }
            TextButton(onClick = onSeeReviews) {
                Icon(Icons.Outlined.RateReview, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Tulis / baca ulasan")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Gallery(kos: Kos) {
    val images = kos.images.ifEmpty { listOf("") }
    val pagerState = rememberPagerState(pageCount = { images.size })
    val scope = rememberCoroutineScope()
    Box {
        HorizontalPager(state = pagerState, modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)) { page ->
            KosImage(images[page], modifier = Modifier.fillMaxSize(), contentDescription = "Foto ${page + 1} ${kos.name}")
        }
        Surface(
            color = KosText.copy(alpha = 0.75f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
        ) {
            Text(
                "${pagerState.currentPage + 1} / ${images.size}",
                color = KosWhite,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
    if (images.size > 1) {
        LazyRow(
            modifier = Modifier.padding(top = 10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(images) { index, url ->
                val selected = pagerState.currentPage == index
                KosImage(
                    url = url,
                    modifier = Modifier
                        .size(width = 96.dp, height = 64.dp)
                        .clip(MaterialTheme.shapes.small)
                        .then(if (selected) Modifier.border(2.dp, KosGreen, MaterialTheme.shapes.small) else Modifier)
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } }
                )
            }
        }
    }
}

@Composable
private fun FacilityGrid(facilities: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        facilities.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { f ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(facilityIcon(f), contentDescription = null, tint = KosGreen)
                            Spacer(Modifier.height(6.dp))
                            Text(f, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun OwnerCard(kos: Kos) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = KosWhite,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.medium)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(kos.ownerName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = KosGreen)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pemilik kos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(kos.ownerName, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (kos.ownerVerified) Icons.Filled.Verified else Icons.Filled.GppMaybe,
                        contentDescription = null,
                        tint = if (kos.ownerVerified) KosGreen else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (kos.ownerVerified) "Identitas telah diverifikasi admin" else "Identitas belum diverifikasi",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (kos.ownerVerified) KosGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (kos.verificationStatus == VerificationStatus.VERIFIED) {
                    Text(
                        "Informasi & lokasi kos sudah diperiksa admin KosKita.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ReviewItem(review: Review) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(review.authorName.take(1), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                Text(
                    "Penghuni • " + Formatters.timestamp(review.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RatingStars(review.rating.toDouble(), size = 14.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(review.comment, style = MaterialTheme.typography.bodyMedium)
    }
}
