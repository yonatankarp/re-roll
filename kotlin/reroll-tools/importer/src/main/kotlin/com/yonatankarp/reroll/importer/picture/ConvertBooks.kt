package com.yonatankarp.reroll.importer.picture

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * What converting a books folder's pictures did: the pictures [converted]; the battle maps [cropped] to the part their
 * fights use, and those [uncropped] because a scene shows them whole; the pictures [shrunk] to [MAX_SIDE]; the pictures
 * [skipped], with why; the pictures' bytes before and after; and the references [missing] a picture the books have in
 * no format.
 */
data class Report(
    val converted: Int,
    val cropped: List<String>,
    val uncropped: List<String>,
    val shrunk: List<String>,
    val skipped: List<String>,
    val bytesBefore: Long,
    val bytesAfter: Long,
    val missing: List<String>,
)

/** No screen shows more than this, so a bigger picture only costs memory and download. */
const val MAX_SIDE = 4096

private const val WEBP_MAX = 16383

private val old = JsRegex("""\.(png|jpe?g)$""", "i")
private val picture = JsRegex("""\.(png|jpe?g|webp)$""", "i")
private val textFile = JsRegex("""\.(ya?ml|json|md)$""", "i")

// A path naming a picture, as YAML, JSON and Markdown write them.
private val reference = JsRegex("""[\w./-]+\.(?:png|jpe?g|webp)\b""", "gi")
private val battlemapLine = JsRegex("""^\s*image: $""")
private val blockLines = listOf(
    JsRegex("""^(\s*)image: (\S+)$"""),
    JsRegex("""^(\s*)imageWidth: (\d+)$"""),
    JsRegex("""^(\s*)imageHeight: (\d+)$"""),
    JsRegex("""^(\s*)crop: \{ x: (\d+), y: (\d+), width: (\d+), height: (\d+) \}$"""),
)
private val leadingSpace = JsRegex("""^\s*""")
private val yamlText = JsRegex("""\.ya?ml$""")

private fun stem(path: String): String = picture.replace(path, "")

private fun isOld(path: String): Boolean = old.test(path)

/** [path] in folder [base], as a POSIX path with `.` and `..` worked out. */
private fun joined(base: String, path: String): String {
    val parts = mutableListOf<String>()
    for (part in "$base/$path".split("/")) {
        when (part) {
            "", "." -> Unit
            ".." -> if (parts.isNotEmpty() && parts.last() != "..") parts.removeAt(parts.lastIndex) else parts += part
            else -> parts += part
        }
    }
    return (if (base.startsWith("/")) "/" else "") + parts.joinToString("/")
}

private fun dirname(path: String): String = path.substringBeforeLast('/', ".").ifEmpty { "/" }

private class Reference(val file: String, val index: Int, val text: String, val target: String, val battlemap: Boolean)

private class Block(val file: String, val line: Int, val target: String, val imageWidth: Int, val imageHeight: Int, val crop: Crop)

/**
 * Converts the pictures under the books folder [rootFolder] to WebP through [codec], and crops each battle map to the
 * part its fights use, telling each picture written on [log]. Safe to run again: pictures done are passed over, and a
 * new PNG or JPEG, and the references to it, are picked up. Only file formats and framing change: YAML, JSON and
 * Markdown are edited as text, so the books' words stay as they are. A battle map whose file is not the size its
 * fights say, or a reference this run left naming a picture's old file, stops it.
 */
fun convertBooks(rootFolder: File, codec: PictureCodec, log: (String) -> Unit = {}): Report {
    val root = rootFolder.absoluteFile.invariantSeparatorsPath
    fun relative(path: String) = path.removePrefix("$root/")
    fun size(path: String) = codec.size(File(path))
    val files = walk(root)
    val pictures = LinkedHashMap<String, MutableList<String>>()
    for (file in files.filter { picture.test(it) }) pictures.getOrPut(stem(file)) { mutableListOf() } += file
    val skipped = mutableListOf<String>()
    for ((key, paths) in pictures.entries.toList()) {
        if (paths.count(::isOld) > 1) {
            skipped += "${relative(key)}: both ${paths.joinToString(" and ") { "." + it.substringAfterLast('.') }}"
            pictures.remove(key)
        }
    }
    val bytesBefore = pictures.values.flatten().sumOf { File(it).length() }

    // Every reference, resolved against the file's folder and its plugin's root (where plugin.yaml is).
    val texts = LinkedHashMap<String, String>()
    val references = mutableListOf<Reference>()
    val pluginRoots = files.filter { it.endsWith("/plugin.yaml") }.map(::dirname).toSet()
    for (file in files.filter { textFile.test(it) }) {
        val text = File(file).readText()
        texts[file] = text
        val bases = mutableListOf(dirname(file))
        var folder = dirname(file)
        while (folder.startsWith(root)) {
            if (folder in pluginRoots) bases += folder
            if (folder == root) break
            folder = dirname(folder)
        }
        for (match in reference.findAll(text)) {
            val target = bases.map { stem(joined(it, match.value)) }.firstOrNull { it in pictures } ?: continue
            val lineStart = text.lastIndexOf('\n', match.range.first - 1) + 1
            references += Reference(file, match.range.first, match.value, target, battlemapLine.test(text.substring(lineStart, match.range.first)))
        }
    }
    val blocks = battlemapBlocks(texts, references)

    // Which pictures need writing, and the crop for each battle map that only fights use.
    val shownWhole = references.filterNot { it.battlemap }.map { it.target }.toSet()
    val highQuality = blocks.map { it.target }.toSet() + indexedMaps(root, files, pictures)
    val crops = LinkedHashMap<String, Crop>()
    val reframed = LinkedHashMap<Block, Crop>()
    val uncropped = mutableSetOf<String>()
    val leftovers = mutableListOf<String>()
    for ((key, group) in blocks.groupBy { it.target }) {
        val paths = pictures[key].orEmpty()
        val source = paths.firstOrNull(::isOld) ?: paths.firstOrNull() ?: continue
        val done = paths.firstOrNull { it.endsWith(".webp") }
        val size = size(source)
        fun matches(block: Block, of: Size) = block.imageWidth == of.width && block.imageHeight == of.height
        if (!group.all { matches(it, size) }) {
            // A stop between writing the WebP and removing the old file leaves the YAML measured on the WebP.
            if (done != null && source != done && group.all { matches(it, size(done)) }) {
                leftovers += source
                continue
            }
            throw IllegalStateException("${relative(source)} is ${size.width}×${size.height}, but its battle maps say otherwise")
        }
        if (key in shownWhole) {
            uncropped += relative("$key.webp")
            continue
        }
        val union = Crop.union(group.map { it.crop })
        if (union.width == size.width && union.height == size.height) continue
        crops[key] = union
        for (block in group) reframed[block] = union
    }

    // Pictures bigger than MAX_SIDE shrink to fit it. A battle map's image keeps its pixels, which its squares are
    // measured in, so a fight never needs its numbers redone.
    val mapImages = blocks.map { it.target }.toSet()
    val shrink = mutableSetOf<String>()
    for ((key, paths) in pictures) {
        val source = paths.firstOrNull(::isOld) ?: paths.firstOrNull() ?: continue
        if (key in mapImages) continue
        val size = size(source)
        if (maxOf(size.width, size.height) > MAX_SIDE) shrink += key
    }

    // Write each WebP beside its old file, then point the text at it, then take the old file away.
    val jobs = pictures.filter { (key, paths) -> key in crops || key in shrink || paths.any(::isOld) }
        .filterKeys { key -> leftovers.none { stem(it) == key } }
    var converted = 0
    val unwritten = mutableSetOf<String>()
    for ((key, paths) in jobs) {
        val source = paths.firstOrNull(::isOld) ?: "$key.webp"
        val size = size(source)
        if (key !in shrink && (size.width > WEBP_MAX || size.height > WEBP_MAX)) {
            skipped += "${relative(source)}: ${size.width}×${size.height} is over WebP's limit"
            unwritten += key
            continue
        }
        val crop = crops[key]
        var image = codec.read(File(source))
        if (crop != null) image = image.getSubimage(crop.x, crop.y, crop.width, crop.height)
        if (key in shrink) image = shrunk(image)
        val part = File("$key.webp.part")
        codec.write(image, key in highQuality, part)
        check(part.renameTo(File("$key.webp")) || File("$key.webp").delete() && part.renameTo(File("$key.webp"))) { "Could not write $key.webp" }
        converted += 1
        log(relative(source) + (if (crop != null) " (cropped)" else "") + (if (key in shrink) " (shrunk)" else "") + (if (key in highQuality) " (map)" else ""))
    }
    // A shrunk picture's size in its art index, by the index file.
    val resized = LinkedHashMap<String, MutableList<Triple<String, Int, Int>>>()
    for (key in shrink) {
        if (key in unwritten) continue
        val written = size("$key.webp")
        val index = "${dirname(key)}/index.json"
        resized.getOrPut(index) { mutableListOf() } += Triple("${key.substring(dirname(key).length + 1)}.webp", written.width, written.height)
    }

    for ((file, text) in texts) {
        val edits = references.filter { it.file == file && isOld(it.text) && it.target !in unwritten }
            .sortedByDescending { it.index }
        // References first, while their places hold; they never add a line, so a block's line numbers hold after.
        var next = edits.fold(text) { built, edit -> built.replaceRange(edit.index, edit.index + edit.text.length, old.replace(edit.text, ".webp")) }
        val lines = next.split("\n").toMutableList()
        var reframedHere = false
        for ((block, union) in reframed) {
            if (block.file != file) continue
            val crop = block.crop.rebased(union)
            val indent = leadingSpace.find(lines.getOrElse(block.line + 1) { "" })?.value.orEmpty()
            lines[block.line + 1] = "${indent}imageWidth: ${union.width}"
            lines[block.line + 2] = "${indent}imageHeight: ${union.height}"
            lines[block.line + 3] = "${indent}crop: { x: ${crop.x}, y: ${crop.y}, width: ${crop.width}, height: ${crop.height} }"
            reframedHere = true
        }
        next = lines.joinToString("\n")
        var sizedHere = false
        for ((name, width, height) in resized[file].orEmpty()) {
            val entry = JsRegex("(\"file\":\\s*\"${escaped(name)}\"[^}]*?\"width\":\\s*)\\d+(\\s*,\\s*\"height\":\\s*)\\d+")
            val sized = entry.replace(next, "$1$width$2$height")
            sizedHere = sizedHere || sized != next
            next = sized
        }
        if (edits.isEmpty() && !reframedHere && !sizedHere) continue
        File(file).writeText(next)
    }

    for ((key, paths) in pictures) {
        if (key in unwritten) continue
        paths.filter(::isOld).forEach { File(it).delete() }
    }

    val missing = selfCheck(root, codec)
    val after = walk(root).filter { picture.test(it) }
    return Report(
        converted,
        crops.keys.map { relative("$it.webp") }.sorted(),
        uncropped.sorted(),
        shrink.filter { it !in unwritten }.map { relative("$it.webp") }.sorted(),
        skipped.sorted(),
        bytesBefore,
        after.sumOf { File(it).length() },
        missing,
    )
}

/** [bytes] in gigabytes to two places, as the report prints them. */
fun gigabytes(bytes: Long): String = BigDecimal(bytes / 1e9).setScale(2, RoundingMode.HALF_UP).toPlainString() + " GB"

// [text] with every character a pattern reads as more than itself escaped.
private fun escaped(text: String): String = buildString {
    text.forEach {
        if (it in ".*+?^${'$'}{}()|[]\\") append('\\')
        append(it)
    }
}

// Every file under [folder], those whose names start with a dot left out, in name order folder by folder.
private fun walk(folder: String): List<String> = File(folder).listFiles().orEmpty().filterNot { it.name.startsWith(".") }
    .sortedBy { it.name }
    .flatMap { item ->
        val path = "$folder/${item.name}"
        when {
            item.isDirectory -> walk(path)
            item.isFile -> listOf(path)
            else -> emptyList()
        }
    }

// A picture cut down to fit MAX_SIDE on its longer side, its shape kept.
private fun shrunk(image: BufferedImage): BufferedImage {
    val scale = MAX_SIDE.toDouble() / maxOf(image.width, image.height)
    val width = maxOf(1, Math.round(image.width * scale).toInt())
    val height = maxOf(1, Math.round(image.height * scale).toInt())
    val out = BufferedImage(width, height, if (image.colorModel.hasAlpha()) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB)
    val graphics = out.createGraphics()
    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    graphics.drawImage(image, 0, 0, width, height, null)
    graphics.dispose()
    return out
}

// Each battle map's image, imageWidth, imageHeight and crop lines, which the books write the same way every time.
private fun battlemapBlocks(texts: Map<String, String>, references: List<Reference>): List<Block> =
    references.filter { it.battlemap }.map { ref ->
        val text = texts[ref.file].orEmpty()
        val line = text.substring(0, ref.index).count { it == '\n' }
        val lines = text.split("\n").drop(line).take(4)
        val found = blockLines.mapIndexed { at, pattern -> pattern.find(lines.getOrElse(at) { "" }) }
        val width = found[1]
        val height = found[2]
        val crop = found[3]
        check(width != null && height != null && crop != null) {
            "${ref.file}:${line + 1}: a battle map not laid out as image, imageWidth, imageHeight, crop"
        }
        Block(
            ref.file, line, ref.target, width.groupValues[2].toInt(), height.groupValues[2].toInt(),
            Crop(crop.groupValues[2].toInt(), crop.groupValues[3].toInt(), crop.groupValues[4].toInt(), crop.groupValues[5].toInt()),
        )
    }

// Pictures the books' art indexes tag as maps, or as monster faces cut into tokens: these keep crisp lines.
private fun indexedMaps(root: String, files: List<String>, pictures: Map<String, List<String>>): List<String> =
    files.filter { it.endsWith("/index.json") && it.startsWith("$root/assets") }.flatMap { file ->
        val entries = (readYamlValue(File(file).readText()) as? Value.Sequence)?.items.orEmpty()
        entries.mapNotNull { entry ->
            val item = entry as? Value.Mapping ?: return@mapNotNull null
            val name = (item["file"] as? Value.Text)?.text ?: return@mapNotNull null
            val key = stem(joined(dirname(file), name))
            key.takeIf { it in pictures && (item["kind"] == Value.Text("map") || item.entries.any { it.first == "face" }) }
        }
    }

// Fails loudly where a battle map's size is not its file's, or a reference still names a converted picture's old
// file; gives the references to pictures the books never had.
private fun selfCheck(root: String, codec: PictureCodec): List<String> {
    val files = walk(root)
    val problems = mutableListOf<String>()
    val missing = mutableListOf<String>()
    val texts = files.filter { (it.contains("/adventures/") && yamlText.test(it)) || (it.startsWith("$root/assets") && it.endsWith("/index.json")) }
    val existing = files.toSet()
    val pluginRoots = files.filter { it.endsWith("/plugin.yaml") }.map(::dirname)
    for (file in texts) {
        val text = File(file).readText()
        val plugin = pluginRoots.firstOrNull { file.startsWith("$it/") }
        for (match in reference.findAll(text)) {
            val lineStart = text.lastIndexOf('\n', match.range.first - 1) + 1
            if (text.substring(lineStart).trimStart().startsWith("#")) continue
            val named = (listOf(dirname(file)) + listOfNotNull(plugin)).map { joined(it, match.value) }
            if (named.any { it in existing }) continue
            // The picture under another extension means this run left the reference behind; under none, it was missing before.
            val elsewhere = named.any { path -> listOf(".png", ".jpg", ".jpeg", ".webp").any { stem(path) + it in existing } }
            (if (elsewhere) problems else missing) += "${file.removePrefix("$root/")} names ${match.value}, which isn't there"
        }
        if (plugin == null) continue
        val lines = text.split("\n")
        for (at in lines.indices) {
            val image = blockLines[0].find(lines[at]) ?: continue
            val width = blockLines[1].find(lines.getOrElse(at + 1) { "" }) ?: continue
            val height = blockLines[2].find(lines.getOrElse(at + 2) { "" }) ?: continue
            val crop = blockLines[3].find(lines.getOrElse(at + 3) { "" }) ?: continue
            val path = joined(plugin, image.groupValues[2])
            if (path !in existing) continue
            val size = codec.size(File(path))
            val (x, y, w, h) = crop.groupValues.drop(2).map(String::toInt)
            if (size.width != width.groupValues[2].toInt() || size.height != height.groupValues[2].toInt()) {
                problems += "${file.removePrefix("$root/")}:${at + 1}: ${image.groupValues[2]} is ${size.width}×${size.height}, not ${width.groupValues[2]}×${height.groupValues[2]}"
            } else if (x + w > size.width || y + h > size.height) {
                problems += "${file.removePrefix("$root/")}:${at + 1}: the crop runs off ${image.groupValues[2]}"
            }
        }
    }
    check(problems.isEmpty()) { "Check failed:\n${problems.joinToString("\n")}" }
    return missing
}
