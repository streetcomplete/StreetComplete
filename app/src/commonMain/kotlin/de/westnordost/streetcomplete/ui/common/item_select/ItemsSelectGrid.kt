package de.westnordost.streetcomplete.ui.common.item_select

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridConfigurationScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.ui.ktx.selectionFrame

/** Vertical grid of items that can each be selected */
@Composable
fun <I> ItemsSelectGrid(
    config: GridConfigurationScope.() -> Unit,
    items: List<I>,
    selectedItems: Set<I>,
    onSelect: (item: I, selected: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: I) -> Unit,
) {
    Grid(
        config = {
            gap(4.dp)
            config()
        },
        modifier = modifier
    ) {
        for (item in items) {
            val isSelected = item in selectedItems
            Box(
                modifier = Modifier
                    .selectionFrame(isSelected)
                    .toggleable(isSelected) { onSelect(item, it) },
                contentAlignment = Alignment.Center,
            ) {
                itemContent(item)
            }
        }
    }
}
