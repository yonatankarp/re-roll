package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BANE
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.DIVINE_FAVOR
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.HEX
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SCORCHING_RAY
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import kotlin.test.Test

/** Level 5, 90 feet: a foe, and one more for each higher slot level, makes a Wisdom save or is Paralyzed while held. */
private val HOLD_MONSTER = Spell(
    spellId("hold-monster"), Spell.Level.of(5), 90,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed)), moreTargets = 1),
    concentration = 1,
    seen = true,
)

// Each shipped spell the rules are tested with is read to the spell they test, compared through what it does.
class SpellsTest {
    @Test
    fun `each shipped spell plays as the rules read it`() {
        // Given
        val rows = mapOf(
            "fire bolt is a cantrip attack of a d10 of fire that grows a d10 a tier" to ("srd52:spell/fire-bolt" to seen(FIRE_BOLT)),
            "ray of frost is a cantrip attack of a d8 of cold, its slow left off" to ("srd52:spell/ray-of-frost" to seen(RAY_OF_FROST)),
            "guiding bolt opens its target to the next attack and adds a d6 a slot" to ("srd52:spell/guiding-bolt" to seen(GUIDING_BOLT)),
            "acid arrow leaves acid for the end of its target's turn and halves on a miss" to ("srd52:spell/acid-arrow" to seen(ACID_ARROW)),
            "sacred flame is a dexterity save against a d8 of radiant that grows a d8 a tier" to ("srd52:spell/sacred-flame" to seen(SACRED_FLAME)),
            "cure wounds heals a creature touched by two d8 and two more a slot" to ("srd52:spell/cure-wounds" to seen(CURE_WOUNDS)),
            "healing word heals with a bonus action from sixty feet" to ("srd52:spell/healing-word" to seen(HEALING_WORD)),
            "magic missile makes three darts of force and one more a slot" to ("srd52:spell/magic-missile" to seen(MAGIC_MISSILE)),
            "bless adds a d4 to attacks and saves of three allies held with concentration" to ("srd52:spell/bless" to seen(BLESS)),
            "bane takes a d4 off attacks and saves of three foes failing a charisma save while held, and one more a slot" to ("srd52:spell/bane" to seen(BANE)),
            "sleep makes the foes chosen in a sphere save or fall asleep" to ("srd52:spell/sleep" to seen(SLEEP)),
            "shield raises its caster's armor class by five as a reaction to a hit" to ("srd52:spell/shield" to seen(SHIELD)),
            "mage armor gives an unarmoured creature touched a base armor class of thirteen" to ("srd52:spell/mage-armor" to seen(MAGE_ARMOR)),
            "aid raises three allies' hit points by five, and five more a slot" to ("srd52:spell/aid" to seen(AID)),
            "scorching ray makes three rays of 2d6 fire, and one more a slot" to ("srd52:spell/scorching-ray" to seen(SCORCHING_RAY)),
            "hold monster paralyzes a foe failing its wisdom save while held, and one more a slot" to ("srd52:spell/hold-monster" to seen(HOLD_MONSTER)),
            "lesser restoration ends a condition with a bonus action" to ("srd52:spell/lesser-restoration" to seen(LESSER_RESTORATION)),
            "shield of faith raises an ally's armor class by two while held" to ("srd52:spell/shield-of-faith" to seen(SHIELD_OF_FAITH)),
            "hex curses a foe with a d6 of necrotic and a hindered ability while held, and moves" to ("srd52:spell/hex" to seen(HEX)),
            "divine favor adds a d4 of radiant to its caster's weapon hits for a minute" to ("srd52:spell/divine-favor" to seen(DIVINE_FAVOR)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> seen(shipped<SpellEntry>(row.first)) }

        // Then
        assertRows(expected, actual)
    }
}
