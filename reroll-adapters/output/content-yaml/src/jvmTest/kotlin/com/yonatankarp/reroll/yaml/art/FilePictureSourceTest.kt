package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.plugin.outside
import java.nio.file.Path
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

class FilePictureSourceTest {
    private val cover = PicturePath.of("plugins/adventures/goblin-ambush/assets/cover.webp")

    @Test
    fun `a picture is read as the bytes its file holds`() {
        // Given
        val expected = repository.resolve(cover.value).readBytes().toList()

        // When
        val actual = FilePictureSource(Folders(repository)).read(cover).bytesRead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture that is not there is missing`() {
        // Given
        val expected = Picture.Missing

        // When
        val actual = FilePictureSource(Folders(repository)).read(PicturePath.of("plugins/adventures/goblin-ambush/assets/map.png"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture reached through a symlink that leads out of the storage is missing`() {
        // Given
        val storage = aStorage { link("p/adventures/tale/assets/cover.png", outside.toString()) }
        val expected = Picture.Missing

        // When
        val actual = FilePictureSource(Folders(storage.folder)).read(PicturePath.of("p/adventures/tale/assets/cover.png"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture reached through a symlink inside the storage is read`() {
        // Given
        val storage = aStorage {
            file("p/adventures/tale/assets/real.png", "PNG")
            link("p/adventures/tale/assets/cover.png", "real.png")
        }
        val expected = "PNG".encodeToByteArray().toList()

        // When
        val actual = FilePictureSource(Folders(storage.folder)).read(PicturePath.of("p/adventures/tale/assets/cover.png")).bytesRead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder named as a picture is missing`() {
        // Given
        val storage = aStorage { emptyFolder("p/adventures/tale/assets/cover.png") }
        val expected = Picture.Missing

        // When
        val actual = FilePictureSource(Folders(storage.folder)).read(PicturePath.of("p/adventures/tale/assets/cover.png"))

        // Then
        assertEquals(expected, actual)
    }

    /** The bytes of a picture found, or none when it is missing. */
    private val Picture.bytesRead: List<Byte>
        get() = when (this) {
            is Picture.Found -> bytes.toList()
            Picture.Missing -> emptyList()
        }
}
