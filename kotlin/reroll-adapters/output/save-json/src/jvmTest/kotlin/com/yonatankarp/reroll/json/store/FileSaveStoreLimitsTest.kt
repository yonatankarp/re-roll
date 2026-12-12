package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.json.fixtures.A_PLAYERS_CARD
import com.yonatankarp.reroll.json.fixtures.THE_RING
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// What saves kept as files cannot keep: a name whose file name passes 255 bytes, `.json` and all, where a lower case
// letter takes one byte, a capital three and an accented letter six; a save that a link leads out of them; and a save
// that is there and cannot be read, which is told apart from one that is missing.
class FileSaveStoreLimitsTest {
    private val root: Path = Files.createTempDirectory("saves").toRealPath()
    private val saves = FileSaveStore(root)
    private val posix = "posix" in root.fileSystem.supportedFileAttributeViews()

    private fun slot(name: String) = SaveName(THE_RING, name)

    @Test
    fun `a name as long as a file name can hold is kept`() {
        // Given
        val names = listOf("a".repeat(250), "A".repeat(83) + "a", "é".repeat(41) + "aaaa")
        val expected = names.map { Saved.Kept }

        // When
        val actual = names.map { saves.write(slot(it), SavedText("saved"), A_PLAYERS_CARD) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name one byte longer than a file name can hold is not kept`() {
        // Given
        val names = listOf("a".repeat(251), "A".repeat(83) + "aa", "é".repeat(41) + "aaaaa")
        val expected = names.map { Saved.NameTooLong }

        // When
        val actual = names.map { saves.write(slot(it), SavedText("saved"), A_PLAYERS_CARD) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is read under a name too long to be kept`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        val expected = SaveStore.Read.Missing

        // When
        val actual = saves.read(slot("A".repeat(83) + "aa"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that a link leads out of the saves is not read`() {
        // Given
        val secret = Files.createTempDirectory("elsewhere").toRealPath().resolve("secret.json").also { it.writeText("secret") }
        root.resolve("the-ring").createDirectories().resolve("slot.json").createSymbolicLinkPointingTo(secret)
        val expected = SaveStore.Read.NotRead("${root.resolve("the-ring/slot.json")} leads out of $root")

        // When
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that a link leads to inside the saves is read`() {
        // Given
        val expected = SaveStore.Read.Found(SavedText("saved"))
        saves.write(slot("kept"), expected.text, A_PLAYERS_CARD)
        root.resolve("the-ring/slot.json").createSymbolicLinkPointingTo(root.resolve("the-ring/kept.json"))

        // When
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose link leads to itself is there and is not read`() {
        // Given
        // The reason read is a POSIX system's words; Windows words a link that leads to itself otherwise.
        assumeTrue(posix)
        val link = root.resolve("the-ring").createDirectories().resolve("slot.json")
        link.createSymbolicLinkPointingTo(link)
        val expected = SaveStore.Read.NotRead("$link: Too many levels of symbolic links or unable to access attributes of symbolic link")

        // When
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save in an adventures folder that cannot be searched is there and is not read`() {
        // Given
        // Only a file system with POSIX permissions can lock a folder, and none is locked to the superuser.
        assumeTrue(posix && System.getProperty("user.name") != "root")
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        val folder = root.resolve("the-ring").also { Files.setPosixFilePermissions(it, emptySet()) }
        val expected = SaveStore.Read.NotRead("${folder.resolve("slot.json")}: Permission denied")

        // When
        val actual = saves.read(slot("slot")).also { Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwx------")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose adventures folder is a file is not kept in the file systems words`() {
        // Given
        root.resolve("the-ring").writeText("not a folder")
        val expected = Saved.NotKept("${root.resolve("the-ring")}: File exists")

        // When
        val actual = saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose adventures folder is a link to nothing is not kept and says why`() {
        // Given
        root.resolve("the-ring").createSymbolicLinkPointingTo(root.resolve("gone"))
        val expected = Saved.NotKept("${root.resolve("the-ring")}: A link that leads to no folder")

        // When
        val actual = saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)

        // Then
        assertEquals(expected, actual)
    }
}
