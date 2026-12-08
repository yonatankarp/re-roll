package com.yonatankarp.reroll.yaml.sound

import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.plugin.outside
import java.nio.file.Path
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

class FileSoundSourceTest {
    private val road = SoundPath.of("plugins/adventures/goblin-ambush/narration/af_heart/bbabfafd9dc0d.ogg")

    @Test
    fun `a sound is read as the bytes its file holds`() {
        // Given
        val expected = repository.resolve(road.value).readBytes().toList()

        // When
        val actual = FileSoundSource(repository).read(road).bytesRead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that is not there is missing`() {
        // Given
        val expected = Sound.Missing

        // When
        val actual = FileSoundSource(repository).read(SoundPath.of("plugins/adventures/goblin-ambush/narration/x.ogg"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound reached through a symlink that leads out of the storage is missing`() {
        // Given
        val storage = aStorage { link("p/adventures/tale/narration/road.ogg", outside.toString()) }
        val expected = Sound.Missing

        // When
        val actual = FileSoundSource(storage.folder).read(SoundPath.of("p/adventures/tale/narration/road.ogg"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder named as a sound is missing`() {
        // Given
        val storage = aStorage { emptyFolder("p/adventures/tale/narration/road.ogg") }
        val expected = Sound.Missing

        // When
        val actual = FileSoundSource(storage.folder).read(SoundPath.of("p/adventures/tale/narration/road.ogg"))

        // Then
        assertEquals(expected, actual)
    }

    /** The bytes of a sound found, or none when it is missing. */
    private val Sound.bytesRead: List<Byte>
        get() = when (this) {
            is Sound.Found -> bytes.toList()
            Sound.Missing -> emptyList()
        }
}
