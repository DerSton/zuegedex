package dev.derston.zuegedex

import android.app.Application
import android.content.Context
import dev.derston.zuegedex.data.catalog.AssetCatalogRepository
import dev.derston.zuegedex.data.catalog.CatalogRepository
import dev.derston.zuegedex.data.db.ZuegedexDatabase
import dev.derston.zuegedex.data.photo.PhotoStorage
import dev.derston.zuegedex.data.settings.SettingsRepository
import dev.derston.zuegedex.data.settings.SharedPreferencesSettingsRepository
import dev.derston.zuegedex.data.sighting.RoomSightingRepository
import dev.derston.zuegedex.data.sighting.SightingRepository
import dev.derston.zuegedex.data.station.AssetStationRepository
import dev.derston.zuegedex.data.station.StationRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val catalogRepository: CatalogRepository = AssetCatalogRepository(appContext)
    val database: ZuegedexDatabase = ZuegedexDatabase.create(appContext)
    val sightingRepository: SightingRepository = RoomSightingRepository(database)
    val settingsRepository: SettingsRepository = SharedPreferencesSettingsRepository(appContext)
    val photoStorage: PhotoStorage = PhotoStorage(appContext)
    val stationRepository: StationRepository = AssetStationRepository(appContext)
}

class ZuegedexApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
