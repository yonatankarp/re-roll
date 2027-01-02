package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// Guidance (SRD 5.2.1): an Action, a touch, one willing creature adds 1d4 to its checks with the skill its caster
// picks, with Concentration, a minute at most.

internal const val GUIDANCE_KEY = "spell:srd52:spell/guidance"

internal val GUIDANCE = Spell(
    spellId("guidance"), Spell.Level.of(0), 5,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(1), Automatic.Guidance(DiceExpression.of("1d4"), Skill.entries)),
    concentration = 1,
)

internal val GUIDING: ActiveEffect.Source = ActiveEffect.Source.of(GUIDANCE_KEY)

/** The cleric pregen's build at level 1 with Guidance beside Sacred Flame. */
internal val A_GUIDING_BUILD = clericPregen(1, cantrips = listOf(SACRED_FLAME, GUIDANCE)).built()

/** The cleric pregen as the player, with Guidance beside Sacred Flame. */
internal fun theClericGuiding(): Actor = thePlayer(SRD_CLERIC).copy(build = A_GUIDING_BUILD)

/** What Guidance cast by [caster] leaves on a creature guided in [skill]: 1d4 to its checks with it, until [runsOut]. */
internal fun guidedIn(skill: Skill, caster: ActorId = ActorId.PLAYER, runsOut: ActiveEffect.RunsOut? = null): ActiveEffect = ActiveEffect(
    GUIDING, caster,
    ActiveEffect.What.Changes(Modifier.Adds(RollBonus(RollBonus.Roll.Checks, DiceExpression.of("1d4"), skill = skill))),
    ActiveEffect.Lasts.WhileConcentrating, runsOut,
)
