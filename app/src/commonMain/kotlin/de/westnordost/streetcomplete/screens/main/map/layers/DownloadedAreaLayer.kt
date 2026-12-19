package de.westnordost.streetcomplete.screens.main.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import de.westnordost.streetcomplete.ApplicationConstants
import de.westnordost.streetcomplete.data.download.tiles.TilePos
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.data.osm.mapdata.toPolygon
import de.westnordost.streetcomplete.resources.*
import de.westnordost.streetcomplete.util.ktx.toPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.maplibre.compose.MaplibreComposable
import org.maplibre.compose.expression.dsl.const
import org.maplibre.compose.expression.dsl.image
import org.maplibre.compose.expression.dsl.interpolate
import org.maplibre.compose.expression.dsl.linear
import org.maplibre.compose.expression.dsl.zoom
import org.maplibre.compose.layer.FillLayer
import org.maplibre.compose.source.GeoJsonData
import org.maplibre.compose.source.rememberGeoJsonSource
import org.maplibre.spatialk.geojson.Polygon

/** Displays which areas have (not) been downloaded. Adds a hatching to the whole world except the
 *  downloaded areas. */
@Composable @MaplibreComposable
fun DownloadedAreaLayer(tiles: Collection<TilePos>) {
    val polygon by produceState<Polygon>(WORLD_POLYGON, tiles) {
        value = withContext(Dispatchers.Default) { tiles.toHolesInWorldPolygon() }
    }
    val source = rememberGeoJsonSource(data = GeoJsonData.Features(polygon))

    val hatching = painterResource(Res.drawable.downloaded_area_hatching)
    FillLayer(id = "downloaded-area", source = source) {
        // Fade out before globe zoom, where Mercator fill patterns spiral into the poles
        minZoom = 12f
        opacity = interpolate(
            linear(),
            zoom(),
            12 to const(0f),
            13 to const(0.6f),
        )
        pattern = image(hatching)
    }
}

/** convert the given tile positions into a polygon that spans the whole world but has holes at
 *  where the tiles are at. */
private fun Collection<TilePos>.toHolesInWorldPolygon(): Polygon {
    val zoom = ApplicationConstants.DOWNLOAD_TILE_ZOOM
    val world = listOf(
        LatLon(+90.0, -180.0),
        LatLon(-90.0, -180.0),
        LatLon(-90.0, +180.0),
        LatLon(+90.0, +180.0),
        LatLon(+90.0, -180.0),
    )
    val holes = this.map { it.asBoundingBox(zoom).toPolygon().asReversed() }
    val polygons = listOf(world) + holes
    return Polygon(polygons.map { polygon -> polygon.map { it.toPosition() } })
}

private val WORLD_POLYGON = emptyList<TilePos>().toHolesInWorldPolygon()
