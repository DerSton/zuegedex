package dev.derston.zuegedex.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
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
import dev.derston.zuegedex.ui.profile.AboutSheet
import dev.derston.zuegedex.ui.profile.ProfileScreen
import dev.derston.zuegedex.ui.profile.SetDetailScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    BackHandler(enabled = state.backStack.size > 1) {
        viewModel.navigateBack()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = if (state.currentScreen is AppScreen.Tabs) {
                    Modifier.padding(bottom = 88.dp)
                } else {
                    Modifier
                }
            )
        }
    ) { _ ->
        when (val screen = state.currentScreen) {
            AppScreen.Tabs -> {
                val bottomOverlayPadding = PaddingValues(bottom = 96.dp)
                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.selectedTab) {
                        MainTab.COLLECTION -> CollectionScreen(
                            catalog = state.catalog,
                            progressByLivery = state.progressByLivery,
                            showSelfDriven = state.showSelfDriven,
                            photoStorage = viewModel.photoStorage,
                            onLiveryClick = viewModel::openLiveryDetail,
                            bottomOverlayPadding = bottomOverlayPadding
                        )
                        MainTab.LOGBOOK -> LogbookScreen(
                            catalog = state.catalog,
                            sightings = state.sightings,
                            showSelfDriven = state.showSelfDriven,
                            photoStorage = viewModel.photoStorage,
                            onSightingClick = viewModel::openEditSighting,
                            bottomOverlayPadding = bottomOverlayPadding
                        )
                        MainTab.PROFILE -> ProfileScreen(
                            catalog = state.catalog,
                            progressByLivery = state.progressByLivery,
                            showSelfDriven = state.showSelfDriven,
                            onShowSelfDrivenChange = viewModel::setShowSelfDriven,
                            onSetClick = viewModel::openSetDetail,
                            onAboutClick = viewModel::openAboutSheet,
                            bottomOverlayPadding = bottomOverlayPadding
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalFloatingToolbar(
                            expanded = true,
                            colors = FloatingToolbarDefaults.standardFloatingToolbarColors()
                        ) {
                            IconToggleButton(
                                checked = state.selectedTab == MainTab.COLLECTION,
                                onCheckedChange = { viewModel.selectTab(MainTab.COLLECTION) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CollectionsBookmark,
                                    contentDescription = stringResource(R.string.tab_collection)
                                )
                            }
                            IconToggleButton(
                                checked = state.selectedTab == MainTab.LOGBOOK,
                                onCheckedChange = { viewModel.selectTab(MainTab.LOGBOOK) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = stringResource(R.string.tab_logbook)
                                )
                            }
                            IconToggleButton(
                                checked = state.selectedTab == MainTab.PROFILE,
                                onCheckedChange = { viewModel.selectTab(MainTab.PROFILE) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = stringResource(R.string.tab_profile)
                                )
                            }
                        }

                        FloatingActionButton(onClick = { viewModel.openNewSighting() }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.action_add_sighting)
                            )
                        }
                    }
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
                        showSelfDriven = state.showSelfDriven,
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
                    onClose = viewModel::navigateBack,
                    onPickTrain = viewModel::openPickSeries,
                    onImportPhoto = { uri ->
                        viewModel.importEditorPhoto(uri) {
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
        }
    }

    val activeLivery = state.activeLiveryDetailId?.let { state.catalog?.liveryById?.get(it) }
    val activeSeries = activeLivery?.let { state.catalog?.seriesById?.get(it.seriesId) }
    if (activeSeries != null && activeLivery != null) {
        LiveryDetailSheet(
            series = activeSeries,
            livery = activeLivery,
            progress = state.progressByLivery[activeLivery.id] ?: emptyProgress(activeLivery.id),
            sightings = remember(state.sightings, activeLivery.id) {
                state.sightings.filter { it.liveryId == activeLivery.id }
            },
            showSelfDriven = state.showSelfDriven,
            photoStorage = viewModel.photoStorage,
            onDismiss = viewModel::closeLiveryDetail,
            onAddSighting = { viewModel.openNewSighting(preselectedLiveryId = activeLivery.id) },
            onEditSighting = viewModel::openEditSighting
        )
    }

    if (state.showAboutSheet) {
        AboutSheet(
            seriesCount = state.catalog?.series?.size ?: 0,
            liveryCount = state.catalog?.liveryById?.size ?: 0,
            onDismiss = viewModel::closeAboutSheet
        )
    }
}
