package dev.derston.zuegedex.data.catalog

import kotlinx.serialization.json.Json

object CatalogLoader {
    private val json = Json

    fun parse(rawJson: String): Catalog {
        val dto = json.decodeFromString<CatalogDto>(rawJson)
        require(dto.schemaVersion == 1) {
            "Unsupported catalog schemaVersion: ${dto.schemaVersion}"
        }
        return Catalog(
            schemaVersion = dto.schemaVersion,
            series = dto.series.map { it.toDomain() },
            sets = dto.sets.map { it.toDomain() }
        )
    }

    private fun SeriesDto.toDomain() = TrainSeries(
        id = id,
        code = code,
        name = name,
        categories = categories,
        drives = drives,
        maxSpeedKmh = maxSpeedKmh,
        builtFrom = builtFrom,
        builtTo = builtTo,
        regions = regions,
        serviceStatus = serviceStatus,
        wikidataId = wikidataId,
        wikipedia = wikipedia,
        liveries = liveries.map { livery ->
            Livery(
                id = livery.id,
                seriesId = id,
                name = livery.name,
                operator = livery.operator,
                categories = livery.categories ?: categories,
                rarity = livery.rarity,
                isSpecial = livery.isSpecial,
                regions = livery.regions ?: regions,
                serviceStatus = livery.serviceStatus ?: serviceStatus
            )
        }
    )

    private fun CatalogSetDto.toDomain() = CatalogSet(
        id = id,
        title = title,
        description = description,
        liveryIds = liveryIds
    )
}
