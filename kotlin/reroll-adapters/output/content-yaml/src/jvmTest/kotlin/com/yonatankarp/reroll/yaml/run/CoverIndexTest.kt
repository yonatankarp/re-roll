package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// What an adventure's art index must be for it to give the adventure a cover: a list of maps, each with a file, and
// any of a monster, lists of names and a face of numbers, beside keys it does not read. One entry that is not gives
// no cover from the whole index. Of the entries, only a picture with a bare name is a cover.
class CoverIndexTest {
    @Test
    fun `an art index gives a cover only when every entry reads as an index entry`() {
        // Given
        val expected = mapOf(
            """[{"file": "c.png", "cover": ["tale"]}]""" to "c.png",
            """[{"file": "c.png", "cover": ["tale"], "extra": 1}]""" to "c.png",
            """[{"file": "c.png", "cover": ["tale"], "monster": "m", "subjects": ["s"], "chapter": ["tale:a"], "items": ["i"], "treasure": ["coins"], "face": {"x": 0.5, "y": 0.5, "size": 1, "z": "q"}}]""" to "c.png",
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "monster": 3}]""" to null,
            """[{"file": "d.png", "subjects": ["s", 1]}, {"file": "c.png", "cover": ["tale"]}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "face": {"x": 1, "y": 1}}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "face": {"x": "1", "y": 1, "size": 1}}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "face": null}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "items": null}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "treasure": [1]}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"file": "d.png", "chapter": [1]}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, {"cover": ["tale"]}]""" to null,
            """[{"file": "c.png", "cover": ["tale"]}, 3]""" to null,
            """[{"file": 3, "cover": ["tale"]}]""" to null,
            """[{"file": "c.png", "cover": "tale"}]""" to null,
            """{"file": "c.png", "cover": ["tale"]}""" to null,
            """[]""" to null,
            """null""" to null,
            """[{"file": "", "cover": ["tale"]}]""" to null,
            """[{"file": "c.txt", "cover": ["tale"]}, {"file": "c.PNG", "cover": ["tale"]}]""" to "c.PNG",
            """[{"file": "a/c.png", "cover": ["tale"]}, {"file": "c.gif", "cover": ["tale"]}]""" to "c.gif",
            """[{"file": "c.png", "cover": ["other", "tale"]}]""" to "c.png",
            """[{"file": "c.png", "cover": []}, {"file": "d.jpeg", "cover": ["tale"]}]""" to "d.jpeg",
        )

        // When
        val actual = expected.keys.associateWith { index ->
            val storage = aStorage {
                plugin("p/adventures/tale", kind = "adventure")
                file("p/adventures/tale/adventure.yaml", "title: Tale\n")
                file("p/adventures/tale/assets/index.json", index)
            }
            storage.source("p").adventures().single().cover?.value?.removePrefix("p/adventures/tale/assets/")
        }

        // Then
        assertEquals(expected, actual)
    }
}
