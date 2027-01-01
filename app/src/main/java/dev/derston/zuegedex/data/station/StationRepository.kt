package dev.derston.zuegedex.data.station

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

data class Station(
    val ds100: String,
    val name: String,
)

interface StationRepository {
    suspend fun search(query: String, limit: Int = 6): List<Station>
}

class AssetStationRepository(
    context: Context,
    private val assetPath: String = "stations.tsv",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : StationRepository {
    private val appContext = context.applicationContext
    private val mutex = Mutex()

    @Volatile
    private var cached: List<Station>? = null

    override suspend fun search(query: String, limit: Int): List<Station> {
        val trimmed = query.trim()
        if (trimmed.length < 2 || limit <= 0) return emptyList()
        val stations = loadStations()
        if (stations.isEmpty()) return emptyList()

        val needle = trimmed.lowercase()
        val exactCode = ArrayList<Station>()
        val prefix = ArrayList<Station>()
        val contains = ArrayList<Station>()

        for (station in stations) {
            val codeLower = station.ds100.lowercase()
            val nameLower = station.name.lowercase()
            when {
                codeLower == needle -> exactCode.add(station)
                codeLower.startsWith(needle) || nameLower.startsWith(needle) -> prefix.add(station)
                nameLower.contains(needle) -> contains.add(station)
            }
        }

        val result = ArrayList<Station>(minOf(limit, exactCode.size + prefix.size + contains.size))
        for (bucket in listOf(exactCode, prefix, contains)) {
            for (station in bucket) {
                if (result.size >= limit) return result
                result.add(station)
            }
        }
        return result
    }

    private suspend fun loadStations(): List<Station> {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return@withLock it }
            val loaded = withContext(ioDispatcher) {
                try {
                    appContext.assets.open(assetPath).bufferedReader(Charsets.UTF_8).useLines { lines ->
                        lines.mapNotNull { line ->
                            val tab = line.indexOf('\t')
                            if (tab <= 0 || tab >= line.lastIndex) return@mapNotNull null
                            val ds100 = line.substring(0, tab).trim()
                            val name = line.substring(tab + 1).trim()
                            if (ds100.isEmpty() || name.isEmpty()) null else Station(ds100, name)
                        }.toList()
                    }
                } catch (_: IOException) {
                    emptyList()
                }
            }
            cached = loaded
            loaded
        }
    }
}
