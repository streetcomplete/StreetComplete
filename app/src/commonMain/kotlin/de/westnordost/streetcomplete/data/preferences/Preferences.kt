package de.westnordost.streetcomplete.data.preferences

import androidx.compose.ui.text.intl.Locale
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.SettingsListener
import com.russhwolf.settings.boolean
import com.russhwolf.settings.double
import com.russhwolf.settings.int
import com.russhwolf.settings.long
import com.russhwolf.settings.nullableString
import de.westnordost.streetcomplete.data.messages.Message
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.util.Mockable
import de.westnordost.streetcomplete.util.ktx.putStringOrNull
import kotlinx.datetime.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.reflect.KClass

@Mockable
class Preferences(prefs: ObservableSettings) {
    // RetainedObservableSettings keeps strong references to all active listeners so caller
    // classes don't need to hold them manually. Previously, callers stored listeners in private
    // unread fields to prevent garbage collection, but R8's aggressive code shrinking on Android
    // strips away fields that are never read, causing listeners to be garbage-collected in release
    // builds!!! (see #7448).
    private val prefs: ObservableSettings = RetainedObservableSettings(prefs)
    // we use this here to be able to serialize data structures like BuildingTypeAndStatus
    // which is not possible to serialize with the default method how serialization is handled
    // with polymorphism
    private val json = Json { useArrayPolymorphism = true }

    // application settings
    var locale: Locale?
        set(value) { prefs.putStringOrNull(LANGUAGE_SELECT, value?.toLanguageTag()) }
        get() = prefs.getStringOrNull(LANGUAGE_SELECT)?.let { Locale(it) }

    var theme: Theme
        set(value) { prefs.putString(THEME_SELECT, value.name) }
        get() {
            val value = prefs.getStringOrNull(THEME_SELECT)
            // AUTO setting was removed because as of June 2024, 95% of active installs from
            // google play use an Android where AUTO is deprecated
            return if (value == "AUTO" || value == null) Theme.SYSTEM else Theme.valueOf(value)
        }

    var autosync: Autosync
        set(value) { prefs.putString(AUTOSYNC, value.name) }
        get() = prefs.getStringOrNull(AUTOSYNC)?.let { Autosync.valueOf(it) } ?: DEFAULT_AUTOSYNC

    var keepScreenOn: Boolean by prefs.boolean(KEEP_SCREEN_ON, false)

    var showZoomButtons: Boolean?
        set(value) {
            if (value == null) prefs.remove(SHOW_ZOOM_BUTTONS)
            else prefs.putBoolean(SHOW_ZOOM_BUTTONS, value)
        }
        get() = prefs.getBooleanOrNull(SHOW_ZOOM_BUTTONS)

    var resurveyIntervals: ResurveyIntervals
        set(value) { prefs.putString(RESURVEY_INTERVALS, value.name) }
        get() = prefs.getStringOrNull(RESURVEY_INTERVALS)?.let { ResurveyIntervals.valueOf(it) }
            ?: DEFAULT_RESURVEY_INTERVALS

    var showAllNotes: Boolean by prefs.boolean(SHOW_ALL_NOTES, false)

    fun onLocaleChanged(callback: (Locale?) -> Unit): SettingsListener =
        prefs.addStringOrNullListener(LANGUAGE_SELECT) {
            callback(it?.let { Locale(it) })
        }

    fun onThemeChanged(callback: (Theme) -> Unit): SettingsListener =
        prefs.addStringOrNullListener(THEME_SELECT) {
            callback(it?.let { Theme.valueOf(it) } ?: DEFAULT_THEME)
        }

    fun onAutosyncChanged(callback: (Autosync) -> Unit): SettingsListener =
        prefs.addStringOrNullListener(AUTOSYNC) {
            callback(it?.let { Autosync.valueOf(it) } ?: DEFAULT_AUTOSYNC)
        }

    fun onResurveyIntervalsChanged(callback: (ResurveyIntervals) -> Unit): SettingsListener =
        prefs.addStringOrNullListener(RESURVEY_INTERVALS) {
            callback(it?.let { ResurveyIntervals.valueOf(it) } ?: DEFAULT_RESURVEY_INTERVALS)
        }

    fun onAllShowNotesChanged(callback: (Boolean) -> Unit): SettingsListener =
        prefs.addBooleanListener(SHOW_ALL_NOTES, false, callback)

    fun onKeepScreenOnChanged(callback: (Boolean) -> Unit): SettingsListener =
        prefs.addBooleanListener(KEEP_SCREEN_ON, false, callback)

    fun onShowZoomButtonsChanged(callback: (Boolean?) -> Unit): SettingsListener =
        prefs.addBooleanOrNullListener(SHOW_ZOOM_BUTTONS, callback)

    // login and user
    var userId: Long by prefs.long(OSM_USER_ID, -1)
    var userName: String? by prefs.nullableString(OSM_USER_NAME)
    var userUnreadMessages: Int by prefs.int(OSM_UNREAD_MESSAGES, 0)

    var oAuth2AccessToken: String? by prefs.nullableString(OAUTH2_ACCESS_TOKEN)

    fun clearUserData() {
        prefs.remove(OSM_USER_ID)
        prefs.remove(OSM_USER_NAME)
        prefs.remove(OSM_UNREAD_MESSAGES)
    }

    // map state
    var mapPosition: LatLon
        set(value) {
            prefs.putDouble(MAP_LATITUDE, value.latitude)
            prefs.putDouble(MAP_LONGITUDE, value.longitude)
        }
        get() = LatLon(
            latitude = prefs.getDouble(MAP_LATITUDE, 0.0),
            longitude = prefs.getDouble(MAP_LONGITUDE, 0.0)
        )
    var mapRotation: Double by prefs.double(MAP_ROTATION, 0.0)
    var mapTilt: Double by prefs.double(MAP_TILT, 0.0)
    var mapZoom: Double by prefs.double(MAP_ZOOM, 0.0)
    var mapIsFollowing: Boolean by prefs.boolean(MAP_FOLLOWING, true)
    var mapIsNavigationMode: Boolean by prefs.boolean(MAP_NAVIGATION_MODE, false)

    // application version
    var lastChangelogVersion: String? by prefs.nullableString(LAST_VERSION)
    var lastDataVersion: String? by prefs.nullableString(LAST_VERSION_DATA)

    // team mode
    var teamModeSize: Int by prefs.int(TEAM_MODE_TEAM_SIZE, -1)
    var teamModeIndexInTeam: Int by prefs.int(TEAM_MODE_INDEX_IN_TEAM, -1)

    // main screen UI
    var hasShownTutorial: Boolean by prefs.boolean(HAS_SHOWN_TUTORIAL, false)
    var hasShownOverlaysTutorial: Boolean by prefs.boolean(HAS_SHOWN_OVERLAYS_TUTORIAL, false)

    // update feed
    var lastFeedUpdate: LocalDate?
        set(value) { prefs.putStringOrNull(LAST_FEED_UPDATE, value?.toString()) }
        get() = prefs.getStringOrNull(LAST_FEED_UPDATE)?.let { LocalDate.parse(it) }

    // messages
    var disabledMessageTypes: Set<KClass<out Message>>
        set(value) {
            prefs.putStringOrNull(
                DISABLED_MESSAGE_TYPES,
                value.joinToString(";") { it.simpleName!! }.takeIf { it.isNotEmpty() }
            )
        }
        get() = prefs.getStringOrNull(DISABLED_MESSAGE_TYPES)
            ?.let { it.split(';').mapNotNull { Message.classFromSimpleName(it) }.toSet() }
            ?: emptySet()

    fun onDisabledMessageTypesChanged(callback: () -> Unit): SettingsListener =
        prefs.addStringOrNullListener(DISABLED_MESSAGE_TYPES) { callback() }

    var questSelectionHintState: QuestSelectionHintState
        set(value) { prefs.putString(QUEST_SELECTION_HINT_STATE, value.name) }
        get() = prefs.getStringOrNull(QUEST_SELECTION_HINT_STATE)?.let { QuestSelectionHintState.valueOf(it) }
            ?: QuestSelectionHintState.NOT_SHOWN

    fun onQuestSelectionHintStateChanged(callback: (QuestSelectionHintState) -> Unit): SettingsListener =
        prefs.addStringOrNullListener(QUEST_SELECTION_HINT_STATE) {
            callback(it?.let { QuestSelectionHintState.valueOf(it) } ?: QuestSelectionHintState.NOT_SHOWN)
        }

    var weeklyOsmLastPublishDate: LocalDate?
        set(value) { prefs.putStringOrNull(WEEKLY_OSM_LAST_PUB_DATE, value?.toString()) }
        get() = prefs.getStringOrNull(WEEKLY_OSM_LAST_PUB_DATE)?.let { LocalDate.parse(it) }

    fun onWeeklyOsmLastPublishDateChanged(callback: () -> Unit): SettingsListener =
        prefs.addStringOrNullListener(WEEKLY_OSM_LAST_PUB_DATE) { callback() }

    var weeklyOsmLastNotifiedPublishDate: LocalDate?
        set(value) { prefs.putStringOrNull(WEEKLY_OSM_LAST_NOTIFIED_PUB_DATE, value?.toString()) }
        get() = prefs.getStringOrNull(WEEKLY_OSM_LAST_NOTIFIED_PUB_DATE)?.let { LocalDate.parse(it) }

    fun onWeeklyOsmLastNotifiedPublishDateChanged(callback: () -> Unit): SettingsListener =
        prefs.addStringOrNullListener(WEEKLY_OSM_LAST_NOTIFIED_PUB_DATE) { callback() }

    // quest & overlay UI
    var selectedEditTypePreset: Long by prefs.long(SELECTED_EDIT_TYPE_PRESET, 0L)
    var selectedOverlayName: String? by prefs.nullableString(SELECTED_OVERLAY)

    fun onSelectedOverlayNameChanged(callback: (String?) -> Unit): SettingsListener =
        prefs.addStringOrNullListener(SELECTED_OVERLAY, callback)

    fun onSelectedEditTypePresetChanged(callback: (Long) -> Unit): SettingsListener =
        prefs.addLongListener(SELECTED_EDIT_TYPE_PRESET, 0L, callback)

    fun <T> getLastPicked(serializer: KSerializer<List<T>>, key: String): List<T> =
        try {
            prefs.getStringOrNull(LAST_PICKED_PREFIX + key)?.let { json.decodeFromString(serializer, it) } ?: emptyList()
        } catch (_: Exception) { emptyList() }

    fun <T> addLastPicked(serializer: KSerializer<List<T>>, key: String, value: T, maxValueCount: Int = 100) {
        addLastPicked(serializer, key, listOf(value), maxValueCount)
    }

    fun <T> addLastPicked(serializer: KSerializer<List<T>>, key: String, values: List<T>, maxValueCount: Int = 100) {
        val lastValues = values + getLastPicked(serializer, key)
        setLastPicked(serializer, key, lastValues.take(maxValueCount))
    }

    fun <T> setLastPicked(serializer: KSerializer<List<T>>, key: String, values: List<T>) {
        prefs.putString(LAST_PICKED_PREFIX + key, json.encodeToString(serializer, values))
    }

    /** The "languages" here are not necessarily IETF language tags, they are essentially what comes
     *  in the `name:<>`. Most of the time it is a language tag, but it is possible that some
     *  community or another uses other subtags. See
     *  https://github.com/streetcomplete/countrymetadata/blob/master/data/additionalStreetsignLanguages.yml
     *  and
     *  https://github.com/streetcomplete/countrymetadata/blob/master/data/officialLanguages.yml */
    var preferredLanguageForNames: String? by prefs.nullableString(PREFERRED_LANGUAGE_FOR_NAMES)

    fun getLanguagesWithPreferredFirst(languages: List<String>): List<String> {
        val languages = languages.distinct().toMutableList()
        val preferredLanguageTag = preferredLanguageForNames
        if (preferredLanguageTag != null) {
            if (languages.remove(preferredLanguageTag)) {
                languages.add(0, preferredLanguageTag)
            }
        }
        return languages
    }

    // profile & statistics screen UI
    var userGlobalRank: Int by prefs.int(USER_GLOBAL_RANK, -1)
    var userGlobalRankCurrentWeek: Int by prefs.int(USER_GLOBAL_RANK_CURRENT_WEEK, -1)
    var userLastTimestampActive: Long by prefs.long(USER_LAST_TIMESTAMP_ACTIVE, 0)
    var userDaysActive: Int by prefs.int(USER_DAYS_ACTIVE, 0)
    var userActiveDatesRange: Int by prefs.int(ACTIVE_DATES_RANGE, 100)

    // default true because if it is not set yet, the first thing that is done is to synchronize it
    var isSynchronizingStatistics: Boolean by prefs.boolean(IS_SYNCHRONIZING_STATISTICS, true)
    // default true because it is set to false on login, so that for old users for which the value
    // is not set yet it is also true
    var statisticsSynchronizedOnce: Boolean by prefs.boolean(STATISTICS_SYNCED_ONCE, true)

    fun clearUserStatistics() {
        prefs.remove(USER_DAYS_ACTIVE)
        prefs.remove(ACTIVE_DATES_RANGE)
        prefs.remove(IS_SYNCHRONIZING_STATISTICS)
        prefs.remove(USER_GLOBAL_RANK)
        prefs.remove(USER_GLOBAL_RANK_CURRENT_WEEK)
        prefs.remove(USER_LAST_TIMESTAMP_ACTIVE)
        prefs.remove(STATISTICS_SYNCED_ONCE)
    }

    companion object {
        private val DEFAULT_AUTOSYNC = Autosync.ON
        private val DEFAULT_RESURVEY_INTERVALS = ResurveyIntervals.DEFAULT
        private val DEFAULT_THEME = Theme.SYSTEM

        // application settings
        private const val SHOW_ALL_NOTES = "display.nonQuestionNotes"
        private const val AUTOSYNC = "autosync"
        private const val KEEP_SCREEN_ON = "display.keepScreenOn"
        private const val SHOW_ZOOM_BUTTONS = "display.zoomButtons"
        private const val THEME_SELECT = "theme.select"
        private const val LANGUAGE_SELECT = "language.select"
        private const val RESURVEY_INTERVALS = "quests.resurveyIntervals"

        // login and user
        private const val OSM_USER_ID = "osm.userid"
        private const val OSM_USER_NAME = "osm.username"
        private const val OSM_UNREAD_MESSAGES = "osm.unread_messages"
        private const val OAUTH2_ACCESS_TOKEN = "oauth2.accessToken"

        // team mode
        private const val TEAM_MODE_INDEX_IN_TEAM = "team_mode.index_in_team"
        private const val TEAM_MODE_TEAM_SIZE = "team_mode.team_size"

        // application version
        private const val LAST_VERSION = "lastVersion"
        private const val LAST_VERSION_DATA = "lastVersion_data"

        // main screen UI
        private const val HAS_SHOWN_TUTORIAL = "hasShownTutorial"
        private const val HAS_SHOWN_OVERLAYS_TUTORIAL = "hasShownOverlaysTutorial"

        // update feed
        private const val LAST_FEED_UPDATE = "lastFeedUpdate"

        // messages
        private const val DISABLED_MESSAGE_TYPES = "disabledMessageTypes"
        private const val QUEST_SELECTION_HINT_STATE = "questSelectionHintState"
        private const val WEEKLY_OSM_LAST_PUB_DATE = "weeklyOsmLastPubDate"
        private const val WEEKLY_OSM_LAST_NOTIFIED_PUB_DATE = "weeklyOsmLastNotifiedPubDate"

        // map state
        private const val MAP_LATITUDE = "map.latitude"
        private const val MAP_LONGITUDE = "map.longitude"
        private const val MAP_ROTATION = "map.rotation2"
        private const val MAP_TILT = "map.tilt2"
        private const val MAP_ZOOM = "map.zoom2"
        private const val MAP_FOLLOWING = "map.following"
        private const val MAP_NAVIGATION_MODE = "map.navigation_mode"

        // quest & overlays
        private const val PREFERRED_LANGUAGE_FOR_NAMES = "preferredLanguageForNames"
        private const val SELECTED_EDIT_TYPE_PRESET = "selectedQuestsPreset"
        private const val SELECTED_OVERLAY = "selectedOverlay"
        private const val LAST_PICKED_PREFIX = "imageListLastPicked."

        // profile & statistics screen UI
        private const val USER_DAYS_ACTIVE = "days_active"
        private const val USER_GLOBAL_RANK = "user_global_rank"
        private const val USER_GLOBAL_RANK_CURRENT_WEEK = "user_global_rank_current_week"
        private const val USER_LAST_TIMESTAMP_ACTIVE = "last_timestamp_active"
        private const val ACTIVE_DATES_RANGE = "active_days_range"
        private const val IS_SYNCHRONIZING_STATISTICS = "is_synchronizing_statistics"
        private const val STATISTICS_SYNCED_ONCE = "statistics_synced_once"
    }
}

inline fun <reified T> Preferences.getLastPicked(key: String): List<T> =
    getLastPicked(serializer(), key)

inline fun <reified T> Preferences.setLastPicked(key: String, values: List<T>) =
    setLastPicked(serializer(), key, values)

inline fun <reified T> Preferences.addLastPicked(key: String, value: T) =
    addLastPicked(serializer(), key, value)
