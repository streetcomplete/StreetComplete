package de.westnordost.streetcomplete.quests.construction

import androidx.compose.runtime.Composable
import de.westnordost.streetcomplete.data.meta.CountryInfo
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.osmquests.OsmFilterQuestType
import de.westnordost.streetcomplete.data.osm.osmquests.QuestAction
import de.westnordost.streetcomplete.data.user.achievements.EditTypeAchievement.CAR
import de.westnordost.streetcomplete.osm.ALL_ROADS
import de.westnordost.streetcomplete.osm.Tags
import de.westnordost.streetcomplete.osm.toCheckDateString
import de.westnordost.streetcomplete.osm.updateCheckDate
import de.westnordost.streetcomplete.resources.*
import org.jetbrains.compose.resources.stringResource

class MarkCompletedHighwayConstruction : OsmFilterQuestType<CompletedConstructionAnswer>() {

    override val elementFilter = """
        ways with
          (highway = construction or highway and construction = minor)
          and (!opening_date or opening_date < today)
          and older today -2 weeks
          and access !~ no|private
    """
    /*
    Don't ask for `access=no` because when the user answers that the construction is done (#7420):

    1. removing the `access` key may damage the data in cases where the completed road actually
       should also be tagged with that, e.g. bus-only ways (`access=no` + `psv=designated`)

    2. not touching the `access` key may leave behind incorrect data just as well, when the previous
       user added `access=no` just to denote that the road is not accessible during construction
    */

    override val changesetComment = "Determine whether road construction is now completed"
    override val wikiLink = "Tag:highway=construction"
    override val icon = Res.drawable.quest_road_construction
    override val title = Res.string.quest_construction_road_title
    override val hasMarkersAtEnds = true
    override val achievements = listOf(CAR)

    @Composable
    override fun Form(on: (QuestAction<CompletedConstructionAnswer>) -> Unit, element: Element, geometry: ElementGeometry, countryInfo: CountryInfo) {
        MarkCompletedConstructionForm(
            title = stringResource(
                when (element.tags["construction"]) {
                    "minor" -> Res.string.quest_construction_minor_title
                    /*
                      Alternative could be "Is this construction finished?" and just display the feature
                      name (e.g. "cycleway under construction") of the element above, but there are no iD
                      presets for "highway=construction + construction=*" so such road would just be named
                      "Road closed". Hence, keeping this (for now).
                     */
                    in ALL_ROADS -> Res.string.quest_construction_road_title
                    "cycleway" -> Res.string.quest_construction_cycleway_title
                    "footway" -> Res.string.quest_construction_footway_title
                    "steps" -> Res.string.quest_construction_steps_title
                    else -> Res.string.quest_construction_generic_title
                }
            ),
            on = on,
        )
    }

    override fun applyAnswerTo(answer: CompletedConstructionAnswer, tags: Tags, geometry: ElementGeometry, timestampEdited: Long) {
        when (answer) {
            is OpeningDate -> {
                tags["opening_date"] = answer.date.toCheckDateString()
            }
            is ConstructionState -> {
                if (answer.value) {
                    // construction = minor has a special meaning: it is tagged *additionally to*
                    // the normal highway tag, because it denotes just minor construction works,
                    // i.e. road is not closed (completely) while the roadwork is done
                    if (tags["construction"] != "minor") {
                        tags["highway"] = tags["construction"] ?: "road"
                    }
                    removeTagsDescribingConstruction(tags)
                } else {
                    tags.updateCheckDate()
                }
            }
        }
    }
}
