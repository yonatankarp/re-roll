package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.Luck
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.Kinded

/**
 * The steps the D&D rules run themselves, as a save holds them: each under its own name. A pregen is named by its id
 * and found again among the [rulebook]'s; a sheet and a turn's choice are written by [sheets] and [choices], a level's
 * answers by [builds], and each item a step names is read by [item].
 */
internal class FrameRecords(
    private val rulebook: Rulebook,
    private val builds: BuildRecords,
    private val sheets: SheetRecords,
    private val choices: TurnChoiceRecords,
    private val item: (String) -> ContentId?,
) {
    fun write(frame: DndFrame): Kinded = when (frame) {
        is DndFrame.CharacterChosen -> kinded("characterChosen", "pregen" to frame.pregen.id.toString().stored)
        is DndFrame.StartSheet -> kinded("startSheet", "ready" to frame.ready?.id?.toString()?.stored)
        is DndFrame.ChangeSheet ->
            kinded("changeSheet", "sheet" to sheets.write(frame.sheet), "change" to sheets.write(frame.change))
        is DndFrame.TakeAction -> kinded(
            "takeAction", "actor" to frame.actor.stored, "choice" to choices.write(frame.choice), "luck" to frame.luck?.name?.stored,
        )
        is DndFrame.Move -> kinded("move", "actor" to frame.actor.stored, "to" to frame.to.stored, "shorter" to frame.shorter.takeIf { it }?.stored)
        is DndFrame.FinishMove -> kinded(
            "finishMove", "actor" to frame.actor.stored, "to" to frame.to.stored, "feet" to frame.feet.stored,
            "dragged" to objects(frame.dragged) { it.stored }, "path" to frame.path.takeIf { it.isNotEmpty() }?.let(::squares),
        )
        is DndFrame.Escape -> kinded("escape", "actor" to frame.actor.stored)
        is DndFrame.Stay -> kinded("stay", "actor" to frame.actor.stored)
        is DndFrame.AttackRoll -> kinded(
            "attackRoll", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
            "withoutModifier" to frame.withoutModifier.stored, "slot" to frame.slot?.stored, "leapt" to leapt(frame.leapt),
            "type" to frame.type?.name?.stored,
            "opportunity" to frame.opportunity.takeIf { it }?.stored, "provokedFrom" to frame.provokedFrom?.stored,
            "luck" to frame.luck?.name?.stored, "again" to frame.again.takeIf { it }?.stored,
        )
        is DndFrame.ApplyHit -> kinded("applyHit", *applyHitFields(frame))
        is DndFrame.Leap -> kinded(
            "leap", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "from" to frame.from.stored,
            "slot" to frame.slot?.stored, "leapt" to leapt(frame.leapt), "type" to frame.type?.name?.stored,
        )
        is DndFrame.ThrowWeapon -> kinded(
            "throwWeapon", "thrower" to frame.thrower.stored, "weapon" to frame.weapon.toString().stored,
            "target" to frame.target.stored,
        )
        is DndFrame.Reroll -> kinded(
            "reroll", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
            "withoutModifier" to frame.withoutModifier.stored, "slot" to frame.slot?.stored, "leapt" to leapt(frame.leapt),
            "type" to frame.type?.name?.stored,
            "opportunity" to frame.opportunity.takeIf { it }?.stored, "provokedFrom" to frame.provokedFrom?.stored,
            "kept" to frame.kept?.value?.stored, "added" to frame.added.takeIf { it != 0 }?.stored,
            "luck" to frame.luck?.name?.stored,
        )
        is DndFrame.KeepTheMiss -> kinded(
            "keepTheMiss", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
        )
        is DndFrame.ApplyMiss -> kinded(
            "applyMiss", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
            "slot" to frame.slot?.stored, "type" to frame.type?.name?.stored,
        )
        is DndFrame.MasteryMiss -> kinded(
            "masteryMiss", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
        )
        is DndFrame.MasteryHit -> kinded(
            "masteryHit", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
            "dealt" to frame.dealt.stored,
        )
        is DndFrame.ChooseTargets -> kinded("chooseTargets", *spellPicked(frame.actor, frame.spell, frame.slot, frame.picked))
        is DndFrame.CastAt -> kinded("castAt", *spellPicked(frame.actor, frame.spell, frame.slot, frame.picked))
        is DndFrame.ChooseReadTargets -> kinded("chooseReadTargets", *scrollPicked(frame.actor, frame.scroll, frame.picked))
        is DndFrame.ReadAt -> kinded("readAt", *scrollPicked(frame.actor, frame.scroll, frame.picked))
        is DndFrame.UsedUp -> kinded("usedUp", "actor" to frame.actor.stored, "item" to frame.item.toString().stored)
        is DndFrame.ChooseFeatureTargets ->
            kinded("chooseFeatureTargets", *featurePicked(frame.actor, frame.feature, frame.activation, frame.picked))
        is DndFrame.UseFeatureOn ->
            kinded("useFeatureOn", *featurePicked(frame.actor, frame.feature, frame.activation, frame.picked))
        is DndFrame.AimingArea -> kinded(
            "aimingArea", "actor" to frame.actor.stored, "spell" to frame.spell.toString().stored, "slot" to frame.slot?.stored,
        )
        is DndFrame.CastInArea -> kinded(
            "castInArea", "actor" to frame.actor.stored, "spell" to frame.spell.toString().stored, "slot" to frame.slot?.stored,
            "square" to frame.square.stored,
        )
        is DndFrame.GiveCommand -> kinded(
            "giveCommand", "caster" to frame.caster.stored, "spell" to frame.spell.toString().stored,
            "target" to frame.target.stored, "command" to frame.command.name.stored,
        )
        is DndFrame.GiveCondition -> kinded(
            "giveCondition", "caster" to frame.caster.stored, "spell" to frame.spell.toString().stored,
            "target" to frame.target.stored, "condition" to frame.condition.name.stored,
        )
        is DndFrame.TakeForm -> kinded(
            "takeForm", "chooser" to frame.chooser.stored, "source" to frame.source.toString().stored,
            "target" to frame.target.stored, "form" to frame.form.toString().stored,
        )
        is DndFrame.Hinder -> kinded(
            "hinder", "caster" to frame.caster.stored, "source" to frame.source.toString().stored,
            "target" to frame.target.stored, "ability" to frame.ability.name.stored,
        )
        is DndFrame.Guide -> kinded(
            "guide", "caster" to frame.caster.stored, "spell" to frame.spell.toString().stored,
            "target" to frame.target.stored, "skill" to frame.skill.name.stored,
        )
        is DndFrame.FleeFrom -> kinded("fleeFrom", "actor" to frame.actor.stored, "from" to frame.from.stored)
        is DndFrame.Dart -> kinded(
            "dart", "caster" to frame.caster.stored, "spell" to frame.spell.toString().stored,
            "aimed" to when (val aimed = frame.aimed) {
                is DndFrame.Dart.Aimed.At -> tagged("at", "target" to aimed.target.stored)
            },
        )
        is DndFrame.ConcentrationSave -> kinded(
            "concentrationSave", "actor" to frame.actor.stored, "dc" to frame.dc.value.stored, "luck" to frame.luck?.name?.stored,
        )
        DndFrame.ChooseSomethingElse -> kinded("chooseSomethingElse")
        is DndFrame.AfterAction -> kinded("afterAction", "actor" to frame.actor.stored)
        DndFrame.EndTurn -> kinded("endTurn")
        is DndFrame.SwapInitiative -> kinded("swapInitiative", "actor" to frame.actor.stored, "ally" to frame.ally.stored)
        DndFrame.KeepPlace -> kinded("keepPlace")
        is DndFrame.CastBetween -> kinded(
            "castBetween",
            "caster" to frame.caster.stored, "spell" to frame.spell.content.toString().stored, "ritual" to frame.ritual.stored,
            "target" to frame.target.stored,
        )
        is DndFrame.React -> kinded(
            "react", "reactor" to frame.reactor.stored, "reaction" to reaction(frame.reaction), "trigger" to trigger(frame.trigger),
        )
        is DndFrame.LetPass -> kinded("letPass", "reactor" to frame.reactor.stored, "trigger" to trigger(frame.trigger))
        is DndFrame.OfferReaction -> kinded("offerReaction", "trigger" to trigger(frame.trigger))
        is DndFrame.SureDone -> kinded("sureDone", "actor" to frame.actor.stored, "action" to frame.action.stored, "target" to frame.target.stored)
        is DndFrame.SavesAgainst -> kinded(
            "savesAgainst", "caster" to frame.caster.stored, "spell" to frame.spell.toString().stored,
            "rolled" to Stored.Record(frame.rolled.map { (type, amount) -> type.name to amount.stored }.toMap()),
            "targets" to objects(frame.targets) { it.stored }, "released" to objects(frame.released, ::nested),
            "luck" to frame.luck?.name?.stored,
        )
        is DndFrame.SavesAgainstAction -> kinded(
            "savesAgainstAction", "actor" to frame.actor.stored, "place" to frame.place.stored,
            "rolled" to Stored.Record(frame.rolled.map { (type, amount) -> type.name to amount.stored }.toMap()),
            "targets" to objects(frame.targets) { it.stored }, "released" to objects(frame.released, ::nested),
            "luck" to frame.luck?.name?.stored,
        )
        is DndFrame.Burst -> kinded(
            "burst", "attacker" to frame.attacker.stored, "action" to frame.action.stored, "target" to frame.target.stored,
            "rolled" to Stored.Record(frame.rolled.map { (type, amount) -> type.name to amount.stored }.toMap()),
            "caught" to objects(frame.caught) { it.stored }, "released" to objects(frame.released, ::nested),
            "luck" to frame.luck?.name?.stored,
        )
        is DndFrame.TurnEndDamage ->
            kinded("turnEndDamage", "actor" to frame.actor.stored, "source" to frame.source.toString().stored)
        DndFrame.FinishTurn -> kinded("finishTurn")
        is DndFrame.LegendaryMoment -> kinded("legendaryMoment", "after" to frame.after.stored, "luck" to frame.luck?.name?.stored)
        DndFrame.PassTurn -> kinded("passTurn")
        DndFrame.CheckCombatEnd -> kinded("checkCombatEnd")
        is DndFrame.GearStep -> kinded("gearStep", *gearStepFields(frame))
        is DndFrame.GearAtRest -> kinded("gearAtRest", "step" to frame.step.stored)
        is DndFrame.Equip -> kinded("equip", "item" to frame.item.toString().stored, "step" to choosingGear(frame.step))
        is DndFrame.Stow -> kinded("stow", "item" to frame.item.toString().stored, "step" to choosingGear(frame.step))
        is DndFrame.Attune -> kinded("attune", "item" to frame.item.toString().stored, "step" to choosingGear(frame.step))
        is DndFrame.Unattune -> kinded("unattune", "item" to frame.item.toString().stored, "step" to choosingGear(frame.step))
        DndFrame.CarryOn -> kinded("carryOn")
        is DndFrame.ShopStep -> kinded("shopStep", *shopStepFields(frame))
        is DndFrame.Buy -> kinded("buy", "item" to frame.item.toString().stored, "step" to fieldsOf(*shopStepFields(frame.step)))
        is DndFrame.Sell -> kinded("sell", "item" to frame.item.toString().stored, "step" to fieldsOf(*shopStepFields(frame.step)))
        DndFrame.LeaveShop -> kinded("leaveShop")
        is DndFrame.ShortRestStep -> kinded("shortRestStep", "start" to frame.start.stored)
        is DndFrame.SpendHitDie -> kinded("spendHitDie", "start" to frame.start.stored)
        is DndFrame.GearWhileResting -> kinded("gearWhileResting", "start" to frame.start.stored)
        is DndFrame.CompanionsSpend -> kinded("companionsSpend", "start" to frame.start.stored)
        is DndFrame.FinishRest -> kinded("finishRest", "rest" to frame.rest.name.stored, "start" to frame.start.stored)
        is DndFrame.PrepareStep -> kinded("prepareStep", "actor" to frame.actor.stored, "reason" to reason(frame.reason))
        is DndFrame.PreparePick -> kinded(
            "preparePick", "actor" to frame.actor.stored, "reason" to reason(frame.reason),
            "spell" to frame.spell.toString().stored, "replacing" to frame.replacing?.toString()?.stored,
        )
        is DndFrame.PrepareReplace ->
            kinded("prepareReplace", "actor" to frame.actor.stored, "replacing" to frame.replacing.toString().stored)
        DndFrame.AdvanceParty -> kinded("advanceParty")
        is DndFrame.BuildStep -> kinded(
            "buildStep",
            "actor" to frame.actor.stored,
            "answered" to objects(frame.answered, builds::write),
            "hitPoints" to frame.hitPoints?.name?.stored,
        )
    }

    fun read(name: String, fields: Fields): DndFrame? = readers[name]?.invoke(fields)

    private val readers: Map<String, (Fields) -> DndFrame> = mapOf(
        "characterChosen" to { fields ->
            DndFrame.CharacterChosen(fields.value("pregen") { text -> rulebook.pregens.find { it.id.toString() == text } })
        },
        "startSheet" to { fields -> DndFrame.StartSheet(fields.valueOrNull("ready", builds::characterClass)) },
        "changeSheet" to { fields ->
            DndFrame.ChangeSheet(fields.record("sheet", sheets::sheet), fields.record("change", sheets::change))
        },
        "takeAction" to { fields -> DndFrame.TakeAction(fields.actor("actor"), fields.record("choice", choices::read), fields.luck()) },
        // The shorter way is marked only where the player chose it, so one marked false is no run's.
        "move" to { fields ->
            val shorter = fields.truthOrNull("shorter")?.also { require(it) { "A move's shorter way is marked only when taken" } } ?: false
            DndFrame.Move(fields.actor("actor"), fields.record("to") { it.square() }, shorter)
        },
        "finishMove" to { fields ->
            DndFrame.FinishMove(
                fields.actor("actor"), fields.record("to") { it.square() }, fields.whole("feet"),
                fields.list("dragged", Item.record { it.dragged() }), fields.pathOrNone(),
            )
        },
        "escape" to { fields -> DndFrame.Escape(fields.actor("actor")) },
        "stay" to { fields -> DndFrame.Stay(fields.actor("actor")) },
        "attackRoll" to { fields -> fields.attackRoll() },
        "applyHit" to { fields -> fields.applyHit() },
        "leap" to { fields ->
            DndFrame.Leap(
                fields.actor("attacker"), fields.record("action") { it.knownAction() }, fields.actor("from"), fields.slot(),
                fields.leapt(), fields.damageType(),
            )
        },
        "throwWeapon" to { fields ->
            DndFrame.ThrowWeapon(fields.actor("thrower"), fields.value("weapon", item), fields.actor("target"))
        },
        "reroll" to { fields ->
            DndFrame.Reroll(
                fields.actor("attacker"), fields.record("action") { it.knownAction() }, fields.actor("target"),
                fields.truth("withoutModifier"), fields.slot(), fields.leapt(), fields.damageType(),
                fields.truthOrNull("opportunity") ?: false, fields.recordOrNull("provokedFrom") { it.square() },
                fields.wholeOrNull("kept")?.let(D20Face::of), fields.wholeOrNull("added") ?: 0, fields.luck(),
            )
        },
        "keepTheMiss" to { fields ->
            DndFrame.KeepTheMiss(fields.actor("attacker"), fields.record("action") { it.knownAction() }, fields.actor("target"))
        },
        "applyMiss" to { fields ->
            DndFrame.ApplyMiss(
                fields.actor("attacker"), fields.record("action") { it.knownAction() }, fields.actor("target"), fields.slot(),
                fields.damageType(),
            )
        },
        "masteryMiss" to { fields ->
            DndFrame.MasteryMiss(fields.actor("attacker"), fields.record("action") { it.knownAction() }, fields.actor("target"))
        },
        "masteryHit" to { fields ->
            DndFrame.MasteryHit(
                fields.actor("attacker"), fields.record("action") { it.knownAction() }, fields.actor("target"),
                fields.whole("dealt"),
            )
        },
        "chooseTargets" to { fields ->
            DndFrame.ChooseTargets(fields.actor("actor"), fields.value("spell", ::spellId), fields.slot(), fields.picked())
        },
        "castAt" to { fields ->
            DndFrame.CastAt(fields.actor("actor"), fields.value("spell", ::spellId), fields.slot(), fields.picked())
        },
        "chooseReadTargets" to { fields ->
            DndFrame.ChooseReadTargets(fields.actor("actor"), fields.value("scroll", item), fields.picked())
        },
        "readAt" to { fields -> DndFrame.ReadAt(fields.actor("actor"), fields.value("scroll", item), fields.picked()) },
        "usedUp" to { fields -> DndFrame.UsedUp(fields.actor("actor"), fields.value("item", item)) },
        "chooseFeatureTargets" to { fields ->
            DndFrame.ChooseFeatureTargets(
                fields.actor("actor"), fields.value("feature", ::featureId), fields.whole("activation"), fields.picked(),
            )
        },
        "useFeatureOn" to { fields ->
            DndFrame.UseFeatureOn(
                fields.actor("actor"), fields.value("feature", ::featureId), fields.whole("activation"), fields.picked(),
            )
        },
        "aimingArea" to { fields -> DndFrame.AimingArea(fields.actor("actor"), fields.value("spell", ::spellId), fields.slot()) },
        "castInArea" to { fields ->
            DndFrame.CastInArea(
                fields.actor("actor"), fields.value("spell", ::spellId), fields.slot(), fields.record("square") { it.square() },
            )
        },
        "giveCommand" to { fields ->
            DndFrame.GiveCommand(
                fields.actor("caster"), fields.value("spell", ::spellId), fields.actor("target"),
                fields.value("command") { named(Spell.Resolution.Save.OnFail.Commanded.Command.entries, it) },
            )
        },
        "giveCondition" to { fields ->
            DndFrame.GiveCondition(fields.actor("caster"), fields.value("spell", ::spellId), fields.actor("target"), fields.value("condition", ::condition))
        },
        "takeForm" to { fields ->
            DndFrame.TakeForm(
                fields.actor("chooser"), fields.value("source", ::storedSource), fields.actor("target"),
                fields.value("form") { ContentId.parse(it)?.let(Monster::Id) },
            )
        },
        "hinder" to { fields ->
            DndFrame.Hinder(
                fields.actor("caster"), fields.value("source", ::storedSource), fields.actor("target"), fields.value("ability", ::ability),
            )
        },
        "guide" to { fields ->
            DndFrame.Guide(
                fields.actor("caster"), fields.value("spell", ::spellId), fields.actor("target"), fields.value("skill", ::skill),
            )
        },
        "fleeFrom" to { fields -> DndFrame.FleeFrom(fields.actor("actor"), fields.actor("from")) },
        "dart" to { fields ->
            DndFrame.Dart(fields.actor("caster"), fields.value("spell", ::spellId), fields.record("aimed") { it.oneOf(AIMED) })
        },
        "concentrationSave" to { fields -> DndFrame.ConcentrationSave(fields.actor("actor"), fields.dc("dc"), fields.luck()) },
        "chooseSomethingElse" to { _ -> DndFrame.ChooseSomethingElse },
        "afterAction" to { fields -> DndFrame.AfterAction(fields.actor("actor")) },
        "endTurn" to { _ -> DndFrame.EndTurn },
        "swapInitiative" to { fields -> DndFrame.SwapInitiative(fields.actor("actor"), fields.actor("ally")) },
        "castBetween" to { fields ->
            DndFrame.CastBetween(fields.actor("caster"), fields.value("spell", ::spellId), fields.truth("ritual"), fields.actor("target"))
        },
        "keepPlace" to { _ -> DndFrame.KeepPlace },
        "react" to { fields ->
            DndFrame.React(fields.actor("reactor"), fields.record("reaction") { it.reaction() }, fields.record("trigger") { it.trigger() })
        },
        "letPass" to { fields -> DndFrame.LetPass(fields.actor("reactor"), fields.record("trigger") { it.trigger() }) },
        "offerReaction" to { fields -> DndFrame.OfferReaction(fields.record("trigger") { it.oneOf(damagedTriggers + queuedTriggers) }) },
        "sureDone" to { fields ->
            val action = fields.record("action") { it.knownAction() }
            require(action is KnownAction.Id.Printed) { "A sure action is one a stat block prints: $action" }
            DndFrame.SureDone(fields.actor("actor"), action, fields.actor("target"))
        },
        "savesAgainst" to { fields -> fields.savesAgainst() },
        "savesAgainstAction" to { fields -> fields.savesAgainstAction() },
        "burst" to { fields -> fields.burst() },
        "turnEndDamage" to { fields ->
            DndFrame.TurnEndDamage(fields.actor("actor"), fields.value("source", ::storedSource))
        },
        "finishTurn" to { _ -> DndFrame.FinishTurn },
        "legendaryMoment" to { fields -> DndFrame.LegendaryMoment(fields.actor("after"), fields.luck()) },
        "passTurn" to { _ -> DndFrame.PassTurn },
        "checkCombatEnd" to { _ -> DndFrame.CheckCombatEnd },
        "gearStep" to { fields -> fields.gearStep() },
        "gearAtRest" to { fields -> DndFrame.GearAtRest(fields.whole("step")) },
        "equip" to { fields -> DndFrame.Equip(fields.value("item", item), fields.record("step") { it.choosingGear() }) },
        "stow" to { fields -> DndFrame.Stow(fields.value("item", item), fields.record("step") { it.choosingGear() }) },
        "attune" to { fields -> DndFrame.Attune(fields.value("item", item), fields.record("step") { it.choosingGear() }) },
        "unattune" to { fields -> DndFrame.Unattune(fields.value("item", item), fields.record("step") { it.choosingGear() }) },
        "carryOn" to { _ -> DndFrame.CarryOn },
        "shopStep" to { fields -> fields.shopStep() },
        "buy" to { fields -> DndFrame.Buy(fields.value("item", item), fields.record("step") { it.shopStep() }) },
        "sell" to { fields -> DndFrame.Sell(fields.value("item", item), fields.record("step") { it.shopStep() }) },
        "leaveShop" to { _ -> DndFrame.LeaveShop },
        "shortRestStep" to { fields -> DndFrame.ShortRestStep(fields.restStart()) },
        "spendHitDie" to { fields -> DndFrame.SpendHitDie(fields.restStart()) },
        "gearWhileResting" to { fields -> DndFrame.GearWhileResting(fields.restStart()) },
        "companionsSpend" to { fields -> DndFrame.CompanionsSpend(fields.restStart()) },
        "finishRest" to { fields -> DndFrame.FinishRest(fields.value("rest") { named(Rest.entries, it) }, fields.restStart()) },
        "prepareStep" to { fields -> DndFrame.PrepareStep(fields.actor("actor"), fields.prepareReason()) },
        "preparePick" to { fields ->
            DndFrame.PreparePick(
                fields.actor("actor"), fields.prepareReason(), fields.value("spell", ::spellId), fields.valueOrNull("replacing", ::spellId),
            )
        },
        "prepareReplace" to { fields -> DndFrame.PrepareReplace(fields.actor("actor"), fields.value("replacing", ::spellId)) },
        "advanceParty" to { _ -> DndFrame.AdvanceParty },
        "buildStep" to { fields ->
            DndFrame.BuildStep(
                fields.actor("actor"),
                fields.list("answered", Item.record(builds::answer)),
                fields.valueOrNull("hitPoints") { named(DndFrame.BuildStep.HitPointsPick.entries, it) },
            )
        },
    )

    /** A step the gear is chosen at, as a frame of its own or as the step a change to the gear returns to. */
    fun choosingGear(step: DndFrame.ChoosingGear): Stored.Record = when (step) {
        is DndFrame.GearStep -> tagged("gearStep", *gearStepFields(step))
        is DndFrame.GearAtRest -> tagged("gearAtRest", "step" to step.step.stored)
    }

    fun Fields.choosingGear(): DndFrame.ChoosingGear = oneOf(choosingGears)

    fun shopStep(step: DndFrame.ShopStep): Stored.Record = fieldsOf(*shopStepFields(step))

    fun Fields.shopStep(): DndFrame.ShopStep = DndFrame.ShopStep(whole("step"), record("shop") { it.shop(item) })

    private fun kinded(name: String, vararg fields: Pair<String, Stored?>) = Kinded(name, fieldsOf(*fields).fields)

    /** What a step of preparing spells is taken for, by its lower-camel name: `levelled` or `longRest`. */
    private fun reason(reason: DndFrame.PrepareStep.Reason): Stored = REASONS.getValue(reason).stored

    private fun Fields.prepareReason(): DndFrame.PrepareStep.Reason =
        value("reason") { name -> REASONS.entries.find { it.value == name }?.key }

    private val REASONS: Map<DndFrame.PrepareStep.Reason, String> =
        DndFrame.PrepareStep.Reason.entries.associateWith { it.name.replaceFirstChar(Char::lowercaseChar) }

    /** A step held inside another, under its own name. */
    private fun nested(frame: DndFrame): Stored.Record = write(frame).let { Stored.Record(mapOf(IS to it.name.stored) + it.fields.fields) }

    // Damage rolled is never less than none.
    private fun Fields.savesAgainst() = DndFrame.SavesAgainst(
        actor("caster"), value("spell", ::spellId),
        map("rolled", { named(DamageType.entries, it) }, Item.whole).also { rolled ->
            require(rolled.values.all { it >= 0 }) { "Damage rolled is never negative: $rolled" }
        },
        list("targets", Item.value(::storedActorId)), list("released", Item.record { it.nested() }), luck(),
    )

    // A save action is printed at a place of 0 or more and forced on someone, its damage rolled never less than none.
    private fun Fields.savesAgainstAction() = DndFrame.SavesAgainstAction(
        actor("actor"), whole("place"),
        map("rolled", { named(DamageType.entries, it) }, Item.whole),
        list("targets", Item.value(::storedActorId)), list("released", Item.record { it.nested() }), luck(),
    )

    // A burst catches someone, and its damage rolled is never less than none.
    private fun Fields.burst() = DndFrame.Burst(
        actor("attacker"), record("action") { it.knownAction() }, actor("target"),
        map("rolled", { named(DamageType.entries, it) }, Item.whole),
        list("caught", Item.value(::storedActorId)), list("released", Item.record { it.nested() }), luck(),
    )

    // A reroll's mark is written only on a reroll, so one marked false is no run's.
    private fun Fields.attackRoll(): DndFrame.AttackRoll = DndFrame.AttackRoll(
        actor("attacker"), record("action") { it.knownAction() }, actor("target"), truth("withoutModifier"), slot(), leapt(),
        damageType(), truthOrNull("opportunity") ?: false, recordOrNull("provokedFrom") { it.square() }, luck(),
        truthOrNull("again")?.also { require(it) { "A reroll's mark is written only on a reroll" } } ?: false,
    )

    private fun Fields.nested(): DndFrame = value(IS) { readers[it] }(this)

    /** What sets off a Reaction, under its own name. */
    fun trigger(trigger: Trigger): Stored.Record = when (trigger) {
        is Trigger.Hit -> tagged(
            "hit", "hit" to fieldsOf(*applyHitFields(trigger.hit)), "total" to trigger.total.stored,
            "armorClass" to trigger.armorClass.stored,
        )
        is Trigger.Damaged -> tagged(
            "damaged", "bearer" to trigger.bearer.stored, "source" to trigger.source.stored, "amount" to trigger.amount.stored,
        )
        is Trigger.Targeted -> tagged(
            "targeted", "target" to trigger.target.stored, "source" to trigger.source.stored, "spell" to trigger.spell.toString().stored,
        )
        is Trigger.DamageRolled -> tagged(
            "damageRolled", "bearer" to trigger.bearer.stored, "source" to trigger.source.stored,
            "parts" to objects(trigger.parts) { fieldsOf("type" to it.type.name.stored, "amount" to it.amount.stored) },
            "hit" to fieldsOf(*applyHitFields(trigger.hit)),
        )
    }

    fun Fields.trigger(): Trigger = oneOf(triggers)

    /** A Reaction taken or offered, under its own name. */
    fun reaction(reaction: Reaction): Stored.Record = when (reaction) {
        is Reaction.Cast -> tagged("cast", "spell" to reaction.spell.toString().stored, "slot" to reaction.slot.stored)
        is Reaction.Feature -> tagged("feature", "feature" to reaction.feature.toString().stored)
    }

    fun Fields.reaction(): Reaction = oneOf(reactions)

    /** A roll's step as a Luck Point is asked before it: one of those that roll a D20 Test a point may go on. */
    fun lucked(frame: DndFrame.Lucked): Stored.Record = nested(frame)

    fun Fields.lucked(): DndFrame.Lucked = value(IS) { luckedSteps[it] }(this)

    private val luckedSteps: Map<String, (Fields) -> DndFrame.Lucked> = mapOf(
        "takeAction" to { fields -> DndFrame.TakeAction(fields.actor("actor"), fields.record("choice", choices::read), fields.luck()) },
        "concentrationSave" to { fields -> DndFrame.ConcentrationSave(fields.actor("actor"), fields.dc("dc"), fields.luck()) },
        "savesAgainst" to { fields -> fields.savesAgainst() },
        "savesAgainstAction" to { fields -> fields.savesAgainstAction() },
        "burst" to { fields -> fields.burst() },
        "attackRoll" to { fields -> fields.attackRoll() },
        "legendaryMoment" to { fields -> DndFrame.LegendaryMoment(fields.actor("after"), fields.luck()) },
    )

    private val damagedTriggers: Map<String, (Fields) -> Trigger.Damaged> = mapOf(
        // Damage taken that sets off a Reaction is at least 1.
        "damaged" to { fields ->
            val amount = fields.whole("amount").also { require(it >= 1) { "Damage taken is at least 1: $it" } }
            Trigger.Damaged(fields.actor("bearer"), fields.actor("source"), amount)
        },
    )

    private val queuedTriggers: Map<String, (Fields) -> Trigger.Queued> = mapOf(
        "targeted" to { fields -> Trigger.Targeted(fields.actor("target"), fields.actor("source"), fields.value("spell", ::spellId)) },
        "damageRolled" to { fields ->
            val parts = fields.list(
                "parts",
                Item.record { part -> Trigger.DamageRolled.Part(part.value("type") { named(DamageType.entries, it) }, part.whole("amount")) },
            )
            Trigger.DamageRolled(fields.actor("bearer"), fields.actor("source"), parts, fields.record("hit") { it.applyHit() })
        },
    )

    private val triggers: Map<String, (Fields) -> Trigger> = damagedTriggers + queuedTriggers + mapOf(
        "hit" to { fields -> Trigger.Hit(fields.record("hit") { it.applyHit() }, fields.whole("total"), fields.whole("armorClass")) },
    )

    private val reactions: Map<String, (Fields) -> Reaction> = mapOf(
        "cast" to { fields -> Reaction.Cast(fields.value("spell", ::spellId), Spell.Level.of(fields.whole("slot"))) },
        "feature" to { fields -> Reaction.Feature(fields.value("feature", ::featureId)) },
    )

    internal fun applyHitFields(hit: DndFrame.ApplyHit) = arrayOf(
        "attacker" to hit.attacker.stored, "action" to hit.action.stored, "target" to hit.target.stored,
        "critical" to hit.critical.stored, "edge" to hit.edge.name.stored,
        "withoutModifier" to hit.withoutModifier.stored, "slot" to hit.slot?.stored, "leapt" to leapt(hit.leapt),
        "type" to hit.type?.name?.stored,
        // Written only once the attacker has used a feature on the hit, or settled on those it used.
        "riding" to hit.riding.takeIf { it.isNotEmpty() }?.let { riding -> texts(riding.map { it.toString() }) },
        "settled" to hit.settled.takeIf { it }?.stored,
    )

    internal fun Fields.applyHit() = DndFrame.ApplyHit(
        actor("attacker"), record("action") { it.knownAction() }, actor("target"),
        truth("critical"), value("edge") { named(Edge.entries, it) }, truth("withoutModifier"),
        slot(), leapt(), damageType(), listOrNull("riding", Item.value(::featureId)).orEmpty(), truthOrNull("settled") ?: false,
    )

    private fun spellPicked(actor: ActorId, spell: Spell.Id, slot: Spell.Level?, picked: List<ActorId>) = arrayOf(
        "actor" to actor.stored, "spell" to spell.toString().stored, "slot" to slot?.stored, "picked" to texts(picked.map { it.value }),
    )

    private fun scrollPicked(actor: ActorId, scroll: ContentId, picked: List<ActorId>) = arrayOf(
        "actor" to actor.stored, "scroll" to scroll.toString().stored, "picked" to texts(picked.map { it.value }),
    )

    private fun featurePicked(actor: ActorId, feature: Feature.Id, activation: Int, picked: List<ActorId>) = arrayOf(
        "actor" to actor.stored, "feature" to feature.toString().stored, "activation" to activation.stored,
        "picked" to texts(picked.map { it.value }),
    )

    private fun gearStepFields(step: DndFrame.GearStep) =
        arrayOf("step" to step.step.stored, "gold" to step.gold.stored, "items" to texts(step.items))

    private fun shopStepFields(step: DndFrame.ShopStep) = arrayOf("step" to step.step.stored, "shop" to step.shop.stored)

    private fun Fields.gearStep() = DndFrame.GearStep(whole("step"), coins("gold"), list("items", Item.value(item)))

    private val choosingGears: Map<String, (Fields) -> DndFrame.ChoosingGear> = mapOf(
        "gearStep" to { fields -> fields.gearStep() },
        "gearAtRest" to { fields -> DndFrame.GearAtRest(fields.whole("step")) },
    )
}

internal val ActorId.stored get() = value.stored

internal fun Fields.actor(key: String): ActorId = value(key, ::storedActorId)

/** The ids of the creatures picked, in the list under "picked". */
internal fun Fields.picked(): List<ActorId> = list("picked", Item.value(::storedActorId))

/** The creatures a leaping attack struck before, written only where it struck any, so earlier saves read as they did. */
internal fun leapt(struck: List<ActorId>): Stored? = struck.takeIf { it.isNotEmpty() }?.let { texts(it.map(ActorId::value)) }

/** The creatures a leaping attack struck before under "leapt", none where it is not written. */
internal fun Fields.leapt(): List<ActorId> = listOrNull("leapt", Item.value(::storedActorId)).orEmpty()

internal val Spell.Level.stored get() = value.stored

/** What was chosen of a Luck Point before a roll, left out until it is asked. */
internal fun Fields.luck(): Luck? = valueOrNull("luck") { named(Luck.entries, it) }

/** The damage type a spell attack's caster picked under "type", none where none was picked. */
internal fun Fields.damageType(): DamageType? = valueOrNull("type") { named(DamageType.entries, it) }

/** The spell slot's level under "slot", or none. */
internal fun Fields.slot(): Spell.Level? = wholeOrNull("slot")?.let(Spell.Level::of)

internal fun featureId(text: String): Feature.Id? = ContentId.parse(text)?.let(Feature::Id)

internal val Walk.Dragged.stored: Stored.Record get() = fieldsOf("actor" to actor.stored, "to" to to.stored)

internal fun Fields.dragged(): Walk.Dragged = Walk.Dragged(actor("actor"), record("to") { it.square() })

/** How each member began a rest, under "start": one record a member, in the order the party has them. */
internal val RestStart.stored: Stored
    get() = objects(members.entries.toList()) { (actor, member) ->
        fieldsOf("actor" to actor.stored, "hp" to member.hp.stored, "hitDiceSpent" to member.hitDiceSpent.stored)
    }

/** The rest's start under "start", one member a record, none twice. */
internal fun Fields.restStart(): RestStart {
    val members = list("start", Item.record { it.actor("actor") to RestStart.Member(it.whole("hp"), it.whole("hitDiceSpent")) })
    return RestStart(members.toMap().also { require(it.size == members.size) { "A rest's start names a member twice" } })
}

private val AIMED: Map<String, (Fields) -> DndFrame.Dart.Aimed> = mapOf(
    "at" to { fields -> DndFrame.Dart.Aimed.At(fields.actor("target")) },
)
