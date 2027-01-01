package dev.derston.zuegedex.data.catalog

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class TrainCategory {
    LONG_DISTANCE,
    REGIONAL,
    S_BAHN
}

@Serializable
enum class DriveType {
    ELECTRIC,
    DIESEL,
    BATTERY,
    HYDROGEN,
    STEAM
}

@Serializable
enum class Rarity {
    COMMON,
    UNCOMMON,
    RARE,
    LEGENDARY
}

@Serializable
enum class ServiceStatus {
    ACTIVE,
    UPCOMING,
    RETIRING,
    HISTORICAL,
    RETIRED
}

data class Catalog(
    val schemaVersion: Int,
    val series: List<TrainSeries>,
    val sets: List<CatalogSet>
) {
    val seriesById: Map<String, TrainSeries> = series.associateBy { it.id }
    val liveryById: Map<String, Livery> = series.flatMap { it.liveries }.associateBy { it.id }
}

data class TrainSeries(
    val id: String,
    val code: String,
    val name: String,
    val categories: List<TrainCategory>,
    val drives: List<DriveType>,
    val maxSpeedKmh: Int,
    val builtFrom: Int?,
    val builtTo: Int?,
    val regions: List<String>,
    val serviceStatus: ServiceStatus,
    val wikidataId: String?,
    val wikipedia: Map<String, String>,
    val liveries: List<Livery>
)

data class Livery(
    val id: String,
    val seriesId: String,
    val name: Map<String, String>,
    val operator: String,
    val categories: List<TrainCategory>,
    val rarity: Rarity,
    val isSpecial: Boolean,
    val regions: List<String>,
    val serviceStatus: ServiceStatus
)

data class CatalogSet(
    val id: String,
    val title: Map<String, String>,
    val description: Map<String, String>?,
    val liveryIds: List<String>
)

fun Map<String, String>.localized(locale: Locale = Locale.getDefault()): String {
    val tag = locale.toLanguageTag()
    return this[tag]
        ?: this[locale.language]
        ?: this["de"]
        ?: this["en"]
        ?: values.firstOrNull().orEmpty()
}
