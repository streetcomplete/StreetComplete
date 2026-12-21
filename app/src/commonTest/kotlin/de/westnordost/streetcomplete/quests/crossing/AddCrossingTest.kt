package de.westnordost.streetcomplete.quests.crossing

import de.westnordost.streetcomplete.data.osm.edits.update_tags.StringMapEntryAdd
import de.westnordost.streetcomplete.data.osm.edits.update_tags.StringMapEntryDelete
import de.westnordost.streetcomplete.testutils.TestMapDataWithGeometry
import de.westnordost.streetcomplete.testutils.node
import de.westnordost.streetcomplete.testutils.p
import de.westnordost.streetcomplete.testutils.way
import de.westnordost.streetcomplete.quests.answerApplied
import de.westnordost.streetcomplete.quests.answerAppliedTo
import de.westnordost.streetcomplete.quests.crossing.CrossingAnswer.INFORMAL
import de.westnordost.streetcomplete.quests.crossing.CrossingAnswer.PROHIBITED
import de.westnordost.streetcomplete.quests.crossing.CrossingAnswer.YES
import kotlin.test.Test
import kotlin.test.assertEquals

class AddCrossingTest {
    private val questType = AddCrossing()

    @Test fun `free-floating nodes do not count`() {
        val mapData = TestMapDataWithGeometry(listOf(
            node(1)
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    /*
        ══╪══
     */
    @Test fun `simple crossing counts`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(shared, questType.getApplicableElements(mapData).toList().single())
    }

    /*
        ══╪══
     */
    @Test fun `simple crossing with tags on node is skipped`() {
        val shared = node(2, p(0.0, 0.0), tags = mapOf("anything" to "whatever"))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    /*
        ═══╡
     */
    @Test fun `crossing road on end node does not count`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    /*
        ══╧══
     */
    @Test fun `crossing footway on end node does not count`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    /*
        ══╪══ (4 ways)
     */
    @Test fun `crossing with ways split at shared node counts`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(3, 2), tags = mapOf("highway" to "unclassified")),
            way(3, nodes = listOf(4, 2), tags = mapOf("highway" to "footway")),
            way(4, nodes = listOf(2, 5), tags = mapOf("highway" to "footway"))
        ))
        assertEquals(shared, questType.getApplicableElements(mapData).toList().single())
    }

    /*
        │ ╱
        │❬
        │ ╲
     */
    @Test fun `touching but not crossing footway does not count`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(-1.0, +1.0)), // <--
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    /*
        │ ╱
        │❬
        │ ╲
     */
    @Test fun `touching but not crossing road does not count`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(1.0, -1.0)), // <--
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    /*
           │ ╱
        ───│❬────
           │ ╲
     */
    @Test fun `one of several footways crosses the road counts`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(-1.0, +1.0)),
            node(6, p(-1.0, -1.0)),
            node(7, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2), tags = mapOf("highway" to "footway")),
            way(3, nodes = listOf(5, 2), tags = mapOf("highway" to "footway")),
            way(4, nodes = listOf(6, 2), tags = mapOf("highway" to "footway")),
            way(5, nodes = listOf(7, 2), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(shared, questType.getApplicableElements(mapData).toList().single())
    }

    /*
          ║
        ══╬══
        ╱ ║ ╲
     */
    @Test fun `one footway crossing any of the roads count`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            node(6, p(-1.0, -1.0)),
            node(7, p(-1.0, +1.0)),
            way(1, nodes = listOf(1, 2, 3), tags = mapOf("highway" to "unclassified")),
            way(2, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "unclassified")),
            way(3, nodes = listOf(6, 2, 7), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(shared, questType.getApplicableElements(mapData).toList().single())
    }

    @Test fun `crossing at likely transition point between sidewalk-tagging-schemes do not count`() {
        val shared = node(2, p(0.0, 0.0))
        val mapData = TestMapDataWithGeometry(listOf(
            node(1, p(0.0, -1.0)),
            shared,
            node(3, p(0.0, +1.0)),
            node(4, p(-1.0, 0.0)),
            node(5, p(+1.0, 0.0)),
            way(1, nodes = listOf(1, 2), tags = mapOf("highway" to "unclassified", "sidewalk" to "both")),
            way(2, nodes = listOf(3, 2), tags = mapOf("highway" to "unclassified")),
            way(3, nodes = listOf(4, 2, 5), tags = mapOf("highway" to "footway")),
        ))
        assertEquals(0, questType.getApplicableElements(mapData).toList().size)
    }

    @Test fun `yes answer sets highway crossing and removes crossing tag`() {
        assertEquals(
            setOf(
                StringMapEntryAdd("highway", "crossing"),
                StringMapEntryDelete("crossing", "informal")
            ),
            questType.answerAppliedTo(YES, mapOf("crossing" to "informal"))
        )
    }

    @Test fun `prohibited answer sets crossing no and removes highway crossing`() {
        assertEquals(
            setOf(
                StringMapEntryAdd("crossing", "no"),
                StringMapEntryDelete("highway", "crossing")
            ),
            questType.answerAppliedTo(PROHIBITED, mapOf("highway" to "crossing"))
        )
    }
}
