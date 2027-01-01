package dev.derston.zuegedex.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Livery
import dev.derston.zuegedex.data.catalog.TrainSeries
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.sighting.LiveryProgress
import dev.derston.zuegedex.data.sighting.Sighting
import dev.derston.zuegedex.ui.components.InfoBadge
import dev.derston.zuegedex.ui.components.LocalPhotoImage
import dev.derston.zuegedex.ui.components.PhotoViewerDialog
import dev.derston.zuegedex.ui.components.formatBuiltYears
import dev.derston.zuegedex.ui.components.labelRes
import dev.derston.zuegedex.ui.components.openUrlInBrowser
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiveryDetailSheet(
    series: TrainSeries,
    livery: Livery,
    progress: LiveryProgress,
    sightings: List<Sighting>,
    showSelfDriven: Boolean,
    photoStorage: PhotoStorage,
    onDismiss: () -> Unit,
    onAddSighting: () -> Unit,
    onEditSighting: (Sighting) -> Unit
) {
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val wikipediaUrl = remember(series.wikipedia, locale) {
        series.wikipedia[locale.language]
            ?: series.wikipedia["de"]
            ?: series.wikipedia["en"]
            ?: series.wikipedia.values.firstOrNull()
    }
    var showPhotoViewer by remember { mutableStateOf(false) }
    val photoFile = progress.latestPhotoFileName?.let(photoStorage::resolve)
    val driveLabels = series.drives.map { stringResource(it.labelRes()) }.joinToString(", ")

    ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = series.code,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = series.name,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = livery.name.localized(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = livery.operator,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .then(
                        if (photoFile != null) {
                            Modifier.clickable { showPhotoViewer = true }
                        } else {
                            Modifier
                        }
                    )
            ) {
                LocalPhotoImage(
                    file = photoFile,
                    contentDescription = stringResource(R.string.cd_train_photo, series.name),
                    maxSizePx = 1024,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Train,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.detail_no_photo),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecItem(
                    label = stringResource(R.string.detail_vmax),
                    value = stringResource(R.string.detail_vmax_value, series.maxSpeedKmh),
                    modifier = Modifier.weight(1f)
                )
                SpecItem(
                    label = stringResource(R.string.detail_drive),
                    value = driveLabels,
                    modifier = Modifier.weight(1f)
                )
                SpecItem(
                    label = stringResource(R.string.detail_built),
                    value = formatBuiltYears(series.builtFrom, series.builtTo),
                    modifier = Modifier.weight(1f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoBadge(text = stringResource(livery.rarity.labelRes()))
                InfoBadge(text = stringResource(livery.serviceStatus.labelRes()))
                livery.regions.forEach { region ->
                    InfoBadge(text = region)
                }
                if (livery.isSpecial) {
                    InfoBadge(
                        text = stringResource(R.string.detail_special_livery),
                        icon = Icons.Rounded.AutoAwesome,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            if (sightings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.detail_my_sightings, sightings.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        sightings.forEachIndexed { index, sighting ->
                            SegmentedListItem(
                                onClick = { onEditSighting(sighting) },
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = sightings.size
                                ),
                                colors = itemColors,
                                supportingContent = {
                                    val detailParts = listOfNotNull(
                                        sighting.location?.takeIf { it.isNotBlank() },
                                        sighting.line?.takeIf { it.isNotBlank() },
                                        sighting.unitNumber?.takeIf { it.isNotBlank() }
                                    )
                                    if (detailParts.isNotEmpty()) {
                                        Text(detailParts.joinToString(" "))
                                    }
                                },
                                trailingContent = {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = stringResource(sighting.status.labelRes()),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (showSelfDriven && sighting.drivenMyself) {
                                            Text(
                                                text = stringResource(R.string.status_driven_myself),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                },
                                content = {
                                    Text(sighting.spottedOn.format(dateFormatter))
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (wikipediaUrl != null) {
                    OutlinedButton(
                        onClick = { openUrlInBrowser(context, wikipediaUrl) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.detail_wikipedia))
                    }
                }
                Button(
                    onClick = onAddSighting,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_add_sighting))
                }
            }
        }
    }

    if (showPhotoViewer && photoFile != null) {
        PhotoViewerDialog(
            file = photoFile,
            contentDescription = stringResource(R.string.cd_train_photo, series.name),
            onDismiss = { showPhotoViewer = false }
        )
    }
}

@Composable
private fun SpecItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}
