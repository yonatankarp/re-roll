package com.yonatankarp.reroll.tools.narration

import com.yonatankarp.reroll.tools.ToolError
import com.yonatankarp.reroll.tools.yamlDocument
import com.yonatankarp.reroll.tools.yamlMap
import com.yonatankarp.reroll.yaml.adventure.textHash
import java.nio.file.Path
import java.util.Locale
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.fileSize
import kotlin.io.path.writeText
import kotlin.math.roundToLong

val NARRATOR_VOICES = listOf("af_heart", "bm_george", "bf_emma")
const val SAMPLE_RATE = 24000

/** The voice model the narrator reads with, recorded beside each clip it makes so the notices credit the clip's own. */
const val NARRATION_MODEL = "Kokoro-82M"

// Nothing a key holds can leave the narration folder.
private val CLIP_KEY = Regex("[a-z]{2}_[a-z]+/[0-9a-f]+\\.(ogg|mp3)")

/** The voice port: one piece of text, a sentence or a few, read in [voice] as mono samples at [SAMPLE_RATE]. */
fun interface SpeechSynthesizer {
    fun read(text: String, voice: String): FloatArray
}

fun interface ClipEncoder {
    fun encode(samples: FloatArray, out: Path)
}

/** A clip's entry in its index: the [scene] it reads, the [voice] and [model] it was read by, and its length. */
data class NarrationClip(val scene: String, val voice: String, val seconds: Double, val model: String)

data class NarratedText(val scene: String, val text: String)

/**
 * What a run for one voice does: the clips to [make], those to [keep], those [stale] and to be removed (with
 * an unlisted Ogg clip beside an `.mp3` whose text changed), and those
 * [listed]: clips already made as Ogg Opus beside a listed `.mp3` of the same text (U5 converted the shipped ones
 * once), listed now with that entry's length rather than read again.
 */
class NarrationPlan(
    val make: Map<String, NarratedText>,
    val keep: List<String>,
    val stale: List<String>,
    val listed: Map<String, NarrationClip> = emptyMap(),
)

fun readNarrationIndex(file: Path): Map<String, NarrationClip> {
    val bad = ToolError("$file isn't a valid narration index")
    val map = yamlMap(file)
    val clips = map["clips"] as? Map<*, *> ?: throw bad
    if (map["version"]?.toString() != "1") throw bad
    return clips.entries.associate { (key, value) ->
        if (key !is String || !CLIP_KEY.matches(key) || value !is Map<*, *>) throw bad
        val scene = value["scene"] as? String ?: throw bad
        val voice = value["voice"] as? String ?: throw bad
        val seconds = (value["seconds"] as? Number)?.toDouble() ?: throw bad
        key to NarrationClip(scene, voice, seconds, value["model"] as? String ?: throw ToolError("$file lists $key with no model"))
    }
}

fun writtenIndex(clips: Map<String, NarrationClip>): String = buildString {
    appendLine("version: 1")
    appendLine(if (clips.isEmpty()) "clips: {}" else "clips:")
    for ((file, clip) in clips) {
        appendLine("  $file:")
        appendLine("    scene: \"${clip.scene}\"")
        appendLine("    voice: ${clip.voice}")
        appendLine("    seconds: ${clip.seconds}")
        appendLine("    model: \"${clip.model}\"")
    }
}

/** Each scene's text and then each of its variants', as the adventure in [root] has them. */
fun narratedTexts(root: Path): List<NarratedText> {
    val file = root.resolve("scenes.yaml")
    if (!file.exists()) return emptyList()
    val scenes = yamlDocument(file) as? List<*> ?: throw ToolError("$file doesn't list scenes")
    return scenes.filterIsInstance<Map<*, *>>().flatMap { scene ->
        val variants = (scene["textVariants"] as? List<*>).orEmpty().map { (it as? Map<*, *>)?.get("text") }
        (listOf(scene["text"]) + variants).filterIsInstance<String>().map { NarratedText(scene["id"].toString(), it) }
    }
}

fun planNarration(index: Map<String, NarrationClip>, texts: List<NarratedText>, voice: String, exists: (String) -> Boolean): NarrationPlan {
    // A text met twice is one clip, named for the first scene that reads it; an empty one has nothing to read.
    val wanted = linkedMapOf<String, NarratedText>()
    for (text in texts.filter { it.text.isNotEmpty() }) wanted.putIfAbsent("$voice/${textHash(text.text)}.ogg", text)
    val listed = wanted.filterKeys { it !in index && exists(it) }.mapNotNull { (file, text) ->
        index[file.removeSuffix(".ogg") + ".mp3"]?.let { mp3 -> file to NarrationClip(text.scene, voice, mp3.seconds, mp3.model) }
    }.toMap()
    val (keep, make) = wanted.keys.partition { (it in index || it in listed) && exists(it) }
    // Clips recorded before Ogg Opus are .mp3, so they and their entries stay.
    val unwanted = index.filter { (file, clip) -> clip.voice == voice && file !in wanted }.keys
    // An Ogg clip made beside an mp3 is listed by the mp3 alone; once its text changes it is stale with it.
    val unlisted = unwanted.filter { it.endsWith(".mp3") }.map { it.removeSuffix(".mp3") + ".ogg" }
        .filter { it !in wanted && it !in index && exists(it) }
    val stale = unwanted.filterNot { it.endsWith(".mp3") } + unlisted
    return NarrationPlan(make.associateWith(wanted::getValue), keep, stale, listed)
}

/** Reads [texts] into [folder], the adventure's `narration/` or the folder `--out` names. */
fun narrate(adventure: String, folder: Path, texts: List<NarratedText>, voice: String, synth: SpeechSynthesizer, encoder: ClipEncoder, out: (String) -> Unit) {
    val indexFile = folder.resolve("index.yaml")
    val index = if (indexFile.exists()) readNarrationIndex(indexFile).toMutableMap() else linkedMapOf()
    val plan = planNarration(index, texts, voice) { folder.resolve(it).exists() }
    out("$adventure, $voice: ${plan.make.size} to read, ${plan.keep.size} unchanged, ${plan.stale.size} stale")
    if (plan.listed.isNotEmpty()) out("${plan.listed.size} already made as Ogg Opus, listed now")
    fun save() {
        folder.createDirectories()
        indexFile.writeText(writtenIndex(index))
    }
    for (file in plan.stale) {
        folder.resolve(file).deleteIfExists()
        index.remove(file)
    }
    index.putAll(plan.listed)
    if (plan.stale.isNotEmpty() || plan.listed.isNotEmpty()) save()
    plan.make.entries.forEachIndexed { number, (file, narrated) ->
        val started = System.nanoTime()
        val samples = readAloud(narrated.text, voice, synth)
        val clip = folder.resolve(file)
        clip.parent.createDirectories()
        try {
            encoder.encode(samples, clip)
        } catch (failed: ToolError) {
            clip.deleteIfExists()
            throw failed
        }
        val seconds = (samples.size * 10.0 / SAMPLE_RATE).roundToLong() / 10.0
        index[file] = NarrationClip(narrated.scene, voice, seconds, NARRATION_MODEL)
        save()
        val took = "%.1f".format(Locale.ROOT, (System.nanoTime() - started) / 1e9)
        out("${number + 1}/${plan.make.size} ${narrated.scene}: ${narrated.text.length} chars, ${seconds}s of audio in ${took}s")
    }
    save()
    val size = index.keys.map(folder::resolve).filter { it.exists() }.sumOf { it.fileSize() }
    out("${index.size} clips, ${"%.1f".format(Locale.ROOT, size / 1e6)} MB in $folder")
}
