package de.westnordost.streetcomplete.osm

import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.mapdata.Node
import de.westnordost.streetcomplete.data.osm.mapdata.Relation
import de.westnordost.streetcomplete.data.osm.mapdata.Way
import de.westnordost.streetcomplete.quests.existence.isThingWhoseExistenceIsResurveyed
import de.westnordost.streetcomplete.osm.places.isPlaceOrDisusedPlace
import de.westnordost.streetcomplete.util.ktx.systemTimeNow
import de.westnordost.streetcomplete.util.ktx.toLocalDate
import kotlinx.datetime.LocalDate

/** Returns all the known keys used for recording the date at which the tag with the given key
 *  should be checked again. */
fun getLastCheckDateKeys(key: String): Sequence<String> = sequenceOf(
    "$key:check_date", "check_date:$key",
    "$key:lastcheck", "lastcheck:$key",
    "$key:last_checked", "last_checked:$key"
)

/** Known keys for check date (whole element) */
val LAST_CHECK_DATE_KEYS = listOf(
    "check_date",
    "lastcheck",
    "last_checked",
    "survey:date",
    "survey_date"
)

/** This date as a check date string, e.g. 2024-12-06 */
fun LocalDate.toCheckDateString(): String = this.toString()

/** Current timestamp as check date string, e.g. 2024-12-06 */
fun nowAsCheckDateString(): String = systemTimeNow().toLocalDate().toCheckDateString()

/** Try to parse this string as a check date. Returns `null` if it cannot be parsed as that. */
fun String.toCheckDate(): LocalDate? {
    val groups = OSM_CHECK_DATE_REGEX.matchEntire(this)?.groupValues ?: return null
    val year = groups[1].toIntOrNull() ?: return null
    val month = groups[2].toIntOrNull() ?: return null
    val day = groups[3].toIntOrNull() ?: 1

    return try {
        LocalDate(year, month, day)
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** adds or modifies the given tag and adds the check date tag to today. */
fun Tags.updateWithCheckDate(key: String, value: String) {
    set(key, value)
    updateCheckDateForKey(key)
}

/** Set/update the check date for the given [key], removing less preferred check date keys. */
fun Tags.updateCheckDateForKey(key: String) {
    setCheckDateForKey(key, systemTimeNow().toLocalDate())
}

/** Set the check date for the given [key], removing less preferred check date keys. */
fun Tags.setCheckDateForKey(key: String, date: LocalDate) {
    removeCheckDatesForKey(key)
    set("$SURVEY_MARK_KEY:$key", date.toCheckDateString())
}

/** Return whether a check date is set for the given [key] */
fun Tags.hasCheckDateForKey(key: String): Boolean =
    getLastCheckDateKeys(key).any { get(it) != null }

/** Delete [key] and associated check date(s) */
fun Tags.removeWithCheckDate(key: String) {
    remove(key)
    removeCheckDatesForKey(key)
}

/** Delete any check date keys for the given [key] */
fun Tags.removeCheckDatesForKey(key: String) {
    getLastCheckDateKeys(key).forEach { remove(it) }
}

/** Set/update solely the check date for the entire item to today, this also removes other less
 *  preferred check date keys for the entire item. */
fun Tags.updateCheckDate() {
    setCheckDate(systemTimeNow().toLocalDate())
}

/** Update the check date if the element is a thing or place whose existence is resurveyed. */
fun Element.updateCheckDateForExistence(tags: Tags) {
    val updatedElement = when (this) {
        is Node -> copy(tags = tags)
        is Way -> copy(tags = tags)
        is Relation -> copy(tags = tags)
    }
    if (tags.hasCheckDate() ||
        updatedElement.isThingWhoseExistenceIsResurveyed() ||
        updatedElement.isPlaceOrDisusedPlace()
    ) {
        tags.updateCheckDate()
    }
}

/** Set the check date to the given [date] */
fun Tags.setCheckDate(date: LocalDate) {
    removeCheckDates()
    set(SURVEY_MARK_KEY, date.toCheckDateString())
}

/** Return whether any check dates are set */
fun Tags.hasCheckDate(): Boolean =
    LAST_CHECK_DATE_KEYS.any { get(it) != null }

/** Delete any check date for the entire item */
fun Tags.removeCheckDates() {
    LAST_CHECK_DATE_KEYS.forEach { remove(it) }
}

/** Date format of the tags used for recording the date at which the element or tag with the given
 *  key should be checked again. Accepted date formats: 2000-11-11 but also 2000-11 */
private val OSM_CHECK_DATE_REGEX = Regex("([0-9]{4})-([0-9]{2})(?:-([0-9]{2}))?")

/** OSM key used by StreetComplete to mark that something has been checked */
const val SURVEY_MARK_KEY = "check_date"
