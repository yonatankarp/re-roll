package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.text
import kotlin.math.abs

/**
 * An item of a content file that plays as another entry, the one whose id is [playsAs]: it is read only once every
 * plugin of the run is, filled from that entry with what it leaves out. It is the [place]th item, [written], of the
 * file [file] of [plugin], a file of the system's content folder [folder] of the content [kind].
 */
internal class Twin(
    val plugin: PluginId,
    val file: String,
    val folder: String,
    val kind: ContentKind,
    val place: Int,
    val written: Yaml.Mapping,
    val playsAs: String,
)

// What an entry that plays as another never takes from it: its id, what it replaces, and the library it describes.
private val OWN = setOf("id", "replaces", "library")

/**
 * What [twins] give, read through [files] after the entries [told] hands over, in the run [selected]. A twin is read
 * once the entry it plays as is in, in passes over those still waiting, the passes going on while one reads any, so
 * whether a twin of a twin is read never depends on the order they are written in. What is left, playing as no entry
 * or as one that comes back to itself, is told so, each in the order written. Only an entry its own plugin declares,
 * the first under its id, is one a twin can play as.
 */
internal fun <T : ContentEntry> twinsRead(
    twins: List<Twin>,
    told: List<Told<T>>,
    selected: Selection.Selected,
    files: SystemFiles<T>,
): List<Told<T>> {
    val entries = linkedMapOf<String, Told.Handed<T>>()
    fun take(each: Told<T>) = when (each) {
        is Told.Handed -> if (each.entry.id.plugin == each.plugin) entries.putIfAbsent("${each.entry.id}", each) else null
        is Told.Found -> null
    }
    told.forEach(::take)

    // A plugin loads after all it requires, so what each of those reaches is known by then.
    val reach = mutableMapOf<PluginId, Set<PluginId>>()
    for (plugin in selected.order) {
        reach[plugin.id] = plugin.requires.flatMapTo(mutableSetOf(plugin.id)) { reach.getValue(it.plugin) }
    }

    val read = mutableListOf<Told<T>>()
    fun play(twin: Twin) {
        val entry = writtenAs(twin.written["id"])
        val target = entries[twin.playsAs]
        read += when {
            target == null -> listOf(Told.PlaysAsUnknown(twin.plugin, twin.file, entry, twin.playsAs))
            target.entry.id.plugin !in reach.getValue(twin.plugin) ->
                listOf(Told.PlaysAsUnrequired(twin.plugin, twin.file, entry, target.entry.id))
            target.entry.id.kind != twin.written["id"]?.text()?.let(::kindOf) ->
                listOf(Told.PlaysAsAnotherKind(twin.plugin, twin.file, entry))
            else -> {
                val filled = target.written.mapping()?.entries.orEmpty().filter { (key) -> key !in OWN }.toMap(LinkedHashMap())
                filled += twin.written.entries
                toldOf(files, twin.plugin, twin.file, twin.folder, twin.kind, twin.place, Yaml.Mapping(filled.toList()))
                    .onEach(::take)
            }
        }
    }

    var waiting = twins
    do {
        val later = mutableListOf<Twin>()
        var any = false
        for (twin in waiting) {
            if (twin.playsAs in entries) {
                play(twin)
                any = true
            } else {
                later += twin
            }
        }
        waiting = later
    } while (any)
    waiting.forEach(::play)
    return read
}

// An entry's id as its author reads it in what they are told: text as written, a number or true or false as it
// reads, a number past counting as YAML writes it, and any other value, or empty text, said in words.
private fun writtenAs(id: Yaml?): String = when (id) {
    null -> "an entry with no id"
    is Yaml.Text -> id.text.ifEmpty { "an entry whose id is empty" }
    is Yaml.Number -> if (id.value.isFinite()) asRead(id.value) else id.shape.word
    is Yaml.TrueOrFalse -> "${id.value}"
    Yaml.Nothing -> "an entry whose id is empty"
    is Yaml.Mapping -> "an entry whose id is a map"
    is Yaml.Sequence -> "an entry whose id is a list"
}

// A finite number as it reads: the digits the platform gives back for it, written out in full from a millionth up to
// below 10^21 (1e20 is 100000000000000000000, 0.000001 is 0.000001) and past those as digits times a power of ten
// (1e-7, 1.5e+21); minus zero reads as 0.
// shortcut: relies on the JVM's Double.toString since Java 19 (the fewest digits, but two for some numbers below the
// smallest normal one, and an upper-case E), which holds while content-yaml builds only for the JVM; revisit if it
// gains a JS or Native target.
private fun asRead(number: Double): String {
    val shortest = "${abs(number)}" // its digits, maybe with E and a power
    val mantissa = shortest.substringBefore('E')
    val whole = mantissa.substringBefore('.')
    val allDigits = whole + mantissa.substringAfter('.', "")
    val leading = allDigits.length - allDigits.trimStart('0').length
    val digits = allDigits.trim('0')
    if (digits.isEmpty()) return "0"
    // The number is 0.<digits> times ten to the power point.
    val point = whole.length + (shortest.substringAfter('E', "0").toInt()) - leading
    val written = when {
        point in digits.length..21 -> digits + "0".repeat(point - digits.length)
        point in 1..21 -> digits.substring(0, point) + "." + digits.substring(point)
        point in -5..0 -> "0." + "0".repeat(-point) + digits
        else -> {
            val power = point - 1
            val sign = if (power < 0) "-" else "+"
            val rest = if (digits.length > 1) "." + digits.substring(1) else ""
            "${digits[0]}${rest}e$sign${abs(power)}"
        }
    }
    return if (number < 0) "-$written" else written
}

// The kind an id written as text is written with: what lies between its first colon and its first slash or, with no
// slash, its last character, which is left out. An id that is not text has no kind.
private fun kindOf(id: String): String {
    val start = id.indexOf(':') + 1
    val end = id.indexOf('/').takeIf { it >= 0 } ?: (id.length - 1)
    return if (end > start) id.substring(start, end) else ""
}
