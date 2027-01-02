package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

private typealias Result = SystemResult<DndEvent, DndFrame, DndResume>

/**
 * The D&D 5.5e rules, built for one run from that run's [rulebook]. So far a run is the player choosing a character,
 * that character making the scenes' checks, fights whose turns pass until something ends them, with attack rolls
 * between creatures, and between them treasure found, gold paid, potions drunk and shops visited.
 */
class DndSystem(private val rulebook: Rulebook) :
    GameSystem<DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume>(DEFINITION) {
    /**
     * The party as it sets out, at the difficulty chosen and going up in Hit Points as chosen, each under the name the party gave it: the player with no
     * character yet, at 1 Hit Point, and each companion made in the party's order, each with a class no companion
     * before it took while one is left.
     */
    override fun createRun(setup: RunSetup): DndState {
        val chosen = DIFFICULTY.resolve(setup.settings[DIFFICULTY.id])
        val difficulty = Difficulty.entries.first { DIFFICULTY_OPTIONS.getValue(it).id == chosen }
        val taken = mutableSetOf<CharacterClass.Id>()
        val party = setup.party.map { member ->
            when (member.role) {
                RunSetup.Member.Role.Player -> freshMember(member)
                RunSetup.Member.Role.Companion -> rulebook.companion(freshMember(member), taken, setup.dice)
                    .also { taken += checkNotNull(it.build).classes.first().id }
            }
        }
        val levelUpHp = LevelUpHp.entries.first { LEVEL_UP_HP_OPTIONS.getValue(it).id == LEVEL_UP_HP.resolve(setup.settings[LEVEL_UP_HP.id]) }
        return DndState(party, difficulty = difficulty, levelUpHp = levelUpHp)
    }

    /**
     * A check of a scene is made by the player's character, which must have been chosen; one against a dungeon feature
     * is the check the feature asks. A check made with a tool the character does not carry fails outright, with no roll
     * and nothing for the story to make of the failure, since it could not even be tried: it only says the tool is missing.
     */
    override fun decideCheck(
        asked: DndCheck,
        state: DndState,
        dice: Dice,
    ): CheckResult<DndEvent, DndFrame, DndResume> {
        val player = checkNotNull(state.actors[ActorId.PLAYER]) { "There is no player in the run" }
        checkNotNull(player.build) { "The player has no character yet" }
        val tool = rulebook.toolFor(asked)
        if (tool != null && player.inventory.items.none { rulebook.sameTool(it, tool) }) {
            return CheckResult(FAILURE, listOf(Occurrence.Own(DndEvent.ToolMissing(player.id, tool))))
        }
        val rolled = player.rollCheck(rulebook.rolled(asked), state, rulebook, dice, tool = tool)
        if (rolled.report.success) return CheckResult(SUCCESS, rolled.events)
        return CheckResult(FAILURE, rolled.events + Occurrence.Told(NarrativeEvent.GmOpportunity))
    }

    /**
     * The fight starts, and the player is then asked whether to swap Initiative with an ally, if it may. A fight for
     * those set apart with no living member apart has no one to fight it, so it is lost unfought ([lostUnfought]). A
     * condition the story left that takes hold as it starts breaks the Concentration of one it incapacitates
     * ([concentrationBroken]).
     */
    override fun startEncounter(
        encounter: DndEncounter,
        options: Encounter.Options,
        state: DndState,
        dice: Dice,
    ): Result {
        if (encounter.apart && state.fielded(apart = true).isEmpty()) return SystemResult(lostUnfought(encounter.id, options))
        val started = startFight(encounter, options, state, rulebook, dice)
        val swap = state.initiativeSwap(encounter.apart)?.let { listOf(Next.Ask(it)) }.orEmpty()
        return state.revealing(state.concentrationBroken(SystemResult(events = started, next = swap)), rulebook)
    }

    /**
     * Each step ends forms that must end as each of its events lands ([formsSettled]) and the Concentration of each
     * creature they leave Incapacitated or at 0 Hit Points ([concentrationBroken]), then reveals what the party sees
     * once its events land, so the fog lifts as it happens.
     */
    override fun runFrame(frame: DndFrame, state: DndState, dice: Dice): Result =
        state.revealing(state.concentrationBroken(state.formsSettled(ranFrame(frame, state, dice))), rulebook)

    private fun ranFrame(frame: DndFrame, state: DndState, dice: Dice): Result = when (frame) {
        is DndFrame.CharacterChosen -> characterChosen(frame)
        is DndFrame.TakeAction -> state.luckBefore(frame, rulebook)?.let { SystemResult(next = listOf(it)) }
            ?: frame.choice.cost(state.actors.getValue(frame.actor), rulebook).paidAround(frame.actor, state, taken(frame, state, rulebook, dice))
        is DndFrame.ChooseTargets -> SystemResult(next = listOf(Next.Ask(state.targetsToPick(frame, rulebook))))
        is DndFrame.CastAt -> state.actors.getValue(frame.actor).castingCost(frame.spell).paidAround(
            frame.actor,
            state,
            if (state.actors.getValue(frame.actor).spellAttackOf(KnownAction.Id.Cast(frame.spell)) != null) {
                // A spell attack's beams, each at the foe picked for it.
                state.attacked(frame.actor, KnownAction.Id.Cast(frame.spell), frame.slot, frame.picked, rulebook)
            } else {
                state.cast(frame.actor, frame.spell, frame.slot, rulebook, dice) { frame.picked.map(DndFrame.Dart.Aimed::At) }.thenDoneActing(frame.actor)
            },
        )
        is DndFrame.ChooseReadTargets -> SystemResult(next = listOf(Next.Ask(state.readTargetsToPick(frame, rulebook))))
        is DndFrame.ReadAt -> rulebook.readingCost(frame.scroll).paidAround(
            frame.actor,
            state,
            state.read(frame.actor, frame.scroll, rulebook, dice) { frame.picked.map(DndFrame.Dart.Aimed::At) }.thenDoneActing(frame.actor),
        )
        is DndFrame.UsedUp -> SystemResult(events = listOf(Occurrence.Own(DndEvent.ItemUsed(frame.actor, frame.item))))
        is DndFrame.ChooseFeatureTargets -> SystemResult(next = listOf(Next.Ask(state.featureTargetsToPick(frame, rulebook))))
        is DndFrame.UseFeatureOn -> state.actors.getValue(frame.actor).activationOf(frame.feature, frame.activation).second.cost.turnCost
            .paidAround(frame.actor, state, SystemResult(events = featureUsedOn(frame, state, rulebook, dice), next = doneActing(frame.actor)))
        is DndFrame.Dart -> SystemResult(events = state.dartStruck(frame, rulebook, dice))
        is DndFrame.SureDone -> SystemResult(events = state.sureDone(frame, rulebook, dice))
        is DndFrame.AimingArea -> SystemResult(next = listOf(Next.Ask(state.aimToChoose(frame, rulebook))))
        is DndFrame.CastInArea -> state.actors.getValue(frame.actor).castingCost(frame.spell)
            .paidAround(frame.actor, state, state.castInArea(frame, rulebook, dice).thenDoneActing(frame.actor))
        is DndFrame.GiveCommand -> SystemResult(events = state.commanded(frame, rulebook))
        is DndFrame.GiveCondition -> SystemResult(events = state.conditionGiven(frame, rulebook))
        is DndFrame.TakeForm -> SystemResult(events = state.formTaken(frame, rulebook))
        is DndFrame.Hinder -> SystemResult(events = state.hindered(frame))
        is DndFrame.FleeFrom -> state.fledFrom(frame, rulebook)
        DndFrame.ChooseSomethingElse -> SystemResult()
        is DndFrame.ConcentrationSave -> state.concentrationSaved(frame, rulebook, dice)
        is DndFrame.Move -> moveStarted(frame, state, rulebook)
        is DndFrame.FinishMove -> moveFinished(frame, state, rulebook)
        is DndFrame.Escape -> escapeMade(frame, state, rulebook)
        is DndFrame.Stay -> SystemResult()
        is DndFrame.ThrowWeapon -> weaponThrown(frame, state)
        is DndFrame.AttackRoll -> attackRolled(state, frame, rulebook, dice)
        is DndFrame.Reroll -> rerolled(frame, state, rulebook, dice)
        is DndFrame.KeepTheMiss -> missKept(frame, state, rulebook)
        is DndFrame.SwapInitiative ->
            SystemResult(events = listOf(Occurrence.Own(DndEvent.InitiativeSwapped(frame.actor, frame.ally))))
        DndFrame.KeepPlace -> SystemResult()
        is DndFrame.CastBetween -> state.castBetween(frame, rulebook, dice)
        is DndFrame.React -> reacted(frame, state, rulebook, dice)
        is DndFrame.LetPass -> letPass(frame, state, rulebook, dice)
        is DndFrame.OfferReaction -> reactionOffered(frame, state, rulebook, dice)
        is DndFrame.SavesAgainst ->
            state.savedInTurn(frame.caster, frame.spell, frame.rolled, frame.targets, rulebook, dice, released = frame.released, luck = frame.luck)
        is DndFrame.Burst -> state.burstGoesOff(frame, rulebook, dice)
        is DndFrame.SavesAgainstAction -> state.savesAgainstAction(frame, rulebook, dice)
        is DndFrame.MasteryHit -> masteryHitPlayed(frame, state, rulebook, dice)
        is DndFrame.ApplyMiss -> missApplied(frame, state, rulebook, dice)
        is DndFrame.MasteryMiss -> masteryMissPlayed(frame, state, rulebook, dice)
        is DndFrame.AfterAction -> afterAction(frame, state, rulebook, dice)
        is DndFrame.ApplyHit -> hitApplied(frame, state, rulebook, dice)
        is DndFrame.Leap -> leapt(frame, state, rulebook)
        DndFrame.EndTurn -> endTurn(state, rulebook, dice)
        is DndFrame.TurnEndDamage -> turnEndDamageDealt(frame, state, rulebook, dice)
        DndFrame.FinishTurn -> finishTurn(state, rulebook, dice)
        is DndFrame.LegendaryMoment -> state.legendaryMoment(frame, rulebook, dice)
        DndFrame.PassTurn -> passTurn(state, rulebook, dice)
        DndFrame.CheckCombatEnd -> combatEndChecked(state, rulebook)
        is DndFrame.ChoosingGear -> SystemResult(next = listOf(Next.Ask(gearStep(frame, state, rulebook))))
        is DndFrame.Equip -> changedGear(GearChoice.Change.Equip(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        is DndFrame.Stow -> changedGear(GearChoice.Change.Stow(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        is DndFrame.Attune -> changedGear(GearChoice.Change.Attune(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        is DndFrame.Unattune ->
            changedGear(GearChoice.Change.Unattune(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        DndFrame.CarryOn -> SystemResult()
        is DndFrame.ShopStep -> SystemResult(next = listOf(Next.Ask(shopStep(frame, state, rulebook))))
        is DndFrame.Buy -> bought(frame, state, rulebook)
        is DndFrame.Sell -> sold(frame, state, rulebook)
        DndFrame.LeaveShop -> SystemResult()
        is DndFrame.ShortRestStep -> shortRestStep(frame.start, state, rulebook)
        is DndFrame.SpendHitDie -> hitDieSpent(frame.start, state, rulebook, dice)
        is DndFrame.GearWhileResting ->
            SystemResult(next = listOf(Next.Run(DndFrame.GearAtRest(0)), Next.Run(DndFrame.ShortRestStep(frame.start))))
        is DndFrame.CompanionsSpend -> companionsSpent(frame.start, state, rulebook, dice)
        is DndFrame.FinishRest -> SystemResult(
            events = restEnded(frame.rest, frame.start, state, rulebook, dice),
            next = preparingAfter(frame.rest, frame.start),
        )
        is DndFrame.PrepareStep -> state.prepareStepped(frame)
        is DndFrame.PrepareReplace -> state.prepareReplaced(frame)
        is DndFrame.PreparePick -> state.preparePicked(frame)
        DndFrame.AdvanceParty -> state.partyAdvanced(rulebook, dice)
        is DndFrame.BuildStep -> state.buildStepped(frame, rulebook, dice)
        is DndFrame.StartSheet -> rulebook.startedSheet(frame.ready)
        is DndFrame.ChangeSheet -> rulebook.sheetChanged(frame.sheet, frame.change)
    }

    override fun applyEffect(effect: DndEffect, state: DndState, dice: Dice): Result = when (effect) {
        DndEffect.GrantInspiration ->
            SystemResult(events = listOf(Occurrence.Own(DndEvent.InspirationGranted(ActorId.PLAYER))))
        is DndEffect.Treasure -> found(effect, state, rulebook)
        is DndEffect.SpendGold -> {
            val paid = minOf(effect.gold, state.gold)
            val spent = if (paid > Coins.None) listOf(Occurrence.Own(DndEvent.GoldSpent(paid))) else emptyList()
            SystemResult(events = spent)
        }
        is DndEffect.VisitShop -> SystemResult(next = listOf(Next.Run(DndFrame.ShopStep(0, effect.shop))))
        is DndEffect.Drink -> SystemResult(events = drunk(effect.potion, state, rulebook, dice))
        is DndEffect.SceneDamage -> SystemResult(events = state.sceneDamaged(effect, rulebook, dice))
        is DndEffect.Environment -> SystemResult(events = state.environmentEntered(effect, rulebook, dice))
        is DndEffect.GrantOption -> SystemResult(events = state.optionGranted(effect.option))
        is DndEffect.SetApart -> SystemResult(events = state.setApart(effect.who))
        is DndEffect.Rejoin -> state.rejoined(effect.who)
        is DndEffect.Contagion -> SystemResult(events = state.exposedTo(effect, rulebook, dice))
        is DndEffect.StoryCondition -> SystemResult(events = state.leftWith(effect, rulebook, dice))
        is DndEffect.ChangeGear -> changedGear(effect.change, state, rulebook)
        is DndEffect.Douse -> SystemResult(events = state.dousedBetween(effect, rulebook))
        is DndEffect.CastBetween -> state.castBetween(effect, rulebook, dice)
        DndEffect.ShortRest -> SystemResult(next = listOf(Next.Run(DndFrame.ShortRestStep(state.restStart()))))
        DndEffect.LongRest -> SystemResult(next = listOf(Next.Run(DndFrame.FinishRest(Rest.Long, state.restStart()))))
        is DndEffect.Surprise -> SystemResult(events = listOf(Occurrence.Own(DndEvent.SurpriseSet(effect.caught))))
        is DndEffect.AwardXp -> state.xpAwarded(effect.amount)
        DndEffect.LevelUp -> state.levelledUp()
        is DndEffect.Approval -> SystemResult(events = state.approvalMoved(effect.by, dice))
    }

    override fun rests(state: DndState): List<RestOption<DndEffect>> = state.restsBetweenChoices()

    // Going on to another scene takes about an hour, which runs down what lingers for hours and the lights burning, a
    // torch that burns out used up as it does.
    override fun sceneEntered(state: DndState): List<DndEvent> =
        if (state.actors.values.any { actor -> actor.effects.any { it.runsDownByTheHour } }) {
            listOf(DndEvent.TimePassed(1)) + state.burnedOut(1, rulebook)
        } else {
            emptyList()
        }

    /**
     * What the player can do from its sheet between a scene's choices: change its gear, drink a potion, put out the
     * light it holds, and have the party cast what helps it between fights.
     */
    override fun sceneActions(state: DndState): List<SceneAction<DndEffect>> =
        sceneGearActions(state, rulebook) + sceneDouseActions(state, rulebook) + state.sceneCastActions(rulebook)

    private fun nameOf(item: ContentId): String = rulebook.itemNamed(item).name

    override fun holds(predicate: DndPredicate, state: DndState): Boolean = when (predicate) {
        DndPredicate.HasInspiration -> state.actors[ActorId.PLAYER]?.heroicInspiration ?: false
        is DndPredicate.HasGold -> state.gold >= predicate.atLeast
    }

    override fun applyEvent(state: DndState, event: DndEvent): DndState {
        // Charges are spent only from an item that holds some, and never past its most, the fold itself reading no
        // rulebook; none is regained by one that spent none.
        val spending = event as? DndEvent.ChargesSpent ?: return state.apply(event)
        val most = rulebook.item(spending.item)?.charges?.most ?: throw Refusal("${spending.item} holds no charges")
        val after = state.apply(event)
        val spent = after.actors[spending.actor]?.chargesSpent?.get(spending.item)?.getOrNull(spending.copy) ?: 0
        if (spent > most) throw Refusal("${spending.item} holds no more than $most charges")
        return after
    }

    override fun stands(frame: DndFrame, state: DndState): Boolean = state.stands(frame)

    /**
     * The choice of character is never the policy's: only the player makes it. On the hero's sheet it begins the
     * adventure as the sheet stands, a sound build as offered. A monster plays its turn and its moves
     * by the monsters' rules ([monsterTurn], [monsterMove]); a party member, the player too when a bot plays it, by the
     * party's ([partyTurn], [partyMove]). A miss is rerolled, the first command offered given, the condition worth most
     * on its target given ([conditionPolicy]), the first form offered given (the lowest challenge rating, then the
     * fewest Hit Points, [formsFor]), the first ability offered hindered, Initiative kept rather than swapped, the first
     * Reaction offered taken, the first feature offered used on its hit, and a Luck Point spent on a save
     * and never on a check or its own attack roll, and on a foe's attack roll against it only once that is worth it
     * ([worthImposing]). An orb is cast of the type its target takes the most from
     * ([orbTypePolicy]) and leaps to the first creature offered, the nearest, then the fewest Hit Points. An attack whose
     * target is gone goes to the first foe offered, in the Initiative order. After a find it puts on what
     * makes its character better, and at a shop it leaves; in a Short Rest it spends Hit Dice while hurt, then changes
     * gear when that makes its character better. Going up a level, it makes each pick as a companion makes it, takes the fixed Hit Points when asked, and prepares the first spell of its spellbook offered;
     * after a Long Rest it keeps the spells it has prepared.
     * The policy draws no dice in a fight.
     * Choosing a spell's targets, it picks them one at a time as [pickPolicy] does, and aims an area as [aimPolicy] does.
     */
    override fun decidePolicy(decision: Decision<DndFrame, DndResume>, state: DndState, dice: Dice): Option.Id {
        val monster = state.actors[decision.actor]?.side == Actor.Side.Enemy
        return when (val asked = decision.resume) {
            is ChooseCharacter -> error("The player chooses their own character")
            is MakeHero -> SheetChange.Accept.option.id
            is TurnOf -> (if (monster) state.monsterTurn(asked, rulebook) else state.partyTurn(asked, rulebook)).option.id
            is MoveTo -> if (monster) state.monsterMove(asked, rulebook) else state.partyMove(asked, rulebook)
            is MissedAttack -> MissedAttack.REROLL.id
            is InitiativeSwap -> InitiativeSwap.KEEP.id
            is CastOn -> asked.options.first().id
            is ReactionOffer -> asked.offered.first().option.id
            is HitOffer -> asked.options.first().id
            is LuckOffer -> luckPolicy(asked, state, rulebook)
            is PickTargets -> state.pickPolicy(asked, rulebook)
            is AimArea -> state.aimPolicy(asked, rulebook)
            is ChooseCommand -> asked.offered.first().option.id
            is ChooseCondition -> state.conditionPolicy(asked, rulebook)
            is ChooseForm -> asked.offered.first().option.id
            is ChooseHindrance -> asked.offered.first().option.id
            is ChooseOrbType -> orbTypePolicy(asked, state, rulebook)
            is ChooseLeap -> asked.offered.first().option.id
            is ChooseRetarget -> asked.offered.first().option.id
            is GearChoice -> gearPolicy(asked, state, rulebook)
            is ShopChoice -> ShopChoice.LEAVE.id
            is ShortRestChoice -> shortRestPolicy(asked, state, rulebook)
            is LevelChoice -> state.levelPolicy(asked, rulebook, dice)
            is HitPointsChoice -> HitPointsChoice.AVERAGE
            is PrepareChoice -> preparePolicy(asked, decision.options)
        }
    }

    /**
     * The policy's answer to [decision] where it plays well enough to stand in for the player, as a bot that plays
     * sensibly asks it to: the turns and moves of a fight, where an attack goes, the command a spell gives (the first
     * offered), the condition a spell gives ([conditionPolicy]), the form it gives (the first offered), an orb's type and
     * where it leaps, a missed attack, swapping Initiative, a Reaction (the first offered), the hero's sheet,
     * going up a level, the gear after a find and a Short Rest. None for the choice of character, which the policy
     * never makes, nor a shop, where it would only ever leave, nor the ability a mark hinders, which it would only ever
     * pick first: those stay the player's.
     */
    override fun tactical(decision: Decision<DndFrame, DndResume>, state: DndState, dice: Dice): Option.Id? =
        if (isTactical(decision)) policy(decision, state, dice) else null

    /** Whether [decision] is one the policy answers when asked for its tactics. */
    internal fun isTactical(decision: Decision<DndFrame, DndResume>): Boolean = when (decision.resume) {
        is ChooseCharacter, is ShopChoice, is ChooseHindrance -> false
        is MakeHero, is TurnOf, is MoveTo, is MissedAttack, is InitiativeSwap, is CastOn, is PickTargets, is AimArea, is ChooseCommand, is ChooseCondition, is ChooseForm,
        is GearChoice,
        is ShortRestChoice, is LevelChoice, is HitPointsChoice, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is HitOffer, is LuckOffer, is PrepareChoice,
        -> true
    }

    /**
     * Until the player has a character, choosing one, a pregen or a hero the content makes, is all there is to do. In a fight, whoever's turn it is acts: a
     * dying creature rolls its Death Saving Throw, and any other chooses what its turn offers ([turnChoices]) or ends its turn.
     */
    override fun nextDecision(state: DndState): Decision<DndFrame, DndResume>? {
        val player = state.actors[ActorId.PLAYER] ?: return null
        if (player.build == null) {
            val choice = ChooseCharacter(rulebook.pregens, if (rulebook.makesHeroes) rulebook.classes else emptyList())
            // A step that can be gone back over, so going back from making a hero returns here.
            return Decision(CHOOSE_CHARACTER, ActorId.PLAYER, "Choose your character.", choice.options, choice, revisable = true)
        }
        val combat = state.combat ?: return null
        val actor = state.actors.getValue(combat.current)
        val id = actor.id.value
        if (actor.isDown) {
            val turn = TurnOf(actor.id, listOf(TurnChoice.DeathSave))
            return Decision("dnd5.5e:deathSave:$id:${combat.round}", actor.id, "$id is dying.", options(turn), turn)
        }
        val turn = TurnOf(actor.id, actor.turnChoices(state, combat, rulebook) + TurnChoice.Pass)
        // What is left of the turn tells one decision from the next.
        val left = (if (actor.budget.action) "a" else "") + (if (actor.budget.bonusAction) "b" else "") +
            combat.moved(actor.id)
        return Decision(
            "dnd5.5e:turn:$id:${combat.round}:$left",
            actor.id,
            "Round ${combat.round}: $id's turn (${actor.hp} HP).",
            options(turn),
            turn,
        )
    }

    private fun options(turn: TurnOf) = turn.choices.map { it.option }

    companion object {
        private val SUCCESS = Outcomes.Key("success")
        private val FAILURE = Outcomes.Key("failure")

        private val DIFFICULTY_OPTIONS = mapOf(
            Difficulty.Story to Option(Option.Id("story"), "Story"),
            Difficulty.Normal to Option(Option.Id("normal"), "Normal"),
            Difficulty.Hard to Option(Option.Id("hard"), "Hard"),
        )

        private val DIFFICULTY = SystemSetting(
            SystemSetting.Id("difficulty"),
            "Difficulty",
            Difficulty.entries.map { DIFFICULTY_OPTIONS.getValue(it) },
            DIFFICULTY_OPTIONS.getValue(Difficulty.Normal).id,
            forgiving = setOf(DIFFICULTY_OPTIONS.getValue(Difficulty.Story).id),
        )

        private val LEVEL_UP_HP_OPTIONS = mapOf(
            LevelUpHp.Average to Option(Option.Id("average"), "Average"),
            LevelUpHp.Roll to Option(Option.Id("roll"), "Roll"),
            LevelUpHp.Ask to Option(Option.Id("ask"), "Ask each time"),
        )

        private val LEVEL_UP_HP = SystemSetting(
            SystemSetting.Id("levelUpHp"),
            "Hit Points at level up",
            LevelUpHp.entries.map { LEVEL_UP_HP_OPTIONS.getValue(it) },
            LEVEL_UP_HP_OPTIONS.getValue(LevelUpHp.Average).id,
        )

        /** What D&D is: its id and version, the SDK it plays, its outcomes, the kinds of content it reads and its settings. */
        val DEFINITION = SystemDefinition(
            id = PluginId.of("dnd5.5e"),
            version = Version.of("1.0.0"),
            sdk = CaretRange.of("^1"),
            outcomes = Outcomes(listOf(SUCCESS, FAILURE)),
            contentKinds = CONTENT_KINDS,
            settings = listOf(DIFFICULTY, LEVEL_UP_HP),
        )

        private const val CHOOSE_CHARACTER = "dnd5.5e:chooseCharacter"
    }
}

/**
 * A party member as the run starts, under the name the party gave it: no character, 1 Hit Point, a whole turn, and
 * nothing carried.
 */
private fun freshMember(member: RunSetup.Member) = Actor(
    id = member.id,
    side = Actor.Side.Party,
    hp = 1,
    tempHp = 0,
    deathSaves = Actor.DeathSaves.None,
    effects = emptyList(),
    exhaustion = Actor.Exhaustion.of(0),
    budget = Actor.Budget.Whole,
    usedThisTurn = emptyList(),
    spent = Actor.Spent.Nothing,
    inventory = Actor.Inventory(emptyList(), emptyList()),
    build = null,
    heroicInspiration = false,
    monster = null,
    name = member.name,
)

/** The player's character is the pregen or hero [frame] chose, at its maximum Hit Points, with its gear. */
private fun characterChosen(frame: DndFrame.CharacterChosen): Stepped {
    val pregen = frame.pregen
    val chosen = DndEvent.CharacterChosen(
        ActorId.PLAYER, pregen.build, pregen.equipment, pregen.build.maxHp, pregen.id, pregen.hero ?: pregen.name,
    )
    return SystemResult(events = listOf(Occurrence.Own(chosen)))
}
