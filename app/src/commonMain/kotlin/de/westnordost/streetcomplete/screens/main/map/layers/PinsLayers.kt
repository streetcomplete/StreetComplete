package de.westnordost.streetcomplete.screens.main.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import de.westnordost.streetcomplete.resources.Res
import de.westnordost.streetcomplete.resources.pin_circle
import de.westnordost.streetcomplete.screens.main.map.MapImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.painterResource
import org.maplibre.compose.MaplibreComposable
import org.maplibre.compose.camera.DpPadding
import org.maplibre.compose.expression.dsl.all
import org.maplibre.compose.expression.dsl.any
import org.maplibre.compose.expression.dsl.const
import org.maplibre.compose.expression.dsl.convertToNumber
import org.maplibre.compose.expression.dsl.convertToString
import org.maplibre.compose.expression.dsl.div
import org.maplibre.compose.expression.dsl.feature
import org.maplibre.compose.expression.dsl.gt
import org.maplibre.compose.expression.dsl.image
import org.maplibre.compose.expression.dsl.log2
import org.maplibre.compose.expression.dsl.lte
import org.maplibre.compose.expression.dsl.offset
import org.maplibre.compose.expression.dsl.plus
import org.maplibre.compose.expression.dsl.sp
import org.maplibre.compose.expression.dsl.textOffset
import org.maplibre.compose.expression.dsl.zoom
import org.maplibre.compose.expression.value.TranslateAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.FeatureClickEvent
import org.maplibre.compose.layer.CircleLayer
import org.maplibre.compose.layer.SymbolLayer
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.source.GeoJsonData
import org.maplibre.compose.source.rememberGeoJsonSource
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point

/** Display pins on the map, e.g. quest pins or pins for recent edits. Clicking a cluster of pins
 *  reports its expansion zoom via [onZoomToCluster]. */
@MaplibreComposable
@Composable
fun PinsLayers(
    pins: Collection<Pin>,
    mapImages: MapImages,
    onClickPin: (properties: JsonObject) -> ClickResult,
    onZoomToCluster: (targetZoom: Double) -> Unit,
) {
    val mapState = checkNotNull(LocalMapState.current)
    val coroutineScope = rememberCoroutineScope()

    val pinIcons = remember(pins) { pins.mapTo(LinkedHashSet()) { it.icon } }
    val pinPainters = pinIcons.associateWith { painterResource(it) }
    LaunchedEffect(mapImages, pinPainters) { mapImages.addPins(pinPainters) }

    val features by produceState<List<Feature<Point, JsonObject>>>(emptyList(), pins) {
        value = withContext(Dispatchers.Default) { pins.map { it.toGeoJsonFeature() } }
    }
    val source = rememberGeoJsonSource(GeoJsonData.Features(FeatureCollection(features))) {
        cluster = true
        clusterMaxZoom = CLUSTER_MAX_ZOOM
        clusterRadius = 55
    }

    val currentOnZoomToCluster by rememberUpdatedState(onZoomToCluster)
    val currentOnClickPin by rememberUpdatedState(onClickPin)

    fun onClickCluster(event: FeatureClickEvent): ClickResult {
        val feature = event.hits.first().feature
        val handle = mapState.style.sources[source] ?: return ClickResult.Pass
        coroutineScope.launch {
            val zoom = handle.getClusterExpansionZoom(feature) ?: return@launch
            currentOnZoomToCluster(zoom)
        }
        return ClickResult.Consume
    }

    fun onClickPin(event: FeatureClickEvent): ClickResult {
        val properties = event.hits.first().feature.properties ?: return ClickResult.Pass
        return currentOnClickPin(properties)
    }

    val clusterCircle = painterResource(Res.drawable.pin_circle)
    SymbolLayer(id = "pin-cluster-layer", source = source) {
        minZoom = CLUSTER_MIN_ZOOM.toFloat()
        filter = all(
            zoom().lte(const(CLUSTER_MAX_ZOOM)),
            feature["point_count"].convertToNumber().gt(const(1)),
        )
        iconImage = image(clusterCircle)
        iconSize = const(0.5f) + (log2(feature["point_count"].convertToNumber()) / const(10f))
        iconAllowOverlap = const(true)
        iconIgnorePlacement = const(true)
        textField = feature["point_count"].convertToString()
        textSize = (const(15f) + log2(feature["point_count"].convertToNumber()) / const(1.5f)).sp
        textFont = const(listOf("Roboto Regular"))
        textOffset = textOffset(0.em, 0.1.em)
        textAllowOverlap = const(true)
        textIgnorePlacement = const(true)
        interactions { onClick(handler = ::onClickCluster) }
    }
    CircleLayer(id = "pin-dot-layer", source = source) {
        minZoom = CLUSTER_MAX_ZOOM.toFloat()
        filter = any(
            zoom().gt(const(CLUSTER_MAX_ZOOM)),
            feature["point_count"].convertToNumber(const(1)).lte(const(1)),
        )
        color = const(Color.White)
        radius = const(5.dp)
        strokeColor = const(Color(0xffaaaaaa))
        strokeWidth = const(1.dp)
        translate = offset(0.dp, -12.dp) // so that it hides behind the pin
        translateAnchor = const(TranslateAnchor.Viewport)
    }
    SymbolLayer(id = "pins-layer", source = source) {
        filter = zoom().gt(const(CLUSTER_MAX_ZOOM))
        sortKey = feature["icon-order"].convertToNumber()
        iconImage = image(feature["icon-image"].convertToString())
        // constant icon size because click area would become a bit too small and more
        // importantly, dynamic size per zoom + collision doesn't work together well, it
        // results in a lot of flickering.
        iconSize = const(1f)
        iconPadding = const(DpPadding(
            left = 2.5.dp,
            top = -2.5.dp,
            right = 0.dp,
            bottom = -7.dp,
        ))
        iconOffset = const(DpOffset((-4.5).dp, (-34.5).dp))
        iconAllowOverlap = const(false)
        iconIgnorePlacement = const(false)
        interactions { onClick(handler = ::onClickPin) }
    }
}

private const val CLUSTER_MIN_ZOOM = 13
private const val CLUSTER_MAX_ZOOM = 14
