package com.yonatankarp.reroll.tools.narration

import com.yonatankarp.reroll.tools.ToolError
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.system.exitProcess

private const val USAGE =
    "Usage: ./gradlew :reroll-tools:cli:narrate --args=\"<adventure> [--voice=af_heart|bm_george|bf_emma] [--root=<folder>] [--out=<folder>]\"\n" +
        "  --root: the folder whose plugins/adventures and books/adventures are read (default: the repository)\n" +
        "  --out: write the clips and index to <folder>/<adventure> instead of the adventure's narration folder"

/** Clips as Ogg Opus, made by ffmpeg. */
class FfmpegOpusEncoder(private val program: String = "ffmpeg") : ClipEncoder {
    override fun encode(samples: FloatArray, out: Path) {
        val options = "-hide_banner -loglevel error -y -f f32le -ar $SAMPLE_RATE -ac 1 -i pipe:0 -c:a libopus -b:a 32k"
        val process = try {
            ProcessBuilder(listOf(program) + options.split(' ') + out.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        } catch (failed: IOException) {
            throw ToolError("ffmpeg is needed to compress clips: ${failed.message}")
        }
        val bytes = ByteBuffer.allocate(samples.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { bytes.putFloat(it) }
        // A closed pipe means ffmpeg gave up, which its exit code tells.
        try {
            process.outputStream.use { it.write(bytes.array()) }
        } catch (_: IOException) {
            // The exit code below says what happened.
        }
        val code = process.waitFor()
        if (code != 0) throw ToolError("ffmpeg, needed to compress clips, exited with $code")
    }
}

/** [repository] holds the adventures, shipped under `plugins/` and books' under `books/`, unless `--root` names another. */
fun runNarrate(
    args: List<String>,
    repository: Path,
    synth: SpeechSynthesizer,
    encoder: ClipEncoder,
    out: (String) -> Unit,
    err: (String) -> Unit,
): Int = try {
    val (flags, words) = args.partition { it.startsWith("--") }
    fun flag(name: String) = flags.firstOrNull { it.startsWith("--$name=") }?.removePrefix("--$name=")
    if (flags.any { f -> listOf("voice", "root", "out").none { f.startsWith("--$it=") } } || words.size > 1) throw ToolError(USAGE)
    val voice = flag("voice") ?: NARRATOR_VOICES.first()
    val from = flag("root")?.let(repository::resolve) ?: repository
    val into = flag("out")?.let(repository::resolve)
    val adventures = listOf("plugins", "books").map { from.resolve("$it/adventures") }
        .filter { it.isDirectory() }
        .flatMap { it.listDirectoryEntries() }
        .filter { it.resolve("plugin.yaml").exists() }
        .associateBy { it.name }
    if (voice !in NARRATOR_VOICES) throw ToolError("Unknown voice $voice")
    val id = words.firstOrNull()
    if (id == null) {
        out("Adventures: ${adventures.keys.sorted().joinToString(", ")}")
        out(USAGE)
    } else {
        val root = adventures[id] ?: throw ToolError("$id isn't an adventure here")
        val texts = narratedTexts(root)
        if (texts.isEmpty()) throw ToolError("$id has no scenes")
        narrate(id, into?.resolve(id) ?: root.resolve("narration"), texts, voice, synth, encoder, out)
    }
    0
} catch (failed: ToolError) {
    err(failed.message.orEmpty())
    1
} catch (failed: IOException) {
    err("Can't read or write: ${failed.message}")
    1
}

fun main(args: Array<String>) {
    val cache = Path.of(System.getProperty("user.home"), ".cache", "re-roll", "kokoro", "1939ad2a8e416c0acfeecc08a694d14ef25f2231")
    val synth = KokoroSynthesizer(ModelFiles(cache, ::println))
    exitProcess(runNarrate(args.toList(), Path.of(""), synth, FfmpegOpusEncoder(), ::println, System.err::println))
}
