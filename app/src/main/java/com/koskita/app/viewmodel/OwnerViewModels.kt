package com.koskita.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.KosType
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.User
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.KosRepository
import com.koskita.app.data.repository.OwnerRepository
import com.koskita.app.data.repository.SurveyRepository
import com.koskita.app.utils.KosRules
import com.koskita.app.utils.Validators
import com.koskita.app.utils.userMessage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ------------------------------------------------------------------
// Dashboard & permintaan survei pemilik
// ------------------------------------------------------------------
data class OwnerUiState(
    val loading: Boolean = true,
    val user: User? = null,
    val profile: OwnerProfile? = null,
    val kosList: List<Kos> = emptyList(),
    val surveys: List<SurveyRequest> = emptyList()
) {
    val pendingSurveys get() = surveys.count { it.status == SurveyStatus.PENDING }
    val availableRooms get() = kosList.filter { it.isActive }.sumOf { it.availableRooms }
    val verifiedKos get() = kosList.count { it.showVerifiedBadge }
}

class OwnerDashboardViewModel(
    private val auth: AuthRepository,
    ownerRepository: OwnerRepository,
    private val kosRepository: KosRepository,
    private val surveyRepository: SurveyRepository,
    /** Tombol isi data contoh hanya ditampilkan saat terhubung Firebase. */
    val canSeedSample: Boolean = false
) : ViewModel() {

    val uiState: StateFlow<OwnerUiState> = combine(
        auth.currentUser,
        auth.currentUser.forUser<OwnerProfile?>(null) { ownerRepository.observeOwner(it.id) },
        auth.currentUser.forUser(emptyList()) { kosRepository.observeKosByOwner(it.id) },
        auth.currentUser.forUser(emptyList()) { surveyRepository.observeForOwner(it.id) }
    ) { user, profile, kos, surveys ->
        OwnerUiState(false, user, profile, kos, surveys)
    }.stateInVm(viewModelScope, OwnerUiState())

    var actionMessage by mutableStateOf<String?>(null)
        private set
    var isUpdating by mutableStateOf(false)
        private set

    fun updateSurvey(id: String, status: SurveyStatus, note: String, becameTenant: Boolean = false) {
        viewModelScope.launch {
            isUpdating = true
            surveyRepository.updateStatus(id, status, note, becameTenant)
                .onSuccess { actionMessage = "Status survei diperbarui menjadi ${status.label}." }
                .onFailure { actionMessage = it.userMessage() }
            isUpdating = false
        }
    }

    fun consumeMessage() { actionMessage = null }

    /**
     * Mengisi Firestore dengan 4 kos contoh di sekitar UII atas nama pemilik yang sedang login.
     * Kos tersimpan dengan status Menunggu Verifikasi dan tetap harus diperiksa admin.
     */
    fun seedSampleKos() {
        viewModelScope.launch {
            isUpdating = true
            val samples = com.koskita.app.data.local.DummyData.sampleKos()
                .filter { it.kosId != "kos_murah" }
                .take(4)
            var ok = 0
            var lastError: String? = null
            for (k in samples) {
                kosRepository.saveKos(
                    k.copy(kosId = "", ownerId = "", ownerName = "", rating = 0.0, reviewCount = 0),
                    emptyList()
                ).onSuccess { ok++ }.onFailure { lastError = it.userMessage() }
            }
            actionMessage = if (ok > 0) "$ok kos contoh tersimpan di Firebase. Tunggu verifikasi admin."
            else "Gagal menyimpan kos contoh: ${lastError ?: "periksa koneksi"}"
            isUpdating = false
        }
    }
}

// ------------------------------------------------------------------
// Tambah / edit kos
// ------------------------------------------------------------------
class KosFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val kosRepository: KosRepository
) : ViewModel() {
    private val editingId: String? = savedStateHandle.get<String>("kosId")?.takeIf { it.isNotBlank() }
    val isEdit: Boolean = editingId != null

    private var original: Kos? = null

    var isLoading by mutableStateOf(isEdit)
        private set
    var name by mutableStateOf("")
    var address by mutableStateOf("")
    var area by mutableStateOf("")
    var campusDistance by mutableStateOf("")
    var description by mutableStateOf("")
    var price by mutableStateOf("")
    var totalRooms by mutableStateOf("")
    var availableRooms by mutableStateOf("")
    var latitude by mutableStateOf("")
    var longitude by mutableStateOf("")
    var type by mutableStateOf(KosType.CAMPUR)
    val facilities = mutableStateListOf<String>()
    val existingImages = mutableStateListOf<String>()
    val newImages = mutableStateListOf<String>()

    var errors by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var isSaving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var saved by mutableStateOf(false)
        private set

    val currentVerificationNote: String
        get() = if (original?.verificationStatus == com.koskita.app.data.model.VerificationStatus.VERIFIED)
            "Mengubah nama, alamat, lokasi, atau foto akan membuat kos diperiksa ulang oleh admin."
        else "Kos baru/diubah akan diperiksa admin sebelum mendapat lencana Terverifikasi."

    init {
        if (editingId != null) {
            viewModelScope.launch {
                val kos = kosRepository.observeKos(editingId).first()
                if (kos != null) {
                    original = kos
                    name = kos.name; address = kos.address; area = kos.area
                    campusDistance = kos.campusDistance; description = kos.description
                    price = kos.price.toString(); totalRooms = kos.totalRooms.toString()
                    availableRooms = kos.availableRooms.toString()
                    latitude = if (kos.latitude != 0.0) kos.latitude.toString() else ""
                    longitude = if (kos.longitude != 0.0) kos.longitude.toString() else ""
                    type = kos.type
                    facilities.clear(); facilities.addAll(kos.facilities)
                    existingImages.clear(); existingImages.addAll(kos.images)
                } else {
                    errorMessage = "Kos tidak ditemukan."
                }
                isLoading = false
            }
        }
    }

    fun clearError(key: String) {
        errors = errors - key
        errorMessage = null
    }

    fun toggleFacility(f: String) {
        if (f in facilities) facilities.remove(f) else facilities.add(f)
        clearError("facilities")
    }

    fun addImages(uris: List<String>) {
        val room = KosRules.MAX_IMAGES - existingImages.size - newImages.size
        newImages.addAll(uris.take(room.coerceAtLeast(0)))
        clearError("images")
    }

    fun removeExistingImage(url: String) { existingImages.remove(url) }
    fun removeNewImage(uri: String) { newImages.remove(uri) }

    fun save() {
        val e = mutableMapOf<String, String>()
        Validators.required(name, "Nama kos", min = 3, max = 60)?.let { e["name"] = it }
        Validators.required(address, "Alamat lengkap", min = 10, max = 200)?.let { e["address"] = it }
        Validators.required(area, "Area / kelurahan", min = 3, max = 40)?.let { e["area"] = it }
        Validators.required(description, "Deskripsi", min = 20, max = 1000)?.let { e["description"] = it }
        Validators.price(price)?.let { e["price"] = it }
        Validators.rooms(totalRooms, availableRooms)?.let { e["rooms"] = it }
        Validators.latitude(latitude)?.let { e["latitude"] = it }
        Validators.longitude(longitude)?.let { e["longitude"] = it }
        if (facilities.isEmpty()) e["facilities"] = "Pilih minimal satu fasilitas"
        if (existingImages.isEmpty() && newImages.isEmpty()) e["images"] = "Unggah minimal satu foto kos"
        errors = e
        if (e.isNotEmpty()) {
            errorMessage = "Periksa kembali isian yang ditandai."
            return
        }
        val base = original ?: Kos()
        val kos = base.copy(
            kosId = editingId.orEmpty(),
            name = name.trim(), address = address.trim(), area = area.trim(),
            campusDistance = campusDistance.trim(), description = description.trim(),
            price = price.filter { it.isDigit() }.toLong(),
            totalRooms = totalRooms.toInt(), availableRooms = availableRooms.toInt(),
            latitude = latitude.toDoubleOrNull() ?: 0.0, longitude = longitude.toDoubleOrNull() ?: 0.0,
            type = type, facilities = facilities.toList(), images = existingImages.toList()
        )
        viewModelScope.launch {
            isSaving = true
            errorMessage = null
            kosRepository.saveKos(kos, newImages.toList())
                .onSuccess { saved = true }
                .onFailure { errorMessage = it.userMessage() }
            isSaving = false
        }
    }
}

// ------------------------------------------------------------------
// Verifikasi identitas pemilik
// ------------------------------------------------------------------
class OwnerVerificationViewModel(
    auth: AuthRepository,
    private val ownerRepository: OwnerRepository
) : ViewModel() {
    val profile: StateFlow<OwnerProfile?> =
        auth.currentUser.forUser<OwnerProfile?>(null) { ownerRepository.observeOwner(it.id) }
            .stateInVm(viewModelScope, null)

    var fullName by mutableStateOf(auth.currentUser.value?.name.orEmpty())
    var phone by mutableStateOf(auth.currentUser.value?.phone.orEmpty())
    var address by mutableStateOf("")
    var idNumber by mutableStateOf("")
    var idDocumentUri by mutableStateOf<String?>(null)
    var agreed by mutableStateOf(false)

    var errors by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var isSubmitting by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var success by mutableStateOf(false)
        private set

    fun clearError(key: String) {
        errors = errors - key
        errorMessage = null
    }

    fun submit() {
        val e = mutableMapOf<String, String>()
        Validators.name(fullName)?.let { e["name"] = it }
        Validators.phone(phone)?.let { e["phone"] = it }
        Validators.required(address, "Alamat", min = 10, max = 200)?.let { e["address"] = it }
        Validators.idNumber(idNumber)?.let { e["id"] = it }
        if (idDocumentUri == null) e["doc"] = "Unggah foto KTP"
        if (!agreed) e["agree"] = "Centang pernyataan kebenaran data"
        errors = e
        if (e.isNotEmpty()) return
        viewModelScope.launch {
            isSubmitting = true
            ownerRepository.submitVerification(fullName, phone, address, idNumber, idDocumentUri!!)
                .onSuccess { success = true }
                .onFailure { errorMessage = it.userMessage() }
            isSubmitting = false
        }
    }
}
