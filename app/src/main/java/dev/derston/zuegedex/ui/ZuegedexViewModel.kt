package dev.derston.zuegedex.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.derston.zuegedex.AppContainer
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.CatalogRepository
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.settings.SettingsRepository
import dev.derston.zuegedex.data.sighting.LiveryProgress
import dev.derston.zuegedex.data.sighting.Sighting
import dev.derston.zuegedex.data.sighting.SightingRepository
import dev.derston.zuegedex.data.sighting.SightingStatus
import dev.derston.zuegedex.data.sighting.deriveProgressByLivery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.util.UUID

enum class MainTab {
    COLLECTION,
    LOGBOOK,
    PROFILE
}

enum class CollectionFilter {
    ALL,
    OPEN,
    COLLECTED,
    LONG_DISTANCE,
    REGIONAL,
    S_BAHN,
    SPECIAL
}

sealed interface AppScreen {
    data object Tabs : AppScreen
    data class SetDetail(val setId: String) : AppScreen
    data class SightingEditor(
        val editingSightingId: String? = null,
        val preselectedLiveryId: String? = null
    ) : AppScreen
    data object PickSeries : AppScreen
    data class PickLivery(val seriesId: String) : AppScreen
}

data class EditorDraft(
    val editingId: String? = null,
    val liveryId: String? = null,
    val status: SightingStatus = SightingStatus.SEEN,
    val drivenMyself: Boolean = false,
    val spottedOn: LocalDate = LocalDate.now(),
    val createdAt: Long = System.currentTimeMillis(),
    val location: String = "",
    val line: String = "",
    val unitNumber: String = "",
    val photoFileName: String? = null
)

data class ZuegedexUiState(
    val catalog: Catalog? = null,
    val sightings: List<Sighting> = emptyList(),
    val progressByLivery: Map<String, LiveryProgress> = emptyMap(),
    val showSelfDriven: Boolean = false,
    val selectedTab: MainTab = MainTab.COLLECTION,
    val backStack: List<AppScreen> = listOf(AppScreen.Tabs),
    val activeLiveryDetailId: String? = null,
    val showAboutSheet: Boolean = false,
    val editorDraft: EditorDraft = EditorDraft(),
    val isSaving: Boolean = false
) {
    val currentScreen: AppScreen
        get() = backStack.lastOrNull() ?: AppScreen.Tabs
}

private data class NavState(
    val selectedTab: MainTab = MainTab.COLLECTION,
    val backStack: List<AppScreen> = listOf(AppScreen.Tabs),
    val activeLiveryDetailId: String? = null,
    val showAboutSheet: Boolean = false,
    val editorDraft: EditorDraft = EditorDraft(),
    val isSaving: Boolean = false
)

class ZuegedexViewModel(
    private val catalogRepository: CatalogRepository,
    private val sightingRepository: SightingRepository,
    private val settingsRepository: SettingsRepository,
    val photoStorage: PhotoStorage
) : ViewModel() {

    private val catalogState = MutableStateFlow<Catalog?>(null)
    private val navState = MutableStateFlow(NavState())

    val uiState: StateFlow<ZuegedexUiState> = combine(
        catalogState,
        sightingRepository.observeAll(),
        settingsRepository.showSelfDriven,
        navState
    ) { catalog, sightings, showSelfDriven, nav ->
        ZuegedexUiState(
            catalog = catalog,
            sightings = sightings,
            progressByLivery = deriveProgressByLivery(sightings),
            showSelfDriven = showSelfDriven,
            selectedTab = nav.selectedTab,
            backStack = nav.backStack,
            activeLiveryDetailId = nav.activeLiveryDetailId,
            showAboutSheet = nav.showAboutSheet,
            editorDraft = nav.editorDraft,
            isSaving = nav.isSaving
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ZuegedexUiState(showSelfDriven = settingsRepository.showSelfDriven.value)
    )

    init {
        viewModelScope.launch {
            catalogState.value = catalogRepository.getCatalog()
        }
        viewModelScope.launch {
            val usedPhotos = sightingRepository.observeAll()
                .first()
                .mapNotNull { it.photoFileName }
                .toSet()
            photoStorage.deleteUnused(usedPhotos)
        }
    }

    fun selectTab(tab: MainTab) {
        navState.update { it.copy(selectedTab = tab) }
    }

    fun setShowSelfDriven(enabled: Boolean) {
        settingsRepository.setShowSelfDriven(enabled)
    }

    fun openLiveryDetail(liveryId: String) {
        navState.update { it.copy(activeLiveryDetailId = liveryId) }
    }

    fun closeLiveryDetail() {
        navState.update { it.copy(activeLiveryDetailId = null) }
    }

    fun openAboutSheet() {
        navState.update { it.copy(showAboutSheet = true) }
    }

    fun closeAboutSheet() {
        navState.update { it.copy(showAboutSheet = false) }
    }

    fun openSetDetail(setId: String) {
        navState.update { state ->
            state.copy(backStack = state.backStack + AppScreen.SetDetail(setId))
        }
    }

    fun openNewSighting(preselectedLiveryId: String? = null) {
        navState.update { state ->
            state.copy(
                activeLiveryDetailId = null,
                editorDraft = EditorDraft(liveryId = preselectedLiveryId),
                backStack = state.backStack + AppScreen.SightingEditor(
                    preselectedLiveryId = preselectedLiveryId
                )
            )
        }
    }

    fun openEditSighting(sighting: Sighting) {
        navState.update { state ->
            state.copy(
                activeLiveryDetailId = null,
                editorDraft = EditorDraft(
                    editingId = sighting.id,
                    liveryId = sighting.liveryId,
                    status = sighting.status,
                    drivenMyself = sighting.drivenMyself,
                    spottedOn = sighting.spottedOn,
                    createdAt = sighting.createdAt,
                    location = sighting.location.orEmpty(),
                    line = sighting.line.orEmpty(),
                    unitNumber = sighting.unitNumber.orEmpty(),
                    photoFileName = sighting.photoFileName
                ),
                backStack = state.backStack + AppScreen.SightingEditor(editingSightingId = sighting.id)
            )
        }
    }

    fun openPickSeries() {
        navState.update { state ->
            state.copy(backStack = state.backStack + AppScreen.PickSeries)
        }
    }

    fun openPickLivery(seriesId: String) {
        navState.update { state ->
            state.copy(backStack = state.backStack + AppScreen.PickLivery(seriesId))
        }
    }

    fun selectLiveryForEditor(liveryId: String) {
        navState.update { state ->
            val updatedStack = state.backStack.dropLastWhile {
                it is AppScreen.PickSeries || it is AppScreen.PickLivery
            }.ifEmpty { listOf(AppScreen.Tabs) }
            state.copy(
                editorDraft = state.editorDraft.copy(liveryId = liveryId),
                backStack = updatedStack
            )
        }
    }

    fun navigateBack() {
        navState.update { state ->
            if (state.backStack.size > 1) {
                state.copy(backStack = state.backStack.dropLast(1))
            } else {
                state
            }
        }
    }

    fun updateDraft(transform: (EditorDraft) -> EditorDraft) {
        navState.update { state ->
            state.copy(editorDraft = transform(state.editorDraft))
        }
    }

    fun importEditorPhoto(
        uri: Uri,
        tempFileToDelete: File? = null,
        onError: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val fileName = runCatching {
                photoStorage.importPhoto(uri, tempFileToDelete)
            }.getOrNull()
            if (fileName == null) {
                onError()
                return@launch
            }
            navState.update { state ->
                val newStatus = if (state.editorDraft.status == SightingStatus.SEEN) {
                    SightingStatus.PHOTOGRAPHED
                } else {
                    state.editorDraft.status
                }
                state.copy(
                    editorDraft = state.editorDraft.copy(
                        photoFileName = fileName,
                        status = newStatus
                    )
                )
            }
        }
    }

    fun clearEditorPhoto() {
        navState.update { state ->
            state.copy(editorDraft = state.editorDraft.copy(photoFileName = null))
        }
    }

    fun saveDraft(onSaved: (isUpdate: Boolean) -> Unit) {
        val current = navState.value
        if (current.isSaving) return
        val draft = current.editorDraft
        val liveryId = draft.liveryId ?: return
        val isUpdate = draft.editingId != null
        val sighting = Sighting(
            id = draft.editingId ?: UUID.randomUUID().toString(),
            liveryId = liveryId,
            status = draft.status,
            drivenMyself = draft.drivenMyself,
            spottedOn = draft.spottedOn,
            createdAt = if (isUpdate) draft.createdAt else System.currentTimeMillis(),
            location = draft.location.trim().takeIf(String::isNotEmpty),
            line = draft.line.trim().takeIf(String::isNotEmpty),
            unitNumber = draft.unitNumber.trim().takeIf(String::isNotEmpty),
            photoFileName = draft.photoFileName?.trim()?.takeIf(String::isNotEmpty)
        )
        navState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                sightingRepository.save(sighting)
                navigateBack()
                onSaved(isUpdate)
            } finally {
                navState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun deleteCurrentEditingSighting(onDeleted: (Sighting) -> Unit) {
        val editingId = navState.value.editorDraft.editingId ?: return
        viewModelScope.launch {
            val existing = sightingRepository.getById(editingId)
            sightingRepository.delete(editingId)
            navigateBack()
            if (existing != null) {
                onDeleted(existing)
            }
        }
    }

    fun restoreSighting(sighting: Sighting) {
        viewModelScope.launch {
            sightingRepository.save(sighting)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ZuegedexViewModel(
                        catalogRepository = container.catalogRepository,
                        sightingRepository = container.sightingRepository,
                        settingsRepository = container.settingsRepository,
                        photoStorage = container.photoStorage
                    ) as T
                }
            }
    }
}
