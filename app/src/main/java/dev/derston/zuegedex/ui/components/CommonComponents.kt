package dev.derston.zuegedex.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.derston.zuegedex.R
import dev.derston.zuegedex.data.catalog.DriveType
import dev.derston.zuegedex.data.catalog.Livery
import dev.derston.zuegedex.data.catalog.Rarity
import dev.derston.zuegedex.data.catalog.ServiceStatus
import dev.derston.zuegedex.data.catalog.TrainCategory
import dev.derston.zuegedex.data.catalog.TrainSeries
import dev.derston.zuegedex.data.catalog.localized
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.sighting.CollectionStatus
import dev.derston.zuegedex.data.sighting.LiveryProgress
import dev.derston.zuegedex.data.sighting.SightingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private val photoMemoryCache = LruCache<String, ImageBitmap>(48)

private fun decodeSampledBitmap(file: File, maxSizePx: Int): ImageBitmap? {
    if (!file.isFile) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var inSampleSize = 1
    while (bounds.outWidth / inSampleSize > maxSizePx || bounds.outHeight / inSampleSize > maxSizePx) {
        inSampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
    return BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
}

@Composable
fun LocalPhotoImage(
    file: File?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxSizePx: Int = 1024,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: (@Composable () -> Unit)? = null
) {
    val cacheKey = file?.let { "${it.absolutePath}@$maxSizePx" }
    val cached = cacheKey?.let(photoMemoryCache::get)
    val bitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = cacheKey) {
        if (file == null || cacheKey == null) {
            value = null
            return@produceState
        }
        photoMemoryCache.get(cacheKey)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching { decodeSampledBitmap(file, maxSizePx) }
                .getOrNull()
                ?.also { photoMemoryCache.put(cacheKey, it) }
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        placeholder?.invoke()
    }
}

@Composable
fun InfoBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PillSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun LiveryGridCard(
    series: TrainSeries,
    livery: Livery,
    progress: LiveryProgress,
    showSelfDriven: Boolean,
    photoStorage: PhotoStorage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discovered = progress.status != CollectionStatus.UNDISCOVERED
    val cardContent: @Composable () -> Unit = {
        Column {
            Surface(
                color = if (discovered) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                val photoFile = progress.latestPhotoFileName?.let(photoStorage::resolve)
                LocalPhotoImage(
                    file = photoFile,
                    contentDescription = stringResource(R.string.cd_train_photo, series.name),
                    maxSizePx = 512,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Train,
                                contentDescription = null,
                                tint = if (discovered) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                )
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = series.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (livery.isSpecial) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_special_livery),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = series.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = livery.name.localized(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InfoBadge(
                        text = stringResource(progress.status.labelRes()),
                        containerColor = if (discovered) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (discovered) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (showSelfDriven && progress.drivenMyself) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.status_driven_myself),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (discovered) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth()
        ) {
            cardContent()
        }
    } else {
        OutlinedCard(
            onClick = onClick,
            modifier = modifier.fillMaxWidth()
        ) {
            cardContent()
        }
    }
}

fun CollectionStatus.labelRes(): Int = when (this) {
    CollectionStatus.UNDISCOVERED -> R.string.status_undiscovered
    CollectionStatus.SEEN -> R.string.status_seen
    CollectionStatus.PHOTOGRAPHED -> R.string.status_photographed
    CollectionStatus.RIDDEN -> R.string.status_ridden
}

fun SightingStatus.labelRes(): Int = when (this) {
    SightingStatus.SEEN -> R.string.status_seen
    SightingStatus.PHOTOGRAPHED -> R.string.status_photographed
    SightingStatus.RIDDEN -> R.string.status_ridden
}

fun TrainCategory.labelRes(): Int = when (this) {
    TrainCategory.LONG_DISTANCE -> R.string.filter_long_distance
    TrainCategory.REGIONAL -> R.string.filter_regional
    TrainCategory.S_BAHN -> R.string.filter_s_bahn
}

fun DriveType.labelRes(): Int = when (this) {
    DriveType.ELECTRIC -> R.string.drive_electric
    DriveType.DIESEL -> R.string.drive_diesel
    DriveType.BATTERY -> R.string.drive_battery
    DriveType.HYDROGEN -> R.string.drive_hydrogen
    DriveType.STEAM -> R.string.drive_steam
}

fun Rarity.labelRes(): Int = when (this) {
    Rarity.COMMON -> R.string.rarity_common
    Rarity.UNCOMMON -> R.string.rarity_uncommon
    Rarity.RARE -> R.string.rarity_rare
    Rarity.LEGENDARY -> R.string.rarity_legendary
}

fun ServiceStatus.labelRes(): Int = when (this) {
    ServiceStatus.ACTIVE -> R.string.service_active
    ServiceStatus.UPCOMING -> R.string.service_upcoming
    ServiceStatus.RETIRING -> R.string.service_retiring
    ServiceStatus.HISTORICAL -> R.string.service_historical
    ServiceStatus.RETIRED -> R.string.service_retired
}

@Composable
fun formatBuiltYears(builtFrom: Int?, builtTo: Int?): String = when {
    builtFrom != null && builtTo != null -> stringResource(R.string.detail_built_range, builtFrom, builtTo)
    builtFrom != null -> stringResource(R.string.detail_built_since, builtFrom)
    else -> stringResource(R.string.detail_built_unknown)
}

fun emptyProgress(liveryId: String) = LiveryProgress(
    liveryId = liveryId,
    status = CollectionStatus.UNDISCOVERED,
    drivenMyself = false,
    sightingCount = 0,
    firstSpottedOn = null,
    firstLocation = null,
    latestPhotoFileName = null,
    unitNumbers = emptyList()
)

fun openUrlInBrowser(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

fun openAppLanguageSettings(context: Context) {
    val packageUri = Uri.fromParts("package", context.packageName, null)
    val localeIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Intent(Settings.ACTION_APP_LOCALE_SETTINGS).setData(packageUri)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(packageUri)
    }
    runCatching { context.startActivity(localeIntent) }.onFailure {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(packageUri)
        runCatching { context.startActivity(fallback) }
    }
}

fun appVersionName(context: Context): String =
    runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0" }
