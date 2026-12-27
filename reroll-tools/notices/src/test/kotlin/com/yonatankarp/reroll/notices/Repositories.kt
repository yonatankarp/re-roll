package com.yonatankarp.reroll.notices

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

private const val FONTS = "kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts"
private const val CONCENTUS = "kotlin/third-party/concentus"
private const val APACHE = "kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/licences/apache-2.0.txt"

/** The opening of the Apache License 2.0's text, which a repository's copy of it starts with unless it is replaced. */
const val APACHE_TEXT = "                                 Apache License\n                           Version 2.0, January 2004\n"

/** A repository in a folder of its own, its files written by [files]. */
fun aRepository(files: Repository.() -> Unit): Path = Repository(Files.createTempDirectory("notices")).apply(files).folder

/** A repository being written: the fonts' and Concentus' folders, the Apache License 2.0's text, and files anywhere. */
class Repository(val folder: Path) {
    init {
        folder.resolve(FONTS).createDirectories()
        folder.resolve(CONCENTUS).createDirectories()
        apacheText("\n$APACHE_TEXT")
    }

    fun file(path: String, text: String) {
        folder.resolve(path).parent.createDirectories()
        folder.resolve(path).writeText(text)
    }

    fun fontsFile(name: String, text: String) = file("$FONTS/$name", text)

    fun concentusFile(name: String, text: String) = file("$CONCENTUS/$name", text)

    fun apacheText(text: String) = file(APACHE, text)
}

/**
 * Two adventures' art and sounds credited, the clips of their narration in two voices beside each folder's index, which
 * lists each with its model (a file named as one in a voice's folder is a clip, and an Ogg clip is listed by the mp3 of
 * its name), an adventure with no narration and a rules plugin's folder named
 * narration, one credit with a pipe in its title and one with no changes, the UI's
 * sounds credited, a build's and Gradle's copies of a credits file, the fonts' two licence files (one with Windows line ends and
 * a fence of backticks inside) beside a file not named as a licence, and Concentus with no licence file.
 */
fun aRepositoryWithCreditsAndLicences(): Path = aRepository {
    file(
        "plugins/adventures/tale/assets/credits.json",
        """[{"file":"cover.webp","title":"A Road | Pines","author":"A Painter","source":"https://example.org/road","licence":"PD","changes":"resized, WebP"},{"file":"wind.ogg","title":"Wind","author":"A Recorder","source":"https://example.org/wind","licence":"CC0-1.0"}]""" + "\n",
    )
    file(
        "plugins/adventures/alpha/credits.json",
        """[{"file":"map.webp","title":"Map","author":"A Drawer","source":"https://example.org/map","licence":"CC-BY-3.0","changes":"drawn onto a map"}]""" + "\n",
    )
    file(
        "kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/sounds/credits.json",
        """[{"file":"dice.ogg","title":"Dice","author":"A Sound Maker","source":"https://example.org/dice","licence":"CC0-1.0","changes":"trimmed"}]""" + "\n",
    )
    file(
        "plugins/adventures/tale/narration/index.yaml",
        "version: 1\nclips:\n" +
            "  bm_george/f2.ogg: {scene: a, voice: bm_george, seconds: 1, model: Kokoro-82M}\n" +
            "  af_heart/a1.mp3: {scene: a, voice: af_heart, seconds: 1, model: Kokoro-82M}\n" +
            "  af_heart/index.yaml: {scene: a, voice: af_heart, seconds: 1, model: Kokoro-82M}\n",
    )
    file("plugins/adventures/tale/narration/bm_george/f2.ogg", "clip\n")
    file("plugins/adventures/tale/narration/af_heart/a1.ogg", "clip\n")
    file("plugins/adventures/tale/narration/af_heart/a1.mp3", "clip\n")
    file("plugins/adventures/tale/narration/af_heart/index.yaml", "clip\n")
    file("plugins/adventures/alpha/narration/index.yaml", "version: 1\nclips:\n  af_heart/c3.ogg: {scene: a, voice: af_heart, seconds: 1, model: Kokoro-82M}\n")
    file("plugins/adventures/alpha/narration/af_heart/c3.ogg", "clip\n")
    file("plugins/adventures/quiet/plugin.yaml", "id: quiet\n")
    file("plugins/rules/lore/narration/af_heart/r4.ogg", "clip\n")
    file("kotlin/.gradle/credits.json", """[{"file":"y.ogg","title":"Cached","author":"y","source":"y","licence":"y"}]""" + "\n")
    file("kotlin/reroll-app/desktop/build/credits.json", """[{"file":"x.ogg","title":"Built","author":"x","source":"x","licence":"x"}]""" + "\n")
    fontsFile("LICENSE.txt", "Font licence\r\nUse ``` with care\r\n\r\n")
    fontsFile("COPYING", "Copying terms\n")
    fontsFile("OFL.txt", "Not a licence by its name\n")
    concentusFile("README.md", "Concentus\n")
}

/** A repository whose one adventure carries a narration clip, [listed] in its narration index as written. */
fun aRepositoryNarrated(listed: String): Path = aRepository {
    file("plugins/adventures/tale/narration/index.yaml", "version: 1\nclips:\n$listed")
    file("plugins/adventures/tale/narration/af_heart/a1.ogg", "clip\n")
}

/** Nothing credited, and the fonts and Concentus carrying the same licence text. */
fun aRepositoryWithASharedLicence(): Path = aRepository {
    fontsFile("LICENSE", "Shared licence\n")
    concentusFile("LICENSE", "Shared licence\n")
}

/** The notices a repository's fixture should give, kept beside the tests as [name]. */
fun noticesOf(name: String): String = requireNotNull(Repository::class.java.getResource("/$name")) { "no $name" }.readText()
