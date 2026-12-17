package de.westnordost.streetcomplete.screens.main.map

import androidx.compose.ui.graphics.TransformOrigin
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.camera.DpPadding
import org.maplibre.compose.map.MapState
import kotlin.math.abs
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds

/** Zoom to the given [geometry]. */
suspend fun MapState.animateTo(geometry: ElementGeometry, padding: DpPadding) {
    val camera = cameraPosition
    val focus = viewport?.focusFor(padding) ?: TransformOrigin.Center
    val fitted = cameraForGeometry(
        geometry.toGeometry(),
        CameraFit(bearing = camera.bearing, pitch = camera.pitch, focus = focus, margin = padding),
    ) ?: return
    // zoom in a bit less than fully to keep a margin around the element, and not too far for points
    val targetZoom = min(fitted.zoom - 0.5, 19.0)
    val zoomDiff = abs(camera.zoom - targetZoom)
    animateCamera(
        update = CameraUpdate(
            center = fitted.center,
            // only zoom if the difference is big enough
            zoom = if (zoomDiff > 0.5) targetZoom else null,
            focus = focus,
        ),
        // more animation duration for longer zooms
        animation = CameraAnimation.Ease {
            duration = (450.milliseconds * zoomDiff).coerceAtLeast(450.milliseconds)
        },
    )
}
