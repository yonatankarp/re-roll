package com.yonatankarp.reroll.yaml.install

/**
 * One folder of the content folder, [name] in [folder], or the one shared file, put in place whole: each of its
 * [files] by its name in the zip, to its path inside the part, "" for the shared file.
 */
internal class Part(val folder: PartFolder, val name: String, val files: Map<String, String>) {
    /** Where the part goes in the content folder. */
    val where: String get() = "${folder.word}/$name"

    /** Whether the part is the shared file rather than a folder. */
    val shared: Boolean get() = where == GLOSSARY
}
