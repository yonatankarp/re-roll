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

// Nothing a key holds can leave the narration folder.
private val CLIP_KEY = Regex("[a-z]{2}_[a-z]+/[0-9a-f]+\\.(ogg|mp3)")

/** Text to speech: mono samples at [SAMPLE_RATE]. */
fun interface SpeechSynthesizer {
    fun read(text: String, voice: String): FloatArray
}

fun interface ClipEncoder {
    fun encode(samples: FloatArray, out: Path)
}

data class NarrationClip(val scene: String, val voice: String, val seconds: Double)

data class NarratedText(val scene: String, val text: String)

class NarrationPlan(val make: Map<String, NarratedText>, val keep: List<String>, val stale: List<String>)

fun readNarrationIndex(file: Path): Map<String, NarrationClip> {
    val bad = ToolError("$file isn't a valid narration index")
    val map = yamlMap(file)
    val clips = map["clips"] as? Map<*, *> ?: throw bad
    if (map["version"]?.toString() != "1") throw bad
    return clips.entries.associate { (key, value) ->
        if (key !is String || !CLIP_KEY.matches(key) || value !is Map<*, *>) throw bad
        val scene = value["scene"] as? String ?: throw bad
        val voice = value["voice"] as? String ?: throw bad
        key to NarrationClip(scene, voice, (value["seconds"] as? Number)?.toDouble() ?: throw bad)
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
    // A text met twice is one clip, named for the first scene that reads it.
    val wanted = linkedMapOf<String, NarratedText>()
    for (text in texts) wanted.putIfAbsent("$voice/${textHash(text.text)}.ogg", text)
    val (keep, make) = wanted.keys.partition { it in index && exists(it) }
    // The TypeScript game still plays the .mp3 clips, so they and their entries stay.
    val stale = index.filter { (file, clip) -> clip.voice == voice && file !in wanted && !file.endsWith(".mp3") }.keys.toList()
    return NarrationPlan(make.associateWith(wanted::getValue), keep, stale)
}

fun narrate(adventure: String, root: Path, texts: List<NarratedText>, voice: String, synth: SpeechSynthesizer, encoder: ClipEncoder, out: (String) -> Unit) {
    val folder = root.resolve("narration")
    val indexFile = folder.resolve("index.yaml")
    val index = if (indexFile.exists()) readNarrationIndex(indexFile).toMutableMap() else linkedMapOf()
    val plan = planNarration(index, texts, voice) { folder.resolve(it).exists() }
    out("$adventure, $voice: ${plan.make.size} to read, ${plan.keep.size} unchanged, ${plan.stale.size} stale")
    fun save() {
        folder.createDirectories()
        indexFile.writeText(writtenIndex(index))
    }
    for (file in plan.stale) {
        folder.resolve(file).deleteIfExists()
        index.remove(file)
    }
    if (plan.stale.isNotEmpty()) save()
    plan.make.entries.forEachIndexed { number, (file, narrated) ->
        val started = System.nanoTime()
        val samples = synth.read(narrated.text, voice)
        val clip = folder.resolve(file)
        clip.parent.createDirectories()
        try {
            encoder.encode(samples, clip)
        } catch (failed: ToolError) {
            clip.deleteIfExists()
            throw failed
        }
        val seconds = (samples.size * 10.0 / SAMPLE_RATE).roundToLong() / 10.0
        index[file] = NarrationClip(narrated.scene, voice, seconds)
        save()
        val took = "%.1f".format(Locale.ROOT, (System.nanoTime() - started) / 1e9)
        out("${number + 1}/${plan.make.size} ${narrated.scene}: ${narrated.text.length} chars, ${seconds}s of audio in ${took}s")
    }
    save()
    val size = index.keys.map(folder::resolve).filter { it.exists() }.sumOf { it.fileSize() }
    out("${index.size} clips, ${"%.1f".format(Locale.ROOT, size / 1e6)} MB in $folder")
}
