package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

/**
 * A character's build written into a save and read back: its scores, its species and background by id, the
 * background's increase, and each level's class by id with the answers given there. Each is found again in the
 * [rulebook], and what an answer picked among what its classes, species and backgrounds offer.
 */
internal class BuildRecords(private val rulebook: Rulebook) {
    val picked = Picked(rulebook)

    fun write(build: CharacterBuild): Stored.Record = fieldsOf(
        "base" to build.base.stored,
        "species" to build.species.id.toString().stored,
        "background" to build.background.id.toString().stored,
        "backgroundIncrease" to written(build.backgroundIncrease),
        "levels" to objects(build.levels, ::write),
    )

    fun read(fields: Fields): CharacterBuild {
        val result = CharacterBuild.of(
            abilityScores(fields.map("base", ::ability, Item.whole)),
            fields.value("species") { text -> ContentId.parse(text)?.let(rulebook::species) },
            fields.value("background") { text -> ContentId.parse(text)?.let(rulebook::background) },
            fields.map("backgroundIncrease", ::ability, Item.whole),
            fields.list("levels", Item.record(::levelEntry)),
        )
        return when (result) {
            is CharacterBuild.Result.Built -> result.build
            is CharacterBuild.Result.Refused -> throw IllegalArgumentException("A build the rules refuse: ${result.findings}")
        }
    }

    /** One level taken: its class, the answers given there and, only when its Hit Points were rolled, the face rolled. */
    fun write(entry: CharacterBuild.LevelEntry): Stored.Record = fieldsOf(
        "class" to entry.characterClass.id.toString().stored,
        "answers" to objects(entry.answers, ::write),
        "hitDie" to entry.hitDie?.stored,
    )

    fun levelEntry(fields: Fields): CharacterBuild.LevelEntry = CharacterBuild.LevelEntry(
        fields.value("class", ::characterClass),
        fields.list("answers", Item.record(::answer)),
        fields.wholeOrNull("hitDie"),
    )

    /** The class [text] names in the rulebook: none for one it does not hold. */
    fun characterClass(text: String): CharacterClass? =
        ContentId.parse(text)?.let { rulebook.characterClass(CharacterClass.Id(it)) }

    fun write(answer: CharacterBuild.Answer): Stored.Record = when (answer) {
        is CharacterBuild.Answer.Skills -> tagged("skills", "skills" to names(answer.values))
        is CharacterBuild.Answer.Expertise -> tagged("expertise", "skills" to names(answer.values))
        is CharacterBuild.Answer.Spells -> tagged("spells", "spells" to texts(answer.spells.map { it.id }))
        is CharacterBuild.Answer.Subclass -> tagged("subclass", "subclass" to answer.subclass.id.toString().stored)
        is CharacterBuild.Answer.Feats -> tagged("feats", "feats" to texts(answer.feats.map { it.id }))
        is CharacterBuild.Answer.Variant -> tagged("variant", *variant(answer.variant))
        is CharacterBuild.Answer.Lineage -> tagged("lineage", "lineage" to answer.lineage.id.toString().stored)
        is CharacterBuild.Answer.Invocation -> tagged("invocation", "feature" to answer.invocation.feature.id.toString().stored)
        is CharacterBuild.Answer.SpellAbility -> tagged("spellAbility", "ability" to answer.ability.name.stored)
        is CharacterBuild.Answer.WeaponMastery -> tagged("weaponMastery", "weapons" to texts(answer.weapons))
        is CharacterBuild.Answer.Abilities ->
            tagged("abilities", "increases" to written(answer.increases), "cap" to answer.cap.name.stored)
    }

    /** One thing a level's choice offers. */
    fun write(pick: Pick): Stored.Record = when (pick) {
        is Pick.Subclass -> tagged("subclass", "subclass" to pick.subclass.id.toString().stored)
        is Pick.LearnedSpell -> tagged("learnedSpell", "spell" to pick.spell.id.toString().stored)
        is Pick.Proficiency -> tagged("proficiency", "skill" to pick.skill.name.stored)
        is Pick.Expertise -> tagged("expertise", "skill" to pick.skill.name.stored)
        is Pick.Mastery -> tagged("mastery", "weapon" to pick.weapon.toString().stored)
        is Pick.FightingStyle -> tagged("fightingStyle", "feat" to pick.feat.id.toString().stored)
        is Pick.GeneralFeat -> tagged("generalFeat", "feat" to pick.feat.id.toString().stored)
        is Pick.Increase -> tagged("increase", "ability" to pick.ability.name.stored)
        is Pick.Variant -> tagged("variant", *variant(pick.variant))
        is Pick.Invocation -> tagged("invocation", "feature" to pick.invocation.feature.id.toString().stored)
    }

    fun pick(fields: Fields): Pick = fields.oneOf(picks)

    /** One thing an origin choice offers. */
    fun write(pick: OriginPick): Stored.Record = when (pick) {
        is OriginPick.Proficiency -> tagged("proficiency", "skill" to pick.skill.name.stored)
        is OriginPick.Lineage -> tagged("lineage", "lineage" to pick.lineage.id.toString().stored)
        is OriginPick.OriginFeat -> tagged("originFeat", "feat" to pick.feat.id.toString().stored)
        is OriginPick.SpellAbility -> tagged("spellAbility", "ability" to pick.ability.name.stored)
    }

    fun originPick(fields: Fields): OriginPick = fields.oneOf(originPicks)

    private val picks: Map<String, (Fields) -> Pick> = mapOf(
        "subclass" to { fields -> Pick.Subclass(fields.value("subclass", picked::subclass)) },
        "learnedSpell" to { fields -> Pick.LearnedSpell(fields.value("spell", picked::spell)) },
        "proficiency" to { fields -> Pick.Proficiency(fields.value("skill", ::skill)) },
        "expertise" to { fields -> Pick.Expertise(fields.value("skill", ::skill)) },
        "mastery" to { fields -> Pick.Mastery(fields.value("weapon", ContentId::parse)) },
        "fightingStyle" to { fields -> Pick.FightingStyle(fields.value("feat", picked::feat)) },
        "generalFeat" to { fields -> Pick.GeneralFeat(fields.value("feat", picked::feat)) },
        "increase" to { fields -> Pick.Increase(fields.value("ability", ::ability)) },
        "variant" to { fields -> Pick.Variant(fields.variant()) },
        "invocation" to { fields -> Pick.Invocation(fields.value("feature", picked::invocation)) },
    )

    private val originPicks: Map<String, (Fields) -> OriginPick> = mapOf(
        "proficiency" to { fields -> OriginPick.Proficiency(fields.value("skill", ::skill)) },
        "lineage" to { fields -> OriginPick.Lineage(fields.value("lineage", picked::lineage)) },
        "originFeat" to { fields -> OriginPick.OriginFeat(fields.value("feat", picked::feat)) },
        "spellAbility" to { fields -> OriginPick.SpellAbility(fields.value("ability", ::ability)) },
    )

    // A variant is written with the feature it is one of, since two features may have variants of one name.
    private fun variant(variant: Feature.Variant) =
        arrayOf("feature" to picked.featureOf(variant)?.id?.toString()?.stored, "variant" to variant.id.stored)

    private fun Fields.variant(): Feature.Variant {
        val feature = value("feature") { it }
        return value("variant") { picked.variant(feature, it) }
    }

    fun answer(fields: Fields): CharacterBuild.Answer = fields.oneOf(answers)

    private val answers: Map<String, (Fields) -> CharacterBuild.Answer> = mapOf(
        "skills" to { fields -> CharacterBuild.Answer.Skills(fields.list("skills", Item.value(::skill)).toSet()) },
        "expertise" to { fields -> CharacterBuild.Answer.Expertise(fields.list("skills", Item.value(::skill)).toSet()) },
        "spells" to { fields -> CharacterBuild.Answer.Spells(fields.list("spells", Item.value(picked::spell))) },
        "subclass" to { fields -> CharacterBuild.Answer.Subclass(fields.value("subclass", picked::subclass)) },
        "feats" to { fields -> CharacterBuild.Answer.Feats(fields.list("feats", Item.value(picked::feat))) },
        "variant" to { fields -> CharacterBuild.Answer.Variant(fields.variant()) },
        "lineage" to { fields -> CharacterBuild.Answer.Lineage(fields.value("lineage", picked::lineage)) },
        "invocation" to { fields -> CharacterBuild.Answer.Invocation(fields.value("feature", picked::invocation)) },
        "spellAbility" to { fields -> CharacterBuild.Answer.SpellAbility(fields.value("ability", ::ability)) },
        "weaponMastery" to { fields ->
            CharacterBuild.Answer.WeaponMastery(fields.list("weapons", Item.value(ContentId::parse)).toSet())
        },
        "abilities" to { fields ->
            CharacterBuild.Answer.Abilities(
                fields.map("increases", ::ability, Item.whole),
                fields.value("cap") { name -> named(CharacterBuild.Answer.Abilities.Cap.entries, name) },
            )
        },
    )
}

/** Ability scores, or what is added to them, written under each ability's name. */
internal fun written(scores: Map<Ability, Int>): Stored.Record =
    Stored.Record(scores.entries.associate { (ability, score) -> ability.name to Stored.Whole(score) })

/** The six scores of [scores], refused when one is missing. */
internal fun abilityScores(scores: Map<Ability, Int>): AbilityScores {
    fun score(ability: Ability) = Ability.Score.of(requireNotNull(scores[ability]) { "No score for $ability" })
    return AbilityScores(
        score(Ability.Strength), score(Ability.Dexterity), score(Ability.Constitution),
        score(Ability.Intelligence), score(Ability.Wisdom), score(Ability.Charisma),
    )
}

internal val AbilityScores.stored: Stored.Record get() = written(Ability.entries.associateWith { this[it].value })
