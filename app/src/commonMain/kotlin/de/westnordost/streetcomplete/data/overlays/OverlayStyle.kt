package de.westnordost.streetcomplete.data.overlays

import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.DrawableResource

sealed interface OverlayStyle {
    /** When it is disabled, it is not clickable */
    val disabled: Boolean

    data class Polyline(
        /** center line style. null if no center line should be drawn */
        val stroke: Stroke?,
        /** left line style. null if no left line should be drawn */
        val strokeLeft: Stroke? = null,
        /** argb right line color. null if no right line should be drawn */
        val strokeRight: Stroke? = null,
        /** label to show on the line (centered) */
        val label: String? = null,
        override val disabled: Boolean = false,
    ) : OverlayStyle

    data class Stroke(
        /** stroke color */
        val color: Color,
        /** whether the line is dashed */
        val dashed: Boolean = false,
    )

    data class Polygon(
        /** polygon area color */
        val color: Color,
        /** icon resource to show on the point. It shall be drawn with
         *  [WithHaloPainter][de.westnordost.streetcomplete.ui.util.WithHaloPainter] */
        val icon: DrawableResource? = null,
        /** label to show in the center of the area */
        val label: String? = null,
        /** whether and how much to extrude this area */
        val height: Float? = null,
        val minHeight: Float? = null,
        /** optional 3D roof geometry (OSM `roof:shape`, height in meters, direction in degrees) */
        val roofShape: String? = null,
        val roofHeight: Float? = null,
        val roofDirection: Float? = null,
        /** polygon outline color */
        val outline: Color? = null,
        override val disabled: Boolean = false,
    ) : OverlayStyle

    data class Point(
        /** icon resource to show on the point. It shall be drawn with
         *  [WithHaloPainter][de.westnordost.streetcomplete.ui.util.WithHaloPainter] */
        val icon: DrawableResource?,
        /** label to show on the point */
        val label: String? = null,
        override val disabled: Boolean = false,
    ) : OverlayStyle
}
