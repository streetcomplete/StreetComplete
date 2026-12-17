package de.westnordost.streetcomplete.overlays.buildings

import androidx.compose.runtime.Composable
import de.westnordost.streetcomplete.data.meta.CountryInfo
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.mapdata.MapDataWithGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.filter
import de.westnordost.streetcomplete.data.overlays.Overlay
import de.westnordost.streetcomplete.data.overlays.OverlayAction
import de.westnordost.streetcomplete.data.overlays.OverlayColor
import de.westnordost.streetcomplete.data.overlays.OverlayStyle
import de.westnordost.streetcomplete.data.user.achievements.EditTypeAchievement.BUILDING
import de.westnordost.streetcomplete.osm.building.BuildingStatus
import de.westnordost.streetcomplete.osm.building.BuildingType
import de.westnordost.streetcomplete.osm.building.BuildingType.*
import de.westnordost.streetcomplete.osm.building.BuildingLifecycle.*
import de.westnordost.streetcomplete.osm.building.OTHER_KEYS_POTENTIALLY_DESCRIBING_BUILDING_TYPE
import de.westnordost.streetcomplete.osm.building.createBuildingTypeAndStatus
import de.westnordost.streetcomplete.osm.building.icon
import de.westnordost.streetcomplete.osm.estimateBuildingHeight
import de.westnordost.streetcomplete.osm.estimateMinBuildingHeight
import de.westnordost.streetcomplete.osm.estimateRoofHeight
import de.westnordost.streetcomplete.osm.parseRoofDirection
import de.westnordost.streetcomplete.quests.building_type.AddBuildingType
import de.westnordost.streetcomplete.resources.*

class BuildingsOverlay : Overlay {

    override val title = Res.string.overlay_buildings
    override val icon = Res.drawable.quest_building
    override val changesetComment = "Survey buildings"
    override val wikiLink = "Key:building"
    override val achievements = listOf(BUILDING)
    override val hidesQuestTypes = setOf(AddBuildingType::class.simpleName!!)

    override fun getStyledElements(mapData: MapDataWithGeometry) = mapData.filter(
        """
            ways, relations with
              (
                building and building !~ no|entrance
                or historic ~ monument|ship|wreck
                or man_made ~ ${listOf(
                  "antenna",
                  "chimney",
                  "cooling_tower",
                  "communications_tower",
                  "gasometer",
                  "lighthouse",
                  "obelisk",
                  "silo",
                  "storage_tank",
                  "stupa",
                  "telescope",
                  "tower",
                  "watermill",
                  "water_tower",
                  "windmill",
                ).joinToString("|")}
              )
        """)
        .map { element ->
            val buildingAndStatus = createBuildingTypeAndStatus(element.tags)
            val building = buildingAndStatus.type
            val status = buildingAndStatus.status

            // main (fill) color should be building's current use
            val color = status?.color
                ?: building?.color
                ?: if (isBuildingTypeMissing(element.tags)) OverlayColor.Red else OverlayColor.Invisible

            val height = estimateBuildingHeight(element.tags)
            val minHeight = if (height != null) estimateMinBuildingHeight(element.tags) else null
            val roofShape = if (height != null) element.tags["roof:shape"]?.takeIf { it != "flat" } else null
            val roofHeight = if (roofShape != null) estimateRoofHeight(element.tags) else null
            val roofDirection = if (roofShape != null) parseRoofDirection(element.tags) else null
            // optional outline color should be the building's original use (reflecting the facade
            // of the building)
            val outlineColor = if (status != null) building?.color else null

            element to OverlayStyle.Polygon(
                color = color,
                outline = outlineColor,
                icon = status?.icon ?: building?.icon,
                height = height,
                minHeight = minHeight,
                roofShape = roofShape,
                roofHeight = roofHeight,
                roofDirection = roofDirection,
            )
        }

    @Composable
    override fun Form(
        on: (OverlayAction) -> Unit,
        element: Element?,
        geometry: ElementGeometry,
        countryInfo: CountryInfo,
    ) {
        requireNotNull(element)
        BuildingsOverlayForm(on, element)
    }

    private val BuildingType.color get() = when (this) {
        // ~detached homes
        DETACHED, SEMI_DETACHED, HOUSEBOAT, BUNGALOW, STATIC_CARAVAN, HUT, FARM, -> // 10%
            OverlayColor.Blue

        // ~non-detached homes
        HOUSE, DORMITORY, APARTMENTS, TERRACE, TERRACED_HOUSE -> // 52%
            OverlayColor.Sky

        // unspecified residential
        RESIDENTIAL, -> // 12%
            OverlayColor.Cyan

        // parking, sheds, outbuildings in general...
        OUTBUILDING, CARPORT, GARAGE, GARAGES, SHED, BOATHOUSE, SERVICE, ALLOTMENT_HOUSE,
        TENT, CONTAINER, GUARDHOUSE, -> // 11%
            OverlayColor.Lime

        // commercial, industrial, farm buildings
        COMMERCIAL, KIOSK, RETAIL, OFFICE, BRIDGE, HOTEL, PARKING,
        INDUSTRIAL, WAREHOUSE, HANGAR, STORAGE_TANK,
        FARM_AUXILIARY, SILO, GREENHOUSE,
        ROOF -> // 5%
            OverlayColor.Gold

        // amenity buildings
        TRAIN_STATION, TRANSPORTATION,
        CIVIC, GOVERNMENT, FIRE_STATION, HOSPITAL,
        KINDERGARTEN, SCHOOL, COLLEGE, UNIVERSITY, SPORTS_CENTRE, STADIUM, GRANDSTAND,
        RELIGIOUS, CHURCH, CHAPEL, CATHEDRAL, MOSQUE, TEMPLE, PAGODA, SYNAGOGUE, SHRINE,
        TOILETS, -> // 2%
            OverlayColor.Orange

        // other/special
        BUNKER, TOMB, TOWER,
        UNSUPPORTED ->
            OverlayColor.Purple
    }

    private val BuildingStatus.color get() = when (this) {
        CONSTRUCTION, DISUSED, ABANDONED, RUINS -> OverlayColor.Purple
        is BuildingType -> color
    }

    private fun isBuildingTypeMissing(tags: Map<String, String>): Boolean =
        !OTHER_KEYS_POTENTIALLY_DESCRIBING_BUILDING_TYPE.any { it in tags }
}
