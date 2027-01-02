package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Picking
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.Kinded

/**
 * What one of the D&D rules' decisions asks about, as a save holds it: each under its own name, with what was on offer.
 * Pregens and classes are named by id and found again in the [rulebook]; a level's answers and picks are written by
 * [builds], a sheet by [sheets], a turn's choices by [turnChoices] and the steps gear and shops return to by [frames], and each
 * item on offer or to change is read by [item].
 */
internal class ResumeRecords(
    private val rulebook: Rulebook,
    private val builds: BuildRecords,
    private val sheets: SheetRecords,
    private val frames: FrameRecords,
    private val turnChoices: TurnChoiceRecords,
    private val item: (String) -> ContentId?,
) {
    fun write(resume: DndResume): Kinded = when (resume) {
        is GearChoice -> kinded(
            "gearChoice",
            "step" to frames.choosingGear(resume.step),
            "changes" to objects(resume.changes) { it.stored },
        )
        is ShortRestChoice -> kinded("shortRestChoice", "die" to resume.die?.name?.stored, "gear" to resume.gear.stored, "start" to resume.start.stored)
        is ChooseCharacter -> kinded(
            "chooseCharacter",
            "pregens" to texts(resume.pregens.map { it.id }),
            "classes" to texts(resume.classes.map { it.id }),
        )
        is LevelChoice -> kinded(
            "levelChoice",
            "actor" to resume.actor.stored,
            "answered" to objects(resume.answered, builds::write),
            "level" to resume.level.value.stored,
            "choice" to write(resume.choice),
            "picks" to objects(resume.picks, builds::write),
            "nth" to resume.nth.stored,
        )
        is HitPointsChoice -> kinded("hitPointsChoice", "actor" to resume.actor.stored, "answered" to objects(resume.answered, builds::write))
        is PrepareChoice -> kinded("prepareChoice", "actor" to resume.actor.stored, *prepareMode(resume.mode))
        is AimArea -> kinded(
            "aimArea",
            "actor" to resume.actor.stored,
            "spell" to resume.spell.toString().stored,
            "slot" to resume.slot?.stored,
            "squares" to objects(resume.squares) {
                fieldsOf("square" to it.square.stored, "caught" to texts(it.caught.map(ActorId::value)))
            },
        )
        is ChooseCommand -> kinded(
            "chooseCommand",
            "caster" to resume.caster.stored,
            "spell" to resume.spell.toString().stored,
            "target" to resume.target.stored,
            "commands" to texts(resume.commands.map { it.name }),
        )
        is ChooseCondition -> kinded(
            "chooseCondition",
            "caster" to resume.caster.stored,
            "spell" to resume.spell.toString().stored,
            "target" to resume.target.stored,
            "conditions" to texts(resume.conditions.map { it.name }),
        )
        is ChooseForm -> kinded(
            "chooseForm",
            "chooser" to resume.chooser.stored,
            "source" to resume.source.toString().stored,
            "target" to resume.target.stored,
            "forms" to texts(resume.forms),
        )
        is ChooseHindrance -> kinded(
            "chooseHindrance",
            "caster" to resume.caster.stored,
            "source" to resume.source.toString().stored,
            "target" to resume.target.stored,
            "abilities" to texts(resume.abilities.map { it.name }),
        )
        is ChooseGuidedSkill -> kinded(
            "chooseGuidedSkill",
            "caster" to resume.caster.stored,
            "spell" to resume.spell.toString().stored,
            "target" to resume.target.stored,
            "skills" to texts(resume.skills.map { it.name }),
        )
        is TurnOf -> kinded("turnOf", "actor" to resume.actor.stored, "choices" to objects(resume.choices, turnChoices::write))
        is MakeHero -> kinded("makeHero", "sheet" to sheets.write(resume.sheet), "changes" to objects(resume.changes, sheets::write))
        is ShopChoice -> kinded(
            "shopChoice",
            "step" to frames.shopStep(resume.step),
            "buys" to objects(resume.buys) { it.stored },
            "sells" to objects(resume.sells) { it.stored },
        )
        is MoveTo -> kinded(
            "moveTo",
            "actor" to resume.actor.stored,
            "walks" to objects(resume.walks) { walk ->
                fieldsOf(
                    "square" to walk.reach.square.stored,
                    "feet" to walk.reach.feet.stored,
                    "path" to squares(walk.reach.path),
                    "dragged" to objects(walk.dragged) { it.stored },
                )
            },
        )
        is PickTargets -> kinded(
            "pickTargets",
            "actor" to resume.actor.stored,
            "picking" to when (val picking = resume.picking) {
                is Picking.OfSpell -> tagged("ofSpell", "spell" to picking.spell.toString().stored, "slot" to picking.slot?.stored)
                is Picking.OfScroll -> tagged("ofScroll", "scroll" to picking.scroll.toString().stored)
                is Picking.OfFeature -> tagged(
                    "ofFeature", "feature" to picking.feature.toString().stored, "activation" to picking.activation.stored,
                    "name" to picking.name.stored,
                )
            },
            "candidates" to objects(resume.candidates) { fieldsOf("id" to it.id.stored, "hp" to it.hp.stored) },
            "count" to resume.count.stored,
            "darts" to resume.darts.stored,
            "picked" to texts(resume.picked.map { it.value }),
        )
        is MissedAttack -> kinded(
            "missedAttack",
            "attacker" to resume.attacker.stored,
            "action" to resume.action.stored,
            "target" to resume.target.stored,
            "withoutModifier" to resume.withoutModifier.stored,
            "slot" to resume.slot?.stored,
            "leapt" to leapt(resume.leapt),
            "type" to resume.type?.name?.stored,
            "opportunity" to resume.opportunity.takeIf { it }?.stored,
            "provokedFrom" to resume.provokedFrom?.stored,
            "kept" to resume.kept?.value?.stored,
            "added" to resume.added.takeIf { it != 0 }?.stored,
            "luck" to resume.luck?.name?.stored,
        )
        is ChooseOrbType -> kinded(
            "chooseOrbType",
            "attacker" to resume.attacker.stored,
            "action" to resume.action.stored,
            "target" to resume.target.stored,
            "slot" to resume.slot?.stored,
            "types" to texts(resume.types.map { it.name }),
        )
        is ChooseLeap -> kinded(
            "chooseLeap",
            "attacker" to resume.attacker.stored,
            "action" to resume.action.stored,
            "slot" to resume.slot?.stored,
            "leapt" to texts(resume.leapt.map(ActorId::value)),
            "type" to resume.type?.name?.stored,
            "candidates" to texts(resume.candidates.map(ActorId::value)),
        )
        is LuckOffer -> kinded(
            "luckOffer",
            "bearer" to resume.bearer.stored,
            "test" to resume.test.name.stored,
            "roll" to frames.lucked(resume.roll),
            "left" to resume.left.stored,
        )
        is ReactionOffer -> kinded(
            "reactionOffer",
            "reactor" to resume.reactor.stored,
            "trigger" to frames.trigger(resume.trigger),
            "reactions" to objects(resume.reactions, frames::reaction),
        )
        is HitOffer -> kinded(
            "hitOffer",
            "attacker" to resume.attacker.stored,
            "hit" to fieldsOf(*frames.applyHitFields(resume.hit)),
            "features" to texts(resume.features.map { it.toString() }),
        )
        is ChooseRetarget -> kinded(
            "chooseRetarget",
            "attacker" to resume.attacker.stored,
            "action" to resume.action.stored,
            "slot" to resume.slot?.stored,
            "type" to resume.type?.name?.stored,
            "withoutModifier" to resume.withoutModifier.stored,
            "candidates" to texts(resume.candidates.map(ActorId::value)),
        )
        is InitiativeSwap -> kinded(
            "initiativeSwap",
            "actor" to resume.actor.stored,
            "allies" to texts(resume.allies.map { it.value }),
        )
        is CastOn -> kinded(
            "castOn",
            "caster" to resume.caster.stored,
            "spell" to resume.spell.content.toString().stored,
            "ritual" to resume.ritual.stored,
            "targets" to texts(resume.targets.map { it.value }),
        )
    }

    fun read(name: String, fields: Fields): DndResume? = readers[name]?.invoke(fields)

    private val readers: Map<String, (Fields) -> DndResume> = mapOf(
        "gearChoice" to { fields ->
            GearChoice(
                with(frames) { fields.record("step") { it.choosingGear() } },
                fields.list("changes", Item.record { it.oneOf(gearChanges(item)) }),
            )
        },
        "shortRestChoice" to { fields ->
            ShortRestChoice(fields.valueOrNull("die") { named(CharacterClass.HitDie.entries, it) }, fields.truth("gear"), fields.restStart())
        },
        "chooseCharacter" to { fields ->
            ChooseCharacter(
                fields.list("pregens", Item.value { text -> rulebook.pregens.find { it.id.toString() == text } }),
                fields.list("classes", Item.value(builds::characterClass)),
            )
        },
        "levelChoice" to { fields ->
            LevelChoice(
                fields.actor("actor"),
                fields.list("answered", Item.record(builds::answer)),
                Level.of(fields.whole("level")),
                fields.record("choice") { it.oneOf(choices) },
                fields.list("picks", Item.record(builds::pick)),
                fields.whole("nth"),
            )
        },
        "hitPointsChoice" to { fields -> HitPointsChoice(fields.actor("actor"), fields.list("answered", Item.record(builds::answer))) },
        "prepareChoice" to { fields ->
            val replacing = fields.valueOrNull("replacing", ::spellId)
            PrepareChoice(fields.actor("actor"), fields.value("mode") { prepareMode(it, replacing) })
        },
        "chooseCommand" to { fields ->
            ChooseCommand(
                fields.actor("caster"),
                fields.value("spell", ::spellId),
                fields.actor("target"),
                fields.list("commands", Item.value { named(Spell.Resolution.Save.OnFail.Commanded.Command.entries, it) }),
            )
        },
        "chooseCondition" to { fields ->
            ChooseCondition(fields.actor("caster"), fields.value("spell", ::spellId), fields.actor("target"), fields.list("conditions", Item.value(::condition)))
        },
        "chooseForm" to { fields ->
            ChooseForm(
                fields.actor("chooser"),
                fields.value("source", ::formSource),
                fields.actor("target"),
                fields.list("forms", Item.value(::monsterId)),
            )
        },
        "chooseHindrance" to { fields ->
            ChooseHindrance(
                fields.actor("caster"),
                fields.value("source", ::storedSource),
                fields.actor("target"),
                fields.list("abilities", Item.value(::ability)),
            )
        },
        "chooseGuidedSkill" to { fields ->
            ChooseGuidedSkill(
                fields.actor("caster"),
                fields.value("spell", ::spellId),
                fields.actor("target"),
                fields.list("skills", Item.value(::skill)),
            )
        },
        "aimArea" to { fields ->
            AimArea(
                fields.actor("actor"),
                fields.value("spell", ::spellId),
                fields.slot(),
                fields.list("squares", Item.record { it.aim() }),
            )
        },
        "turnOf" to { fields -> TurnOf(fields.actor("actor"), fields.list("choices", Item.record(turnChoices::read))) },
        "makeHero" to { fields -> MakeHero(fields.record("sheet", sheets::sheet), fields.list("changes", Item.record(sheets::change))) },
        "shopChoice" to { fields ->
            ShopChoice(
                with(frames) { fields.record("step") { it.shopStep() } },
                fields.list("buys", Item.record { it.offer(item) }),
                fields.list("sells", Item.record { it.offer(item) }),
            )
        },
        "moveTo" to { fields ->
            MoveTo(
                fields.actor("actor"),
                fields.list(
                    "walks",
                    Item.record { walk ->
                        val reach = Terrain.Reach.parse(walk.record("square") { it.square() }, walk.whole("feet"), walk.squares("path"))
                        Walk(requireNotNull(reach) { "A walk that costs less than nothing" }, walk.list("dragged", Item.record { it.dragged() }))
                    },
                ),
            )
        },
        "pickTargets" to { fields ->
            PickTargets(
                fields.actor("actor"),
                fields.record("picking") { it.oneOf(pickings(item)) },
                fields.list("candidates", Item.record { PickTargets.Candidate(it.actor("id"), it.whole("hp")) }),
                fields.whole("count"),
                fields.truth("darts"),
                fields.picked(),
            )
        },
        "missedAttack" to { fields ->
            MissedAttack(
                fields.actor("attacker"),
                fields.record("action") { it.knownAction() },
                fields.actor("target"),
                fields.truth("withoutModifier"),
                fields.slot(),
                fields.leapt(),
                fields.damageType(),
                fields.truthOrNull("opportunity") ?: false,
                fields.recordOrNull("provokedFrom") { it.square() },
                fields.wholeOrNull("kept")?.let(D20Face::of),
                fields.wholeOrNull("added") ?: 0,
                fields.luck(),
            )
        },
        "chooseOrbType" to { fields ->
            ChooseOrbType(
                fields.actor("attacker"),
                fields.record("action") { it.knownAction() },
                fields.actor("target"),
                fields.slot(),
                fields.list("types", Item.value { named(DamageType.entries, it) }),
            )
        },
        "chooseLeap" to { fields ->
            ChooseLeap(
                fields.actor("attacker"),
                fields.record("action") { it.knownAction() },
                fields.slot(),
                fields.list("leapt", Item.value(::storedActorId)),
                fields.damageType(),
                fields.list("candidates", Item.value(::storedActorId)),
            )
        },
        "reactionOffer" to { fields ->
            with(frames) {
                ReactionOffer(
                    fields.actor("reactor"),
                    fields.record("trigger") { it.trigger() },
                    fields.list("reactions", Item.record { it.reaction() }),
                )
            }
        },
        "hitOffer" to { fields ->
            with(frames) {
                // Each feature offered is one the rules hold that is used on a hit.
                val rider = Item.value { text -> builds.picked.feature(text)?.takeIf { it.passives.any { passive -> passive is Passive.HitRider } }?.id }
                HitOffer(fields.actor("attacker"), fields.record("hit") { it.applyHit() }, fields.list("features", rider))
            }
        },
        "luckOffer" to { fields ->
            with(frames) {
                LuckOffer(
                    fields.actor("bearer"), fields.value("test") { named(Passive.Lucky.Test.entries, it) },
                    fields.record("roll") { it.lucked() }, fields.whole("left"),
                )
            }
        },
        "chooseRetarget" to { fields ->
            ChooseRetarget(
                fields.actor("attacker"),
                fields.record("action") { it.knownAction() },
                fields.slot(),
                fields.damageType(),
                fields.truth("withoutModifier"),
                fields.list("candidates", Item.value(::storedActorId)),
            )
        },
        "initiativeSwap" to { fields -> InitiativeSwap(fields.actor("actor"), fields.list("allies", Item.value(::storedActorId))) },
        "castOn" to { fields ->
            CastOn(fields.actor("caster"), fields.value("spell", ::spellId), fields.truth("ritual"), fields.list("targets", Item.value(::storedActorId)))
        },
    )

    private fun write(choice: CharacterClass.Choice): Stored.Record = when (choice) {
        CharacterClass.Choice.Subclass -> tagged("subclass")
        is CharacterClass.Choice.Cantrips -> tagged("cantrips", "count" to choice.count.stored)
        is CharacterClass.Choice.Spells -> tagged("spells", "count" to choice.count.stored)
        is CharacterClass.Choice.Skills -> tagged(
            "skills", "count" to choice.count.stored, "from" to names(choice.from),
            "id" to choice.id.takeIf { it != CharacterClass.Choice.Skills.ID }?.stored,
        )
        is CharacterClass.Choice.Expertise -> tagged(
            "expertise", "count" to choice.count.stored, "from" to names(choice.from),
            "id" to choice.id.takeIf { it != CharacterClass.Choice.Expertise.ID }?.stored,
        )
        is CharacterClass.Choice.WeaponMastery ->
            tagged("weaponMastery", "count" to choice.count.stored, "melee" to choice.melee.takeIf { it }?.stored)
        is CharacterClass.Choice.FightingStyle -> tagged(
            "fightingStyle",
            "feats" to texts(choice.feats.map { it.id }),
            "id" to choice.id.takeIf { it != CharacterClass.Choice.FightingStyle.ID }?.stored,
        )
        is CharacterClass.Choice.GeneralFeat -> tagged("generalFeat", "feats" to texts(choice.feats.map { it.id }))
        is CharacterClass.Choice.AbilityIncrease -> tagged("abilityIncrease", "feat" to choice.feat.id.toString().stored)
        is CharacterClass.Choice.Variant -> tagged("variant", "feature" to choice.feature.id.toString().stored)
        is CharacterClass.Choice.Invocations ->
            tagged("invocations", "count" to choice.count.stored, "from" to texts(choice.from.map { it.feature.id }))
        is CharacterClass.Choice.SpellsFrom ->
            tagged("spellsFrom", "id" to choice.id.stored, "count" to choice.count.stored, "from" to texts(choice.from.map { it.id }))
    }

    private val choices: Map<String, (Fields) -> CharacterClass.Choice> = mapOf(
        "subclass" to { _ -> CharacterClass.Choice.Subclass },
        "cantrips" to { fields -> CharacterClass.Choice.Cantrips(fields.whole("count")) },
        "spells" to { fields -> CharacterClass.Choice.Spells(fields.whole("count")) },
        "skills" to { fields ->
            CharacterClass.Choice.Skills(
                fields.whole("count"), fields.list("from", Item.value(::skill)),
                fields.valueOrNull("id") { it } ?: CharacterClass.Choice.Skills.ID,
            )
        },
        "expertise" to { fields ->
            CharacterClass.Choice.Expertise(
                fields.whole("count"), fields.list("from", Item.value(::skill)),
                fields.valueOrNull("id") { it } ?: CharacterClass.Choice.Expertise.ID,
            )
        },
        "weaponMastery" to { fields ->
            CharacterClass.Choice.WeaponMastery(fields.whole("count"), fields.truthOrNull("melee") ?: false)
        },
        "fightingStyle" to { fields ->
            CharacterClass.Choice.FightingStyle(
                fields.list("feats", Item.value(builds.picked::feat)),
                fields.textOrNull("id") ?: CharacterClass.Choice.FightingStyle.ID,
            )
        },
        "generalFeat" to { fields -> CharacterClass.Choice.GeneralFeat(fields.list("feats", Item.value(builds.picked::feat))) },
        "abilityIncrease" to { fields -> CharacterClass.Choice.AbilityIncrease(fields.value("feat", builds.picked::feat)) },
        "variant" to { fields -> fields.value("feature", builds.picked::varied) },
        "invocations" to { fields ->
            CharacterClass.Choice.Invocations(fields.whole("count"), fields.list("from", Item.value(builds.picked::invocation)))
        },
        "spellsFrom" to { fields ->
            CharacterClass.Choice.SpellsFrom(
                fields.text("id"), fields.whole("count"), fields.list("from", Item.value(builds.picked::spell)),
            )
        },
    )

    private fun kinded(name: String, vararg fields: Pair<String, Stored?>) =
        Kinded(name, fieldsOf(*fields).fields)
}

private val ShopChoice.Offer.stored: Stored.Record
    get() = fieldsOf("item" to item.toString().stored, "name" to name.stored, "price" to price.stored)

private fun Fields.offer(item: (String) -> ContentId?): ShopChoice.Offer = ShopChoice.Offer(value("item", item), value("name") { it }, coins("price"))

/** A change to an item of gear as a save holds it: its kind, the item and its name. */
internal val GearChoice.Change.stored: Stored.Record
    get() {
        val kind = when (this) {
            is GearChoice.Change.Equip -> "equip"
            is GearChoice.Change.Stow -> "stow"
            is GearChoice.Change.Attune -> "attune"
            is GearChoice.Change.Unattune -> "unattune"
        }
        return tagged(kind, "item" to item.toString().stored, "name" to name.stored)
    }

/** The readers of a change to gear by its kind, each reading its item by [item]. */
internal fun gearChanges(item: (String) -> ContentId?): Map<String, (Fields) -> GearChoice.Change> = mapOf(
    "equip" to { fields -> GearChoice.Change.Equip(fields.value("item", item), fields.value("name") { it }) },
    "stow" to { fields -> GearChoice.Change.Stow(fields.value("item", item), fields.value("name") { it }) },
    "attune" to { fields -> GearChoice.Change.Attune(fields.value("item", item), fields.value("name") { it }) },
    "unattune" to { fields -> GearChoice.Change.Unattune(fields.value("item", item), fields.value("name") { it }) },
)

/** The readers of what a creature picks creatures for by its kind, each reading a scroll by [item]. */
private fun pickings(item: (String) -> ContentId?): Map<String, (Fields) -> Picking> = mapOf(
    "ofSpell" to { fields -> Picking.OfSpell(fields.value("spell", ::spellId), fields.slot()) },
    "ofScroll" to { fields -> Picking.OfScroll(fields.value("scroll", item)) },
    "ofFeature" to { fields ->
        Picking.OfFeature(fields.value("feature", ::featureId), fields.whole("activation"), fields.value("name") { it })
    },
)

/** A square to aim an area at, and whom it catches there; a save from before they were kept names none. */
private fun Fields.aim(): AimArea.Aim =
    AimArea.Aim(record("square") { it.square() }, listOrNull("caught", Item.value(::storedActorId)).orEmpty())

/** What a choice of prepared spells asks, as its mode and, when replacing one, the spell it replaces. */
private fun prepareMode(mode: PrepareChoice.Mode): Array<Pair<String, Stored?>> = when (mode) {
    PrepareChoice.Mode.Fill -> arrayOf("mode" to "fill".stored)
    PrepareChoice.Mode.Change -> arrayOf("mode" to "change".stored)
    is PrepareChoice.Mode.Replace -> arrayOf("mode" to "replace".stored, "replacing" to mode.replacing.toString().stored)
}

/** The mode [text] names, which names the spell [replacing] only when it replaces one: null for any other. */
private fun prepareMode(text: String, replacing: Spell.Id?): PrepareChoice.Mode? = when (text) {
    "fill" -> PrepareChoice.Mode.Fill.takeIf { replacing == null }
    "change" -> PrepareChoice.Mode.Change.takeIf { replacing == null }
    "replace" -> replacing?.let(PrepareChoice.Mode::Replace)
    else -> null
}

// What gives a form: a spell, or a feature's activation.
private fun formSource(text: String): ActiveEffect.Source? = storedSource(text)?.takeIf { it.ofASpell || text.startsWith("feature:") }

private fun monsterId(text: String): Monster.Id? = ContentId.parse(text)?.let(Monster::Id)
