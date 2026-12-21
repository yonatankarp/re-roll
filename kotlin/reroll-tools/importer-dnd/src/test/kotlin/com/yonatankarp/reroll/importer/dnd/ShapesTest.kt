package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A shapechanger's shapes read from its stat block's lines.
class ShapesTest {
    private val ashwolf = listOf(
        "Ashwolf", "Speed 30 ft., 40 ft. (Wolf Form Only), Climb 20 ft. (Hybrid Form Only)", "Traits",
        "Shape-Shift. The ashwolf shape-shifts into a Large wolf-humanoid hybrid or a Medium wolf, or it returns to its true humanoid form. Its statistics, other than its size and Speed, are the same in each form.",
        "Actions", "Multiattack (Humanoid or Hybrid Form Only). The ashwolf makes two attacks.", "Bite (Wolf or Hybrid Form Only). Melee Attack Roll: +4.",
    )
    private val witch = listOf(
        "Cinder Witch", "Speed 30 ft., Fly 60 ft.", "Bonus Actions",
        "Shape-Shift. The cinder witch shape-shifts into a Tiny cinder moth (Speed 5 ft., Fly Speed 30 ft.), or back into her true form (that of a Medium humanoid). Its Fly Speed is available only in its true form.",
    )

    private fun valueOf(shapes: Shapes?): Value =
        shapes?.let { Value.Mapping(listOf("shapes" to Value.Sequence(it.shapes), "cost" to Value.Text(it.cost))) } ?: Value.Null

    private fun names(shapes: Shapes?) = shapes?.shapes.orEmpty().map { (it["name"] as? Value.Text)?.text.orEmpty() }

    // The ashwolf's shapes take their Speeds from the Speed line by form and its Multiattack by its label; the
    // witch's moth takes its Speeds inline, but the Fly Speed only her true form has, and her true form its size from
    // "that of a Medium humanoid"; an entry that names no shapes and none at all are nothing; and one Shape-Shift
    // action a shape.
    @Test
    fun `a stat block's shapes are read from its shape-shift entry its labels and its speed line`() {
        // Given
        val expected = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/shapes.json").readText()

        // When
        val forms = listOf("Bite (Wolf or Hybrid Form Only)", "Magic Allergy (Individual Form Only; 1/Day)", "Claw", "Gust (Bat, Mist, or Wolf Forms Only)")
            .map { label -> formsOnly(label)?.let { found -> Value.Sequence(found.map(Value::Text)) } ?: Value.Null }
        val witchShapes = shapesIn(witch, null)
        val actual = jsonText(
            Value.Mapping(
                listOf(
                    "forms" to Value.Sequence(forms),
                    "ashwolf" to valueOf(shapesIn(ashwolf, "medium")),
                    "witch" to valueOf(witchShapes),
                    "unread" to valueOf(shapesIn(listOf("Speed 30 ft.", "Actions", "Shape-Shift. The thing changes."), "small")),
                    "none" to valueOf(shapesIn(listOf("Speed 30 ft.", "Actions", "Claw. Melee Attack Roll: +3."), "small")),
                    "actions" to Value.Sequence(shapeShiftActions(names(witchShapes), "bonusAction")),
                ),
            ),
        ) + "\n"

        // Then
        assertEquals(expected, actual)
    }
}
