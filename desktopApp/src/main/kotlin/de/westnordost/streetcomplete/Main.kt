package de.westnordost.streetcomplete

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.util.error_reporting.CrashReportsUncaughtExceptionHandler
import dev.nucleusframework.application.Window
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.window.tao.v2.rememberWindowState
import io.github.vinceglb.filekit.FileKit
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.painterResource
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.maplibre.compose.ExperimentalMaplibreComposeApi
import org.maplibre.compose.map.ProvideDesktopMapPresentationHost
import org.maplibre.compose.map.rememberNucleusMapPresentationHost
import streetcomplete.desktopapp.generated.resources.*

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaplibreComposeApi::class)
fun main(args: Array<String>) {
    FileKit.init(appId = DESKTOP_APP_ID)
    val koin = startKoin { modules(desktopModule, commonModule) }.koin
    // Nucleus exits the process when the app is closed, so this can't be done after it returns
    Runtime.getRuntime().addShutdownHook(Thread { stopKoin() })
    koin.get<CrashReportsUncaughtExceptionHandler>().install()
    koin.get<ApplicationInitializer>().initialize()

    // Keep the URI even if it arrives before the window and map are ready.
    val pendingUri = MutableStateFlow<String?>(null)

    nucleusApplication(
        args = args,
        initializeFileKit = false,
        enableSingleInstance = true,
    ) {
        onDeepLink { pendingUri.value = it.toString() }
        val uri by pendingUri.collectAsState()
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(),
            title = "StreetComplete — Development",
            icon = painterResource(Res.drawable.app_icon),
            minSize = DpSize(320.dp, 320.dp),
        ) {
            val density = LocalDensity.current
            SideEffect { desktopPixelRatio = density.density }
            ProvideDesktopMapPresentationHost(rememberNucleusMapPresentationHost()) {
                App(
                    uri = uri,
                    onConsumedUri = { pendingUri.compareAndSet(uri, null) },
                )
            }
        }
    }
}
