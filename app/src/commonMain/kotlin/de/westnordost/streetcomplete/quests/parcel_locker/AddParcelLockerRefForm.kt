package de.westnordost.streetcomplete.quests.parcel_locker

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.MaterialTheme
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import de.westnordost.streetcomplete.data.osm.osmquests.Answer
import de.westnordost.streetcomplete.data.osm.osmquests.QuestAction
import de.westnordost.streetcomplete.quests.parcel_locker.AddParcelLockerRef.ParcelStationOperator
import de.westnordost.streetcomplete.ui.common.quest.LocalQuestType
import de.westnordost.streetcomplete.ui.common.quest.QuestForm
import de.westnordost.streetcomplete.ui.theme.extraLargeInput
import org.jetbrains.compose.resources.stringResource

@Composable
fun AddParcelLockerRefForm(
    on: (QuestAction<String>) -> Unit,
    operator: ParcelStationOperator?,
    title: String
) {
    var ref by rememberSaveable { mutableStateOf("") }

    QuestForm(
        on = on,
        isComplete = ref.isNotBlank() && (operator?.valueFilter?.matches(ref) ?: true),
        onClickOk = { on(Answer(ref))},
        title = title
    ) {
        TextField(
            value = ref,
            onValueChange = { ref = it },
            textStyle = MaterialTheme.typography.extraLargeInput,
            isError = operator?.valueFilter?.matches(ref) == false,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (operator?.allowLetters == true) KeyboardType.Text else KeyboardType.Number
            ),
        )
    }
}
