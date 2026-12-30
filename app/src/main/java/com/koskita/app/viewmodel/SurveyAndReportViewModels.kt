package com.koskita.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportCategory
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.KosRepository
import com.koskita.app.data.repository.ReportRepository
import com.koskita.app.data.repository.SurveyRepository
import com.koskita.app.utils.SurveyRules
import com.koskita.app.utils.Validators
import com.koskita.app.utils.userMessage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

// ------------------------------------------------------------------
// Jadwalkan survei
// ------------------------------------------------------------------
class SurveyFormViewModel(
    savedStateHandle: SavedStateHandle,
    auth: AuthRepository,
    kosRepository: KosRepository,
    private val surveyRepository: SurveyRepository
) : ViewModel() {
    val kosId: String = checkNotNull(savedStateHandle["kosId"])
    val kos: StateFlow<Kos?> = kosRepository.observeKos(kosId).stateInVm(viewModelScope, null)

    /** Tanggal yang dapat dipilih: besok s.d. 14 hari ke depan. */
    val availableDates: List<LocalDate> = (1L..14L).map { LocalDate.now().plusDays(it) }
    val timeSlots: List<String> = SurveyRules.TIME_SLOTS

    var visitorName by mutableStateOf(auth.currentUser.value?.name.orEmpty())
    var phone by mutableStateOf(auth.currentUser.value?.phone.orEmpty())
    var selectedDate by mutableStateOf<LocalDate?>(null)
    var selectedTime by mutableStateOf<String?>(null)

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
        Validators.name(visitorName)?.let { e["name"] = it }
        Validators.phone(phone)?.let { e["phone"] = it }
        SurveyRules.validateDate(selectedDate?.toString().orEmpty())?.let { e["date"] = it }
        SurveyRules.validateTime(selectedTime.orEmpty())?.let { e["time"] = it }
        errors = e
        if (e.isNotEmpty()) return
        viewModelScope.launch {
            isSubmitting = true
            surveyRepository.create(kosId, visitorName, phone, selectedDate.toString(), selectedTime.orEmpty())
                .onSuccess { success = true }
                .onFailure { errorMessage = it.userMessage() }
            isSubmitting = false
        }
    }
}

// ------------------------------------------------------------------
// Laporan iklan mencurigakan
// ------------------------------------------------------------------
class ReportViewModel(
    savedStateHandle: SavedStateHandle,
    auth: AuthRepository,
    kosRepository: KosRepository,
    private val reportRepository: ReportRepository
) : ViewModel() {

    val kosOptions: StateFlow<List<Kos>> = kosRepository.observeActiveKos().stateInVm(viewModelScope, emptyList())
    val history: StateFlow<List<Report>?> =
        auth.currentUser.forUser(emptyList()) { reportRepository.observeByReporter(it.id) }
            .stateInVm<List<Report>?>(viewModelScope, null)

    var selectedKosId by mutableStateOf(savedStateHandle.get<String>("kosId")?.takeIf { it.isNotBlank() })
    var category by mutableStateOf<ReportCategory?>(null)
    var description by mutableStateOf("")
    var evidenceUri by mutableStateOf<String?>(null)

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
        if (selectedKosId == null) e["kos"] = "Pilih kos yang ingin dilaporkan"
        if (category == null) e["category"] = "Pilih kategori laporan"
        Validators.required(description, "Deskripsi laporan", min = 20, max = 1000)?.let { e["description"] = it }
        errors = e
        if (e.isNotEmpty()) return
        viewModelScope.launch {
            isSubmitting = true
            reportRepository.create(selectedKosId!!, category!!, description, evidenceUri)
                .onSuccess { success = true }
                .onFailure { errorMessage = it.userMessage() }
            isSubmitting = false
        }
    }
}
