# Import evaluation

## Summary

| Measure | Value |
|---|---|
| Hand-encoded spells matched exactly | 3 of 8 |
| Spells found in the source | 12 |
| Unreadable overall | 1 |
| Duplicates | 1 |
| Spells run | 12 |
| With mechanics | 0 |
| Text only | 0 |
| Unreadable in this run | 1 |
| Invalid | 0 |
| Seconds per entry | 2 |
| Projected hours for all spells | 0.0 |

## Compared with the hand-encoded spells

### Bless: matches

- Automation: partial

### Cure Wounds: matches

- Automation: partial

### Fire Bolt: matches

- Automation: partial

### Fireball: differs in cost, targeting, count, onSuccessDamage

- Automation: partial
- Expected: `{"cost":["action","slot"],"targeting":"area","count":null,"side":"enemy","resolution":"save","damage":["8d6 fire"],"ability":"dex","onSuccessDamage":"half","effects":[]}`
- Got: `{"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["8d6 fire"],"ability":"dex","effects":[]}`

### Healing Word: differs in cost, targeting, count, side, resolution, damage, ability, onSuccessDamage, effects, encoded

- Automation: text
- Expected: `{"cost":["bonusAction","slot"],"targeting":"creatures","count":1,"side":"ally","resolution":"automatic","damage":[],"ability":null,"onSuccessDamage":null,"effects":["heal"]}`
- Got: `{"encoded":false}`
- Notes: mechanics rejected after 3 attempts: : The dice 3d4 don't appear in the spell's text.

### Magic Missile: differs in damage

- Automation: partial
- Expected: `{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"enemy","resolution":"automatic","damage":[" force"],"ability":null,"onSuccessDamage":null,"effects":[]}`
- Got: `{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"enemy","resolution":"automatic","damage":["1d4 force"],"ability":null,"onSuccessDamage":null,"effects":[]}`

### Sacred Flame: differs in onSuccessDamage

- Automation: partial
- Expected: `{"cost":["action"],"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["1d8 radiant"],"ability":"dex","onSuccessDamage":"none","effects":[]}`
- Got: `{"cost":["action"],"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["1d8 radiant"],"ability":"dex","onSuccessDamage":"half","effects":[]}`

### Shield: differs in cost, targeting, count, side, resolution, damage, ability, onSuccessDamage, effects, encoded

- Automation: none
- Expected: `{"cost":["action","slot"],"targeting":"self","count":null,"side":null,"resolution":"automatic","damage":[],"ability":null,"onSuccessDamage":null,"effects":["tempHp"]}`
- Got: `{"encoded":false}`

## Sampled spells

### Bless: partial

> Up to three creatures you choose regain 1d4 Hit Points.

`{"cost":["action","slot"],"targeting":"creatures","count":3,"side":"ally","resolution":"automatic","damage":[],"ability":null,"onSuccessDamage":null,"effects":["heal"]}`

Game: Affects 3 ally creature(s) within 30 feet. No roll. Each target regains 1d4 hit points.

### Ember Dart: partial

> A dart of embers flies at a creature, which makes a Dexterity saving throw, taking 2d6 Fire damage on a failed save or half as much on a success.

`{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["2d6 fire"],"ability":"dex","onSuccessDamage":"half","effects":[]}`

Game: Affects 1 enemy creature(s) within 60 feet. Each target makes one Dexterity saving throw. On a failure: 2d6 fire damage. On a success: half damage.

### Cure Wounds: partial

> A creature you touch regains 2d8 Hit Points plus your spellcasting ability modifier.

`{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"ally","resolution":"automatic","damage":[],"ability":null,"onSuccessDamage":null,"effects":["heal"]}`

Game: Affects 1 ally creature(s) by touch. No roll. Each target regains 2d8 + the caster's spellcasting modifier hit points.

### Fire Bolt: partial

> Make a ranged spell attack against a creature. On a hit, it takes 1d10 Fire damage.

`{"cost":["action"],"targeting":"creatures","count":1,"side":"enemy","resolution":"attack","damage":["1d10 fire"],"ability":null,"onSuccessDamage":null,"effects":[]}`

Game: Affects 1 enemy creature(s) within 120 feet. One spell attack roll per target. On a hit: 1d10 fire damage. On a miss: nothing.

### Glow Mote: text

> A mote of light hovers above a creature you choose.

### Fireball: partial

> Each creature in a 20-foot-radius Sphere makes a Dexterity saving throw, taking 8d6 Fire damage on a failed save or half as much on a success.

`{"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["8d6 fire"],"ability":"dex","effects":[]}`

Game: Affects 1 enemy creature(s) within 150 feet. Each target makes one Dexterity saving throw. On a failure: 8d6 fire damage. On a success: nothing.

### broken-spell: not drafted

### Healing Word: text

> A creature you can see regains 2d4 Hit Points.

Notes: mechanics rejected after 3 attempts: : The dice 3d4 don't appear in the spell's text.

### Warding Word: text

> The creature makes a Constitution saving throw, taking 3d8 Psychic damage on a failed save.

Notes: mechanics dropped: casting time isn't supported yet

### Magic Missile: partial

> A dart strikes a creature, dealing 1d4 Force damage plus your spellcasting ability modifier.

`{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"enemy","resolution":"automatic","damage":["1d4 force"],"ability":null,"onSuccessDamage":null,"effects":[]}`

Game: Affects 1 enemy creature(s) within 120 feet. No roll. Each target 1d4 + the caster's spellcasting modifier force damage.

### Sacred Flame: partial

> A creature makes a Dexterity saving throw, taking 1d8 Radiant damage on a failed save.

`{"cost":["action"],"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["1d8 radiant"],"ability":"dex","onSuccessDamage":"half","effects":[]}`

Game: Affects 1 enemy creature(s) within 60 feet. Each target makes one Dexterity saving throw. On a failure: 1d8 radiant damage. On a success: half damage.

### Swift Mend: partial

> A creature you can see regains Hit Points equal to 1d4 plus your spellcasting ability modifier.

`{"cost":["bonusAction","slot"],"targeting":"creatures","count":1,"side":"ally","resolution":"automatic","damage":[],"ability":null,"onSuccessDamage":null,"effects":["heal"]}`

Game: Affects 1 ally creature(s) within 60 feet. No roll. Each target regains 1d4 + the caster's spellcasting modifier hit points.
