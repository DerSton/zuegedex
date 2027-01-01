package dev.derston.zuegedex.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.data.sighting.CollectionStatus
import dev.derston.zuegedex.data.sighting.LiveryProgress
import dev.derston.zuegedex.ui.components.appVersionName
import dev.derston.zuegedex.ui.components.openAppLanguageSettings
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProfileScreen(
    catalog: Catalog?,
    progressByLivery: Map<String, LiveryProgress>,
    showSelfDriven: Boolean,
    onShowSelfDrivenChange: (Boolean) -> Unit,
    onSetClick: (String) -> Unit,
    onAboutClick: () -> Unit,
    bottomOverlayPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember(context) { appVersionName(context) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val totalCount = catalog?.liveryById?.size ?: 0
    val statuses = remember(catalog, progressByLivery) {
        catalog?.liveryById?.keys?.map { id ->
            progressByLivery[id]?.status ?: CollectionStatus.UNDISCOVERED
        }.orEmpty()
    }
    val seenCount = statuses.count { it == CollectionStatus.SEEN }
    val riddenCount = if (showSelfDriven) {
        statuses.count { it == CollectionStatus.RIDDEN }
    } else {
        statuses.count { it == CollectionStatus.RIDDEN || it == CollectionStatus.DRIVEN }
    }
    val drivenCount = statuses.count { it == CollectionStatus.DRIVEN }
    val withPhotoCount = remember(catalog, progressByLivery) {
        catalog?.liveryById?.keys?.count { id ->
            progressByLivery[id]?.hasPhoto == true
        } ?: 0
    }
    val doneCount = statuses.count { it != CollectionStatus.UNDISCOVERED }
    val ratio = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f
    val percent = (ratio * 100).toInt()
    val currentLanguage = remember {
        val locale = Locale.getDefault()
        locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_profile)) },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = bottomOverlayPadding.calculateBottomPadding() + 16.dp
            )
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.profile_overall_progress),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.profile_progress_ratio, doneCount, totalCount),
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = stringResource(R.string.profile_percentage, percent),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearWavyProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusCount(
                                label = stringResource(R.string.status_seen),
                                count = seenCount,
                                modifier = Modifier.weight(1f)
                            )
                            StatusCount(
                                label = stringResource(R.string.status_ridden),
                                count = riddenCount,
                                modifier = Modifier.weight(1f)
                            )
                            if (showSelfDriven) {
                                StatusCount(
                                    label = stringResource(R.string.status_driven_myself),
                                    count = drivenCount,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            StatusCount(
                                label = stringResource(R.string.profile_with_photo),
                                count = withPhotoCount,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (catalog != null && catalog.sets.isNotEmpty()) {
                item {
                    SectionHeader(stringResource(R.string.profile_sets_header))
                }
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        catalog.sets.forEachIndexed { index, set ->
                            val setTotal = set.liveryIds.size
                            val setDone = set.liveryIds.count { id ->
                                (progressByLivery[id]?.status ?: CollectionStatus.UNDISCOVERED) !=
                                    CollectionStatus.UNDISCOVERED
                            }
                            val setRatio = if (setTotal > 0) setDone.toFloat() / setTotal else 0f

                            SegmentedListItem(
                                onClick = { onSetClick(set.id) },
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = catalog.sets.size
                                ),
                                colors = itemColors,
                                supportingContent = {
                                    LinearProgressIndicator(
                                        progress = { setRatio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    )
                                },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = stringResource(R.string.profile_progress_ratio, setDone, setTotal),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null
                                        )
                                    }
                                },
                                content = { Text(set.title.localized()) }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(stringResource(R.string.profile_settings_header))
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    SegmentedListItem(
                        onClick = { openAppLanguageSettings(context) },
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                        colors = itemColors,
                        leadingContent = {
                            Icon(imageVector = Icons.Rounded.Language, contentDescription = null)
                        },
                        supportingContent = {
                            Text(currentLanguage.ifBlank { stringResource(R.string.profile_language_default) })
                        },
                        trailingContent = {
                            Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null)
                        },
                        content = { Text(stringResource(R.string.profile_language)) }
                    )
                    SegmentedListItem(
                        onClick = { onShowSelfDrivenChange(!showSelfDriven) },
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 3),
                        colors = itemColors,
                        leadingContent = {
                            Icon(imageVector = Icons.Rounded.Badge, contentDescription = null)
                        },
                        supportingContent = {
                            Text(stringResource(R.string.profile_self_driven_subtitle))
                        },
                        trailingContent = {
                            Switch(
                                checked = showSelfDriven,
                                onCheckedChange = onShowSelfDrivenChange
                            )
                        },
                        content = { Text(stringResource(R.string.profile_self_driven_title)) }
                    )
                    SegmentedListItem(
                        onClick = onAboutClick,
                        shapes = ListItemDefaults.segmentedShapes(index = 2, count = 3),
                        colors = itemColors,
                        leadingContent = {
                            Icon(imageVector = Icons.Rounded.Info, contentDescription = null)
                        },
                        supportingContent = {
                            Text(stringResource(R.string.profile_about_subtitle, versionName))
                        },
                        trailingContent = {
                            Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null)
                        },
                        content = { Text(stringResource(R.string.profile_about_title)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusCount(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}
