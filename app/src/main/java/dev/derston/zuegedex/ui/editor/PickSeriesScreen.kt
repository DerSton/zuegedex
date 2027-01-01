package dev.derston.zuegedex.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.TrainCategory
import dev.derston.zuegedex.data.catalog.TrainSeries
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.ui.components.PillSearchField
import dev.derston.zuegedex.ui.components.labelRes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PickSeriesScreen(
    catalog: Catalog?,
    onBack: () -> Unit,
    onSelectSingleLivery: (String) -> Unit,
    onOpenSeriesLiveries: (TrainSeries) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<TrainCategory?>(null) }
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )

    val filteredSeries = remember(catalog, query, selectedCategory) {
        val needle = query.trim().lowercase()
        catalog?.series.orEmpty().filter { series ->
            val matchesCategory = selectedCategory == null || selectedCategory in series.categories
            val matchesQuery = needle.isEmpty() ||
                series.code.lowercase().contains(needle) ||
                series.name.lowercase().contains(needle) ||
                series.liveries.any {
                    it.name.localized().lowercase().contains(needle) ||
                        it.operator.lowercase().contains(needle)
                }
            matchesCategory && matchesQuery
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pick_series_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            PillSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = stringResource(R.string.pick_series_placeholder),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val selected = selectedCategory == null
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                        leadingIcon = if (selected) {
                            { Icon(imageVector = Icons.Rounded.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                }
                items(TrainCategory.entries) { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = { Text(stringResource(category.labelRes())) },
                        leadingIcon = if (selected) {
                            { Icon(imageVector = Icons.Rounded.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                itemsIndexed(items = filteredSeries, key = { _, it -> it.id }) { index, series ->
                    SegmentedListItem(
                        onClick = {
                            if (series.liveries.size == 1) {
                                onSelectSingleLivery(series.liveries.first().id)
                            } else {
                                onOpenSeriesLiveries(series)
                            }
                        },
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = filteredSeries.size
                        ),
                        colors = itemColors,
                        supportingContent = { Text(series.code) },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.livery_count,
                                        series.liveries.size,
                                        series.liveries.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null
                                )
                            }
                        },
                        content = { Text(series.name) }
                    )
                }
            }
        }
    }
}
