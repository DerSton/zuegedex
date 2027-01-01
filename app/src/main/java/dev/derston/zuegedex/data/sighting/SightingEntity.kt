package dev.derston.zuegedex.data.sighting

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "sightings",
    indices = [
        Index(value = ["livery_id"]),
        Index(value = ["spotted_on"])
    ]
)
internal data class SightingEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "livery_id")
    val liveryId: String,
    val status: SightingStatus,
    @ColumnInfo(name = "driven_myself")
    val drivenMyself: Boolean,
    @ColumnInfo(name = "spotted_on")
    val spottedOn: LocalDate,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    val location: String?,
    val line: String?,
    @ColumnInfo(name = "unit_number")
    val unitNumber: String?,
    @ColumnInfo(name = "photo_file_name")
    val photoFileName: String?
)

internal fun SightingEntity.toDomain() = Sighting(
    id = id,
    liveryId = liveryId,
    status = status,
    drivenMyself = drivenMyself,
    spottedOn = spottedOn,
    createdAt = createdAt,
    location = location,
    line = line,
    unitNumber = unitNumber,
    photoFileName = photoFileName
)

internal fun Sighting.toEntity() = SightingEntity(
    id = id,
    liveryId = liveryId,
    status = status,
    drivenMyself = drivenMyself,
    spottedOn = spottedOn,
    createdAt = createdAt,
    location = location,
    line = line,
    unitNumber = unitNumber,
    photoFileName = photoFileName
)
