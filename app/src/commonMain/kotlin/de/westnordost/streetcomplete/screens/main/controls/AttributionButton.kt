package de.westnordost.streetcomplete.screens.main.controls

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.resources.Res
import de.westnordost.streetcomplete.resources.ic_info_outline_24
import de.westnordost.streetcomplete.resources.map_attribution
import de.westnordost.streetcomplete.ui.util.ColorFilterPainter
import de.westnordost.streetcomplete.ui.util.WithHaloPainter
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.maplibre.compose.overlay.AttributionStyle
import org.maplibre.compose.overlay.BasicAttributionLinks
import org.maplibre.compose.overlay.BasicExpandingAttributionButton

/** Info button from which the map attribution is expanded. It collapses when the user interacts
 *  with the map. This is [BasicExpandingAttributionButton] with the colors, typography and widgets of
 *  the Material theme. */
@Composable
fun AttributionButton(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.BottomStart,
) {
    val color = MaterialTheme.colors.surface
    val contentColor = contentColorFor(color)
    val textStyle = MaterialTheme.typography.body2.copy(color = contentColor)
    BasicExpandingAttributionButton(
        modifier = modifier,
        contentAlignment = contentAlignment,
        toggleButton = { onClick ->
            IconButton(onClick = onClick) {
                val icon = painterResource(Res.drawable.ic_info_outline_24)
                val density = LocalDensity.current
                Icon(
                    painter = remember(icon, density, contentColor, color) {
                        val tinted = ColorFilterPainter(icon, ColorFilter.tint(contentColor))
                        WithHaloPainter(tinted, density, 1.dp, color)
                    },
                    contentDescription = stringResource(Res.string.map_attribution),
                    tint = Color.Unspecified,
                )
            }
        },
        expandedContent = { attributions, style ->
            BasicAttributionLinks(
                attributions,
                textStyle = style,
                linkStyles = TextLinkStyles(),
                breakWithinAttribution = true,
            )
        },
        expandedStyle = AttributionStyle(
            containerColor = color,
            contentColor = contentColor,
            textStyle = textStyle,
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(24.dp),
        ),
        collapsedStyle = AttributionStyle(
            containerColor = color.copy(alpha = 0f),
            contentColor = contentColor,
            textStyle = textStyle,
        ),
    )
}
