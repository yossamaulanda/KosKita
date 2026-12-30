package com.koskita.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.OwnerProfile
import com.koskita.app.data.model.Report
import com.koskita.app.data.model.ReportStatus
import com.koskita.app.data.model.User
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.data.repository.KosRepository
import com.koskita.app.data.repository.OwnerRepository
import com.koskita.app.data.repository.ReportRepository
import com.koskita.app.data.repository.UserRepository
import com.koskita.app.utils.userMessage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Basis ViewModel admin dengan pesan hasil aksi. */
abstract class AdminActionViewModel : ViewModel() {
    var actionMessage by mutableStateOf<String?>(null)
        protected set
    var isWorking by mutableStateOf(false)
        protected set

    protected fun runAction(success: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            isWorking = true
            block().onSuccess { actionMessage = success }.onFailure { actionMessage = it.userMessage() }
            isWorking = false
        }
    }

    fun consumeMessage() { actionMessage = null }
}

// ------------------------------------------------------------------
// Dashboard admin
// ------------------------------------------------------------------
data class AdminStats(
    val loading: Boolean = true,
    val totalUsers: Int = 0,
    val students: Int = 0,
    val owners: Int = 0,
    val totalKos: Int = 0,
    val kosPending: Int = 0,
    val ownersPending: Int = 0,
    val reportsPending: Int = 0,
    val kosVerified: Int = 0,
    val kosInactive: Int = 0,
    val latestReports: List<Report> = emptyList()
)

class AdminDashboardViewModel(
    userRepository: UserRepository,
    kosRepository: KosRepository,
    ownerRepository: OwnerRepository,
    reportRepository: ReportRepository
) : ViewModel() {
    val stats: StateFlow<AdminStats> = combine(
        userRepository.observeUsers(),
        kosRepository.observeAllKos(),
        ownerRepository.observeAllOwners(),
        reportRepository.observeAll()
    ) { users, kos, owners, reports ->
        AdminStats(
            loading = false,
            totalUsers = users.size,
            students = users.count { it.role == UserRole.STUDENT },
            owners = users.count { it.role == UserRole.OWNER },
            totalKos = kos.size,
            kosPending = kos.count { it.isActive && it.verificationStatus == VerificationStatus.PENDING },
            ownersPending = owners.count { it.submitted && it.verificationStatus == VerificationStatus.PENDING },
            reportsPending = reports.count { it.status == ReportStatus.PENDING || it.status == ReportStatus.REVIEWED },
            kosVerified = kos.count { it.showVerifiedBadge },
            kosInactive = kos.count { !it.isActive },
            latestReports = reports.filter { it.status == ReportStatus.PENDING }.take(3)
        )
    }.stateInVm(viewModelScope, AdminStats())
}

// ------------------------------------------------------------------
// Verifikasi pemilik & kos
// ------------------------------------------------------------------
data class AdminVerificationUiState(
    val loading: Boolean = true,
    val owners: List<OwnerProfile> = emptyList(),
    val kos: List<Kos> = emptyList(),
    val ownerStatusById: Map<String, VerificationStatus> = emptyMap(),
    val kosCountByOwner: Map<String, Int> = emptyMap()
)

class AdminVerificationViewModel(
    private val ownerRepository: OwnerRepository,
    private val kosRepository: KosRepository
) : AdminActionViewModel() {

    val uiState: StateFlow<AdminVerificationUiState> = combine(
        ownerRepository.observeAllOwners(),
        kosRepository.observeAllKos()
    ) { owners, kos ->
        AdminVerificationUiState(
            loading = false,
            owners = owners.filter { it.submitted }
                .sortedWith(compareBy<OwnerProfile> { it.verificationStatus != VerificationStatus.PENDING }.thenByDescending { it.updatedAt }),
            kos = kos.filter { it.isActive }
                .sortedWith(compareBy<Kos> { it.verificationStatus != VerificationStatus.PENDING }.thenByDescending { it.updatedAt }),
            ownerStatusById = owners.associate { it.ownerId to it.verificationStatus },
            kosCountByOwner = kos.groupingBy { it.ownerId }.eachCount()
        )
    }.stateInVm(viewModelScope, AdminVerificationUiState())

    var documentUrl by mutableStateOf<String?>(null)
        private set

    fun verifyOwner(ownerId: String) = runAction("Pemilik berhasil diverifikasi.") {
        ownerRepository.setOwnerVerification(ownerId, VerificationStatus.VERIFIED, "")
    }

    fun rejectOwner(ownerId: String, reason: String) = runAction("Verifikasi pemilik ditolak.") {
        ownerRepository.setOwnerVerification(ownerId, VerificationStatus.REJECTED, reason)
    }

    fun verifyKos(kosId: String) = runAction("Kos diberi status Terverifikasi.") {
        kosRepository.setVerification(kosId, VerificationStatus.VERIFIED, "")
    }

    fun rejectKos(kosId: String, reason: String) = runAction("Verifikasi kos ditolak.") {
        kosRepository.setVerification(kosId, VerificationStatus.REJECTED, reason)
    }

    fun openDocument(ownerId: String) {
        viewModelScope.launch {
            ownerRepository.getIdDocumentUrl(ownerId)
                .onSuccess { documentUrl = it }
                .onFailure { actionMessage = it.userMessage() }
        }
    }

    fun closeDocument() { documentUrl = null }
}

// ------------------------------------------------------------------
// Laporan pengguna
// ------------------------------------------------------------------
data class AdminReportsUiState(
    val loading: Boolean = true,
    val reports: List<Report> = emptyList(),
    val kosById: Map<String, Kos> = emptyMap()
)

class AdminReportsViewModel(
    private val reportRepository: ReportRepository,
    private val kosRepository: KosRepository
) : AdminActionViewModel() {

    val uiState: StateFlow<AdminReportsUiState> = combine(
        reportRepository.observeAll(),
        kosRepository.observeAllKos()
    ) { reports, kos ->
        AdminReportsUiState(false, reports, kos.associateBy { it.kosId })
    }.stateInVm(viewModelScope, AdminReportsUiState())

    fun markReviewed(reportId: String) = runAction("Laporan ditandai sedang ditinjau.") {
        reportRepository.updateStatus(reportId, ReportStatus.REVIEWED, "Laporan sedang ditinjau admin.")
    }

    fun reject(reportId: String, note: String) = runAction("Laporan ditolak.") {
        reportRepository.updateStatus(reportId, ReportStatus.REJECTED, note)
    }

    /** Menindaklanjuti laporan: menonaktifkan iklan palsu lalu menyelesaikan laporan. */
    fun deactivateAndResolve(report: Report, reason: String) = runAction("Iklan dinonaktifkan dan laporan diselesaikan.") {
        kosRepository.setActive(report.kosId, false, reason).mapCatching {
            reportRepository.updateStatus(report.id, ReportStatus.RESOLVED, "Iklan dinonaktifkan: $reason").getOrThrow()
        }
    }

    fun resolve(reportId: String, note: String) = runAction("Laporan diselesaikan.") {
        reportRepository.updateStatus(reportId, ReportStatus.RESOLVED, note)
    }
}

// ------------------------------------------------------------------
// Kelola pengguna & kos
// ------------------------------------------------------------------
data class AdminManageUiState(
    val loading: Boolean = true,
    val users: List<User> = emptyList(),
    val kos: List<Kos> = emptyList()
)

class AdminManageViewModel(
    private val userRepository: UserRepository,
    private val kosRepository: KosRepository
) : AdminActionViewModel() {

    val uiState: StateFlow<AdminManageUiState> = combine(
        userRepository.observeUsers(),
        kosRepository.observeAllKos()
    ) { users, kos -> AdminManageUiState(false, users, kos) }
        .stateInVm(viewModelScope, AdminManageUiState())

    fun setUserActive(user: User, active: Boolean) = runAction(
        if (active) "${user.name} diaktifkan." else "${user.name} dinonaktifkan."
    ) { userRepository.setUserActive(user.id, active) }

    fun setKosActive(kos: Kos, active: Boolean, reason: String) = runAction(
        if (active) "${kos.name} diaktifkan kembali." else "${kos.name} dinonaktifkan."
    ) { kosRepository.setActive(kos.kosId, active, reason) }
}
