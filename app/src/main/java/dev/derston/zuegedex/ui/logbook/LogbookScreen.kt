package dev.derston.zuegedex.ui.logbook

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.sighting.Sighting
import dev.derston.zuegedex.ui.components.LocalPhotoImage
import dev.derston.zuegedex.ui.components.labelRes
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun LogbookScreen(
    catalog: Catalog?,
    sightings: List<Sighting>,
    showSelfDriven: Boolean,
    photoStorage: PhotoStorage,
    onSightingClick: (Sighting) -> Unit,
    bottomOverlayPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val locale = Locale.getDefault()
    val monthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val dateFormatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }

    val grouped = remember(sightings) {
        sightings.groupBy { YearMonth.from(it.spottedOn) }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_logbook)) },
                subtitle = {
                    Text(pluralStringResource(R.plurals.logbook_count, sightings.size, sightings.size))
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        if (sightings.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(bottomOverlayPadding)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(R.string.logbook_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Text(
                    text = stringResource(R.string.logbook_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = bottomOverlayPadding.calculateBottomPadding() + 16.dp
                )
            ) {
                grouped.forEach { (month, items) ->
                    stickyHeader(key = "month-${month}") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = month.format(monthFormatter),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                    items(items = items, key = { it.id }) { sighting ->
                        val livery = catalog?.liveryById?.get(sighting.liveryId)
                        val series = livery?.let { catalog.seriesById[it.seriesId] }
                        val hasPhoto = !sighting.photoFileName.isNullOrBlank()
                        val photoFile = if (hasPhoto) sighting.photoFileName.let(photoStorage::resolve) else null

                        ListItem(
                            modifier = Modifier.clickable { onSightingClick(sighting) },
                            leadingContent = if (photoFile != null) {
                                {
                                    LocalPhotoImage(
                                        file = photoFile,
                                        contentDescription = series?.name?.let {
                                            stringResource(R.string.cd_train_photo, it)
                                        },
                                        maxSizePx = 192,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                }
                            } else {
                                null
                            },
                            headlineContent = {
                                Text(series?.name ?: sighting.liveryId)
                            },
                            supportingContent = {
                                Column {
                                    livery?.let {
                                        Text(it.name.localized())
                                    }
                                    sighting.location?.takeIf { it.isNotBlank() }?.let {
                                        Text(it)
                                    }
                                    sighting.line?.takeIf { it.isNotBlank() }?.let {
                                        Text(it)
                                    }
                                    sighting.unitNumber?.takeIf { it.isNotBlank() }?.let {
                                        Text(it)
                                    }
                                }
                            },
                            trailingContent = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = sighting.spottedOn.format(dateFormatter),
                                        style = MaterialTheme.typography.labelSmall
                                    )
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
                            }
                        )
                    }
                }
            }
        }
    }
}
