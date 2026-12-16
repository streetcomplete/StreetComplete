package de.westnordost.streetcomplete.data.preferences

import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.SettingsListener
import de.westnordost.streetcomplete.util.Listeners

/**
 * A wrapper around [ObservableSettings] that holds strong references to all active
 * [SettingsListener]s so that they are not garbage collected on platforms (like Android) where the
 * underlying settings implementation (such as SharedPreferences) holds listeners with weak
 * references.
 * This removes the need for callers to store the reference to the settings listener strongly.
 */
class RetainedObservableSettings(
    private val delegate: ObservableSettings
) : ObservableSettings by delegate {

    private val activeListeners = Listeners<SettingsListener>()

    private fun retained(listener: SettingsListener): SettingsListener {
        val wrapper = object : SettingsListener {
            override fun deactivate() {
                listener.deactivate()
                activeListeners.remove(this)
            }
        }
        activeListeners.add(wrapper)
        return wrapper
    }

    override fun addIntListener(key: String, defaultValue: Int, callback: (Int) -> Unit): SettingsListener =
        retained(delegate.addIntListener(key, defaultValue, callback))

    override fun addLongListener(key: String, defaultValue: Long, callback: (Long) -> Unit): SettingsListener =
        retained(delegate.addLongListener(key, defaultValue, callback))

    override fun addStringListener(key: String, defaultValue: String, callback: (String) -> Unit): SettingsListener =
        retained(delegate.addStringListener(key, defaultValue, callback))

    override fun addFloatListener(key: String, defaultValue: Float, callback: (Float) -> Unit): SettingsListener =
        retained(delegate.addFloatListener(key, defaultValue, callback))

    override fun addDoubleListener(key: String, defaultValue: Double, callback: (Double) -> Unit): SettingsListener =
        retained(delegate.addDoubleListener(key, defaultValue, callback))

    override fun addBooleanListener(key: String, defaultValue: Boolean, callback: (Boolean) -> Unit): SettingsListener =
        retained(delegate.addBooleanListener(key, defaultValue, callback))

    override fun addIntOrNullListener(key: String, callback: (Int?) -> Unit): SettingsListener =
        retained(delegate.addIntOrNullListener(key, callback))

    override fun addLongOrNullListener(key: String, callback: (Long?) -> Unit): SettingsListener =
        retained(delegate.addLongOrNullListener(key, callback))

    override fun addStringOrNullListener(key: String, callback: (String?) -> Unit): SettingsListener =
        retained(delegate.addStringOrNullListener(key, callback))

    override fun addFloatOrNullListener(key: String, callback: (Float?) -> Unit): SettingsListener =
        retained(delegate.addFloatOrNullListener(key, callback))

    override fun addDoubleOrNullListener(key: String, callback: (Double?) -> Unit): SettingsListener =
        retained(delegate.addDoubleOrNullListener(key, callback))

    override fun addBooleanOrNullListener(key: String, callback: (Boolean?) -> Unit): SettingsListener =
        retained(delegate.addBooleanOrNullListener(key, callback))
}
