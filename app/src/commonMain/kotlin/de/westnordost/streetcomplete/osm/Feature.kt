package de.westnordost.streetcomplete.osm

import de.westnordost.osmfeatures.Feature
import de.westnordost.osmfeatures.GeometryType
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.data.osm.mapdata.Node
import de.westnordost.streetcomplete.data.osm.mapdata.Relation
import de.westnordost.streetcomplete.data.osm.mapdata.Way
import de.westnordost.streetcomplete.osm.places.isDisusedPlace
import de.westnordost.streetcomplete.resources.Res
import de.westnordost.streetcomplete.resources.allDrawableResources
import org.jetbrains.compose.resources.DrawableResource

/** Apply this feature to the given [tags], optionally removing a [previousFeature] first, i.e.
 *  replacing it. By default, sets the check date, set [updateCheckDate] when this is not desired */
fun Feature.applyTo(tags: Tags, previousFeature: Feature? = null, updateCheckDate: Boolean = true) {
    if (previousFeature != null) {
        for ((key, value) in previousFeature.removeTags) {
            if (tags[key] == value) tags.remove(key)
        }
        for (key in previousFeature.removeTagKeys) {
            tags.remove(key)
        }
    }
    for ((key, value) in addTagKeys.associateWith { "yes" } + addTags) {
        if (key !in tags || preserveTags.none { it.containsMatchIn(key) }) {
            tags[key] = value
        }
    }
    if (updateCheckDate || tags.hasCheckDate()) {
        tags.updateCheckDate()
    }
}

/** Return an exemplary element that would match this feature. */
fun Feature.toElement(): Element {
    val allTags = tagKeys.associateWith { "yes" } + tags
    return when {
        GeometryType.POINT in geometry ||
        GeometryType.VERTEX in geometry -> {
            Node(-1L, NULL_ISLAND, allTags)
        }
        GeometryType.LINE in geometry || GeometryType.AREA in geometry -> {
            Way(-1L, NULL_ISLAND_NODES, allTags)
        }
        GeometryType.RELATION in geometry -> {
            Relation(-1L, listOf(), allTags)
        }
        else -> {
            Node(-1L, NULL_ISLAND, allTags)
        }
    }
}

/** return the id of the feature, without any brand stuff */
val Feature.featureId get() = if (isSuggestion) id.substringBeforeLast("/") else id

/** Whether this feature is a subtype of another feature */
fun Feature.isChildOf(other: Feature): Boolean =
    id.startsWith(other.id)

/** return whether the feature has a fixed name which should not be changed */
val Feature.hasFixedName get() =
    addTags.containsKey("name") && preserveTags.none { it.containsMatchIn("name") }
        || isDisusedPlace()

/** Return the drawable resource of this feature's icon, if any */
val Feature.iconDrawableResource: DrawableResource? get() {
    val iconResourceName = icon?.let { "preset_" + it.replace('-', '_') }
    return Res.allDrawableResources[iconResourceName]
}

private val NULL_ISLAND = LatLon(0.0, 0.0)
private val NULL_ISLAND_NODES = listOf(-1L, -2L, -3L, -1L)
