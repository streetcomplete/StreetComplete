package de.westnordost.streetcomplete.quests.existence

import de.westnordost.streetcomplete.testutils.feature
import de.westnordost.streetcomplete.testutils.node
import de.westnordost.streetcomplete.util.ktx.nowAsEpochMilliseconds
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckExistenceTest {
    private val questType = CheckExistence { element ->
        if (element.tags["amenity"] == "telephone") feature() else null
    }

    @Test
    fun `isApplicableTo returns false for known places with recently edited amenity=telephone`() {
        assertFalse(
            questType.isApplicableTo(
                node(
                    tags = mapOf(
                        "amenity" to "telephone",
                    ), timestamp = nowAsEpochMilliseconds()
                )
            )
        )
    }

    @Test
    fun `isApplicableTo returns true for known places with old amenity=telephone`() {
        val millisecondsFor800Days: Long = 1000L * 60 * 60 * 24 * 800
        assertTrue(
            questType.isApplicableTo(
                node(
                    tags = mapOf(
                        "amenity" to "telephone",
                    ), timestamp = nowAsEpochMilliseconds() - millisecondsFor800Days
                )
            )
        )
    }

    @Test
    fun isThingWhoseExistenceIsResurveyed() {
        assertTrue(node(tags = mapOf("amenity" to "telephone")).isThingWhoseExistenceIsResurveyed())
        assertFalse(node(tags = mapOf("natural" to "tree")).isThingWhoseExistenceIsResurveyed())
    }
}
