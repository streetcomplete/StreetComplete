package de.westnordost.streetcomplete.ui.common.item_select

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridConfigurationScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.ui.ktx.selectionFrame

/** Vertical grid of items where one item can be selected */
@Composable
fun <I> ItemSelectGrid(
    config: GridConfigurationScope.() -> Unit,
    items: List<I>,
    selectedItem: I?,
    onSelect: (item: I?) -> Unit,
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
            val isSelected = item == selectedItem
            Box(
                modifier = Modifier
                    .selectionFrame(isSelected)
                    .selectable(isSelected) { onSelect(if (isSelected) null else item) },
                contentAlignment = Alignment.Center,
            ) {
                itemContent(item)
            }
        }
    }
}
