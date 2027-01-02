package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored

/**
 * What a creature can choose to do with its turn, as a save holds it, each item it names read by [item]. A light lit is
 * kept by its item alone, its name and the light it sheds read again from the [rulebook].
 */
internal class TurnChoiceRecords(private val item: (String) -> ContentId?, private val rulebook: Rulebook) {
    fun write(choice: TurnChoice): Stored.Record = when (choice) {
        TurnChoice.Pass -> tagged("pass")
        TurnChoice.DeathSave -> tagged("deathSave")
        is TurnChoice.Move -> tagged("move", "feetLeft" to choice.feetLeft.stored)
        is TurnChoice.StandUp -> tagged("standUp", "feet" to choice.feet.stored)
        is TurnChoice.Dash -> tagged("dash", "feet" to choice.feet.stored, "spending" to choice.spending.name.stored)
        is TurnChoice.Disengage -> tagged("disengage", "spending" to choice.spending.name.stored)
        is TurnChoice.Dodge -> tagged("dodge", "spending" to choice.spending.name.stored)
        is TurnChoice.Hide -> tagged("hide", "spending" to choice.spending.name.stored)
        TurnChoice.Search -> tagged("search")
        is TurnChoice.LightUp -> tagged("light", "item" to choice.item.toString().stored)
        TurnChoice.Douse -> tagged("douse")
        is TurnChoice.Study -> tagged("study", "foe" to choice.foe.stored, "skill" to choice.skill.name.stored)
        is TurnChoice.HelpAttack -> tagged("helpAttack", "foe" to choice.foe.stored)
        is TurnChoice.HelpCheck -> tagged("helpCheck", "ally" to choice.ally.stored)
        is TurnChoice.Shake -> tagged("shake", "ally" to choice.ally.stored)
        is TurnChoice.BreakFree -> tagged(
            "breakFree", "caster" to choice.caster.stored, "source" to choice.source.toString().stored,
            "skill" to choice.skill.name.stored, "dc" to choice.dc.value.stored,
        )
        is TurnChoice.Stabilise -> tagged("stabilise", "ally" to choice.ally.stored)
        is TurnChoice.PickUp -> tagged("pickUp", "place" to choice.place.stored, "item" to choice.item.toString().stored)
        is TurnChoice.Smash -> tagged("smash", "action" to choice.action.stored, "object" to choice.thing.value.stored)
        is TurnChoice.Door -> tagged("door", "object" to choice.thing.value.stored, "how" to choice.how.name.stored)
        is TurnChoice.Grapple -> tagged("grapple", "foe" to choice.foe.stored, "dc" to choice.dc.value.stored)
        is TurnChoice.Shove ->
            tagged("shove", "foe" to choice.foe.stored, "how" to choice.how.name.stored, "dc" to choice.dc.value.stored)
        is TurnChoice.Escape -> tagged(
            "escape", "grappler" to choice.grappler.stored, "source" to choice.source.toString().stored,
            "dc" to choice.dc.value.stored, "present" to choice.present.stored,
        )
        is TurnChoice.OffHand -> tagged(
            "offHand", "action" to choice.action.stored, "target" to choice.target.stored, "looks" to choice.looks.stored,
            "nick" to choice.nick.stored,
        )
        is TurnChoice.Flee -> tagged("flee", "attacks" to choice.attacks.stored)
        is TurnChoice.Drink -> tagged(
            "drink", "drinker" to choice.drinker.stored, "potion" to choice.potion.toString().stored, "name" to choice.name.stored,
        )
        is TurnChoice.Extend -> tagged(
            "extend", "user" to choice.user.stored, "feature" to choice.feature.toString().stored,
            "activation" to choice.activation.stored, "name" to choice.name.stored,
        )
        is TurnChoice.MoveMark -> tagged(
            "moveMark", "spell" to choice.spell.toString().stored, "target" to choice.target.stored, "looks" to choice.looks.stored,
        )
        is TurnChoice.UseFeature -> tagged(
            "useFeature", "user" to choice.user.stored, "feature" to choice.feature.toString().stored,
            "activation" to choice.activation.stored, "name" to choice.name.stored,
            "aim" to when (val aim = choice.aim) {
                TurnChoice.UseFeature.Aim.Itself -> tagged("itself")
                is TurnChoice.UseFeature.Aim.At -> tagged("at", "id" to aim.id.stored, "looks" to aim.looks.stored)
                is TurnChoice.UseFeature.Aim.Choose -> tagged("choose", "count" to aim.count.stored)
            },
        )
        is TurnChoice.Use -> tagged(
            "use", "action" to choice.action.stored, "target" to choice.target.stored, "looks" to choice.looks.stored,
            "slot" to choice.slot?.stored,
        )
        is TurnChoice.Cast -> tagged(
            "cast", "spell" to choice.spell.toString().stored, "slot" to choice.slot?.stored, "aim" to choice.aim.stored,
            "free" to choice.free.takeIf { it }?.stored,
        )
        is TurnChoice.Read -> tagged(
            "read", "scroll" to choice.scroll.toString().stored, "name" to choice.name.stored, "aim" to choice.aim.stored,
            "copy" to choice.copy.takeIf { it > 0 }?.stored,
        )
        is TurnChoice.UseItem -> tagged(
            "useItem", "user" to choice.user.stored, "item" to choice.item.toString().stored, "name" to choice.name.stored,
            "aim" to choice.aim.stored,
        )
    }

    private val TurnChoice.Cast.Aim.stored: Stored.Record
        get() = when (this) {
            is TurnChoice.Cast.Aim.At -> tagged("at", "target" to target.stored, "looks" to looks.stored)
            is TurnChoice.Cast.Aim.Choose -> when (val targets = targets) {
                is Spell.Targets.Darts -> tagged("darts", "count" to targets.count.stored)
                is Spell.Targets.Creatures -> tagged("creatures", "count" to targets.count.stored)
            }
            TurnChoice.Cast.Aim.LowestHitPoints -> tagged("lowestHitPoints")
            TurnChoice.Cast.Aim.Area -> tagged("area")
        }

    fun read(fields: Fields): TurnChoice = fields.oneOf(READERS)

    private val READERS: Map<String, (Fields) -> TurnChoice> = mapOf(
        "pass" to { _ -> TurnChoice.Pass },
        "deathSave" to { _ -> TurnChoice.DeathSave },
        "move" to { fields -> TurnChoice.Move(fields.whole("feetLeft")) },
        "standUp" to { fields -> TurnChoice.StandUp(fields.whole("feet")) },
        "dash" to { fields -> TurnChoice.Dash(fields.whole("feet"), fields.spending()) },
        "disengage" to { fields -> TurnChoice.Disengage(fields.spending()) },
        "dodge" to { fields -> TurnChoice.Dodge(fields.spending()) },
        "hide" to { fields -> TurnChoice.Hide(fields.spending()) },
        "search" to { _ -> TurnChoice.Search },
        "light" to { fields -> fields.value("item") { text -> item(text)?.let { TurnChoice.LightUp.of(it, rulebook) } } },
        "douse" to { _ -> TurnChoice.Douse },
        "study" to { fields -> TurnChoice.Study(fields.actor("foe"), fields.value("skill", ::skill)) },
        "helpAttack" to { fields -> TurnChoice.HelpAttack(fields.actor("foe")) },
        "helpCheck" to { fields -> TurnChoice.HelpCheck(fields.actor("ally")) },
        "shake" to { fields -> TurnChoice.Shake(fields.actor("ally")) },
        "breakFree" to { fields ->
            TurnChoice.BreakFree(fields.actor("caster"), fields.value("source", ::storedSource), fields.value("skill", ::skill), fields.dc("dc"))
        },
        "stabilise" to { fields -> TurnChoice.Stabilise(fields.actor("ally")) },
        "pickUp" to { fields -> TurnChoice.PickUp(fields.whole("place"), fields.value("item", item)) },
        "door" to { fields ->
            TurnChoice.Door(
                fields.value("object") { it.takeIf(String::isNotBlank)?.let(MapObject::Id) },
                fields.value("how") { named(TurnChoice.Door.How.entries, it) },
            )
        },
        "smash" to { fields ->
            TurnChoice.Smash(fields.record("action") { it.knownAction() }, fields.value("object") { it.takeIf(String::isNotBlank)?.let(MapObject::Id) })
        },
        "grapple" to { fields -> TurnChoice.Grapple(fields.actor("foe"), fields.dc("dc")) },
        "shove" to { fields ->
            TurnChoice.Shove(fields.actor("foe"), fields.value("how") { named(TurnChoice.Shove.How.entries, it) }, fields.dc("dc"))
        },
        "escape" to { fields ->
            TurnChoice.Escape(
                fields.actor("grappler"), fields.value("source", ::storedSource), fields.dc("dc"),
                fields.truth("present"),
            )
        },
        "offHand" to { fields ->
            TurnChoice.OffHand(
                fields.record("action") { it.knownAction() }, fields.actor("target"), fields.record("looks") { it.looks() },
                fields.truth("nick"),
            )
        },
        "flee" to { fields -> TurnChoice.Flee(fields.whole("attacks")) },
        "drink" to { fields ->
            TurnChoice.Drink(fields.actor("drinker"), fields.value("potion", item), fields.value("name") { it })
        },
        "extend" to { fields ->
            TurnChoice.Extend(
                fields.actor("user"), fields.value("feature", ::featureId), fields.whole("activation"), fields.value("name") { it },
            )
        },
        "moveMark" to { fields ->
            TurnChoice.MoveMark(fields.value("spell", ::spellId), fields.actor("target"), fields.record("looks") { it.looks() })
        },
        "useFeature" to { fields ->
            TurnChoice.UseFeature(
                fields.actor("user"), fields.value("feature", ::featureId), fields.whole("activation"),
                fields.value("name") { it }, fields.record("aim") { it.oneOf(FEATURE_AIMS) },
            )
        },
        "use" to { fields ->
            TurnChoice.Use(
                fields.record("action") { it.knownAction() }, fields.actor("target"), fields.record("looks") { it.looks() },
                fields.slot(),
            )
        },
        "cast" to { fields ->
            TurnChoice.Cast(
                fields.value("spell", ::spellId), fields.record("aim") { it.oneOf(CAST_AIMS) }, fields.slot(),
                fields.truthOrNull("free") ?: false,
            )
        },
        "read" to { fields ->
            TurnChoice.Read(
                fields.value("scroll", item), fields.value("name") { it }, fields.record("aim") { it.oneOf(CAST_AIMS) }, fields.laterCopy(),
            )
        },
        "useItem" to { fields ->
            TurnChoice.UseItem(
                fields.actor("user"), fields.value("item", item), fields.value("name") { it }, fields.record("aim") { it.oneOf(aimedAt) },
            )
        },
    )

    // An item is thrown at one creature alone.
    private val aimedAt: Map<String, (Fields) -> TurnChoice.Cast.Aim.At> = mapOf(
        "at" to { fields -> TurnChoice.Cast.Aim.At(fields.actor("target"), fields.record("looks") { it.looks() }) },
    )

    private val FEATURE_AIMS: Map<String, (Fields) -> TurnChoice.UseFeature.Aim> = mapOf(
        "itself" to { _ -> TurnChoice.UseFeature.Aim.Itself },
        "at" to { fields -> TurnChoice.UseFeature.Aim.At(fields.actor("id"), fields.record("looks") { it.looks() }) },
        "choose" to { fields -> TurnChoice.UseFeature.Aim.Choose(fields.whole("count")) },
    )

    private val CAST_AIMS: Map<String, (Fields) -> TurnChoice.Cast.Aim> = mapOf(
        "at" to { fields -> TurnChoice.Cast.Aim.At(fields.actor("target"), fields.record("looks") { it.looks() }) },
        "darts" to { fields -> TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(fields.whole("count"))) },
        "creatures" to { fields -> TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(fields.whole("count"))) },
        "lowestHitPoints" to { _ -> TurnChoice.Cast.Aim.LowestHitPoints },
        "area" to { _ -> TurnChoice.Cast.Aim.Area },
    )

    private fun Fields.spending(): TurnChoice.Spending = value("spending") { named(TurnChoice.Spending.entries, it) }
}

/** How a creature looks to whoever chooses to act on it: its Hit Points, or only how hurt it is. */
internal val TurnChoice.Use.Looks.stored: Stored.Record
    get() = when (this) {
        is TurnChoice.Use.Looks.HitPoints -> tagged("hitPoints", "hp" to hp.stored)
        is TurnChoice.Use.Looks.Hurt -> tagged("hurt", "wounds" to wounds.name.stored)
    }

internal fun Fields.looks(): TurnChoice.Use.Looks = oneOf(LOOKS)

private val LOOKS: Map<String, (Fields) -> TurnChoice.Use.Looks> = mapOf(
    "hitPoints" to { fields -> TurnChoice.Use.Looks.HitPoints(fields.whole("hp")) },
    "hurt" to { fields -> TurnChoice.Use.Looks.Hurt(fields.value("wounds") { named(Wounds.entries, it) }) },
)
