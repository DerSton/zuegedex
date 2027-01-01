package dev.derston.zuegedex.ui.editor

import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.data.photo.PendingCapture
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.sighting.SightingStatus
import dev.derston.zuegedex.data.station.Station
import dev.derston.zuegedex.data.station.StationRepository
import dev.derston.zuegedex.ui.EditorDraft
import dev.derston.zuegedex.ui.components.LocalPhotoImage
import dev.derston.zuegedex.ui.components.PhotoViewerDialog
import dev.derston.zuegedex.ui.components.labelRes
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SightingEditorScreen(
    catalog: Catalog?,
    draft: EditorDraft,
    isSaving: Boolean,
    showSelfDriven: Boolean,
    photoStorage: PhotoStorage,
    stationRepository: StationRepository,
    onClose: () -> Unit,
    onPickTrain: () -> Unit,
    onImportPhoto: (Uri, File?) -> Unit,
    onClearPhoto: () -> Unit,
    onDraftChange: ((EditorDraft) -> EditorDraft) -> Unit,
    onSave: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val isEditing = draft.editingId != null
    val selectedLivery = draft.liveryId?.let { catalog?.liveryById?.get(it) }
    val selectedSeries = selectedLivery?.let { catalog?.seriesById?.get(it.seriesId) }

    val locale = LocalLocale.current.platformLocale
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }

    val context = LocalContext.current
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPhotoViewer by remember { mutableStateOf(false) }
    var suppressSuggestions by remember { mutableStateOf(false) }
    var pendingCapture by remember { mutableStateOf<PendingCapture?>(null) }

    val suggestions by produceState<List<Station>>(
        initialValue = emptyList(),
        draft.location,
        suppressSuggestions,
        stationRepository
    ) {
        val trimmed = draft.location.trim()
        value = if (suppressSuggestions || trimmed.length < 2) {
            emptyList()
        } else {
            stationRepository.search(trimmed).takeUnless { results ->
                results.size == 1 && results[0].name.equals(trimmed, ignoreCase = true)
            }.orEmpty()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportPhoto(uri, null)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capture = pendingCapture
        pendingCapture = null
        if (capture != null) {
            if (success) {
                onImportPhoto(capture.uri, capture.file)
            } else {
                capture.file.delete()
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                },
                title = {
                    Text(
                        stringResource(
                            if (isEditing) R.string.editor_edit_title else R.string.editor_new_title
                        )
                    )
                },
                actions = {
                    Button(
                        onClick = onSave,
                        enabled = selectedLivery != null && !isSaving,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                EditorSection(title = stringResource(R.string.editor_section_train)) {
                    if (selectedLivery != null && selectedSeries != null) {
                        Card(
                            onClick = onPickTrain,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedSeries.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = selectedSeries.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = selectedLivery.name.localized(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.action_change),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else {
                        OutlinedCard(
                            onClick = onPickTrain,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.editor_pick_series),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = stringResource(R.string.editor_pick_series_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }

            item {
                EditorSection(title = stringResource(R.string.editor_section_photo)) {
                    val hasPhoto = !draft.photoFileName.isNullOrBlank()
                    val photoFile = if (hasPhoto) draft.photoFileName.let(photoStorage::resolve) else null
                    if (photoFile != null) {
                        Card(
                            onClick = { showPhotoViewer = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                LocalPhotoImage(
                                    file = photoFile,
                                    contentDescription = selectedSeries?.name?.let {
                                        stringResource(R.string.cd_train_photo, it)
                                    },
                                    maxSizePx = 1024,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 10f)
                                )
                                FilledTonalIconButton(
                                    onClick = onClearPhoto,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.editor_remove_photo)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasCamera) {
                            FilledTonalButton(
                                onClick = {
                                    val capture = runCatching { photoStorage.createCameraCapture() }.getOrNull()
                                        ?: return@FilledTonalButton
                                    pendingCapture = capture
                                    runCatching { cameraLauncher.launch(capture.uri) }.onFailure {
                                        capture.file.delete()
                                        pendingCapture = null
                                    }
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.editor_take_photo), maxLines = 1)
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.editor_pick_gallery), maxLines = 1)
                        }
                    }
                }
            }

            item {
                val availableStatuses = if (showSelfDriven || draft.status == SightingStatus.DRIVEN) {
                    SightingStatus.entries
                } else {
                    listOf(SightingStatus.SEEN, SightingStatus.RIDDEN)
                }
                EditorSection(title = stringResource(R.string.editor_section_status)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        availableStatuses.forEachIndexed { index, status ->
                            val shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                availableStatuses.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = draft.status == status,
                                onCheckedChange = { onDraftChange { it.copy(status = status) } },
                                shapes = shapes,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(status.labelRes()),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            item {
                EditorSection(title = stringResource(R.string.editor_section_details)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = draft.spottedOn.format(dateFormatter),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.editor_field_date)) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showDatePicker = true }
                        )
                    }
                    val showStationMenu = suggestions.isNotEmpty()
                    ExposedDropdownMenuBox(
                        expanded = showStationMenu,
                        onExpandedChange = {}
                    ) {
                        OutlinedTextField(
                            value = draft.location,
                            onValueChange = { value ->
                                suppressSuggestions = false
                                onDraftChange { it.copy(location = value) }
                            },
                            label = { Text(stringResource(R.string.editor_field_location)) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = showStationMenu,
                            onDismissRequest = { suppressSuggestions = true }
                        ) {
                            suggestions.forEach { station ->
                                DropdownMenuItem(
                                    text = { Text(station.name) },
                                    trailingIcon = {
                                        Text(
                                            text = station.ds100,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        suppressSuggestions = true
                                        onDraftChange { it.copy(location = station.name) }
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draft.line,
                        onValueChange = { value -> onDraftChange { it.copy(line = value) } },
                        label = { Text(stringResource(R.string.editor_field_line)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.unitNumber,
                        onValueChange = { value -> onDraftChange { it.copy(unitNumber = value) } },
                        label = { Text(stringResource(R.string.editor_field_unit_number)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (isEditing) {
                item {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.editor_delete_button))
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = draft.spottedOn
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onDraftChange { it.copy(spottedOn = pickedDate) }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_dialog_message,
                        selectedSeries?.name ?: draft.liveryId.orEmpty(),
                        selectedLivery?.name?.localized().orEmpty()
                    )
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onConfirmDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }
        )
    }

    val previewPhotoFile = draft.photoFileName
        ?.takeIf { it.isNotBlank() }
        ?.let(photoStorage::resolve)
    if (showPhotoViewer && previewPhotoFile != null) {
        PhotoViewerDialog(
            file = previewPhotoFile,
            contentDescription = selectedSeries?.name?.let {
                stringResource(R.string.cd_train_photo, it)
            },
            onDismiss = { showPhotoViewer = false }
        )
    }
}

@Composable
private fun EditorSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}
