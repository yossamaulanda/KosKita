package com.koskita.app.ui.screens.owner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.Facilities
import com.koskita.app.data.model.KosType
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosImage
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.LoadingBox
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.SecondaryButton
import com.koskita.app.ui.components.facilityIcon
import com.koskita.app.ui.theme.KosWhite
import com.koskita.app.utils.KosRules
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.KosFormViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KosFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: KosFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(KosRules.MAX_IMAGES)
    ) { uris -> viewModel.addImages(uris.map { it.toString() }) }

    LaunchedEffect(viewModel.saved) { if (viewModel.saved) onSaved() }

    Scaffold(topBar = { KosTopBar(if (viewModel.isEdit) "Edit Kos" else "Tambah Kos", onBack = onBack) }) { padding ->
        if (viewModel.isLoading) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfoBanner(icon = Icons.Filled.Info, text = viewModel.currentVerificationNote)

            Text("Informasi kos", style = MaterialTheme.typography.titleMedium)
            KosTextField(
                viewModel.name, { viewModel.name = it; viewModel.clearError("name") },
                label = "Nama kos", leadingIcon = Icons.Outlined.Home, error = viewModel.errors["name"]
            )
            KosTextField(
                viewModel.description, { viewModel.description = it; viewModel.clearError("description") },
                label = "Deskripsi", singleLine = false, minLines = 4, error = viewModel.errors["description"]
            )
            Text("Tipe kos", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KosType.entries.forEach { t ->
                    FilterChip(selected = viewModel.type == t, onClick = { viewModel.type = t }, label = { Text(t.label) })
                }
            }

            Text("Lokasi", style = MaterialTheme.typography.titleMedium)
            KosTextField(
                viewModel.address, { viewModel.address = it; viewModel.clearError("address") },
                label = "Alamat lengkap", leadingIcon = Icons.Outlined.LocationOn,
                singleLine = false, minLines = 2, error = viewModel.errors["address"]
            )
            KosTextField(
                viewModel.area, { viewModel.area = it; viewModel.clearError("area") },
                label = "Area / kelurahan (mis. Sardonoharjo)", error = viewModel.errors["area"]
            )
            KosTextField(
                viewModel.campusDistance, { viewModel.campusDistance = it },
                label = "Jarak ke kampus (opsional)", leadingIcon = Icons.Outlined.School,
                placeholder = "300 m ke Kampus Terpadu UII"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KosTextField(
                    viewModel.latitude, { viewModel.latitude = it; viewModel.clearError("latitude") },
                    label = "Latitude", keyboardType = KeyboardType.Decimal,
                    error = viewModel.errors["latitude"], modifier = Modifier.weight(1f)
                )
                KosTextField(
                    viewModel.longitude, { viewModel.longitude = it; viewModel.clearError("longitude") },
                    label = "Longitude", keyboardType = KeyboardType.Decimal,
                    error = viewModel.errors["longitude"], modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Koordinat dapat disalin dari Google Maps (tekan lama pada lokasi kos). Admin memakai data ini untuk memeriksa lokasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Harga & kamar", style = MaterialTheme.typography.titleMedium)
            KosTextField(
                viewModel.price, { viewModel.price = it.filter(Char::isDigit); viewModel.clearError("price") },
                label = "Harga per bulan (Rp)", leadingIcon = Icons.Outlined.Payments,
                keyboardType = KeyboardType.Number, error = viewModel.errors["price"]
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KosTextField(
                    viewModel.totalRooms, { viewModel.totalRooms = it.filter(Char::isDigit); viewModel.clearError("rooms") },
                    label = "Jumlah kamar", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f)
                )
                KosTextField(
                    viewModel.availableRooms, { viewModel.availableRooms = it.filter(Char::isDigit); viewModel.clearError("rooms") },
                    label = "Kamar tersedia", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f)
                )
            }
            viewModel.errors["rooms"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Text("Fasilitas", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Facilities.all.forEach { f ->
                    FilterChip(
                        selected = f in viewModel.facilities,
                        onClick = { viewModel.toggleFacility(f) },
                        label = { Text(f) },
                        leadingIcon = { Icon(facilityIcon(f), contentDescription = null) }
                    )
                }
            }
            viewModel.errors["facilities"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Text(
                "Foto kamar & fasilitas (${viewModel.existingImages.size + viewModel.newImages.size}/${KosRules.MAX_IMAGES})",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "Gunakan foto asli terbaru. Foto curian atau tidak sesuai dapat dilaporkan pengguna dan menyebabkan iklan dinonaktifkan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                viewModel.existingImages.forEach { url ->
                    PhotoThumb(url) { viewModel.removeExistingImage(url) }
                }
                viewModel.newImages.forEach { uri ->
                    PhotoThumb(uri) { viewModel.removeNewImage(uri) }
                }
            }
            if (viewModel.existingImages.size + viewModel.newImages.size < KosRules.MAX_IMAGES) {
                SecondaryButton(
                    text = "Tambah foto",
                    icon = Icons.Filled.AddPhotoAlternate,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
            }
            viewModel.errors["images"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            viewModel.errorMessage?.let {
                InfoBanner(
                    icon = Icons.Filled.ErrorOutline, text = it,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = if (viewModel.isEdit) "Simpan Perubahan" else "Simpan & Ajukan Verifikasi",
                onClick = viewModel::save,
                loading = viewModel.isSaving
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PhotoThumb(url: String, onRemove: () -> Unit) {
    Box {
        KosImage(
            url,
            modifier = Modifier
                .size(96.dp)
                .clip(MaterialTheme.shapes.small)
        )
        Surface(
            shape = CircleShape,
            color = KosWhite,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(28.dp)
        ) {
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = "Hapus foto", modifier = Modifier.size(16.dp))
            }
        }
    }
}
