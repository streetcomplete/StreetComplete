package de.westnordost.streetcomplete.screens.main.map.layers

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.screens.main.map.isArea
import de.westnordost.streetcomplete.screens.main.map.isPoint
import de.westnordost.streetcomplete.screens.main.map.toGeometry
import org.maplibre.compose.MaplibreComposable
import org.maplibre.compose.expression.dsl.const
import org.maplibre.compose.expression.dsl.feature
import org.maplibre.compose.expression.dsl.not
import org.maplibre.compose.expression.value.LineCap
import org.maplibre.compose.expression.value.LineJoin
import org.maplibre.compose.layer.CircleLayer
import org.maplibre.compose.layer.FillLayer
import org.maplibre.compose.layer.LineLayer
import org.maplibre.compose.source.GeoJsonData
import org.maplibre.compose.source.rememberGeoJsonSource
import kotlin.math.PI
import kotlin.math.cos

/** Display focused element geometry. The focused element geometry is highlighted with a sort of
 *  breathing (sinusoid) animation */
@MaplibreComposable
@Composable
fun FocusedGeometryLayers(geometry: ElementGeometry) {

    val highlightColor = MaterialTheme.colors.secondary
    // breathing effect for highlight
    val highlightTransition = rememberInfiniteTransition()
    val highlight by highlightTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, 0, LinearEasing))
    )
    val breathing = -cos(highlight * 2 * PI) / 2.0 + 0.5 // 0..1
    val opacity = ((1 - breathing) * 0.5 + 0.5).toFloat() // 1 .. 0.5
    val lineWidth = ((breathing + 1) * 8).dp // 8..16
    val circleRadius = ((breathing + 1) * 10).dp // 10..20

    val data = remember(geometry) { GeoJsonData.Features(geometry.toGeometry()) }
    val source = rememberGeoJsonSource(data = data)

    FillLayer(id = "focus-geo-fill", source = source) {
        filter = feature.isArea()
        this.opacity = const(0.3f)
        color = const(highlightColor)
    }
    LineLayer(id = "focus-geo-lines", source = source) {
        filter = !feature.isPoint()
        this.opacity = const(opacity)
        color = const(highlightColor)
        width = const(lineWidth)
        cap = const(LineCap.Round)
        join = const(LineJoin.Round)
    }
    CircleLayer(id = "focus-geo-circle", source = source) {
        filter = feature.isPoint()
        this.opacity = const(opacity)
        color = const(highlightColor)
        radius = const(circleRadius)
    }
}
