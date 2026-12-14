package de.westnordost.streetcomplete.quests.postbox_collection_times

import androidx.compose.animation.AnimatedContent
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import de.westnordost.osm_opening_hours.model.OpeningHours
import de.westnordost.osm_opening_hours.parser.toOpeningHoursOrNull
import de.westnordost.streetcomplete.data.meta.CountryInfo
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.osmquests.Answer
import de.westnordost.streetcomplete.data.osm.osmquests.QuestAction
import de.westnordost.streetcomplete.osm.opening_hours.HierarchicOpeningHours
import de.westnordost.streetcomplete.osm.opening_hours.toHierarchicOpeningHours
import de.westnordost.streetcomplete.resources.*
import de.westnordost.streetcomplete.ui.common.dialogs.AreYouSureDialog
import de.westnordost.streetcomplete.ui.common.opening_hours.OpeningHoursTable
import de.westnordost.streetcomplete.ui.common.opening_hours.TimeMode
import de.westnordost.streetcomplete.ui.common.quest.AnswerItem
import de.westnordost.streetcomplete.ui.common.quest.QuestForm
import de.westnordost.streetcomplete.ui.util.ReplaceBottomSheetTransitionSpec
import de.westnordost.streetcomplete.ui.util.rememberSerializable
import de.westnordost.streetcomplete.util.ktx.isClosed
import org.jetbrains.compose.resources.stringResource

@Composable
fun AddPostboxCollectionTimesForm(
    on: (QuestAction<CollectionTimesAnswer>) -> Unit,
    element: Element,
    countryInfo: CountryInfo,
) {
    val oh = remember(element) { element.tags["collection_times"]?.toOpeningHoursOrNull(lenient = true) }
    val originalOpeningHours = remember(oh) { oh?.toHierarchicOpeningHours(allowTimePoints = true) }
    var openingHours by rememberSerializable(originalOpeningHours) {
        mutableStateOf(originalOpeningHours ?: HierarchicOpeningHours())
    }
    var isDisplayingPrevious by rememberSaveable(originalOpeningHours) {
        mutableStateOf(originalOpeningHours != null)
    }
    var timeMode by rememberSerializable(oh) {
        // For determination whether the time mode should be spans or points, off-rules don't count
        // - they can be added in either mode (#7446)
        val ohWithoutOffRules = oh?.let {
            OpeningHours(oh.rules.filter { it.ruleType?.isClosed() != true })
        }
        val mode = if (ohWithoutOffRules?.containsTimeSpans() == true) TimeMode.Spans else TimeMode.Points
        mutableStateOf(mode)
    }

    var confirmNoSign by remember { mutableStateOf(false) }

    val openingHoursTable: @Composable () -> Unit = {
        OpeningHoursTable(
            openingHours = openingHours,
            onChange = { openingHours = it },
            timeMode = timeMode,
            countryInfo = countryInfo,
            addButtonContent = { Text(stringResource(Res.string.quest_collectionTimes_add_times)) },
            countryLocale = countryInfo.userPreferredLocale,
            enabled = !isDisplayingPrevious,
        )
    }

    AnimatedContent(
        targetState = isDisplayingPrevious,
        transitionSpec = ReplaceBottomSheetTransitionSpec
    ) { isDisplayingPrevious2 ->
        if (isDisplayingPrevious2) {
            QuestForm(
                on = on,
                answers = listOf(
                    AnswerItem(stringResource(Res.string.quest_generic_hasFeature_no)) {
                        isDisplayingPrevious = false
                    },
                    AnswerItem(stringResource(Res.string.quest_generic_hasFeature_yes)) {
                        on(Answer(CollectionTimes(originalOpeningHours!!)))
                    }
                ),
                isResurvey = true,
                otherAnswers = { listOf(
                    AnswerItem(stringResource(Res.string.quest_collectionTimes_answer_no_times_specified)) {
                        confirmNoSign = true
                    },
                ) },
                content = { openingHoursTable() }
            )
        } else {
            QuestForm(
                on = on,
                isComplete = openingHours.isComplete() && !openingHours.isTooLong(),
                onClickOk = { on(Answer(CollectionTimes(openingHours))) },
                hasChanges =
                    (originalOpeningHours ?: HierarchicOpeningHours()) != openingHours
                    && !openingHours.isEmpty(),
                otherAnswers = {
                    val switchTimeModeAnswer = when (timeMode) {
                        TimeMode.Points -> {
                            AnswerItem(stringResource(Res.string.quest_collectionTimes_answer_time_spans)) {
                                timeMode = TimeMode.Spans
                            }
                        }
                        TimeMode.Spans -> {
                            AnswerItem(stringResource(Res.string.quest_collectionTimes_answer_time_points)) {
                                timeMode = TimeMode.Points
                            }
                        }
                    }

                    listOf(
                        AnswerItem(stringResource(Res.string.quest_collectionTimes_answer_no_times_specified)) {
                            confirmNoSign = true
                        },
                        switchTimeModeAnswer
                    )
                 },
                content = { openingHoursTable() }
            )
        }
    }

    if (confirmNoSign) {
        AreYouSureDialog(
            onDismissRequest = { confirmNoSign = false },
            onConfirmed = { on(Answer(CollectionTimesAnswer.NoSign)) },
            titleText = stringResource(Res.string.quest_generic_confirmation_title)
        )
    }
}
