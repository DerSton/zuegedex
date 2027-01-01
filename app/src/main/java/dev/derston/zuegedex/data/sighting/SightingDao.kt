package dev.derston.zuegedex.data.sighting

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
internal interface SightingDao {
    @Query("SELECT * FROM sightings ORDER BY spotted_on DESC, created_at DESC")
    fun observeAll(): Flow<List<SightingEntity>>

    @Query(
        "SELECT * FROM sightings WHERE livery_id = :liveryId " +
            "ORDER BY spotted_on DESC, created_at DESC"
    )
    fun observeByLivery(liveryId: String): Flow<List<SightingEntity>>

    @Query("SELECT * FROM sightings WHERE id = :id")
    suspend fun getById(id: String): SightingEntity?

    @Upsert
    suspend fun upsert(entity: SightingEntity)

    @Query("DELETE FROM sightings WHERE id = :id")
    suspend fun deleteById(id: String)
}
