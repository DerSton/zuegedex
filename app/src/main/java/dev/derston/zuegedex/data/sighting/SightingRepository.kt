package dev.derston.zuegedex.data.sighting

import dev.derston.zuegedex.data.db.ZuegedexDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SightingRepository {
    fun observeAll(): Flow<List<Sighting>>
    fun observeByLivery(liveryId: String): Flow<List<Sighting>>
    fun observeProgressByLivery(): Flow<Map<String, LiveryProgress>>
    suspend fun getById(id: String): Sighting?
    suspend fun save(sighting: Sighting)
    suspend fun delete(id: String)
}

class RoomSightingRepository internal constructor(
    private val dao: SightingDao
) : SightingRepository {
    constructor(database: ZuegedexDatabase) : this(database.sightingDao())

    override fun observeAll(): Flow<List<Sighting>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeByLivery(liveryId: String): Flow<List<Sighting>> =
        dao.observeByLivery(liveryId).map { entities -> entities.map { it.toDomain() } }

    override fun observeProgressByLivery(): Flow<Map<String, LiveryProgress>> =
        observeAll().map(::deriveProgressByLivery)

    override suspend fun getById(id: String): Sighting? =
        dao.getById(id)?.toDomain()

    override suspend fun save(sighting: Sighting) {
        dao.upsert(sighting.toEntity())
    }

    override suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}
