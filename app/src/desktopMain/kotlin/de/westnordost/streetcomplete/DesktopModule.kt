package de.westnordost.streetcomplete

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.PreferencesSettings
import de.westnordost.osmfeatures.FeatureDictionary
import de.westnordost.streetcomplete.data.Cleaner
import de.westnordost.streetcomplete.data.Database
import de.westnordost.streetcomplete.data.DatabaseImpl
import de.westnordost.streetcomplete.data.DesktopPeriodicCleaner
import de.westnordost.streetcomplete.data.PeriodicCleaner
import de.westnordost.streetcomplete.data.StreetCompleteDatabaseConfigurator
import de.westnordost.streetcomplete.data.connection.ActiveNetworkConnection
import de.westnordost.streetcomplete.data.connection.DesktopActiveNetworkConnection
import de.westnordost.streetcomplete.data.download.DesktopDownloadController
import de.westnordost.streetcomplete.data.download.DownloadController
import de.westnordost.streetcomplete.data.initialize
import de.westnordost.streetcomplete.data.maptiles.MapLibreMapTilesDownloader
import de.westnordost.streetcomplete.data.maptiles.MapTilesDownloader
import de.westnordost.streetcomplete.data.upload.DesktopUploadController
import de.westnordost.streetcomplete.data.upload.UploadController
import de.westnordost.streetcomplete.resources.Res
import de.westnordost.streetcomplete.screens.about.AppStoreInfo
import de.westnordost.streetcomplete.screens.about.DesktopAppStoreInfo
import de.westnordost.streetcomplete.ui.util.measure.ArSupportChecker
import de.westnordost.streetcomplete.util.error_reporting.CrashReportHolder
import de.westnordost.streetcomplete.util.error_reporting.CrashReportsUncaughtExceptionHandler
import de.westnordost.streetcomplete.util.resources.DesktopResourceAccessAdapter
import de.westnordost.streetcomplete.util.sound.DesktopSoundEffectPlayer
import de.westnordost.streetcomplete.util.sound.SoundEffectPlayer
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.runBlocking
import kotlinx.io.Buffer
import kotlinx.io.files.Path
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.maplibre.compose.ExperimentalMaplibreComposeApi
import org.maplibre.compose.location.LocationProvider
import org.maplibre.compose.location.createDefaultLocationProvider
import org.maplibre.compose.location.LocationPuckPlugin
import org.maplibre.compose.map.MapRuntime
import org.maplibre.compose.map.createMapRuntime
import org.maplibre.compose.offline.offlineStorage
import java.awt.GraphicsEnvironment
import java.util.prefs.Preferences

/** Identifies the desktop app to the system, e.g. for the app's data directories and settings.
 *  Keep in sync with bundleID in desktopApp/build.gradle.kts */
const val DESKTOP_APP_ID = "de.westnordost.streetcomplete.desktop"

/** Services for the local development launcher; metadata is read directly from the checkout. */
val desktopModule = module {
    // metadata

    single<de.westnordost.countryboundaries.CountryBoundaries> {
        val bytes = runBlocking { Res.readBytes("files/boundaries.ser") }
        val buffer = Buffer()
        buffer.write(bytes)
        de.westnordost.countryboundaries.CountryBoundaries.deserializeFrom(buffer)
    }

    single<FeatureDictionary> {
        val basePath = "composeResources/de.westnordost.streetcomplete.resources/files/osmfeatures/"
        FeatureDictionary.create(
            presetsAccess = DesktopResourceAccessAdapter(basePath + "default"),
            brandPresetsAccess = DesktopResourceAccessAdapter(basePath + "brands"),
        )
    }

    // error reporting

    single {
        CrashReportsUncaughtExceptionHandler(get(), Path(FileKit.filesDir.path, "crashreport.txt"))
    }
    single<CrashReportHolder> { get<CrashReportsUncaughtExceptionHandler>() }

    // database

    single<Database> {
        val databaseFile = Path(FileKit.filesDir.path, ApplicationConstants.DATABASE_NAME)
        DatabaseImpl(BundledSQLiteDriver().open(databaseFile.toString())).apply {
            initialize(StreetCompleteDatabaseConfigurator)
        }
    } onClose { it?.close() }

    // avatars cache dir

    factory(named("AvatarsCacheDirectory")) {
        Path(FileKit.cacheDir.path, ApplicationConstants.AVATARS_CACHE_DIRECTORY)
    }

    // app store info

    single<AppStoreInfo> { DesktopAppStoreInfo }

    // AR

    factory<ArSupportChecker> { object : ArSupportChecker {
        override fun invoke(): Boolean = false
    } }

    // location

    single<LocationProvider> { createDefaultLocationProvider() } onClose { it?.close() }

    // settings

    single<ObservableSettings> {
        PreferencesSettings(Preferences.userRoot().node(DESKTOP_APP_ID.replace('.', '/')))
    }

    // sound

    single<SoundEffectPlayer> { DesktopSoundEffectPlayer() }

    // connection

    factory<ActiveNetworkConnection> { DesktopActiveNetworkConnection() }

    // map

    single<MapRuntime> {
        @OptIn(ExperimentalMaplibreComposeApi::class)
        createMapRuntime {
            cacheFile = Path(FileKit.filesDir.path, "maplibre-cache.db")
            plugins += LocationPuckPlugin
        }
    } onClose { it?.close() }

    factory<MapTilesDownloader> {
        val density = GraphicsEnvironment.getLocalGraphicsEnvironment()
            .defaultScreenDevice.defaultConfiguration.defaultTransform.scaleX.toFloat()
        MapLibreMapTilesDownloader(get<MapRuntime>().offlineStorage, density)
    }

    // background jobs

    single<UploadController> { DesktopUploadController(get()) } onClose { (it as? DesktopUploadController)?.close() }

    single<DownloadController> { DesktopDownloadController(get()) } onClose { (it as? DesktopDownloadController)?.close() }

    single { DesktopPeriodicCleaner { get<Cleaner>().cleanOld() } } onClose { it?.close() }

    single<PeriodicCleaner> { get<DesktopPeriodicCleaner>() }
}
