package com.yonatankarp.reroll.save.system

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored
import kotlin.test.Test
import kotlin.test.assertEquals

// A rule system's own things stored under kinds namespaced with its id: the bout's winding, `bout:winded`.
class OwnKindsTest {
    private data class Winded(val by: Int)

    private val windings = OwnKinds(
        PluginId.of("bout"),
        { winded: Winded -> Kinded("winded", mapOf("by" to Stored.Whole(winded.by))) },
        { name, fields -> if (name == "winded") Winded(fields.whole("by")) else null },
    )

    @Test
    fun `a thing of the systems own is stored under its kind namespaced with the systems id then its fields`() {
        // Given
        val expected = listOf("kind" to Stored.Text("bout:winded"), "by" to Stored.Whole(2))

        // When
        val actual = windings.write(Winded(2)).fields.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kind namespaced with the systems id is read by the system under its own name`() {
        // Given
        val expected = Fields.Read.Value(Winded(2))

        // When
        val actual = Fields.read(windings.write(Winded(2))) { fields -> fields.ofKind { kind -> windings.read(kind, fields) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kind of another system of none or without the systems id is not one of the systems`() {
        // Given
        val kinds = listOf("d6:winded", "bout:madeUp", "bout:", "winded", ":winded", "bout")
        val expected = kinds.map { Fields.Read.Refused(SaveFlaw.UnknownKind("save", it)) }

        // When
        val actual = kinds.map { kind ->
            Fields.read(Stored.Record(mapOf("kind" to Stored.Text(kind), "by" to Stored.Whole(2)))) { fields ->
                fields.ofKind { windings.read(it, fields) }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record that names no kind is refused as malformed at its kind and not as of an unknown kind`() {
        // Given
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save.kind"))

        // When
        val actual = Fields.read(Stored.Record(mapOf("by" to Stored.Whole(2)))) { fields ->
            fields.ofKind { windings.read(it, fields) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
