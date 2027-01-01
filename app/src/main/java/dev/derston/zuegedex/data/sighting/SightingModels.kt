package dev.derston.zuegedex.data.sighting

import java.time.LocalDate
import java.util.UUID

enum class SightingStatus {
    SEEN,
    PHOTOGRAPHED,
    RIDDEN
}

enum class CollectionStatus(val rank: Int) {
    UNDISCOVERED(0),
    SEEN(1),
    PHOTOGRAPHED(2),
    RIDDEN(3)
}

data class Sighting(
    val id: String = UUID.randomUUID().toString(),
    val liveryId: String,
    val status: SightingStatus,
    val drivenMyself: Boolean = false,
    val spottedOn: LocalDate = LocalDate.now(),
    val createdAt: Long = System.currentTimeMillis(),
    val location: String? = null,
    val line: String? = null,
    val unitNumber: String? = null,
    val photoFileName: String? = null
)

data class LiveryProgress(
    val liveryId: String,
    val status: CollectionStatus,
    val drivenMyself: Boolean,
    val sightingCount: Int,
    val firstSpottedOn: LocalDate?,
    val firstLocation: String?,
    val latestPhotoFileName: String?,
    val unitNumbers: List<String>
)

private val chronologicalOrder = compareBy<Sighting>({ it.spottedOn }, { it.createdAt })

private fun Sighting.effectiveCollectionStatus(): CollectionStatus = when {
    drivenMyself || status == SightingStatus.RIDDEN -> CollectionStatus.RIDDEN
    status == SightingStatus.PHOTOGRAPHED || !photoFileName.isNullOrBlank() -> CollectionStatus.PHOTOGRAPHED
    else -> CollectionStatus.SEEN
}

fun deriveLiveryProgress(liveryId: String, sightings: List<Sighting>): LiveryProgress {
    if (sightings.isEmpty()) {
        return LiveryProgress(
            liveryId = liveryId,
            status = CollectionStatus.UNDISCOVERED,
            drivenMyself = false,
            sightingCount = 0,
            firstSpottedOn = null,
            firstLocation = null,
            latestPhotoFileName = null,
            unitNumbers = emptyList()
        )
    }

    val firstSighting = sightings.minWith(chronologicalOrder)
    val latestPhoto = sightings
        .filter { !it.photoFileName.isNullOrBlank() }
        .maxWithOrNull(chronologicalOrder)
        ?.photoFileName
        ?.trim()

    return LiveryProgress(
        liveryId = liveryId,
        status = sightings.map { it.effectiveCollectionStatus() }.maxBy { it.rank },
        drivenMyself = sightings.any { it.drivenMyself },
        sightingCount = sightings.size,
        firstSpottedOn = firstSighting.spottedOn,
        firstLocation = firstSighting.location?.trim()?.takeIf(String::isNotEmpty),
        latestPhotoFileName = latestPhoto,
        unitNumbers = sightings
            .mapNotNull { it.unitNumber?.trim()?.takeIf(String::isNotEmpty) }
            .distinct()
    )
}

fun deriveProgressByLivery(sightings: List<Sighting>): Map<String, LiveryProgress> =
    sightings.groupBy { it.liveryId }
        .mapValues { (liveryId, list) -> deriveLiveryProgress(liveryId, list) }
