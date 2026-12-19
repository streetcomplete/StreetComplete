package de.westnordost.streetcomplete.screens.main.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.screens.main.map.LOCATION_ANIMATION_DURATION
import de.westnordost.streetcomplete.ui.theme.Location
import de.westnordost.streetcomplete.util.ktx.toPosition
import kotlin.time.Duration.Companion.milliseconds
import org.maplibre.compose.MaplibreComposable
import org.maplibre.compose.location.LocationPuckLayer
import org.maplibre.compose.location.LocationPuckStyle
import org.maplibre.compose.style.TransitionOptions
import org.maplibre.spatialk.units.Bearing
import org.maplibre.spatialk.units.extensions.degrees
import org.maplibre.spatialk.units.extensions.meters

/** Displays the location + direction + accuracy marker on the map. [heading] is the compass
 *  heading in degrees, clockwise from north. */
@Composable @MaplibreComposable
fun CurrentLocationLayers(
    position: LatLon,
    accuracy: Float,
    heading: Float?
) {
    LocationPuckLayer(
        id = "location",
        location = position.toPosition(),
        bearing = heading?.let { Bearing.North + it.toDouble().degrees },
        accuracyRadius = accuracy.toDouble().meters,
        bearingAccuracy = 36.degrees,
    ) {
        style = LocationPuckStyle(
            radius = 8.dp,
            color = Color.Location,
            borderWidth = 2.dp,
            borderColor = Color.White,
            shadowRadius = 14.dp,
            shadowColor = Color.Black.copy(alpha = 0.25f),
            bearingRadius = 0.dp,
            bearingAccuracyRadius = 48.dp,
            bearingAccuracyColor = Color.Location.copy(alpha = 0.8f),
            accuracyColor = Color.Location.copy(alpha = 0.15f),
            accuracyBorderWidth = 1.dp,
            accuracyBorderColor = Color.Location.copy(alpha = 0.5f),
        )
        locationTransition = TransitionOptions(duration = LOCATION_ANIMATION_DURATION)
        bearingTransition = TransitionOptions(duration = 200.milliseconds)
        accuracyRadiusTransition = TransitionOptions(duration = 500.milliseconds)
    }
}
