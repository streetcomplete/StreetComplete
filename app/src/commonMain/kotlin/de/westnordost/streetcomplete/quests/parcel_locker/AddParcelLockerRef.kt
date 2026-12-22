package de.westnordost.streetcomplete.quests.parcel_locker

import androidx.compose.runtime.Composable
import de.westnordost.streetcomplete.data.meta.CountryInfo
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.osmquests.OsmFilterQuestType
import de.westnordost.streetcomplete.data.osm.osmquests.QuestAction
import de.westnordost.streetcomplete.data.user.achievements.EditTypeAchievement
import de.westnordost.streetcomplete.osm.Tags
import de.westnordost.streetcomplete.resources.*
import org.jetbrains.compose.resources.stringResource

class AddParcelLockerRef : OsmFilterQuestType<String>() {

    data class ParcelStationOperator(
        val valueFilter: Regex,
        val filters: List<Pair<String, String>>,
        val allowLetters : Boolean = false
    )

    val operators = listOf(
        ParcelStationOperator( // International
            valueFilter = Regex(""".*[^0-9].*"""), // At least one non-numeric character
            filters = listOf(
                Pair("brand", "Amazon Locker"),
                Pair("brand:wikidata", "Q16974764"),
                Pair("operator", "Amazon")
            ),
            allowLetters = true
        ),
        ParcelStationOperator( // Germany
            valueFilter = Regex("""^[1-9][0-9]{2}$"""), // 3-digit number
            filters = listOf(
                Pair("brand", "DHL Packstation"),
                Pair("operator", "DHL"),
                Pair("operator:wikidata", "Q489815"),
                Pair("brand:wikidata", "Q1766703")
            )
        ),
        ParcelStationOperator( // Denmark
            valueFilter = Regex("""^[0-9]{3,4}$"""), // 3 to 4-digit number
            filters = listOf(
                Pair("brand", "Pakkeboksen"),
                Pair("operator", "PostNord Danmark"),
                Pair("operator:wikidata", "Q1334647"),
                Pair("brand:wikidata", "Q12309164")
            )
        ),
        ParcelStationOperator( // Luxembourg
            valueFilter = Regex("""^0[0-9]{3}$"""), // 4-digit number with leading 0
            filters = listOf(
                Pair("brand", "PackUp"),
                Pair("operator", "POST Luxembourg"),
                Pair("brand:wikidata", "Q1570910")
            )
        ),
        ParcelStationOperator( // Ukraine
            valueFilter = Regex("""^[0-9]{1,5}$"""), // 1 to 5-digit number
            filters = listOf(
                Pair("brand", "Нова Пошта"),
                Pair("operator", "Нова Пошта"),
                Pair("brand:wikidata", "Q12133863")
            )
        ),
        ParcelStationOperator( // Bulgaria
            valueFilter = Regex("""^[1-9][0-9]{3}$"""), // 4-digit number
            filters = listOf(
                Pair("brand", "Speedy"),
                Pair("brand:wikidata", "Q131312685"),
                Pair("operator", "Speedy")
            )
        )
    )

    fun getOperator(tags: Map<String, String>): ParcelStationOperator? = operators.firstOrNull { operator ->
        operator.filters.any { filter -> tags[filter.first] == filter.second }
    }

    override val elementFilter = """
        nodes with
          amenity = parcel_locker
          and !name and !ref and noref != yes and ref:signed != no and !~"ref:.*"
          and (
            ${operators.flatMap { it.filters }.joinToString(" or ") { "${it.first} = \"${it.second}\"" }}
          )
    """
    override val changesetComment = "Determine parcel locker refs"
    override val wikiLink = "Key:ref"
    override val icon = Res.drawable.quest_parcel_locker_id
    override val title = Res.string.quest_parcel_locker_title
    override val achievements = listOf(EditTypeAchievement.POSTMAN)

    @Composable
    override fun Form(on: (QuestAction<String>) -> Unit, element: Element, geometry: ElementGeometry, countryInfo: CountryInfo) {
        AddParcelLockerRefForm(
            on,
            getOperator(element.tags),
            title = stringResource(
                if (getOperator(element.tags)?.allowLetters ?: true) {
                    Res.string.quest_parcel_locker_title
                } else {
                    Res.string.quest_genericRef_title
                }
            ),
        )
    }

    override fun applyAnswerTo(answer: String, tags: Tags, geometry: ElementGeometry, timestampEdited: Long) {
        tags["ref"] = answer
    }
}
