package com.koskita.app.ui.screens.owner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.ui.components.InfoBanner
import com.koskita.app.ui.components.KosImage
import com.koskita.app.ui.components.KosTextField
import com.koskita.app.ui.components.KosTopBar
import com.koskita.app.ui.components.PrimaryButton
import com.koskita.app.ui.components.SecondaryButton
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosOrangeLight
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosRedLight
import com.koskita.app.ui.theme.KosText
import com.koskita.app.viewmodel.AppViewModelProvider
import com.koskita.app.viewmodel.OwnerVerificationViewModel

@Composable
fun OwnerVerificationScreen(
    onBack: () -> Unit,
    viewModel: OwnerVerificationViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.idDocumentUri = uri.toString()
            viewModel.clearError("doc")
        }
    }
    val status = profile?.verificationStatus
    val submitted = profile?.submitted == true

    Scaffold(topBar = { KosTopBar("Verifikasi Identitas", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                submitted && status == VerificationStatus.VERIFIED -> {
                    InfoBanner(
                        icon = Icons.Filled.VerifiedUser, title = "Identitas terverifikasi",
                        text = "Data Anda telah diperiksa admin. Tidak ada tindakan lain yang diperlukan."
                    )
                    return@Column
                }
                submitted && status == VerificationStatus.PENDING -> InfoBanner(
                    icon = Icons.Filled.HourglassTop, title = "Sedang diperiksa admin",
                    text = "Anda dapat mengirim ulang bila ada data yang salah.",
                    containerColor = KosOrangeLight, contentColor = KosText
                )
                submitted && status == VerificationStatus.REJECTED -> InfoBanner(
                    icon = Icons.Filled.GppMaybe, title = "Verifikasi ditolak",
                    text = profile?.rejectionReason.orEmpty().ifBlank { "Periksa kembali data Anda." },
                    containerColor = KosRedLight, contentColor = KosRed
                )
                else -> InfoBanner(
                    icon = Icons.Filled.VerifiedUser,
                    text = "Verifikasi identitas membuat calon penghuni lebih percaya. Admin memeriksa kecocokan nama, foto KTP, dan alamat."
                )
            }

            KosTextField(
                viewModel.fullName, { viewModel.fullName = it; viewModel.clearError("name") },
                label = "Nama lengkap sesuai KTP", leadingIcon = Icons.Outlined.Person, error = viewModel.errors["name"]
            )
            KosTextField(
                viewModel.phone, { viewModel.phone = it; viewModel.clearError("phone") },
                label = "Nomor telepon aktif", leadingIcon = Icons.Outlined.Phone,
                keyboardType = KeyboardType.Phone, error = viewModel.errors["phone"]
            )
            KosTextField(
                viewModel.address, { viewModel.address = it; viewModel.clearError("address") },
                label = "Alamat domisili", leadingIcon = Icons.Outlined.Home,
                singleLine = false, minLines = 2, error = viewModel.errors["address"]
            )
            KosTextField(
                viewModel.idNumber, { viewModel.idNumber = it.filter(Char::isDigit).take(16); viewModel.clearError("id") },
                label = "NIK (16 digit)", leadingIcon = Icons.Outlined.Badge,
                keyboardType = KeyboardType.Number, error = viewModel.errors["id"]
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = KosGreen)
                Text(
                    "  NIK lengkap tidak disimpan — hanya 4 digit terakhir. Foto KTP disimpan privat dan hanya dapat dibuka admin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text("Foto KTP", style = MaterialTheme.typography.titleSmall)
            viewModel.idDocumentUri?.let {
                KosImage(
                    it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }
            SecondaryButton(
                text = if (viewModel.idDocumentUri == null) "Pilih foto KTP" else "Ganti foto",
                icon = Icons.Filled.AddPhotoAlternate,
                modifier = Modifier.fillMaxWidth(),
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )
            viewModel.errors["doc"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = viewModel.agreed, onCheckedChange = { viewModel.agreed = it; viewModel.clearError("agree") })
                Text(
                    "Saya menyatakan data yang dikirim benar dan merupakan milik saya.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            viewModel.errors["agree"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            viewModel.errorMessage?.let {
                InfoBanner(
                    icon = Icons.Filled.ErrorOutline, text = it,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
            PrimaryButton("Kirim untuk Verifikasi", onClick = viewModel::submit, loading = viewModel.isSubmitting)
        }
    }

    if (viewModel.success) {
        AlertDialog(
            onDismissRequest = onBack,
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KosGreen) },
            title = { Text("Dokumen terkirim") },
            text = { Text("Admin KosKita akan memeriksa data Anda. Hasilnya dikirim melalui notifikasi.") },
            confirmButton = { TextButton(onClick = onBack) { Text("Kembali ke dashboard") } }
        )
    }
}
