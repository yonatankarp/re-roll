# Writing an adventure

An adventure is a folder of YAML and art, with no code. Drop it into `plugins/adventures/` in a checkout, or into the desktop app's content folder (see the README), and it shows in the library with no rebuild. [`plugins/adventures/goblin-ambush`](../plugins/adventures/goblin-ambush) is a small complete one to copy.

## The files

```text
my-adventure/
  plugin.yaml       # what it is and what it needs
  adventure.yaml    # title, starting scene, blurb
  scenes.yaml       # the story
  encounters.yaml   # fights, used by startEncounter
  npcs.yaml         # optional
  secrets.yaml      # optional: truths with several clues
  monsters/         # optional: monsters of its own
  assets/           # optional: scene art and sound
```

`plugin.yaml`:

```yaml
id: my-adventure            # lowercase letters, digits, "." and "-"
kind: adventure
version: 1.0.0
sdk: ^1
system: dnd5.5e@^1
requires:
  - { plugin: srd52, version: ^1 }
distribution: shipped       # or private, for content you may not share
```

`adventure.yaml` names the `title`, the `startScene` and a one-line `blurb`, and may declare party `resources` such as gold.

## Scenes

A scene has an `id`, `text` and `choices`, and a scene with no choices is an ending. A choice runs its `effects` in order, or makes a `check` and runs the `results` for each outcome:

```yaml
- id: gate
  title: The Gate
  text: The gate is shut and the guard is asleep.
  choices:
    - label: "[Stealth] Slip past"
      check: { skill: stealth, dc: 13 }
      results:
        success: [{ kind: goto, scene: courtyard }]
        failure:
          - { kind: startEncounter, encounter: guard }
          - { kind: goto, scene: courtyard }
    - label: Knock
      when: { kind: flag, flag: has-pass }
      effects: [{ kind: goto, scene: courtyard }]
```

`textVariants` lists other texts, each with a `when`; the first whose condition holds is read in place of `text`.

Every scene and every one of its `textVariants` must write its `text`, but may leave it empty, as `text: ''`. The scene then shows its title and its choices alone, and nothing is read aloud or kept in the journal. An empty variant whose `when` holds means empty too: it does not fall back to the scene's own text. A text of spaces alone is refused, as a slip.

The story effects are `goto`, `setFlag`, `advanceClock`, `adjustAttitude`, `adjustResource`, `startEncounter` and `reveal`. The D&D system adds its own, such as `dnd5.5e:treasure`, `dnd5.5e:levelUp`, `dnd5.5e:shortRest` and `dnd5.5e:longRest`. A `when` condition hides a choice until it holds.

### The book sections a DM needs

A scene, an encounter or an NPC may link the sections of a book in the library that a DM runs it from, with `library`:

```yaml
- id: gate
  text: The gate is shut and the guard is asleep.
  library:
    - my-book/0012-the-keep#gate          # the heading and all under it, for the DM; its read-aloud boxes are offered to the player
    - my-book/0012-the-keep#hall#box=2    # only its second read-aloud box (#box=2-4 for a range)
    - my-book/0012-the-keep#hall#notes    # only the DM's notes: the same part without its read-aloud boxes
```

Without a heading, `my-book/0012-the-keep#box=1` and `my-book/0012-the-keep#notes` read the whole file's boxes or notes. The player is only ever shown the boxes the library marks to be read aloud, so a `#notes` link shows the player nothing. `checkPack` reports a link that leads to no section, a box the section does not have, and the notes of a section that has none.

### Who is there

A scene may list the NPCs who are there with `present`, by their ids in `npcs.yaml`:

```yaml
- id: gate
  text: The gate is shut and the guard is asleep.
  present: [gate-guard]
```

It gives the DM the notes of the sections those NPCs link, for an NPC no choice of the scene names. Notes the DM already gets from another link of the scene, to the section whole or to one that holds it, are not given twice. No rule reads it, and the player is shown nothing by it, not even those sections' read-aloud boxes: link a box from the scene (`#box=1`) where it should be read. `checkPack` reports an id the adventure has no NPC for.

## Encounters and monsters

An encounter lists monsters by id and count, and may branch on how it ends with `onVictory`, `onDefeat` and `onFlee`. Monsters come from the `srd52` rules plugin (`srd52:monster/goblin-warrior`), or from the adventure's own `monsters/` folder, with ids under its own name (`my-adventure:monster/chief`). An encounter written `apart: true` is fought by those the story set apart from the party (`dnd5.5e:setApart`) alone: the rest of the party is not in it, and there neither acts nor is attacked. Such an encounter must say what happens if they lose (`onDefeat`), since the player's character may be alive elsewhere when they do; one without it refuses the adventure as it opens. Loot won there by the player's character reaches it at once; loot won without it, there or in a fight of the rest while it is apart, waits until the rejoin (`dnd5.5e:rejoin`) that leaves no living member set apart. A defeat there plays `onDefeat`, but the player's character dying ends the run, as any death of it does. Reached with no living member set apart, the fight is lost before any foe acts, and `onDefeat` plays, so set someone apart before it. An encounter with no mark is fought by those not set apart.

## Check it and play it

From the repository root:

```sh
./gradlew :reroll-app:headless:checkPack                                    # checks every plugin, and reports each problem
./gradlew -q --console=plain :reroll-app:headless:play --args="my-adventure"  # plays it in the terminal
./gradlew :reroll-app:headless:dndBot --args="50 my-adventure --smart"      # plays it 50 times to find dead ends
```

The full schema is in [technical-design.md](technical-design.md), written for the TypeScript game that first read these files: section 4 for plugins and ids, section 7 for scenes, conditions, effects and encounter outcomes, and section 8 for the D&D content schemas. The Kotlin game reads the same files.
