package de.westnordost.streetcomplete.util.ktx

import de.westnordost.osm_opening_hours.model.Rule
import de.westnordost.osm_opening_hours.model.RuleType

fun RuleType.isClosed() =
    this == RuleType.Closed || this == RuleType.Off
