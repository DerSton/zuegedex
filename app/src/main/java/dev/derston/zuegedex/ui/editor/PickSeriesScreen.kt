package dev.derston.zuegedex.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.Catalog
import dev.derston.zuegedex.data.catalog.TrainCategory
import dev.derston.zuegedex.data.catalog.TrainSeries
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.ui.components.labelRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickSeriesScreen(
    catalog: Catalog?,
    onBack: () -> Unit,
    onSelectSingleLivery: (String) -> Unit,
    onOpenSeriesLiveries: (TrainSeries) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<TrainCategory?>(null) }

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
                }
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
                placeholder = { Text(stringResource(R.string.pick_series_placeholder)) },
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
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 16.dp)
            ) {
                items(items = filteredSeries, key = { it.id }) { series ->
                    ListItem(
                        modifier = Modifier.clickable {
                            if (series.liveries.size == 1) {
                                onSelectSingleLivery(series.liveries.first().id)
                            } else {
                                onOpenSeriesLiveries(series)
                            }
                        },
                        headlineContent = { Text(series.name) },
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
                        }
                    )
                }
            }
        }
    }
}
