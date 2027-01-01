package dev.derston.zuegedex.data.catalog

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface CatalogRepository {
    suspend fun getCatalog(): Catalog
}

class AssetCatalogRepository(
    context: Context,
    private val assetPath: String = "catalog.json",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : CatalogRepository {
    private val appContext = context.applicationContext
    private val mutex = Mutex()

    @Volatile
    private var cached: Catalog? = null

    override suspend fun getCatalog(): Catalog {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: withContext(ioDispatcher) {
                val rawJson = appContext.assets.open(assetPath)
                    .bufferedReader()
                    .use { it.readText() }
                CatalogLoader.parse(rawJson)
            }.also { cached = it }
        }
    }
}
