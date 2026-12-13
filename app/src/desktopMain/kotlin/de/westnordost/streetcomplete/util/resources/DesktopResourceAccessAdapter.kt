package de.westnordost.streetcomplete.util.resources

import de.westnordost.osmfeatures.ResourceAccessAdapter
import kotlinx.io.Source
import kotlinx.io.asSource
import kotlinx.io.buffered
import kotlinx.io.files.Path
import org.jetbrains.compose.resources.MissingResourceException

class DesktopResourceAccessAdapter(private val basePath: String) : ResourceAccessAdapter {

    override fun open(name: String): Source {
        val fullPath = Path(basePath, name).toString()
        return javaClass.classLoader.getResourceAsStream(fullPath)?.asSource()?.buffered()
            ?: throw MissingResourceException(name)
    }

    override fun exists(name: String): Boolean {
        val fullPath = Path(basePath, name).toString()
        return javaClass.classLoader.getResource(fullPath) != null
    }
}
