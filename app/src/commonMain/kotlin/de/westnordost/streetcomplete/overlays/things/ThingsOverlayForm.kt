package de.westnordost.streetcomplete.overlays.things

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import de.westnordost.osmfeatures.FeatureDictionary
import de.westnordost.streetcomplete.data.meta.CountryInfo
import de.westnordost.streetcomplete.data.osm.edits.create.CreateNodeAction
import de.westnordost.streetcomplete.data.osm.edits.delete.DeletePoiNodeAction
import de.westnordost.streetcomplete.data.osm.edits.update_tags.StringMapChangesBuilder
import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.mapdata.Node
import de.westnordost.streetcomplete.data.overlays.Action
import de.westnordost.streetcomplete.data.overlays.Edit
import de.westnordost.streetcomplete.data.overlays.OverlayAction
import de.westnordost.streetcomplete.data.preferences.Preferences
import de.westnordost.streetcomplete.data.preferences.addLastPicked
import de.westnordost.streetcomplete.data.preferences.getLastPicked
import de.westnordost.streetcomplete.osm.applyTo
import de.westnordost.streetcomplete.osm.things.getThingOrDisusedThing
import de.westnordost.streetcomplete.osm.toElement
import de.westnordost.streetcomplete.quests.existence.isThingWhoseExistenceIsResurveyed
import de.westnordost.streetcomplete.resources.*
import de.westnordost.streetcomplete.screens.main.bottom_sheet.note.animateFallDown
import de.westnordost.streetcomplete.ui.common.Pin
import de.westnordost.streetcomplete.ui.common.overlay.OverlayForm
import de.westnordost.streetcomplete.ui.common.quest.AnswerItem
import de.westnordost.streetcomplete.ui.common.quest.ConfirmDeleteDialog
import de.westnordost.streetcomplete.ui.util.FeatureSaver
import de.westnordost.streetcomplete.util.locale.getLanguagesForFeatureDictionary
import de.westnordost.streetcomplete.util.nameAndLocationLabel
import de.westnordost.streetcomplete.util.takeFavorites
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.milliseconds

@Composable fun ThingsOverlayForm(
    on: (OverlayAction) -> Unit,
    element: Element?,
    geometry: ElementGeometry,
    countryInfo: CountryInfo,
    preferences: Preferences = koinInject(),
    featureDictionary: FeatureDictionary = koinInject(),
) {
    val favKey = "ThingsOverlayForm"
    val lastPickedFeatures = remember {
        preferences.getLastPicked<String>(favKey)
            .takeFavorites(n = 5, first = 1)
            .mapNotNull { featureId ->
                featureDictionary.getById(
                    id = featureId,
                    languages = getLanguagesForFeatureDictionary(),
                    country = countryInfo.countryOrSubdivisionCode,
                )
            }
    }

    val unknownThingString = stringResource(Res.string.unknown_object)
    val disusedString = stringResource(Res.string.disused).uppercase()
    val originalFeature = remember(element) {
        element?.let {
            featureDictionary.getThingOrDisusedThing(
                disusedString = disusedString,
                unknownThingString = unknownThingString,
                element = element,
                country = countryInfo.countryOrSubdivisionCode
            )
        }
    }
    var selectedFeature by rememberSaveable(originalFeature, stateSaver = FeatureSaver(featureDictionary)) {
        mutableStateOf(originalFeature)
    }

    var confirmDeleteNode by remember { mutableStateOf<Node?>(null) }

    OverlayForm(
        on = on,
        isComplete = selectedFeature != null,
        hasChanges = selectedFeature != originalFeature,
        onClickOk = {
            if (element == null) {
                val feature = selectedFeature!!
                if (!feature.isSuggestion) {
                    preferences.addLastPicked(favKey, feature.id)
                }

                val tags = HashMap<String, String>()
                val builder = StringMapChangesBuilder(tags)

                feature.applyTo(
                    tags = builder,
                    updateCheckDate = feature.toElement().isThingWhoseExistenceIsResurveyed()
                )
                builder.create().applyTo(tags)
                on(Edit(CreateNodeAction(geometry.center, tags)))
            }
        },
        label =
            // title hint label with name is a duplication, it is displayed in the UI already
            element?.let { nameAndLocationLabel(it, featureDictionary = null) },
        otherAnswers = { listOfNotNull(
            if (element is Node) {
                AnswerItem(stringResource(Res.string.quest_generic_answer_does_not_exist)) {
                    confirmDeleteNode = element
                }
            } else {
                null
            }
        ) },
        pinContent = {
            if (element == null) {
                Pin(
                    iconPainter = painterResource(Res.drawable.quest_dot),
                    modifier = Modifier.animateFallDown(startDelay = 200.milliseconds)
                )
            }
        }
    ) {
        ThingForm(
            selectedFeature = selectedFeature,
            onSelectedFeature = { selectedFeature = it },
            lastPickedFeatures = lastPickedFeatures,
            element = element,
            countryCode = countryInfo.countryOrSubdivisionCode,
            featureDictionary = featureDictionary,
            // editing an existing feature is disabled because unlike shops, they don't just change
            // (e.g. a photo booth rarely transforms into a fountain). If something doesn't exist,
            // it should simply be deleted
            isEnabled = element == null,
        )
    }

    confirmDeleteNode?.let { node ->
        ConfirmDeleteDialog(
            onDismissRequest = { confirmDeleteNode = null },
            onConfirmDelete = { on(Edit(DeletePoiNodeAction(node))) },
            onLeaveNote = { on(Action.LeaveNote) }
        )
    }
}
