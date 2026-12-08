package de.westnordost.streetcomplete.ui.ktx

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.amaanprobably.scrollbar.ScrollbarDefaults
import io.github.amaanprobably.scrollbar.ScrollbarStyle
import io.github.amaanprobably.scrollbar.ThumbAppearance
import io.github.amaanprobably.scrollbar.ThumbSizing
import io.github.amaanprobably.scrollbar.scrollbar

// TODO Compose: replace with foundation scrollbar once/if they become available
@Composable
fun Modifier.scrollbar(listState: LazyListState, fixedSizing: Boolean = false): Modifier =
    scrollbar(listState, style = defaultScrollbarStyle(fixedSizing))

@Composable
fun Modifier.scrollbar(listState: LazyGridState, fixedSizing: Boolean = false): Modifier =
    scrollbar(listState, style = defaultScrollbarStyle(fixedSizing))

@Composable
fun Modifier.scrollbar(scrollState: ScrollState, fixedSizing: Boolean = false): Modifier =
    scrollbar(scrollState, style = defaultScrollbarStyle(fixedSizing))

@Composable
private fun defaultScrollbarStyle(fixedSizing: Boolean): ScrollbarStyle {
    val thumbColor = MaterialTheme.colors.onSurface.copy(alpha = 0.5f)
    val pressedThumbColor = MaterialTheme.colors.secondary
    return remember(thumbColor, pressedThumbColor) {
        // The thin bar on every platform (already the default on iOS and desktop),
        // with each platform's own sizes.
        ScrollbarDefaults.style(
            thumbSizing = if (fixedSizing) ThumbSizing.Fixed() else ThumbSizing.Proportional(),
            thumbAppearance = ThumbAppearance.Bar,
            thumbColor = thumbColor,
            pressedThumbColor = pressedThumbColor,
        )
    }
}
