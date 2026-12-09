package de.westnordost.streetcomplete.quests.existence

import androidx.compose.runtime.Composable
import de.westnordost.osmfeatures.Feature
import de.westnordost.streetcomplete.data.elementfilter.toElementFilterExpression
import de.westnordost.streetcomplete.data.meta.CountryInfo
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.mapdata.MapDataWithGeometry
import de.westnordost.streetcomplete.data.osm.osmquests.Action
import de.westnordost.streetcomplete.data.osm.osmquests.Answer
import de.westnordost.streetcomplete.data.osm.osmquests.OsmElementQuestType
import de.westnordost.streetcomplete.data.osm.osmquests.QuestAction
import de.westnordost.streetcomplete.data.user.achievements.EditTypeAchievement.CITIZEN
import de.westnordost.streetcomplete.data.user.achievements.EditTypeAchievement.OUTDOORS
import de.westnordost.streetcomplete.osm.LAST_CHECK_DATE_KEYS
import de.westnordost.streetcomplete.osm.Tags
import de.westnordost.streetcomplete.osm.updateCheckDate
import de.westnordost.streetcomplete.resources.*
import de.westnordost.streetcomplete.ui.common.quest.AnswerItem
import de.westnordost.streetcomplete.ui.common.quest.QuestForm
import de.westnordost.streetcomplete.util.ktx.containsAll
import org.jetbrains.compose.resources.stringResource

/** map of interval in years to resurvey elements with the given tags */
private val RESURVEY_FILTER_BY_YEARS = listOf(
    2 to """
        amenity ~ atm|telephone|parcel_locker|public_bookcase|give_box|photo_booth
        or amenity = vending_machine and vending !~ fuel|parking_tickets|public_transport_tickets
        or barrier = log
    """,
    // post_box is in 4 years category so that postbox collection times is asked instead more often
    4 to """
        amenity ~ clock|post_box|bbq|car_sharing|ticket_validator|bicycle_repair_station|vacuum_cleaner
        or leisure ~ firepit|fitness_station|picnic_table
        or (leisure = pitch and sport ~ table_tennis|chess|table_soccer|teqball)
        or amenity = grit_bin and seasonal = no
        or amenity = vending_machine and vending ~ parking_tickets|public_transport_tickets
        or tourism = information and information ~ board|terminal|map
        or advertising ~ column|board|poster_box
        or (highway = emergency_access_point or emergency = access_point) and ref
        or highway = hitchhiking
        or emergency ~ life_ring|phone
        or emergency = defibrillator and (indoor = no or access = yes)
        or (
            man_made = surveillance
            and surveillance:type = camera
            and surveillance ~ outdoor|public
            and !highway
        )
    """,
    6 to """
        amenity ~ bench|lounger|waste_basket|toilets|shower|drinking_water|baby_hatch|luggage_locker|water_point|water_tap|sanitary_dump_station|charging_station
        or amenity = recycling and recycling_type = container
        or man_made = planter
        or water_way ~ sanitary_dump_station|water_point|fuel
    """,
    // bicycle parkings, motorcycle parkings have capacity quests asked every few years already, so
    // if it's gone now, it will be noticed that way. But some users disable this quests as spammy
    // or boring or unimportant, so asking about this anyway would be a good idea.
    10 to """
        amenity ~ bicycle_parking|motorcycle_parking|taxi|shelter
        or leisure = bird_hide
    """,
    // traffic_calming = table is often used as a property of a crossing: we don't want the app
    // to delete the crossing if the table is not there anymore, so exclude that
    14 to """
        traffic_calming ~ bump|mini_bumps|hump|cushion|rumble_strip|dip|double_dip
        or traffic_calming = table and !highway and !crossing
    """
)

/** Return whether its existence is resurveyed every X years in the CheckExistence quest */
fun Element.isThingWhoseExistenceIsResurveyed(): Boolean =
    THINGS_RESURVEY_FILTER.matches(this)

private val THINGS_RESURVEY_FILTER = (
    "nodes, ways, relations with " +
    RESURVEY_FILTER_BY_YEARS.joinToString(" or ") { it.second }
).toElementFilterExpression()

class CheckExistence(
    private val getFeature: (Element) -> Feature?
) : OsmElementQuestType<Unit> {

    private val nodesFilter by lazy { """
        nodes with
          (${RESURVEY_FILTER_BY_YEARS.joinToString(" or ") { (years, filter) ->
            "(($filter) and (${lastChecked(years)}))"
          }})
          and access !~ no|private
          and (!seasonal or seasonal = no)
          and (!intermittent or intermittent = no)
          and (!permanent or permanent != yes)
          and (!heritage or heritage = no)
          and !listed_status
    """.toElementFilterExpression() }

    override val changesetComment = "Survey if places still exist"
    override val wikiLink: String? = null
    override val icon = Res.drawable.quest_check
    override val title = Res.string.quest_existence_title2
    override val achievements = listOf(CITIZEN, OUTDOORS)

    override fun getApplicableElements(mapData: MapDataWithGeometry): Iterable<Element> =
        mapData.filter { isApplicableTo(it) }

    override fun isApplicableTo(element: Element) =
        nodesFilter.matches(element) && getFeature(element) != null

    override fun getHighlightedElements(element: Element, mapData: MapDataWithGeometry): Sequence<Element> {
        /* put markers for objects that are exactly the same as for which this quest is asking for
           e.g. it's a ticket validator? -> display other ticket validators. Etc. */
        val feature = getFeature(element) ?: return emptySequence()
        return mapData.filter { it.tags.containsAll(feature.tags) }.asSequence()
    }

    @Composable
    override fun Form(on: (QuestAction<Unit>) -> Unit, element: Element, geometry: ElementGeometry, countryInfo: CountryInfo) {
        QuestForm(
            on = on,
            answers = listOf(
                AnswerItem(stringResource(Res.string.quest_generic_hasFeature_no)) { on(Action.DeletePoi) },
                AnswerItem(stringResource(Res.string.quest_generic_hasFeature_yes)) { on(Answer(Unit)) }
            ),
        )
    }

    override fun applyAnswerTo(answer: Unit, tags: Tags, geometry: ElementGeometry, timestampEdited: Long) {
        tags.updateCheckDate()
    }

    private fun lastChecked(yearsAgo: Int): String = """
        older today -$yearsAgo years
        or ${LAST_CHECK_DATE_KEYS.joinToString(" or ") { "$it < today -$yearsAgo years" }}
    """.trimIndent()
}
