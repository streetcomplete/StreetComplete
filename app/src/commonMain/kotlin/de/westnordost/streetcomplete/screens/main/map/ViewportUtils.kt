package de.westnordost.streetcomplete.screens.main.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.util.ktx.toPosition
import org.maplibre.compose.camera.Viewport
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.Position

/** The position shown at the center of the map area inside the given [padding], e.g. where the
 *  crosshair is drawn while a form is open. Null if the map has no size yet. */
fun Viewport.positionAtCenter(padding: DpPadding): Position? =
    positionFromScreenLocation(DpOffset(
        padding.left + (size.width - padding.left - padding.right) / 2,
        padding.top + (size.height - padding.top - padding.bottom) / 2,
    ))

fun PaddingValues.toDpPadding(layoutDirection: LayoutDirection) = DpPadding(
    left = calculateLeftPadding(layoutDirection),
    top = calculateTopPadding(),
    right = calculateRightPadding(layoutDirection),
    bottom = calculateBottomPadding(),
)

/** The offset of [position] in the window, given the [mapOrigin] in the window. Null if the map
 *  has no size yet. */
fun Viewport.offsetInWindow(position: LatLon, mapOrigin: Offset, density: Density): Offset? =
    screenLocationFromPosition(position.toPosition())?.let {
        with(density) { Offset(it.x.toPx(), it.y.toPx()) } + mapOrigin
    }
