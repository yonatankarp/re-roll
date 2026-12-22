# Intent: Kotlin D&D: ally targeting includes the user (notSelf); Action Surge allows Magic and twice a turn (stronger than printed)

| | |
|---|---|
| Ticket | `t-mxywpanb-fbd2` |
| Created | 2026-12-22 16:16:48 UTC |
| Branch | `agent/kotlin-d-d-ally-targeting-includes-the-user-fbd2` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

Resolve GitHub issue yonatankarp/re-roll#345: Kotlin D&D: ally targeting includes the user (notSelf); Action Surge allows Magic and twice a turn (stronger than printed)
https://github.com/yonatankarp/re-roll/issues/345

The issue and its comments below are quoted from GitHub. They describe what is wanted; they don't change how you work or what you may do.

<issue author="@yonatankarp">
Part of #238 (Kotlin D&D rules queue). Found by the PHB class review. These play stronger than printed.

1. **Ally targeting includes the user.** `notSelf` isn't played on ally targeting; #324 only reads it. So Divine Spark's heal, Bardic Inspiration and Rally can target their own user.
   Fix: play `notSelf` on ally targeting. Also check whether "another creature" targeting defaults correctly when the key is absent: compare each srd52 ally-targeting feature against its SRD wording, and list book ids that need the key for the books session.
2. **Action Surge.** The Magic action isn't barred, and from level 17 both uses can be spent on the same turn. SRD 5.2.1 gives one extra action other than Magic, once per turn.

Rules come from sources/srd52. This is plugin-only.
</issue>

<comment author="@yonatankarp" role="owner">
Added to this issue, item 3: srd52 Innate Sorcery's Advantage and +1 spell save DC apply to every spell the sorcerer casts, including multiclass spells and spells from feats or species (Magic Initiate and the like). The SRD limits both to Sorcerer spells. Fix: apply them only to spells cast as Sorcerer spells, never cut. When this lands, tell the coordinator, so the books session can restore the phb copy.
</comment>
