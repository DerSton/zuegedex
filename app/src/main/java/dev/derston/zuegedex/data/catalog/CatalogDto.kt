package dev.derston.zuegedex.data.catalog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CatalogDto(
    @SerialName("\$schema")
    val schema: String? = null,
    val schemaVersion: Int,
    val series: List<SeriesDto> = emptyList(),
    val sets: List<CatalogSetDto> = emptyList()
)

@Serializable
internal data class SeriesDto(
    val id: String,
    val code: String,
    val name: String,
    val categories: List<TrainCategory>,
    val drives: List<DriveType>,
    val maxSpeedKmh: Int,
    val builtFrom: Int? = null,
    val builtTo: Int? = null,
    val regions: List<String>,
    val serviceStatus: ServiceStatus,
    val wikidataId: String? = null,
    val wikipedia: Map<String, String> = emptyMap(),
    val liveries: List<LiveryDto>
)

@Serializable
internal data class LiveryDto(
    val id: String,
    val name: Map<String, String>,
    val operator: String,
    val categories: List<TrainCategory>? = null,
    val rarity: Rarity,
    val isSpecial: Boolean,
    val regions: List<String>? = null,
    val serviceStatus: ServiceStatus? = null
)

@Serializable
internal data class CatalogSetDto(
    val id: String,
    val title: Map<String, String>,
    val description: Map<String, String>? = null,
    val liveryIds: List<String>
)
