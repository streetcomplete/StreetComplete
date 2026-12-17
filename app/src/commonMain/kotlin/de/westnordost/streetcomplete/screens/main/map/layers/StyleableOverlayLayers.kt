package de.westnordost.streetcomplete.screens.main.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import de.westnordost.streetcomplete.screens.main.map.MapImages
import de.westnordost.streetcomplete.screens.main.map.byZoom
import de.westnordost.streetcomplete.screens.main.map.iconNamePrefix
import de.westnordost.streetcomplete.screens.main.map.isArea
import de.westnordost.streetcomplete.screens.main.map.isLines
import de.westnordost.streetcomplete.screens.main.map.isPoint
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.maplibre.compose.MaplibreComposable
import org.maplibre.compose.expression.dsl.all
import org.maplibre.compose.expression.dsl.asNumber
import org.maplibre.compose.expression.dsl.asString
import org.maplibre.compose.expression.dsl.branch
import org.maplibre.compose.expression.dsl.case
import org.maplibre.compose.expression.dsl.const
import org.maplibre.compose.expression.dsl.convertToBoolean
import org.maplibre.compose.expression.dsl.convertToColor
import org.maplibre.compose.expression.dsl.convertToNumber
import org.maplibre.compose.expression.dsl.convertToString
import org.maplibre.compose.expression.dsl.feature
import org.maplibre.compose.expression.dsl.image
import org.maplibre.compose.expression.dsl.match
import org.maplibre.compose.expression.dsl.meters
import org.maplibre.compose.expression.dsl.not
import org.maplibre.compose.expression.dsl.offset
import org.maplibre.compose.expression.dsl.plus
import org.maplibre.compose.expression.dsl.step
import org.maplibre.compose.expression.dsl.textOffset
import org.maplibre.compose.expression.dsl.zoom
import org.maplibre.compose.expression.value.FillExtrusionRoofShape
import org.maplibre.compose.expression.value.LineCap
import org.maplibre.compose.expression.value.LineJoin
import org.maplibre.compose.expression.value.SymbolAnchor
import org.maplibre.compose.expression.value.SymbolZOrder
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.FeatureClickEvent
import org.maplibre.compose.layer.FillExtrusionLayer
import org.maplibre.compose.layer.FillLayer
import org.maplibre.compose.layer.LineLayer
import org.maplibre.compose.layer.SymbolLayer
import org.maplibre.compose.source.VectorSource

/** Display styled map data labels */
@MaplibreComposable
@Composable
fun StyleableOverlayLabelLayer(
    source: VectorSource,
    icons: List<DrawableResource>,
    mapImages: MapImages,
    color: Color,
    haloColor: Color,
    onClickElement: (properties: JsonObject) -> ClickResult,
) {
    val painters = icons.associateWith { painterResource(it) }
    LaunchedEffect(mapImages, painters, color, haloColor) {
        mapImages.addIcons(painters, color, haloColor)
    }

    SymbolLayer(id = "overlay-symbols", source = source) {
        minZoom = 17f
        filter = feature.isPoint()
        zOrder = const(SymbolZOrder.Source)
        iconImage = image(const(
            iconNamePrefix(color, haloColor)) + feature["icon"].convertToString()
        )
        iconSize = byZoom(17 to 0.66f, 19 to 1f)
        iconAllowOverlap = const(true)
        textField = feature["label"].convertToString()
        textColor = const(color)
        textHaloColor = const(haloColor)
        textHaloWidth = const(2.5.dp)
        textFont = const(listOf("Roboto Regular"))
        textAnchor = const(SymbolAnchor.Top)
        textOffset = case(
            branch(feature.has("icon"), textOffset(0.dp, 19.dp)),
            fallback = textOffset(0.dp, 0.dp)
        )
        textSize = const(16.sp)
        textOptional = const(true)
        textAllowOverlap = step(
            input = zoom(),
            fallback = const(false),
            21 to const(true)
        )
        // the preset icons are about 34x34 dp (+5dp halo) while the recommended minimum interactive
        // component size is 48x48 dp, so let's add some padding for clicking
        interactions {
            hitPadding = 8.dp
            onClick(secondTapGestures = true) { onClickFeature(it, onClickElement) }
        }
    }
}

/** Display styled map data */
@MaplibreComposable @Composable
fun StyleableOverlayLayers(
    source: VectorSource,
    onClickElement: (properties: JsonObject) -> ClickResult,
) {
    val dashed = feature["dashed"].convertToBoolean()
    val opacity = feature["opacity"].convertToNumber()
    val color = feature["color"].convertToColor()
    val outlineColor = feature["outline-color"].convertToColor()
    val width = feature["width"].asNumber().meters
    val casingWidth = const(0.5f).meters

    LineLayer(id = "overlay-lines-casing", source = source) {
        minZoom = MIN_ZOOM
        filter = all(feature.isLines(), !feature.has("offset"), !dashed)
        this.opacity = opacity
        this.color = outlineColor
        this.width = casingWidth
        gapWidth = width
        cap = const(LineCap.Round)
        join = const(LineJoin.Round)
    }
    FillLayer(id = "overlay-fills", source = source) {
        minZoom = MIN_ZOOM
        filter = feature.isArea()
        this.opacity = opacity
        this.color = color
        interactions { onClick(secondTapGestures = true) { onClickFeature(it, onClickElement) } }
    }
    LineLayer(id = "overlay-lines", source = source) {
        minZoom = MIN_ZOOM
        filter = all(feature.isLines(), !feature.has("offset"), !dashed)
        this.opacity = opacity
        this.color = color
        this.width = width
        cap = const(LineCap.Round)
        join = const(LineJoin.Round)
        // the lines get more thick when one zooms in, and also differ largely in size (road vs
        // path), so it is hard to determine which padding is necessary to make this properly
        // clickable. We can adapt the padding later after experimentation
        interactions {
            hitPadding = 8.dp
            onClick(secondTapGestures = true) { onClickFeature(it, onClickElement) }
        }
    }
    LineLayer(id = "overlay-lines-dashed", source = source) {
        minZoom = MIN_ZOOM
        filter = all(feature.isLines(), !feature.has("offset"), dashed)
        this.opacity = opacity
        this.color = color
        this.width = width
        dasharray = const(listOf(1.5f, 1f))
        cap = const(LineCap.Butt) // because of dashed
        join = const(LineJoin.Round)
        interactions { onClick(secondTapGestures = true) { onClickFeature(it, onClickElement) } }
    }
    LineLayer(id = "overlay-fills-outline", source = source) {
        minZoom = MIN_ZOOM
        filter = feature.isArea()
        this.opacity = opacity
        this.color = outlineColor
        this.width = casingWidth
        cap = const(LineCap.Round)
        join = const(LineJoin.Round)
    }
    FillExtrusionLayer(id = "overlay-heights", source = source) {
        minZoom = MIN_ZOOM
        filter = all(feature.isArea(), feature.has("height"))
        // data-driven-styling not supported (see https://maplibre.org/maplibre-style-spec/layers/#fill-extrusion-opacity)
        this.opacity = const(1f) // cannot use `opacity = opacity`
        this.color = color
        height = feature["height"].convertToNumber()
        base = feature["min-height"].convertToNumber()
        roofShape = match(
            input = feature["roof-shape"].asString(),
            branches = listOf(
                branch("skillion", const(FillExtrusionRoofShape.Skillion)),
                branch("gabled", const(FillExtrusionRoofShape.Gabled)),
                branch("hipped", const(FillExtrusionRoofShape.Hipped)),
                branch("half-hipped", const(FillExtrusionRoofShape.HalfHipped)),
                branch("pyramidal", const(FillExtrusionRoofShape.Pyramidal)),
                branch("cone", const(FillExtrusionRoofShape.Pyramidal)),
                branch("mansard", const(FillExtrusionRoofShape.Mansard)),
                branch("gambrel", const(FillExtrusionRoofShape.Gambrel)),
                branch("saltbox", const(FillExtrusionRoofShape.Saltbox)),
                branch("round", const(FillExtrusionRoofShape.Round)),
                branch("dome", const(FillExtrusionRoofShape.Dome)),
            ),
            fallback = const(FillExtrusionRoofShape.Flat),
        )
        roofHeight = feature["roof-height"].asNumber()
        roofDirection = feature["roof-direction"].asNumber()
        ambientOcclusionWallIntensity = const(0.35f)
        ambientOcclusionWallRadius = const(3.5f)
        ambientOcclusionGroundIntensity = const(0.35f)
        ambientOcclusionGroundRadius = const(3f)
    }
}

/** Display styled left-right-of-line map data */
@MaplibreComposable @Composable
fun StyleableOverlaySideLayer(source: VectorSource, isBridge: Boolean) {
    val bridge = feature["bridge"].convertToBoolean()
    val dashed = feature["dashed"].convertToBoolean()
    val opacity = feature["opacity"].convertToNumber()
    val color = feature["color"].convertToColor()
    val width = feature["width"].asNumber().meters
    val offset = feature["offset"].asNumber().meters
    val bridgeString = if (isBridge) "-bridge" else ""
    val bridgeMatch = if (isBridge) bridge else !bridge

    LineLayer(id = "overlay-lines-side" + bridgeString, source = source) {
        minZoom = MIN_ZOOM
        filter = all(feature.isLines(), feature.has("offset"), bridgeMatch, !dashed)
        this.color = color
        this.width = width
        this.opacity = opacity
        this.offset = offset
        cap = const(LineCap.Round)
        join = const(LineJoin.Round)
    }
    LineLayer(id = "overlay-lines-side-dashed" + bridgeString, source = source) {
        minZoom = MIN_ZOOM
        filter = all(feature.isLines(), feature.has("offset"), bridgeMatch, dashed)
        this.color = color
        this.width = width
        this.opacity = opacity
        this.offset = offset
        dasharray = const(listOf(1.5f, 1f))
        cap = const(LineCap.Butt) // because of dashed
        join = const(LineJoin.Round)
    }
}

private inline fun onClickFeature(
    event: FeatureClickEvent,
    onClickElement: (properties: JsonObject) -> ClickResult
): ClickResult {
    val properties = event.hits.first().feature.properties ?: return ClickResult.Pass
    return onClickElement(properties)
}

private val MIN_ZOOM = 14f
