package dev.derston.zuegedex.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.ui.components.InfoBadge
import dev.derston.zuegedex.ui.components.appVersionName

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutSheet(
    seriesCount: Int,
    liveryCount: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val versionName = appVersionName(context)
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    InfoBadge(
                        text = "v$versionName",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                AboutSegmentedRow(
                    index = 0,
                    count = 5,
                    colors = itemColors,
                    icon = Icons.Rounded.Code,
                    label = stringResource(R.string.about_code_label),
                    value = stringResource(R.string.about_code_value)
                )
                AboutSegmentedRow(
                    index = 1,
                    count = 5,
                    colors = itemColors,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    label = stringResource(R.string.about_catalog_label),
                    supporting = stringResource(R.string.about_content_value, seriesCount, liveryCount),
                    value = stringResource(R.string.about_catalog_value)
                )
                AboutSegmentedRow(
                    index = 2,
                    count = 5,
                    colors = itemColors,
                    icon = Icons.Rounded.LocationOn,
                    label = stringResource(R.string.about_stations_label),
                    supporting = stringResource(R.string.about_stations_supporting),
                    value = stringResource(R.string.about_stations_value)
                )
                AboutSegmentedRow(
                    index = 3,
                    count = 5,
                    colors = itemColors,
                    icon = Icons.Rounded.Public,
                    label = stringResource(R.string.about_sources_label),
                    value = stringResource(R.string.about_sources_value)
                )
                AboutSegmentedRow(
                    index = 4,
                    count = 5,
                    colors = itemColors,
                    icon = Icons.Rounded.Person,
                    label = stringResource(R.string.about_author_label),
                    value = stringResource(R.string.about_author_value)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutSegmentedRow(
    index: Int,
    count: Int,
    colors: androidx.compose.material3.ListItemColors,
    icon: ImageVector,
    label: String,
    value: String,
    supporting: String? = null
) {
    SegmentedListItem(
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = colors,
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        supportingContent = supporting?.let { { Text(it) } },
        trailingContent = {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        content = { Text(label) }
    )
}
