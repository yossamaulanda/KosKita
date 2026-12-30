package com.koskita.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import android.util.Base64
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.koskita.app.data.model.Facilities
import com.koskita.app.data.model.Kos
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosOrange
import com.koskita.app.ui.theme.KosOutline
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.Formatters

/** Gambar kos dari URL/URI dengan placeholder saat memuat atau gagal. */
@Composable
fun KosImage(url: String?, modifier: Modifier = Modifier, contentDescription: String? = null) {
    if (url.isNullOrBlank()) {
        ImagePlaceholder(modifier)
        return
    }
    // Foto yang disimpan di Firestore berupa data URL base64 → diubah ke ByteArray untuk Coil.
    val model: Any = remember(url) {
        if (url.startsWith("data:")) {
            runCatching { Base64.decode(url.substringAfter(","), Base64.DEFAULT) }.getOrNull() ?: url
        } else url
    }
    SubcomposeAsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = { ImagePlaceholder(Modifier.fillMaxSize()) },
        error = { ImagePlaceholder(Modifier.fillMaxSize()) }
    )
}

@Composable
fun ImagePlaceholder(modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(KosGreenLight), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Home, contentDescription = null, tint = KosGreen.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
    }
}

fun facilityIcon(name: String): ImageVector = when (name) {
    Facilities.WIFI -> Icons.Filled.Wifi
    Facilities.AC -> Icons.Filled.AcUnit
    Facilities.FAN -> Icons.Filled.Air
    Facilities.PRIVATE_BATH -> Icons.Filled.Bathtub
    Facilities.MOTOR_PARKING -> Icons.Filled.TwoWheeler
    Facilities.CAR_PARKING -> Icons.Filled.DirectionsCar
    Facilities.KITCHEN -> Icons.Filled.Kitchen
    Facilities.CCTV -> Icons.Filled.Videocam
    Facilities.LAUNDRY -> Icons.Filled.LocalLaundryService
    Facilities.WARDROBE -> Icons.Filled.Checkroom
    Facilities.BED -> Icons.Filled.Bed
    Facilities.DESK -> Icons.Filled.EventSeat
    else -> Icons.Filled.CheckCircle
}

/** Kartu kos besar (beranda & pencarian), mengikuti rancangan UI di laporan. */
@Composable
fun KosCard(
    kos: Kos,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = KosWhite
    ) {
        Column {
            Box {
                KosImage(
                    url = kos.images.firstOrNull(),
                    contentDescription = kos.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
                if (kos.showVerifiedBadge) {
                    VerifiedBadge(Modifier.padding(12.dp))
                }
                if (onToggleFavorite != null) {
                    Surface(
                        shape = CircleShape,
                        color = KosWhite.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isFavorite) "Hapus dari favorit" else "Simpan ke favorit",
                                tint = if (isFavorite) KosRed else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        kos.name, style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    NeutralChip(kos.type.label)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = KosGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        kos.campusDistance.ifBlank { kos.area } + " • " + kos.area,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        Formatters.rupiah(kos.price) + "/bln",
                        style = MaterialTheme.typography.titleMedium,
                        color = KosGreen, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    RatingLabel(kos)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (kos.availableRooms > 0) "Sisa ${kos.availableRooms} kamar" else "Kamar penuh",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (kos.availableRooms > 0) MaterialTheme.colorScheme.onSurfaceVariant else KosRed
                )
            }
        }
    }
}

@Composable
fun RatingLabel(kos: Kos) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = KosOrange, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(2.dp))
        Text(
            if (kos.reviewCount > 0) String.format(Formatters.indonesia, "%.1f (%d)", kos.rating, kos.reviewCount) else "Baru",
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** Kartu kos ringkas (daftar pemilik / admin). */
@Composable
fun KosListItem(
    kos: Kos,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, KosOutline, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = KosWhite
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            KosImage(
                url = kos.images.firstOrNull(),
                contentDescription = kos.name,
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(kos.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    kos.area + " • " + Formatters.rupiah(kos.price),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!kos.isActive) StatusChip("Nonaktif", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                    else VerificationStatusChip(kos.verificationStatus)
                }
            }
            trailing()
        }
    }
}

/** Ikon kecil untuk aksi "edit" di daftar. */
val EditIcon: ImageVector = Icons.Filled.Edit
