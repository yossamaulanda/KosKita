package com.koskita.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.KosType
import com.koskita.app.data.model.Review
import com.koskita.app.data.model.ReviewEligibility
import com.koskita.app.data.model.SurveyRequest
import com.koskita.app.data.model.UserRole
import com.koskita.app.data.repository.AuthRepository
import com.koskita.app.data.repository.FavoriteRepository
import com.koskita.app.data.repository.KosRepository
import com.koskita.app.data.repository.NotificationRepository
import com.koskita.app.data.repository.ReviewRepository
import com.koskita.app.data.repository.SurveyRepository
import com.koskita.app.utils.KosFilter
import com.koskita.app.utils.SearchFilters
import com.koskita.app.utils.SortOption
import com.koskita.app.utils.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ------------------------------------------------------------------
// Beranda
// ------------------------------------------------------------------
data class HomeUiState(
    val loading: Boolean = true,
    val userName: String = "",
    val recommended: List<Kos> = emptyList(),
    val verifiedCount: Int = 0,
    val areas: List<String> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val unreadCount: Int = 0
)

class HomeViewModel(
    private val auth: AuthRepository,
    kosRepository: KosRepository,
    private val favoriteRepository: FavoriteRepository,
    notificationRepository: NotificationRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        auth.currentUser,
        kosRepository.observeActiveKos(),
        auth.currentUser.forUser(emptySet()) { favoriteRepository.observeFavoriteIds(it.id) },
        auth.currentUser.forUser(emptyList()) { notificationRepository.observe(it.id) }
    ) { user, kos, favs, notifs ->
        HomeUiState(
            loading = false,
            userName = user?.name?.substringBefore(" ").orEmpty(),
            recommended = KosFilter.apply(kos, SearchFilters()).take(6),
            verifiedCount = kos.count { it.showVerifiedBadge },
            areas = kos.map { it.area }.distinct().sorted(),
            favoriteIds = favs,
            unreadCount = notifs.count { !it.isRead }
        )
    }.stateInVm(viewModelScope, HomeUiState())

    fun toggleFavorite(kosId: String) {
        viewModelScope.launch { favoriteRepository.toggle(kosId) }
    }
}

// ------------------------------------------------------------------
// Pencarian
// ------------------------------------------------------------------
data class SearchUiState(
    val loading: Boolean = true,
    val filters: SearchFilters = SearchFilters(),
    val results: List<Kos> = emptyList(),
    val areas: List<String> = emptyList(),
    val favoriteIds: Set<String> = emptySet()
)

class SearchViewModel(
    savedStateHandle: SavedStateHandle,
    private val auth: AuthRepository,
    kosRepository: KosRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {

    private val _filters = MutableStateFlow(
        SearchFilters(
            query = savedStateHandle.get<String>("query").orEmpty(),
            area = savedStateHandle.get<String>("area")?.takeIf { it.isNotBlank() },
            maxPrice = savedStateHandle.get<String>("maxPrice")?.toLongOrNull(),
            facilities = savedStateHandle.get<String>("facility")?.takeIf { it.isNotBlank() }?.let { setOf(it) } ?: emptySet(),
            verifiedOnly = savedStateHandle.get<String>("verified") == "true"
        )
    )
    val filters: StateFlow<SearchFilters> = _filters.asStateFlow()

    val uiState: StateFlow<SearchUiState> = combine(
        _filters,
        kosRepository.observeActiveKos(),
        auth.currentUser.forUser(emptySet()) { favoriteRepository.observeFavoriteIds(it.id) }
    ) { f, kos, favs ->
        SearchUiState(
            loading = false, filters = f, results = KosFilter.apply(kos, f),
            areas = kos.map { it.area }.distinct().sorted(), favoriteIds = favs
        )
    }.stateInVm(viewModelScope, SearchUiState())

    fun setQuery(q: String) = _filters.update { it.copy(query = q) }
    fun setSort(sort: SortOption) = _filters.update { it.copy(sort = sort) }
    fun setVerifiedOnly(v: Boolean) = _filters.update { it.copy(verifiedOnly = v) }
    fun applyFilters(f: SearchFilters) = _filters.update { f.copy(query = it.query, sort = it.sort) }
    fun resetFilters() = _filters.update { SearchFilters(query = it.query, sort = it.sort) }

    fun toggleFavorite(kosId: String) {
        viewModelScope.launch { favoriteRepository.toggle(kosId) }
    }
}

// ------------------------------------------------------------------
// Favorit
// ------------------------------------------------------------------
class FavoritesViewModel(
    auth: AuthRepository,
    kosRepository: KosRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {

    val favorites: StateFlow<List<Kos>?> = combine(
        kosRepository.observeActiveKos(),
        auth.currentUser.forUser(emptySet()) { favoriteRepository.observeFavoriteIds(it.id) }
    ) { kos, ids -> kos.filter { it.kosId in ids } }
        .stateInVm<List<Kos>?>(viewModelScope, null)

    fun remove(kosId: String) {
        viewModelScope.launch { favoriteRepository.toggle(kosId) }
    }
}

// ------------------------------------------------------------------
// Detail kos
// ------------------------------------------------------------------
data class KosDetailUiState(
    val loading: Boolean = true,
    val kos: Kos? = null,
    val reviews: List<Review> = emptyList(),
    val isFavorite: Boolean = false,
    val viewerRole: UserRole? = null,
    val isOwnerOfKos: Boolean = false
)

class KosDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val auth: AuthRepository,
    kosRepository: KosRepository,
    private val reviewRepository: ReviewRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {
    val kosId: String = checkNotNull(savedStateHandle["kosId"])

    val uiState: StateFlow<KosDetailUiState> = combine(
        kosRepository.observeKos(kosId),
        reviewRepository.observeForKos(kosId),
        auth.currentUser.forUser(emptySet()) { favoriteRepository.observeFavoriteIds(it.id) },
        auth.currentUser
    ) { kos, reviews, favs, user ->
        KosDetailUiState(
            loading = false, kos = kos, reviews = reviews, isFavorite = kosId in favs,
            viewerRole = user?.role, isOwnerOfKos = kos != null && user?.id == kos.ownerId
        )
    }.stateInVm(viewModelScope, KosDetailUiState())

    fun toggleFavorite() {
        viewModelScope.launch { favoriteRepository.toggle(kosId) }
    }
}

// ------------------------------------------------------------------
// Aktivitas survei (mahasiswa)
// ------------------------------------------------------------------
class StudentSurveysViewModel(
    auth: AuthRepository,
    surveyRepository: SurveyRepository
) : ViewModel() {
    val surveys: StateFlow<List<SurveyRequest>?> =
        auth.currentUser.forUser(emptyList()) { surveyRepository.observeForStudent(it.id) }
            .stateInVm<List<SurveyRequest>?>(viewModelScope, null)
}

// ------------------------------------------------------------------
// Ulasan
// ------------------------------------------------------------------
class ReviewViewModel(
    savedStateHandle: SavedStateHandle,
    kosRepository: KosRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {
    val kosId: String = checkNotNull(savedStateHandle["kosId"])

    val kos: StateFlow<Kos?> = kosRepository.observeKos(kosId).stateInVm(viewModelScope, null)
    val reviews: StateFlow<List<Review>?> =
        reviewRepository.observeForKos(kosId).stateInVm<List<Review>?>(viewModelScope, null)

    var eligibility by mutableStateOf<ReviewEligibility?>(null)
        private set
    var rating by mutableStateOf(0)
    var comment by mutableStateOf("")
    var isSubmitting by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var submitted by mutableStateOf(false)
        private set

    init {
        refreshEligibility()
    }

    fun refreshEligibility() {
        viewModelScope.launch { eligibility = reviewRepository.checkEligibility(kosId) }
    }

    fun submit() {
        viewModelScope.launch {
            isSubmitting = true
            errorMessage = null
            reviewRepository.submit(kosId, rating, comment)
                .onSuccess {
                    submitted = true
                    rating = 0
                    comment = ""
                    refreshEligibility()
                }
                .onFailure { errorMessage = it.userMessage() }
            isSubmitting = false
        }
    }

    fun consumeSubmitted() { submitted = false }
}

/** Dipakai filter pencarian untuk opsi tipe kos. */
val kosTypeOptions: List<KosType> = KosType.entries
