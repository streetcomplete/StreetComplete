import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readDouble
import kotlinx.io.readString
import kotlinx.io.readUShort
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonPrimitive
import org.gradle.api.DefaultTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.DataInputStream.readUTF
import java.io.File
import java.net.URI
import java.nio.file.FileSystem
import kotlin.collections.getOrNull
import kotlin.system.exitProcess

/** Download and split the brand presets from the name suggestion index by countries they are in:
 *  Instead of one big presets file, sort those brands that only exist in certain countries into own
 *  files (nsi-DE.json etc.).
 *
 *  This is done because the name suggestion index presets JSON became so big (10MB and growing)
 *  that it really slows down startup time. Many brand presets do not actually need to be loaded at
 *  all because they exist only in select countries and the user will only be editing usually in one
 *  country per session anyways. */
open class UpdateNsiPresetsTask : DefaultTask() {
    @get:OutputDirectory lateinit var targetDir: File
    @get:Input lateinit var version: String

    @OptIn(ExperimentalSerializationApi::class)
    @TaskAction
    fun run() {
        // create / clear target directory
        targetDir.mkdirs()
        targetDir.listFiles()?.forEach { it.delete() }

        val boundariesSource = SystemFileSystem.source(Path("app/src/commonMain/composeResources/files/boundaries.ser")).buffered()
        val supportedCountryIds = boundariesSource.use { it.readCountryBoundariesIds() }.sorted()
        val supportedCountryRegex = Regex("(" + supportedCountryIds.joinToString("|") + ")" + "(\\.geojson)?", RegexOption.IGNORE_CASE)

        val json = Json { ignoreUnknownKeys = true }

        val treesUrl = URI("https://cdn.jsdelivr.net/npm/name-suggestion-index@$version/dist/json/trees.json").toURL()
        File(targetDir, "trees.json").writeText(treesUrl.readText())

        val dissolvedUrl = URI("https://cdn.jsdelivr.net/npm/name-suggestion-index@$version/dist/wikidata/dissolved.json").toURL()
        File(targetDir, "dissolved.json").writeText(dissolvedUrl.readText())

        val presetsUrl = URI("https://cdn.jsdelivr.net/npm/name-suggestion-index@$version/dist/json/nsi.min.json").toURL()
        val nsiJson = json.decodeFromStream<NsiJson>(presetsUrl.openStream().buffered())

        val unsupportedRegions = HashMap<String, Int>()

        // remove items with locationSets that cannot be parsed by osmfeatures library
        for (category in nsiJson.nsi.values) {
            category.items.retainAll { item ->
                val includes = item.locationSet?.include
                val excludes = item.locationSet?.exclude

                // remove unsupported includes. This ensures that presets that are *also* shown in
                // unsupported regions are at least shown in those that are supported (see #6267).
                // But only if then at least one include is left (because no includes would mean
                // "available everywhere").
                if (includes != null) {
                    val validIncludes = includes.filter { it.isSupported(supportedCountryRegex) }
                    if (validIncludes != includes && validIncludes.isNotEmpty()) {
                        includes.clear()
                        includes.addAll(validIncludes)
                    }
                }
                // remove unnecessary location sets
                if (includes != null && (includes.singleOrNull() as? NsiLocationSetEntry.Code)?.code == "001") {
                    item.locationSet?.include = null
                }
                if (item.locationSet?.include.isNullOrEmpty() && item.locationSet?.exclude.isNullOrEmpty()) {
                    item.locationSet = null
                }

                // ALL (remaining) includes and excludes must be parsable. E.g. a preset that should
                // be available in all of USA except in a 50km radius around Whateverdale should be
                // excluded completely, as the alternative would be to also show it in Whateverdale
                // and that would be a problem (cause there is usually good reason why it was
                // excluded)
                for (includeOrExclude in (includes.orEmpty() + excludes.orEmpty())) {
                    if (!includeOrExclude.isSupported(supportedCountryRegex)) {
                        val unsupported = when (includeOrExclude) {
                            is NsiLocationSetEntry.Circle -> "CIRCLE"
                            is NsiLocationSetEntry.Code -> includeOrExclude.code
                        }
                        unsupportedRegions[unsupported] = (unsupportedRegions[unsupported] ?: 0) + 1
                        return@retainAll false
                    }
                }
                return@retainAll true
            }
        }

        for ((unsupported, count) in unsupportedRegions.toList().sortedByDescending { it.second }) {
            println("Dropped $count presets because $unsupported is not supported")
        }

        println("Retained ${nsiJson.nsi.values.flatMap { it.items }.count()} presets")

        // Sort into separate files by the countries the items are available in
        // file name to map of path to category (that contains the items)
        val byFile = HashMap<String, HashMap<String, NsiCategory>>()
        for (category in nsiJson.nsi.values) {
            for (item in category.items) {
                val includes = item.locationSet?.include
                val isWorldwideOrRegion = includes.isNullOrEmpty() || includes.any {
                    it is NsiLocationSetEntry.Code && UN_M49_REGEX.matches(it.code)
                }
                val fileNames = if (isWorldwideOrRegion) {
                    listOf("nsi.json")
                } else {
                    includes.filterIsInstance<NsiLocationSetEntry.Code>().map {
                        "nsi-" + it.code.removeSuffix(".geojson").uppercase() + ".json"
                    }
                }
                for (fileName in fileNames) {
                    val categories = byFile.getOrPut(fileName) { HashMap() }
                    val fileCategory = categories.getOrPut(category.properties.path) {
                        NsiCategory(properties = category.properties, items = arrayListOf())
                    }
                    fileCategory.items.add(item)
                }
            }
        }

        for ((fileName, fileNsi) in byFile) {
            File(targetDir, fileName).writeText(json.encodeToString(NsiJson(fileNsi)))
        }
    }
}

private fun NsiLocationSetEntry.isSupported(supportedCountryRegex: Regex): Boolean = when (this) {
    is NsiLocationSetEntry.Circle -> false
    is NsiLocationSetEntry.Code -> supportedCountryRegex.matches(code) || UN_M49_REGEX.matches(code)
}

val UN_M49_REGEX = Regex("[0-9]{3}")

private fun Source.readCountryBoundariesIds(): List<String> {
    val version = readUShort().toInt()
    check(version == 2) { "Wrong country boundaries version number" }
    val geometriesCount = readInt()
    val result = ArrayList<String>(geometriesCount)
    repeat(geometriesCount) {
        val stringLength = readUShort()
        val id = readString(stringLength.toLong())
        skip(8) // size of geometry. We don't need this.
        result.add(id)
    }
    return result
}


/** Data classes for the name-suggestion-index "nsi.json" file, e.g.
 *  https://cdn.jsdelivr.net/npm/name-suggestion-index@9.0.20261121/dist/json/nsi.json
 *
 *  It only includes the fields actually used by osmfeatures. */
@Serializable
data class NsiJson(
    val nsi: HashMap<String, NsiCategory>,
)

@Serializable
data class NsiCategory(
    val properties: NsiCategoryProperties,
    val items: ArrayList<NsiItem>
)

@Serializable
data class NsiCategoryProperties(
    val path: String,
    val exclude: NsiExclude,
    val preserveTags: ArrayList<String>? = null,
)

@Serializable
data class NsiExclude(
    val generic: ArrayList<String>,
    val named: ArrayList<String>? = null,
)

@Serializable
data class NsiItem(
    val id: String,
    val displayName: String,
    var locationSet: NsiLocationSet? = null,
    val tags: HashMap<String, String>,
    val matchNames: ArrayList<String>? = null,
    val matchTags: ArrayList<String>? = null,
    val preserveTags: ArrayList<String>? = null,
)

@Serializable
data class NsiLocationSet(
    var include: ArrayList<NsiLocationSetEntry>? = null,
    var exclude: ArrayList<NsiLocationSetEntry>? = null,
)

/** An entry in a locationSet include/exclude list: Either a string code or a circle
 *  given as [longitude, latitude] or [longitude, latitude, radius in km]. */
@Serializable(with = NsiLocationSetEntrySerializer::class)
sealed interface NsiLocationSetEntry {
    /** ISO 3166-1 alpha-2 or ISO 3166-2 code (optionally with ".geojson" suffix),
     *  UN M49 code, "001" / "Planet" (worldwide) or a GeoJSON file name */
    @Serializable
    data class Code(val code: String) : NsiLocationSetEntry

    @Serializable
    data class Circle(
        val longitude: Double,
        val latitude: Double,
        val radiusKm: Double? = null,
    ) : NsiLocationSetEntry
}

object NsiLocationSetEntrySerializer : KSerializer<NsiLocationSetEntry> {
    override var descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): NsiLocationSetEntry {
        require(decoder is JsonDecoder)
        return when (val element = decoder.decodeJsonElement()) {
            is JsonPrimitive -> NsiLocationSetEntry.Code(element.content)
            is JsonArray -> NsiLocationSetEntry.Circle(
                longitude = element[0].jsonPrimitive.double,
                latitude = element[1].jsonPrimitive.double,
                radiusKm = element.getOrNull(2)?.jsonPrimitive?.double,
            )
            else -> throw IllegalArgumentException("Unexpected locationSet entry: $element")
        }
    }

    override fun serialize(encoder: Encoder, value: NsiLocationSetEntry) {
        require(encoder is JsonEncoder)
        val element = when (value) {
            is NsiLocationSetEntry.Code -> JsonPrimitive(value.code)
            is NsiLocationSetEntry.Circle -> buildJsonArray {
                add(value.longitude)
                add(value.latitude)
                if (value.radiusKm != null) add(value.radiusKm)
            }
        }
        encoder.encodeJsonElement(element)
    }
}
