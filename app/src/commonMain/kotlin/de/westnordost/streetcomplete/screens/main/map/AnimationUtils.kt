package de.westnordost.streetcomplete.screens.main.map

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.util.math.normalizeLongitude
import kotlin.time.Duration.Companion.milliseconds

/** Matches MapLibre's default paint transition (300 ms, cubic-bezier(0.65, 0, 0.35, 1)) so the
 *  animated track endpoint stays aligned with [LocationPuckLayer]. */
internal val LOCATION_ANIMATION_DURATION = 300.milliseconds
private val MAP_TRANSITION_EASING = CubicBezierEasing(0.65f, 0.0f, 0.35f, 1.0f)

/** Animates a LatLon to a [targetValue] position. Also works when crossing the antimeridian. */
@Composable
fun animateLatLonAsState(
    targetValue: LatLon,
    animationSpec: AnimationSpec<Offset> = tween(
        durationMillis = LOCATION_ANIMATION_DURATION.inWholeMilliseconds.toInt(),
        easing = MAP_TRANSITION_EASING,
    ),
    label: String = "LatLonAnimation"
): State<LatLon> {
    val origin = remember { targetValue }
    var targetLongitude by remember { mutableStateOf(targetValue.longitude) }

    LaunchedEffect(targetValue.longitude) {
        targetLongitude += normalizeLongitude(targetValue.longitude - targetLongitude)
    }

    // Animate local deltas so Float animation vectors retain precision for small GPS movements.
    val animatedOffset by animateOffsetAsState(
        targetValue = Offset(
            (targetValue.latitude - origin.latitude).toFloat(),
            (targetLongitude - origin.longitude).toFloat(),
        ),
        animationSpec = animationSpec,
        label = label,
    )

    return remember { derivedStateOf { LatLon(
        latitude = origin.latitude + animatedOffset.x,
        longitude = normalizeLongitude(origin.longitude + animatedOffset.y),
    ) } }
}
