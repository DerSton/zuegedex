package dev.derston.zuegedex.ui.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.TrainCategory
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.sighting.CollectionStatus
import dev.derston.zuegedex.data.sighting.LiveryProgress
import dev.derston.zuegedex.ui.CollectionFilter
import dev.derston.zuegedex.ui.components.LiveryGridCard
import dev.derston.zuegedex.ui.components.emptyProgress

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CollectionScreen(
    catalog: Catalog?,
    progressByLivery: Map<String, LiveryProgress>,
    showSelfDriven: Boolean,
    photoStorage: PhotoStorage,
    onLiveryClick: (String) -> Unit,
    bottomOverlayPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(CollectionFilter.ALL) }

    val allItems = remember(catalog) {
        catalog?.series?.flatMap { series ->
            series.liveries.map { livery -> series to livery }
        }.orEmpty()
    }
    val doneCount = remember(allItems, progressByLivery) {
        allItems.count { (_, livery) ->
            (progressByLivery[livery.id]?.status ?: CollectionStatus.UNDISCOVERED) !=
                CollectionStatus.UNDISCOVERED
        }
    }
    val filteredItems = remember(allItems, progressByLivery, query, selectedFilter) {
        val needle = query.trim().lowercase()
        allItems.filter { (series, livery) ->
            val status = progressByLivery[livery.id]?.status ?: CollectionStatus.UNDISCOVERED
            val matchesFilter = when (selectedFilter) {
                CollectionFilter.ALL -> true
                CollectionFilter.OPEN -> status == CollectionStatus.UNDISCOVERED
                CollectionFilter.COLLECTED -> status != CollectionStatus.UNDISCOVERED
                CollectionFilter.LONG_DISTANCE -> TrainCategory.LONG_DISTANCE in livery.categories
                CollectionFilter.REGIONAL -> TrainCategory.REGIONAL in livery.categories
                CollectionFilter.S_BAHN -> TrainCategory.S_BAHN in livery.categories
                CollectionFilter.SPECIAL -> livery.isSpecial
            }
            val matchesQuery = needle.isEmpty() ||
                series.code.lowercase().contains(needle) ||
                series.name.lowercase().contains(needle) ||
                livery.name.localized().lowercase().contains(needle) ||
                livery.operator.lowercase().contains(needle)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_collection)) },
                subtitle = {
                    Text(stringResource(R.string.collection_subtitle, doneCount, allItems.size))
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_collection_placeholder)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CollectionFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = { Text(stringResource(filter.labelRes())) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }

            if (filteredItems.isEmpty() && catalog != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottomOverlayPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.empty_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = bottomOverlayPadding.calculateBottomPadding() + 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = filteredItems,
                        key = { (_, livery) -> livery.id }
                    ) { (series, livery) ->
                        LiveryGridCard(
                            series = series,
                            livery = livery,
                            progress = progressByLivery[livery.id] ?: emptyProgress(livery.id),
                            showSelfDriven = showSelfDriven,
                            photoStorage = photoStorage,
                            onClick = { onLiveryClick(livery.id) }
                        )
                    }
                }
            }
        }
    }
}

private fun CollectionFilter.labelRes(): Int = when (this) {
    CollectionFilter.ALL -> R.string.filter_all
    CollectionFilter.OPEN -> R.string.filter_open
    CollectionFilter.COLLECTED -> R.string.filter_collected
    CollectionFilter.LONG_DISTANCE -> R.string.filter_long_distance
    CollectionFilter.REGIONAL -> R.string.filter_regional
    CollectionFilter.S_BAHN -> R.string.filter_s_bahn
    CollectionFilter.SPECIAL -> R.string.filter_special
}
