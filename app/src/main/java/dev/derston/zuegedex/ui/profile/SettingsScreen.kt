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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.ui.components.appVersionName
import dev.derston.zuegedex.ui.components.openAppLanguageSettings
import dev.derston.zuegedex.ui.components.openUrlInBrowser

private const val AUTHOR_GITHUB_URL = "https://github.com/DerSton"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    showSelfDriven: Boolean,
    onShowSelfDrivenChange: (Boolean) -> Unit,
    onLicensesClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember(context) { appVersionName(context) }
    val locale = LocalLocale.current.platformLocale
    val currentLanguage = remember(locale) {
        locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val itemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            )
        ) {
            item {
                SettingsSectionHeader(stringResource(R.string.settings_section_general))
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
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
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
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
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
                }
            }

            item {
                SettingsSectionHeader(stringResource(R.string.profile_about_header))
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    SegmentedListItem(
                        onClick = {},
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                        colors = itemColors,
                        leadingContent = {
                            Icon(imageVector = Icons.Rounded.Info, contentDescription = null)
                        },
                        trailingContent = {
                            Text(
                                text = "v$versionName",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        content = { Text(stringResource(R.string.profile_version_label)) }
                    )
                    SegmentedListItem(
                        onClick = { openUrlInBrowser(context, AUTHOR_GITHUB_URL) },
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 3),
                        colors = itemColors,
                        leadingContent = {
                            Icon(imageVector = Icons.Rounded.Person, contentDescription = null)
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.profile_author_value),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        },
                        content = { Text(stringResource(R.string.profile_author_label)) }
                    )
                    SegmentedListItem(
                        onClick = onLicensesClick,
                        shapes = ListItemDefaults.segmentedShapes(index = 2, count = 3),
                        colors = itemColors,
                        leadingContent = {
                            Icon(imageVector = Icons.Rounded.Gavel, contentDescription = null)
                        },
                        trailingContent = {
                            Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null)
                        },
                        content = { Text(stringResource(R.string.licenses_title)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}
