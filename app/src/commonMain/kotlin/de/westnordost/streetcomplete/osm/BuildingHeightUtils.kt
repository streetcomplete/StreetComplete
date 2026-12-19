package de.westnordost.streetcomplete.osm

import de.westnordost.streetcomplete.data.elementfilter.withOptionalLengthUnitToDoubleOrNull

/** Estimate a building's total height (including roof) in meters from OSM tags.
 *  Uses `height`, or 3 m per `building:levels` plus [estimateRoofHeight]. */
fun estimateBuildingHeight(tags: Map<String, String>): Float? {
    val height = tags["height"]?.withOptionalLengthUnitToDoubleOrNull()?.toFloat()
    if (height != null) return height

    val buildingLevels = tags["building:levels"]?.toIntOrNull() ?: return null
    val roofHeight = estimateRoofHeight(tags) ?: 0f

    return buildingLevels * 3f + roofHeight
}

/** Estimate a building's base height above ground in meters from `min_height` or
 *  `building:min_level` (3 m per level). */
fun estimateMinBuildingHeight(tags: Map<String, String>): Float? {
    val minHeight = tags["min_height"]?.withOptionalLengthUnitToDoubleOrNull()?.toFloat()
    if (minHeight != null) return minHeight

    val minBuildingLevel = tags["building:min_level"]?.toIntOrNull() ?: return null
    return (minBuildingLevel * 3).toFloat()
}

/** Estimate a building's roof height in meters from OSM tags, or null if flat/unknown.
 *  Uses `roof:height`, then `roof:levels` (2 m per level). Non-flat `roof:shape` add a bit,
 *  because even when the roof does not have a full level, it'll have its determined shape */
private fun estimateRoofHeight(tags: Map<String, String>): Float? {
    val roofHeight = tags["roof:height"]?.withOptionalLengthUnitToDoubleOrNull()?.toFloat()
    if (roofHeight != null && roofHeight >= 0f) return roofHeight

    // we only accept full roof levels
    val roofLevels = tags["roof:levels"]?.toIntOrNull()?.takeIf { it >= 0 }
    val roofShape = tags["roof:shape"]
    val roofShapeHeight = if (roofShape != null && roofShape != "flat") 0.5f else null

    return if (roofLevels != null) {
        roofLevels * 2f + (roofShapeHeight ?: 0f)
    } else if (roofShapeHeight != null) {
        roofShapeHeight
    } else {
        null
    }
}
