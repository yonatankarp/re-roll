# Intent: Kotlin D&D: play notSelf on ally targeting (Bardic Inspiration, Divine Spark can't target their user)

| | |
|---|---|
| Ticket | `t-mxywpanb-fbd2` |
| Created | 2026-12-22 16:16:48 UTC |
| Branch | `agent/kotlin-d-d-ally-targeting-includes-the-user-fbd2` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

Part of #345 / queue #238.

Today `notSelf: true` is only read and reported as unplayed, so ally targeting can pick its own user (Divine Spark's heal, Bardic Inspiration, and the books' Battle Master Rally).

Covers:
- `notSelf: true` on any ally creature targeting (features, reactions, variants, spells, companion actions; monster actions when they play) excludes the user. It is not offered, a pick of it is refused, and the bot never picks it. If absent or false, the user stays valid (Lay on Hands, Preserve Life).
- Values other than true/false are refused when read. On these targetings the key is no longer reported as unplayed.
- If nobody else is eligible, the activation or spell isn't offered. With several targets only the user is excluded. With `alsoSelf` (Step of the Wind carrying an ally), the carried creature can't be the user.
- Audit every srd52 ally creature targeting (features, companion actions, spells) against its SRD 5.2.1 wording, and add `notSelf: true` where it says "another creature". At least Bardic Inspiration and Divine Spark's heal get it; Lay on Hands and Preserve Life don't.
- List the private book ids that need the key (for example, Battle Master's Rally), as ids only, for the books session.

Acceptance: the bard is not offered as a target of its own Bardic Inspiration; Bardic Inspiration isn't offered with no other creature in range; the bot's Divine Spark heals an ally, never itself; Lay on Hands and Preserve Life can still include the user; a test spell and a 3-target feature with notSelf exclude only the user; `notSelf: maybe` is refused; shipped content check passes; the book id list is in the change's write-up.

This ticket was narrowed to this part. The other parts are separate work now:
- Kotlin D&D: Action Surge's extra action can't be a Magic action, and only once a turn: https://github.com/yonatankarp/re-roll/issues/353
- Kotlin D&D: Innate Sorcery's Advantage and +1 DC apply only to Sorcerer spells; Sorcery Incarnate gives the full Innate Sorcery: https://github.com/yonatankarp/re-roll/issues/354

The original request, for context only:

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
