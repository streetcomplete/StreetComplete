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
 *  Uses `roof:height`, then `roof:levels` (2 m per level), or falls back to 3 m when a non-flat
 *  `roof:shape` is tagged — both to add roof height on top of `building:levels` and to avoid
 *  MapLibre's footprint-width auto-pitch collapsing eaves to the ground on wide buildings. */
fun estimateRoofHeight(tags: Map<String, String>): Float? {
    val roofHeight = tags["roof:height"]?.withOptionalLengthUnitToDoubleOrNull()?.toFloat()
    if (roofHeight != null && roofHeight >= 0f) return roofHeight

    val roofLevels = tags["roof:levels"]?.toFloatOrNull()
    if (roofLevels != null && roofLevels > 0f) return roofLevels * 2f

    val roofShape = tags["roof:shape"]
    if (roofShape != null && roofShape != "flat") return DEFAULT_ROOF_HEIGHT

    return null
}

private const val DEFAULT_ROOF_HEIGHT = 3f

/** Parse OSM `roof:direction` (numeric degrees or 16-point cardinal direction) into `[0, 360)`. */
fun parseRoofDirection(tags: Map<String, String>): Float? {
    val raw = tags["roof:direction"]?.trim() ?: return null
    raw.toFloatOrNull()?.takeIf { it.isFinite() }?.let { degrees ->
        return ((degrees % 360f) + 360f) % 360f
    }
    return CARDINAL_DIRECTIONS[raw.uppercase()]
}

private val CARDINAL_DIRECTIONS = mapOf(
    "N" to 0f,
    "NNE" to 22.5f,
    "NE" to 45f,
    "ENE" to 67.5f,
    "E" to 90f,
    "ESE" to 112.5f,
    "SE" to 135f,
    "SSE" to 157.5f,
    "S" to 180f,
    "SSW" to 202.5f,
    "SW" to 225f,
    "WSW" to 247.5f,
    "W" to 270f,
    "WNW" to 292.5f,
    "NW" to 315f,
    "NNW" to 337.5f,
)
