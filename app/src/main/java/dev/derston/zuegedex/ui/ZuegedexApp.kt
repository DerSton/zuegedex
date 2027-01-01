package dev.derston.zuegedex.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.derston.zuegedex.AppContainer
import dev.derston.zuegedex.R
import dev.derston.zuegedex.ui.collection.CollectionScreen
import dev.derston.zuegedex.ui.components.emptyProgress
import dev.derston.zuegedex.ui.detail.LiveryDetailSheet
import dev.derston.zuegedex.ui.editor.PickLiveryScreen
import dev.derston.zuegedex.ui.editor.PickSeriesScreen
import dev.derston.zuegedex.ui.editor.SightingEditorScreen
import dev.derston.zuegedex.ui.logbook.LogbookScreen
import dev.derston.zuegedex.ui.profile.LicensesScreen
import dev.derston.zuegedex.ui.profile.ProfileScreen
import dev.derston.zuegedex.ui.profile.SetDetailScreen
import dev.derston.zuegedex.ui.profile.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun ZuegedexApp(container: AppContainer) {
    val viewModel: ZuegedexViewModel = viewModel(factory = ZuegedexViewModel.factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val savedText = stringResource(R.string.snackbar_sighting_saved)
    val updatedText = stringResource(R.string.snackbar_sighting_updated)
    val deletedText = stringResource(R.string.snackbar_sighting_deleted)
    val undoText = stringResource(R.string.action_undo)
    val photoImportFailedText = stringResource(R.string.snackbar_photo_import_failed)

    val showChrome = state.currentScreen is AppScreen.Tabs

    BackHandler(enabled = state.backStack.size > 1) {
        viewModel.navigateBack()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            if (showChrome) {
                ShortNavigationBar {
                    ShortNavigationBarItem(
                        selected = state.selectedTab == MainTab.COLLECTION,
                        onClick = { viewModel.selectTab(MainTab.COLLECTION) },
                        icon = {
                            Icon(
                                imageVector = if (state.selectedTab == MainTab.COLLECTION) {
                                    Icons.Filled.Train
                                } else {
                                    Icons.Outlined.Train
                                },
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.tab_collection)) }
                    )
                    ShortNavigationBarItem(
                        selected = state.selectedTab == MainTab.LOGBOOK,
                        onClick = { viewModel.selectTab(MainTab.LOGBOOK) },
                        icon = {
                            Icon(
                                imageVector = if (state.selectedTab == MainTab.LOGBOOK) {
                                    Icons.AutoMirrored.Filled.MenuBook
                                } else {
                                    Icons.AutoMirrored.Outlined.MenuBook
                                },
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.tab_logbook)) }
                    )
                    ShortNavigationBarItem(
                        selected = state.selectedTab == MainTab.PROFILE,
                        onClick = { viewModel.selectTab(MainTab.PROFILE) },
                        icon = {
                            Icon(
                                imageVector = if (state.selectedTab == MainTab.PROFILE) {
                                    Icons.Filled.Person
                                } else {
                                    Icons.Outlined.Person
                                },
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.tab_profile)) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (showChrome) {
                FloatingActionButton(onClick = { viewModel.openNewSighting() }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_add_sighting)
                    )
                }
            }
        }
    ) { scaffoldPadding ->
        val tabBottomPadding = PaddingValues(bottom = scaffoldPadding.calculateBottomPadding() + 72.dp)
        when (val screen = state.currentScreen) {
            AppScreen.Tabs -> {
                when (state.selectedTab) {
                    MainTab.COLLECTION -> CollectionScreen(
                        catalog = state.catalog,
                        progressByLivery = state.progressByLivery,
                        photoStorage = viewModel.photoStorage,
                        onLiveryClick = viewModel::openLiveryDetail,
                        bottomOverlayPadding = tabBottomPadding
                    )
                    MainTab.LOGBOOK -> LogbookScreen(
                        catalog = state.catalog,
                        sightings = state.sightings,
                        photoStorage = viewModel.photoStorage,
                        onSightingClick = viewModel::openEditSighting,
                        bottomOverlayPadding = tabBottomPadding
                    )
                    MainTab.PROFILE -> ProfileScreen(
                        catalog = state.catalog,
                        progressByLivery = state.progressByLivery,
                        showSelfDriven = state.showSelfDriven,
                        onSetClick = viewModel::openSetDetail,
                        onSettingsClick = viewModel::openSettings,
                        bottomOverlayPadding = tabBottomPadding
                    )
                }
            }

            is AppScreen.SetDetail -> {
                val catalog = state.catalog
                val set = catalog?.sets?.firstOrNull { it.id == screen.setId }
                if (catalog != null && set != null) {
                    SetDetailScreen(
                        catalog = catalog,
                        set = set,
                        progressByLivery = state.progressByLivery,
                        photoStorage = viewModel.photoStorage,
                        onBack = viewModel::navigateBack,
                        onLiveryClick = viewModel::openLiveryDetail
                    )
                }
            }

            is AppScreen.SightingEditor -> {
                SightingEditorScreen(
                    catalog = state.catalog,
                    draft = state.editorDraft,
                    isSaving = state.isSaving,
                    showSelfDriven = state.showSelfDriven,
                    photoStorage = viewModel.photoStorage,
                    stationRepository = viewModel.stationRepository,
                    onClose = viewModel::navigateBack,
                    onPickTrain = viewModel::openPickSeries,
                    onImportPhoto = { uri, tempFile ->
                        viewModel.importEditorPhoto(uri, tempFile) {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(photoImportFailedText)
                            }
                        }
                    },
                    onClearPhoto = viewModel::clearEditorPhoto,
                    onDraftChange = viewModel::updateDraft,
                    onSave = {
                        viewModel.saveDraft { isUpdate ->
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(if (isUpdate) updatedText else savedText)
                            }
                        }
                    },
                    onConfirmDelete = {
                        viewModel.deleteCurrentEditingSighting { deleted ->
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val result = snackbarHostState.showSnackbar(
                                    message = deletedText,
                                    actionLabel = undoText,
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreSighting(deleted)
                                }
                            }
                        }
                    }
                )
            }

            AppScreen.PickSeries -> {
                PickSeriesScreen(
                    catalog = state.catalog,
                    onBack = viewModel::navigateBack,
                    onSelectSingleLivery = viewModel::selectLiveryForEditor,
                    onOpenSeriesLiveries = { series -> viewModel.openPickLivery(series.id) }
                )
            }

            is AppScreen.PickLivery -> {
                val series = state.catalog?.seriesById?.get(screen.seriesId)
                if (series != null) {
                    PickLiveryScreen(
                        series = series,
                        onBack = viewModel::navigateBack,
                        onSelectLivery = viewModel::selectLiveryForEditor
                    )
                }
            }

            AppScreen.Settings -> {
                SettingsScreen(
                    showSelfDriven = state.showSelfDriven,
                    onShowSelfDrivenChange = viewModel::setShowSelfDriven,
                    onLicensesClick = viewModel::openLicenses,
                    onBack = viewModel::navigateBack
                )
            }

            AppScreen.Licenses -> {
                LicensesScreen(onBack = viewModel::navigateBack)
            }
        }
    }

    val activeLivery = state.activeLiveryDetailId?.let { state.catalog?.liveryById?.get(it) }
    val activeSeries = activeLivery?.let { state.catalog?.seriesById?.get(it.seriesId) }
    if (activeLivery != null && activeSeries != null) {
        LiveryDetailSheet(
            series = activeSeries,
            livery = activeLivery,
            progress = state.progressByLivery[activeLivery.id] ?: emptyProgress(activeLivery.id),
            sightings = remember(state.sightings, activeLivery.id) {
                state.sightings.filter { it.liveryId == activeLivery.id }
            },
            photoStorage = viewModel.photoStorage,
            onDismiss = viewModel::closeLiveryDetail,
            onAddSighting = { viewModel.openNewSighting(preselectedLiveryId = activeLivery.id) },
            onEditSighting = viewModel::openEditSighting
        )
    }
}
