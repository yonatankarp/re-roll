package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenMastering
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// Fights for the masteries no pregen's weapon has: the fighter made to master other SRD weapons, carrying only those.

/** The rulebook of a run with the SRD's pregens and monsters, the zombie among them, and the SRD weapons the masteries are played with. */
val MASTERY_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR,
            SRD_WEAPONS + mapOf(
                "maul" to SrdEquipment.maul, "trident" to SrdEquipment.trident, "club" to SrdEquipment.club,
                "greatsword" to SrdEquipment.greatsword, "glaive" to SrdEquipment.glaive,
                "warhammer" to SrdEquipment.warhammer, "heavy-crossbow" to SrdEquipment.heavyCrossbow,
                "greataxe" to SrdEquipment.greataxe, "halberd" to SrdEquipment.halberd,
            ).mapKeys { (name, _) -> srdItem(name) },
            SRD_SHIELDS,
            SRD_MONSTERS + TACTIC_GOBLINS + CONDITION_IMMUNE_GOBLINS + SIZED_MONSTERS + LEGENDARY_GOBLINS +
                (Monster.Id(SRD_ZOMBIE) to SrdMonsters.zombie),
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The rules of a run by [MASTERY_RULEBOOK]. */
val MASTERY_RULES = DndSystem(MASTERY_RULEBOOK)

/** The fighter mastering the SRD weapons named [items], carrying only those. */
fun theFighterMastering(vararg items: String): Actor = thePlayer(SRD_FIGHTER).copy(
    build = fighterPregenMastering(*items).built(),
    inventory = Actor.Inventory(items.map(::srdItem), emptyList()),
)

/** The fighter mastering the SRD weapon named [item] on 5,5 and a goblin warrior (or [goblin]) on 5,4. */
fun aFighterWithA(item: String, goblin: Actor = aGoblin()): DndState =
    anArena(theFighterMastering(item) to Square(5, 5), goblin to Square(5, 4))

/** The weapon the fighter attacks with for the SRD item named [item]. */
fun swinging(item: String) = KnownAction.Id.Wielded(srdItem(item))

/** What the fighter's hit on [target] with [action], having dealt [dealt], adds by its mastery, on dice showing [faces]. */
fun DndState.masteryOfTheHit(action: KnownAction.Id, dealt: Int, vararg faces: Int, target: ActorId = GOBLIN) =
    MASTERY_RULES.runFrame(DndFrame.MasteryHit(ActorId.PLAYER, action, target, dealt), this, ScriptedDice(faces.toList()))
        .let { it.events to it.next }

/** What the fighter's miss at the goblin with [action] does by its mastery. */
fun DndState.masteryOfTheMiss(action: KnownAction.Id) =
    MASTERY_RULES.runFrame(DndFrame.MasteryMiss(ActorId.PLAYER, action, GOBLIN), this, noDice()).let { it.events to it.next }

/** The effect [mastery] leaves, given by [by]: [what] it does, for as long as it [lasts]. */
fun masteryEffect(mastery: String, by: ActorId, what: ActiveEffect.What, lasts: ActiveEffect.Lasts) =
    ActiveEffect(ActiveEffect.Source.of("mastery:$mastery"), by, what, lasts)

/** Slow's effect, given by [by]. */
fun slowedBy(by: ActorId) =
    masteryEffect("slow", by, ActiveEffect.What.Changes(Modifier.Slowed), ActiveEffect.Lasts.UntilCastersNextTurn)
