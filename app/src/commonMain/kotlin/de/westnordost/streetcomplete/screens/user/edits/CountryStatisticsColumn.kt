package de.westnordost.streetcomplete.screens.user.edits

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.westnordost.streetcomplete.data.flags.FlagAlignment
import de.westnordost.streetcomplete.data.flags.FlagAlignments
import de.westnordost.streetcomplete.data.user.statistics.CountryStatistics
import de.westnordost.streetcomplete.ui.ktx.scrollbar
import de.westnordost.streetcomplete.ui.theme.GrassGreen

/** Simple bar chart of solved quests by country */
@Composable
fun CountryStatisticsColumn(
    statistics: List<CountryStatistics>,
    flagAlignments: FlagAlignments,
    isCurrentWeek: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    var showInfo by remember { mutableStateOf<CountryStatistics?>(null) }

    val listState = rememberLazyListState()

    val countUpAnim = remember(statistics) { Animatable(0f) }
    LaunchedEffect(statistics) {
        countUpAnim.animateTo(1f, tween(2000))
    }

    // list is sorted by largest count descending
    val maxCount = statistics.firstOrNull()?.count ?: 0
    LazyColumn(
        contentPadding = contentPadding,
        state = listState,
        modifier = modifier.scrollbar(listState),
    ) {
        items(statistics) { item ->
            BarChartRow(
                title = {
                    CircularFlag(
                        countryCode = item.countryCode,
                        flagAlignment = flagAlignments[item.countryCode] ?: FlagAlignment.Center,
                        modifier = Modifier.size(48.dp)
                    )
                },
                count = item.count * countUpAnim.value,
                maxCount = maxCount,
                modifier = Modifier
                    .clickable { showInfo = item }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                color = Color.GrassGreen,
            )
        }
    }

    showInfo?.let { country ->
        CountryDialog(
            countryCode = country.countryCode,
            rank = country.rank,
            isCurrentWeek = isCurrentWeek,
            onDismissRequest = { showInfo = null }
        )
    }
}
