# Spec: Kotlin D&D: play notSelf on ally targeting (Bardic Inspiration, Divine Spark can't target their user)

| | |
|---|---|
| Ticket | `t-mxywpanb-fbd2` |
| State | approved |
| Versions | 1 |

## Spec

## Problem
In the Kotlin D&D game, a feature or spell meant for "another creature" can be aimed at its own user. Bardic Inspiration and Divine Spark's heal (and, in the books, Battle Master's Rally) can target their own user, which is stronger than printed. The data can already say `notSelf: true`, but the game only reads it, reports it as unplayed and leaves such actions out. Players and the bot get options the rules don't give, and printed "another creature" entries can't be written faithfully.

## Requirements
R1. On a targeting of creatures (single or several), `notSelf: true` means the user itself is never a valid target. The player is not offered the user, a pick of the user is refused (as any other invalid pick is), and the bot never picks the user.
R2. When `notSelf` is absent or `false`, the user stays a valid target wherever it is today. This fits wording such as "a creature you touch" or "which can include you" (Lay on Hands, Preserve Life).
R3. `notSelf` plays wherever an ally targeting of creatures plays: feature activations (including reactions and variant activations), spells, and companion actions. On monster stat-block actions it is honoured whenever that action plays. The unicorn's Blessing and the pirate admiral's Rally don't play yet, and this ticket doesn't change that.
R4. On those targetings `notSelf` is no longer reported as an unplayed key, and an action is no longer left out because it carries the key.
R5. Any value of `notSelf` other than `true` or `false` is refused when the content is read, with a finding that names the key, as for the other true/false targeting keys.
R6. If no valid target is left once the user is excluded (for example, no other creature in range), the activation or spell is not offered for that target choice, just as when nobody is in range. The bot doesn't count it as worth using.
R7. With several targets (`creatures: N`), only the user is excluded. Every other eligible creature can still be picked, up to the count. When the user comes along through `alsoSelf` (Step of the Wind carrying an ally), the user still moves, but the creature carried can't be the user.
R8. The srd52 plugin data is audited. Every srd52 feature, companion action and spell with an ally targeting of creatures is compared with its SRD 5.2.1 wording. Those whose wording limits the target to another creature ("another creature", "a creature other than you" or similar) get `notSelf: true`; those whose wording allows the user don't. At least Bardic Inspiration and Divine Spark's heal get the key; Lay on Hands and Preserve Life don't.
R9. The change gives the books session a list of private book entry ids whose ally targeting is printed as "another creature" and so needs `notSelf: true` (for example, the Battle Master's Rally). The list has ids only, no book text, and book data is not edited in this repository.
R10. Shipped content not affected by the audit plays exactly as before.

## Acceptance criteria
AC1. Given a bard with Bardic Inspiration uses and an ally within 60 feet, when the player opens Bardic Inspiration's targets, then the ally is offered and the bard is not. Picking the bard is refused.
AC2. Given a bard with Bardic Inspiration and no other creature within 60 feet, then Bardic Inspiration is not offered as a choice.
AC3. Given a bot-run cleric below half its Hit Points with Channel Divinity left and a wounded ally within 30 feet, when the bot uses Divine Spark to heal, then it heals the ally and never itself, over repeated seeded runs.
AC4. Given a paladin with Lay on Hands (no `notSelf`), then the paladin is offered as a target of its own Lay on Hands, as today.
AC5. Given a Bloodied cleric with Preserve Life and Bloodied allies within 30 feet, then the cleric can be among the creatures healed, as today.
AC6. Given a test spell aimed at one ally creature with `notSelf: true`, when its caster picks targets, then the caster is not offered and every other ally in range is.
AC7. Given a test feature with `creatures: 3, side: ally, notSelf: true` and three allies in range, then all three allies can be picked and the user cannot.
AC8. Given Step of the Wind's carrying-an-ally activation, then the creature carried cannot be the monk itself.
AC9. Given a feature or spell file whose targeting has `notSelf: maybe`, when the content is read, then it is refused with a finding naming `notSelf`. Given `notSelf: true` on a feature's ally creature targeting, then no unplayed-key finding names it and the activation is offered in play.
AC10. In the shipped srd52 data, Bardic Inspiration and Divine Spark's heal carry `notSelf: true`. Lay on Hands and Preserve Life do not. Every other ally creature targeting carries the key exactly when its SRD 5.2.1 wording says the target is another creature. The shipped plugins' content check passes.
AC11. The change's write-up lists the private book entry ids that need `notSelf: true` (Battle Master's Rally if present), as ids only, with no book text.
AC12. Existing play tests and bot parity checks for content without `notSelf` pass unchanged, apart from entries the audit changed.

## Non-goals
- Making the unicorn's Blessing or the pirate admiral's Rally play (their healing and Advantage actions stay unplayed).
- Editing private book data. The books session adds the key from the list in R9.
- Action Surge's Magic-action bar and once-a-turn limit, and Innate Sorcery's Sorcerer-spells limit (split into their own tickets).
- Migrating old saves (pre-release; old saves may be dropped).

## Open questions
None
