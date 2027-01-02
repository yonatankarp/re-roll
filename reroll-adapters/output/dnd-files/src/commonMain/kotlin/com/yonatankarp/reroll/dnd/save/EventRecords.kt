package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.Kinded

/**
 * What happened to the D&D state as a save holds it: each event under its own name, with the outcome it carries. The
 * monsters a fight fields are written by [actors], and a character chosen or levelled by [builds].
 */
internal class EventRecords(private val actors: ActorRecords, private val builds: BuildRecords) {
    fun write(event: DndEvent): Kinded = when (event) {
        is DndEvent.Damaged -> kinded(
            "damaged", event.actor, "amount" to event.amount.stored, "critical" to event.critical.stored,
            "massive" to event.massive.stored, "type" to event.type?.name?.stored,
            "deathSaves" to event.deathSaves?.let {
                fieldsOf("successes" to it.successes.stored, "failures" to it.failures.stored)
            },
            "held" to event.held.takeIf { it > 0 }?.stored,
        )
        is DndEvent.Healed -> kinded("healed", event.actor, "amount" to event.amount.stored)
        is DndEvent.TempHpGained -> kinded("tempHpGained", event.actor, "amount" to event.amount.stored)
        is DndEvent.DeathSaveRolled ->
            kinded(
                "deathSaveRolled", event.actor, "counts" to event.counts.value.stored, "total" to event.total.stored,
                "setAside" to event.setAside?.value?.stored, "natural" to event.natural?.value?.stored,
            )
        is DndEvent.Stabilized -> kinded("stabilized", event.actor)
        is DndEvent.EffectAdded -> kinded("effectAdded", event.actor, "effect" to event.effect.stored)
        is DndEvent.EffectEnded -> kinded(
            "effectEnded", event.actor, "source" to event.source.toString().stored, "caster" to event.caster?.value?.stored,
        )
        is DndEvent.HaltEnded -> kinded("haltEnded", event.actor, "caster" to event.caster.value.stored)
        is DndEvent.EffectExtended -> kinded("effectExtended", event.actor, "source" to event.source.toString().stored)
        is DndEvent.ConcentrationStarted ->
            kinded("concentrationStarted", event.actor, "source" to event.source.toString().stored)
        is DndEvent.ConcentrationEnded -> kinded("concentrationEnded", event.actor)
        is DndEvent.ConditionRemoved -> kinded("conditionRemoved", event.actor, "condition" to event.condition.name.stored)
        is DndEvent.ExhaustionChanged -> kinded("exhaustionChanged", event.actor, "levels" to event.levels.stored)
        is DndEvent.ExhaustedToDeath -> kinded("exhaustedToDeath", event.actor)
        is DndEvent.OrdealChanged -> kinded("ordealChanged", event.actor, "penalty" to event.penalty.stored)
        is DndEvent.ApartChanged -> kinded("apartChanged", event.actor, "apart" to event.apart.stored)
        is DndEvent.Revived -> kinded("revived", event.actor, "hp" to event.hp.stored)
        is DndEvent.HitPointsLowered -> kinded("hitPointsLowered", event.actor, "hp" to event.hp.stored)
        is DndEvent.EffectRanOut -> kinded("effectRanOut", event.actor, "effect" to event.effect.stored)
        is DndEvent.EffectNarrowed -> kinded("effectNarrowed", event.actor, "effect" to event.effect.stored)
        is DndEvent.BudgetSpent ->
            kinded(
                "budgetSpent", event.actor, "part" to event.part.name.stored, "spell" to event.spell?.toString()?.stored,
                "place" to event.place?.stored,
            )
        is DndEvent.ActionRegained -> kinded("actionRegained", event.actor)
        is DndEvent.ReactionRegained -> kinded("reactionRegained", event.actor)
        is DndEvent.OncePerTurnUsed -> kinded("oncePerTurnUsed", event.actor, "mark" to event.mark.stored)
        is DndEvent.ResourceSpent ->
            kinded("resourceSpent", event.actor, "resource" to event.resource.toString().stored, "amount" to event.amount.stored)
        is DndEvent.ResourceRestored -> kinded(
            "resourceRestored", event.actor, "resource" to event.resource.toString().stored,
            "uses" to when (val restoring = event.restoring) {
                DndEvent.ResourceRestored.Restoring.All -> null
                is DndEvent.ResourceRestored.Restoring.Uses -> restoring.count.stored
            },
        )
        is DndEvent.TreasureFound -> kinded(
            "treasureFound", event.actor, "gold" to event.gold.stored, "items" to texts(event.items),
            "stowed" to texts(event.stowed), "held" to true.stored.takeIf { event.held },
        )
        is DndEvent.GearChanged -> kinded(
            "gearChanged",
            event.actor,
            "stowed" to texts(event.stowed),
            "attuned" to texts(event.attuned).takeIf { event.attuned.isNotEmpty() },
        )
        is DndEvent.Traded -> kinded(
            "traded", event.actor, "merchant" to event.merchant.toString().stored, "item" to event.item.toString().stored,
            "price" to event.price.stored, "bought" to event.bought.stored, "stowed" to event.stowed.stored,
        )
        is DndEvent.ItemUsed ->
            kinded("itemUsed", event.actor, "item" to event.item.toString().stored, "copy" to event.copy.takeIf { it > 0 }?.stored)
        is DndEvent.ChargesSpent -> kinded(
            "chargesSpent", event.actor, "item" to event.item.toString().stored, "copy" to event.copy.stored, "count" to event.count.stored,
        )
        is DndEvent.ChargesRegained -> kinded(
            "chargesRegained", event.actor, "item" to event.item.toString().stored, "copy" to event.copy.stored,
            "count" to event.count.stored,
        )
        is DndEvent.FuelKept -> kinded("fuelKept", event.actor, "item" to event.item.toString().stored, "hours" to event.hours?.stored)
        is DndEvent.Rested -> kinded(
            "rested", event.actor, "rest" to event.rest.name.stored, "maxHp" to event.maxHp.stored, "spent" to event.spent.stored,
            "healed" to event.healed.stored, "hitDiceSpent" to event.hitDiceSpent.stored,
            "keepHp" to event.keepHp.takeIf { it }?.stored, "keepExhaustion" to event.keepExhaustion.takeIf { it }?.stored,
        )
        is DndEvent.RestFinished -> Kinded("restFinished", fieldsOf("rest" to event.rest.name.stored, "hours" to event.hours.stored).fields)
        is DndEvent.TimePassed -> Kinded("timePassed", fieldsOf("hours" to event.hours.stored).fields)
        is DndEvent.SurpriseSet -> Kinded("surpriseSet", fieldsOf("caught" to event.caught.name.stored).fields)
        is DndEvent.GoldSpent -> Kinded("goldSpent", fieldsOf("gold" to event.gold.stored).fields)
        is DndEvent.EnvironmentEntered -> Kinded("environmentEntered", fieldsOf("effects" to texts(event.effects)).fields)
        is DndEvent.CharacterChosen -> kinded(
            "characterChosen", event.actor, "build" to builds.write(event.build), "inventory" to texts(event.inventory),
            "hp" to event.hp.stored, "pregen" to event.pregen?.toString()?.stored, "name" to event.name?.stored,
        )
        is DndEvent.CharacterAdvanced ->
            kinded("characterAdvanced", event.actor, "entry" to builds.write(event.entry), "hp" to event.hp.stored)
        is DndEvent.XpAwarded -> Kinded("xpAwarded", fieldsOf("amount" to event.amount.stored).fields)
        is DndEvent.Approved -> Kinded("approved", fieldsOf("actor" to event.companion.value.stored, "by" to event.by.stored).fields)
        is DndEvent.InspirationGranted -> kinded("inspirationGranted", event.actor)
        is DndEvent.SpellsPrepared -> kinded("spellsPrepared", event.actor, "spells" to texts(event.spells))
        is DndEvent.OptionGranted -> kinded("optionGranted", event.actor, "option" to event.option.toString().stored)
        is DndEvent.ToolMissing -> kinded("toolMissing", event.actor, "tool" to event.tool.toString().stored)
        is DndEvent.DiseaseCaught -> kinded("diseaseCaught", event.actor, "infection" to event.infection.stored)
        is DndEvent.DiseaseChanged -> kinded("diseaseChanged", event.actor, "infection" to event.infection.stored)
        is DndEvent.DiseaseCured -> kinded("diseaseCured", event.actor, "disease" to event.disease.toString().stored)
        is DndEvent.ConditionPending -> kinded("conditionPending", event.actor, "pending" to fieldsOf(*event.pending.written()))
        is DndEvent.InspirationSpent -> kinded("inspirationSpent", event.actor)
        is DndEvent.CombatStarted -> Kinded(
            "combatStarted",
            fieldsOf(
                "encounter" to event.encounter.value.stored,
                "monsters" to objects(event.monsters, actors::write),
                "order" to texts(event.order.map { it.value }),
                "placement" to event.placement.stored,
                "terrain" to event.terrain.stored,
                "options" to event.options.stored,
                "loot" to event.loot?.stored,
                "partyShare" to event.partyShare?.stored,
                "picture" to event.picture?.stored,
                "plan" to event.plan.stored,
                "objects" to objects(event.objects) { it.stored },
                "underwater" to true.stored.takeIf { event.underwater },
                "lair" to event.lair?.value?.stored,
            ).fields,
        )
        is DndEvent.MonstersArrived -> Kinded(
            "monstersArrived",
            fieldsOf(
                "monsters" to objects(event.monsters, actors::write),
                "at" to objects(event.at.entries) { (actor, square) -> fieldsOf("actor" to actor.value.stored, "square" to square.stored) },
                // Written only for those coming in ahead of someone, so arrivals last in the order read as they always did.
                "aheadOf" to event.aheadOf?.value?.stored,
            ).fields,
        )
        is DndEvent.LeftFight ->
            Kinded("leftFight", fieldsOf("actor" to event.actor.value.stored, "way" to event.way.name.stored).fields)
        is DndEvent.SquaresSeen ->
            Kinded("squaresSeen", fieldsOf("picture" to event.picture.toString().stored, "cells" to squares(event.cells)).fields)
        is DndEvent.DamageShareLowered -> Kinded("damageShareLowered", fieldsOf("share" to event.share.stored).fields)
        is DndEvent.Moved ->
            Kinded(
                "moved",
                fieldsOf(
                    "actor" to event.actor.value.stored, "to" to event.to.stored, "feet" to event.feet.stored,
                    "path" to event.path.takeIf { it.isNotEmpty() }?.let(::squares),
                ).fields,
            )
        is DndEvent.WeaponThrown -> Kinded(
            "weaponThrown",
            fieldsOf("by" to event.by.value.stored, "item" to event.item.toString().stored, "at" to event.at.stored).fields,
        )
        is DndEvent.DieRolled -> kinded(
            "dieRolled", event.actor, "what" to WHAT.getValue(event.what).stored, "sides" to event.sides.stored,
            "face" to event.face.stored, "bonus" to event.bonus.stored, "total" to event.total.stored,
        )
        is DndEvent.SearchedBlind -> Kinded("searchedBlind", fieldsOf("searcher" to event.searcher.value.stored).fields)
        is DndEvent.Warded -> Kinded(
            "warded", fieldsOf("target" to event.target.value.stored, "spell" to event.spell.toString().stored).fields,
        )
        is DndEvent.AttackLost -> Kinded(
            "attackLost",
            fieldsOf(
                "actor" to event.attacker.value.stored, "action" to event.action.stored, "target" to event.target.value.stored,
                "why" to event.why.name.stored,
            ).fields,
        )
        is DndEvent.ItemPickedUp ->
            Kinded("itemPickedUp", fieldsOf("actor" to event.actor.value.stored, "place" to event.place.stored).fields)
        is DndEvent.ObjectDamaged -> Kinded(
            "objectDamaged",
            fieldsOf("object" to event.thing.value.stored, "by" to event.by.value.stored, "amount" to event.amount.stored).fields,
        )
        is DndEvent.ObjectDestroyed ->
            Kinded("objectDestroyed", fieldsOf("object" to event.thing.value.stored, "opened" to squares(event.opened)).fields)
        is DndEvent.DoorChanged ->
            Kinded("doorChanged", fieldsOf("thing" to event.thing.value.stored, "to" to event.to.name.stored).fields)
        DndEvent.CombatEnded -> Kinded("combatEnded", fieldsOf().fields)
        is DndEvent.Retreated ->
            Kinded("retreated", fieldsOf("encounter" to event.encounter.value.stored, "retreat" to event.retreat.stored).fields)
        DndEvent.TurnAdvanced -> Kinded("turnAdvanced", fieldsOf().fields)
        is DndEvent.InitiativeSwapped ->
            Kinded("initiativeSwapped", fieldsOf("actor" to event.actor.value.stored, "ally" to event.ally.value.stored).fields)
        is DndEvent.RollReported -> Kinded(
            "rollReported",
            fieldsOf(
                "actor" to event.actor.value.stored,
                "natural" to event.natural.value.stored,
                "total" to event.total.stored,
                "against" to event.against.stored,
                "setAside" to event.setAside?.value?.stored,
            ).fields,
        )
    }

    fun read(name: String, fields: Fields): DndEvent? = readers[name]?.invoke(fields)

    private val readers: Map<String, (Fields) -> DndEvent> = mapOf(
        "damaged" to { fields ->
            DndEvent.Damaged(
                fields.actor(), fields.whole("amount"), fields.truth("critical"), fields.truth("massive"),
                fields.valueOrNull("type") { named(DamageType.entries, it) },
                fields.recordOrNull("deathSaves") { Actor.DeathSaves(it.whole("successes"), it.whole("failures")) },
                fields.wholeOrNull("held") ?: 0,
            )
        },
        "healed" to { fields -> DndEvent.Healed(fields.actor(), fields.whole("amount")) },
        "tempHpGained" to { fields -> DndEvent.TempHpGained(fields.actor(), fields.whole("amount")) },
        "deathSaveRolled" to { fields ->
            DndEvent.DeathSaveRolled(
                fields.actor(), D20Face.of(fields.whole("counts")), fields.whole("total"), fields.wholeOrNull("setAside")?.let(D20Face::of),
                fields.wholeOrNull("natural")?.let(D20Face::of),
            )
        },
        "stabilized" to { fields -> DndEvent.Stabilized(fields.actor()) },
        "effectAdded" to { fields ->
            DndEvent.EffectAdded(fields.actor(), fields.record("effect") { it.activeEffect() }).also {
                // A creature shifts its own shape.
                require(it.effect.modifier !is Modifier.Shape || it.effect.caster == it.actor) { "${it.actor.value} takes a shape it didn't shift into" }
            }
        },
        "effectEnded" to { fields ->
            DndEvent.EffectEnded(fields.actor(), fields.value("source", ::storedSource), fields.valueOrNull("caster", ::storedActorId))
        },
        "haltEnded" to { fields ->
            DndEvent.HaltEnded(fields.actor(), fields.value("caster", ::storedActorId))
        },
        "effectExtended" to { fields ->
            DndEvent.EffectExtended(fields.actor(), fields.value("source", ::storedSource))
        },
        "concentrationStarted" to { fields ->
            DndEvent.ConcentrationStarted(fields.actor(), fields.value("source", ::storedSource))
        },
        "concentrationEnded" to { fields -> DndEvent.ConcentrationEnded(fields.actor()) },
        "conditionRemoved" to { fields ->
            DndEvent.ConditionRemoved(fields.actor(), fields.value("condition") { named(Condition.entries, it) })
        },
        "exhaustionChanged" to { fields -> DndEvent.ExhaustionChanged(fields.actor(), fields.whole("levels")) },
        "exhaustedToDeath" to { fields -> DndEvent.ExhaustedToDeath(fields.actor()) },
        "ordealChanged" to { fields -> DndEvent.OrdealChanged(fields.actor(), fields.whole("penalty")) },
        "apartChanged" to { fields -> DndEvent.ApartChanged(fields.actor(), fields.truth("apart")) },
        "revived" to { fields -> DndEvent.Revived(fields.actor(), fields.whole("hp")) },
        "hitPointsLowered" to { fields -> DndEvent.HitPointsLowered(fields.actor(), fields.whole("hp")) },
        "effectRanOut" to { fields -> DndEvent.EffectRanOut(fields.actor(), fields.record("effect") { it.activeEffect() }) },
        "effectNarrowed" to { fields -> DndEvent.EffectNarrowed(fields.actor(), fields.record("effect") { it.activeEffect() }) },
        "budgetSpent" to { fields ->
            DndEvent.BudgetSpent(
                fields.actor(), fields.value("part") { named(Actor.Budget.Part.entries, it) }, fields.valueOrNull("spell", ::spellId),
                fields.wholeOrNull("place"),
            )
        },
        "actionRegained" to { fields -> DndEvent.ActionRegained(fields.actor()) },
        "reactionRegained" to { fields -> DndEvent.ReactionRegained(fields.actor()) },
        "oncePerTurnUsed" to { fields -> DndEvent.OncePerTurnUsed(fields.actor(), fields.record("mark") { it.turnMark() }) },
        "resourceSpent" to { fields ->
            DndEvent.ResourceSpent(fields.actor(), fields.value("resource", Actor.Resource::parse), fields.whole("amount"))
        },
        "resourceRestored" to { fields ->
            val uses = fields.wholeOrNull("uses")
            DndEvent.ResourceRestored(
                fields.actor(),
                fields.value("resource", Actor.Resource::parse),
                if (uses == null) {
                    DndEvent.ResourceRestored.Restoring.All
                } else {
                    DndEvent.ResourceRestored.Restoring.Uses(uses)
                },
            )
        },
        "treasureFound" to { fields ->
            DndEvent.TreasureFound(
                fields.actor(), fields.coins("gold"), fields.list("items", Item.value(actors::item)),
                fields.list("stowed", Item.value(actors::item)), fields.truthOrNull("held") ?: false,
            )
        },
        "gearChanged" to { fields ->
            DndEvent.GearChanged(
                fields.actor(),
                fields.list("stowed", Item.value(actors::item)),
                fields.listOrNull("attuned", Item.value(actors::item)).orEmpty(),
            )
        },
        "traded" to { fields ->
            DndEvent.Traded(
                fields.actor(), fields.value("merchant", Merchant::parse), fields.value("item", actors::item),
                fields.coins("price"), fields.truth("bought"), fields.truth("stowed"),
            )
        },
        // A copy is written only past the first, so one written as the first is refused.
        "itemUsed" to { fields -> DndEvent.ItemUsed(fields.actor(), fields.value("item", actors::item), fields.laterCopy()) },
        "chargesSpent" to { fields ->
            DndEvent.ChargesSpent(fields.actor(), fields.value("item", actors::item), fields.whole("copy"), fields.whole("count"))
        },
        "chargesRegained" to { fields ->
            DndEvent.ChargesRegained(fields.actor(), fields.value("item", actors::item), fields.whole("copy"), fields.whole("count"))
        },
        "fuelKept" to { fields -> DndEvent.FuelKept(fields.actor(), fields.value("item", actors::item), fields.wholeOrNull("hours")) },
        "rested" to { fields ->
            DndEvent.Rested(
                fields.actor(), fields.value("rest", ::rest), fields.whole("maxHp"), fields.spent("spent"),
                fields.whole("healed"), fields.whole("hitDiceSpent"), fields.truthOrNull("keepHp") ?: false, fields.truthOrNull("keepExhaustion") ?: false,
            )
        },
        "restFinished" to { fields -> DndEvent.RestFinished(fields.value("rest", ::rest), fields.whole("hours")) },
        "timePassed" to { fields -> DndEvent.TimePassed(fields.whole("hours")) },
        "surpriseSet" to { fields -> DndEvent.SurpriseSet(fields.value("caught", ::side)) },
        "goldSpent" to { fields -> DndEvent.GoldSpent(fields.coins("gold")) },
        "environmentEntered" to { fields -> DndEvent.EnvironmentEntered(fields.list("effects", Item.value(ContentId::parse))) },
        "characterChosen" to { fields ->
            DndEvent.CharacterChosen(
                fields.actor(), fields.record("build", builds::read), fields.list("inventory", Item.value(actors::item)),
                fields.whole("hp"), fields.valueOrNull("pregen", actors::pregen), fields.valueOrNull("name", actors::name),
            )
        },
        "characterAdvanced" to { fields ->
            DndEvent.CharacterAdvanced(fields.actor(), fields.record("entry", builds::levelEntry), fields.whole("hp"))
        },
        "xpAwarded" to { fields -> DndEvent.XpAwarded(fields.whole("amount")) },
        "approved" to { fields -> DndEvent.Approved(fields.actor(), fields.whole("by")) },
        "inspirationGranted" to { fields -> DndEvent.InspirationGranted(fields.actor()) },
        "spellsPrepared" to { fields -> DndEvent.SpellsPrepared(fields.actor(), fields.list("spells", Item.value(::spellId))) },
        "optionGranted" to { fields -> DndEvent.OptionGranted(fields.actor(), fields.value("option", ContentId::parse)) },
        "toolMissing" to { fields -> DndEvent.ToolMissing(fields.actor(), fields.value("tool", ContentId::parse)) },
        "diseaseCaught" to { fields -> DndEvent.DiseaseCaught(fields.actor(), fields.record("infection") { it.infection(actors::disease) }) },
        "diseaseChanged" to { fields -> DndEvent.DiseaseChanged(fields.actor(), fields.record("infection") { it.infection(actors::disease) }) },
        "diseaseCured" to { fields -> DndEvent.DiseaseCured(fields.actor(), fields.value("disease", actors::disease)) },
        "conditionPending" to { fields ->
            DndEvent.ConditionPending(fields.record("pending") { it.pendingCondition(fields.actor(), actors::monster) })
        },
        "inspirationSpent" to { fields -> DndEvent.InspirationSpent(fields.actor()) },
        "combatStarted" to { fields ->
            DndEvent.CombatStarted(
                fields.value("encounter", Encounter::Id),
                fields.list("monsters", Item.record(actors::read)),
                fields.list("order", Item.value(::storedActorId)),
                fields.record("placement") { it.placement() },
                fields.record("terrain") { it.terrain() },
                fields.record("options") { it.options() },
                fields.recordOrNull("loot") { it.loot(actors::item) },
                fields.partyShare("partyShare"),
                fields.recordOrNull("picture") { it.picture() },
                fields.recordOrNull("plan") { it.plan(actors::monster) } ?: FightPlan.NONE,
                fields.list("objects", Item.record { it.mapObject() }),
                fields.truthOrNull("underwater") ?: false,
                fields.valueOrNull("lair", ::storedActorId),
            )
        },
        "monstersArrived" to { fields ->
            DndEvent.MonstersArrived(
                fields.list("monsters", Item.record(actors::read)),
                fields.list("at", Item.record { it.value("actor", ::storedActorId) to it.record("square") { square -> square.square() } }).toMap(),
                fields.valueOrNull("aheadOf", ::storedActorId),
            )
        },
        "leftFight" to { fields ->
            DndEvent.LeftFight(fields.actor(), fields.value("way") { named(DndEvent.LeftFight.Way.entries, it) })
        },
        "squaresSeen" to { fields -> DndEvent.SquaresSeen(fields.value("picture", ::pictureId), fields.squares("cells").toSet()) },
        "damageShareLowered" to { fields ->
            DndEvent.DamageShareLowered(requireNotNull(fields.partyShare("share")) { "A share lowered to none" })
        },
        "moved" to { fields ->
            DndEvent.Moved(fields.actor(), fields.record("to") { it.square() }, fields.whole("feet"), fields.pathOrNone())
        },
        "weaponThrown" to { fields ->
            DndEvent.WeaponThrown(fields.value("by", ::storedActorId), fields.value("item", actors::item), fields.record("at") { it.square() })
        },
        "attackLost" to { fields ->
            DndEvent.AttackLost(
                fields.actor(), fields.record("action") { it.knownAction() }, fields.value("target", ::storedActorId),
                fields.value("why") { named(DndEvent.AttackLost.Why.entries, it) },
            )
        },
        "dieRolled" to { fields ->
            DndEvent.DieRolled(
                fields.actor(), fields.value("what") { name -> WHAT.entries.find { it.value == name }?.key },
                fields.whole("sides"), fields.whole("face"), fields.whole("bonus"), fields.whole("total"),
            )
        },
        "searchedBlind" to { fields -> DndEvent.SearchedBlind(fields.value("searcher", ::storedActorId)) },
        "warded" to { fields -> DndEvent.Warded(fields.value("target", ::storedActorId), fields.value("spell", ::spellId)) },
        "itemPickedUp" to { fields -> DndEvent.ItemPickedUp(fields.actor(), fields.whole("place")) },
        "objectDamaged" to { fields ->
            DndEvent.ObjectDamaged(fields.objectId(), fields.value("by", ::storedActorId), fields.whole("amount"))
        },
        "objectDestroyed" to { fields -> DndEvent.ObjectDestroyed(fields.objectId(), fields.squares("opened").toSet()) },
        "doorChanged" to { fields ->
            DndEvent.DoorChanged(
                fields.value("thing") { it.takeIf(String::isNotBlank)?.let(MapObject::Id) },
                fields.value("to") { named(MapObject.Door.entries, it) },
            )
        },
        "combatEnded" to { _ -> DndEvent.CombatEnded },
        "retreated" to { fields -> DndEvent.Retreated(fields.value("encounter", Encounter::Id), fields.record("retreat") { it.retreat() }) },
        "turnAdvanced" to { _ -> DndEvent.TurnAdvanced },
        "initiativeSwapped" to { fields -> DndEvent.InitiativeSwapped(fields.actor(), fields.value("ally", ::storedActorId)) },
        "rollReported" to { fields ->
            DndEvent.RollReported(
                fields.actor(), D20Face.of(fields.whole("natural")), fields.whole("total"),
                fields.record("against") { it.oneOf(AGAINST) }, fields.wholeOrNull("setAside")?.let(D20Face::of),
            )
        },
    )

    // An event about one actor, which it names first.
    private fun kinded(name: String, actor: ActorId, vararg fields: Pair<String, Stored?>) =
        Kinded(name, fieldsOf("actor" to actor.value.stored, *fields).fields)

    private fun Fields.actor(): ActorId = value("actor", ::storedActorId)
}

// What a die was rolled as, by the name a save keeps it under.
private val WHAT: Map<DndEvent.DieRolled.What, String> = mapOf(DndEvent.DieRolled.What.HitDie to "hitDie")

private fun rest(name: String): Rest? = named(Rest.entries, name)

private val DndEvent.RollReported.Against.stored: Stored.Record
    get() = when (this) {
        is DndEvent.RollReported.Against.Check -> tagged("check", "dc" to dc.value.stored, "made" to made?.stored)
        is DndEvent.RollReported.Against.Save -> tagged("save", "ability" to ability.name.stored, "dc" to dc.value.stored)
        is DndEvent.RollReported.Against.Attack -> tagged(
            "attack",
            "target" to target.value.stored,
            "armorClass" to armorClass.stored,
            "outcome" to outcome.stored,
            "action" to action?.stored,
        )
        is DndEvent.RollReported.Against.Object -> tagged(
            "object",
            "object" to thing.value.stored,
            "armorClass" to armorClass.stored,
            "outcome" to outcome.stored,
            "action" to action.stored,
        )
    }

private val AttackOutcome.stored: Stored.Record
    get() = when (this) {
        AttackOutcome.Miss -> tagged("miss")
        is AttackOutcome.Hit -> tagged("hit", "critical" to critical.stored)
    }

/** The id of the object on the fight's map an event or a roll names. */
private fun Fields.objectId(): MapObject.Id = value("object") { it.takeIf(String::isNotBlank)?.let(MapObject::Id) }

private val DndEvent.RollReported.Against.Check.Made.stored: Stored.Record
    get() = when (this) {
        is DndEvent.RollReported.Against.Check.Made.WithSkill -> tagged("withSkill", "skill" to skill.name.stored)
        is DndEvent.RollReported.Against.Check.Made.OfAbility -> tagged("ofAbility", "ability" to ability.name.stored)
        is DndEvent.RollReported.Against.Check.Made.WithTool ->
            tagged("withTool", "tool" to tool.toString().stored, "skill" to skill?.name?.stored)
        is DndEvent.RollReported.Against.Check.Made.ToEscape -> tagged("toEscape", "skill" to skill.name.stored)
        is DndEvent.RollReported.Against.Check.Made.ToStudy ->
            tagged("toStudy", "skill" to skill.name.stored, "foe" to foe.value.stored)
    }

private val MADE: Map<String, (Fields) -> DndEvent.RollReported.Against.Check.Made> = mapOf(
    "withSkill" to { fields -> DndEvent.RollReported.Against.Check.Made.WithSkill(fields.value("skill", ::skill)) },
    "ofAbility" to { fields -> DndEvent.RollReported.Against.Check.Made.OfAbility(fields.value("ability", ::ability)) },
    "withTool" to { fields ->
        DndEvent.RollReported.Against.Check.Made.WithTool(fields.value("tool", ContentId::parse), fields.valueOrNull("skill", ::skill))
    },
    "toEscape" to { fields -> DndEvent.RollReported.Against.Check.Made.ToEscape(fields.value("skill", ::skill)) },
    "toStudy" to { fields ->
        DndEvent.RollReported.Against.Check.Made.ToStudy(fields.value("skill", ::skill), fields.value("foe", ::storedActorId))
    },
)

private val AGAINST: Map<String, (Fields) -> DndEvent.RollReported.Against> = mapOf(
    "check" to { fields -> DndEvent.RollReported.Against.Check(fields.dc("dc"), fields.recordOrNull("made") { it.oneOf(MADE) }) },
    "save" to { fields -> DndEvent.RollReported.Against.Save(fields.value("ability", ::ability), fields.dc("dc")) },
    "attack" to { fields ->
        DndEvent.RollReported.Against.Attack(
            fields.value("target", ::storedActorId),
            fields.whole("armorClass"),
            fields.record("outcome") { it.oneOf(OUTCOMES) },
            fields.recordOrNull("action") { it.knownAction() },
        )
    },
    "object" to { fields ->
        DndEvent.RollReported.Against.Object(
            fields.objectId(),
            fields.whole("armorClass"),
            fields.record("outcome") { it.oneOf(OUTCOMES) },
            fields.record("action") { it.knownAction() },
        )
    },
)

private val OUTCOMES: Map<String, (Fields) -> AttackOutcome> = mapOf(
    "miss" to { _ -> AttackOutcome.Miss },
    "hit" to { fields -> AttackOutcome.Hit(fields.truth("critical")) },
)
