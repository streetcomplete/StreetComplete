package de.westnordost.streetcomplete

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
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
import org.maplibre.compose.desktop.ProvideMapPresentationHost
import streetcomplete.desktopapp.generated.resources.*

@OptIn(ExperimentalComposeUiApi::class)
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
            // the map needs the window's GPU context, which Tao has after the first frame
            val mapHost = rememberTaoComposeMapPresentationHost() ?: return@Window
            ProvideMapPresentationHost(mapHost) {
                App(
                    uri = uri,
                    onConsumedUri = { pendingUri.compareAndSet(uri, null) },
                )
            }
        }
    }
}
