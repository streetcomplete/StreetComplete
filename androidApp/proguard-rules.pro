# The simple names of these classes are used as stable identifiers: They are persisted in the
# database and in the preferences (quest types, overlays, messages) and exchanged between
# devices via QR code. So they must not be obfuscated.
# See ObjectTypeRegistry, EditType.name, Message.classFromSimpleName.
-keep class de.westnordost.streetcomplete.quests.**
-keep class de.westnordost.streetcomplete.overlays.**
-keep class de.westnordost.streetcomplete.data.messages.**
