# Import evaluation

## Summary

| Measure | Value |
|---|---|
| Hand-encoded spells matched exactly | 3 of 8 |
| Spells found in the source | 12 |
| Unreadable overall | 1 |
| Duplicates | 1 |
| Spells run | 12 |
| With mechanics | 8 |
| Text only | 3 |
| Unreadable in this run | 1 |
| Invalid | 0 |
| Seconds per entry | 3 |
| Projected hours for all spells | 0.0 |

## Compared with the hand-encoded spells

### Bless: matches

- Automation: partial

### Cure Wounds: matches

- Automation: partial

### Fire Bolt: matches

- Automation: partial

### Fireball: differs in targeting, count

- Automation: partial
- Expected: `{"cost":["action","slot"],"targeting":"area","count":null,"side":"enemy","resolution":"save","damage":["8d6 fire"],"ability":"dex","onSuccessDamage":"half","effects":[]}`
- Got: `{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["8d6 fire"],"ability":"dex","onSuccessDamage":"half","effects":[]}`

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

### broken-spell: not drafted

### Ember Dart: partial

> A dart of embers flies at a creature, which makes a Dexterity saving throw, taking 2d6 Fire damage on a failed save or half as much on a success.

`{"cost":["action","slot"],"targeting":"creatures","count":1,"side":"enemy","resolution":"save","damage":["2d6 fire"],"ability":"dex","onSuccessDamage":"half","effects":[]}`

Game: Affects 1 enemy creature(s) within 60 feet. Each target makes one Dexterity saving throw. On a failure: 2d6 fire damage. On a success: half damage.

### Glow Mote: text

> A mote of light hovers above a creature you choose.

### Warding Word: text

> The creature makes a Constitution saving throw, taking 3d8 Psychic damage on a failed save.

Notes: mechanics dropped: casting time isn't supported yet

### Swift Mend: partial

> A creature you can see regains Hit Points equal to 1d4 plus your spellcasting ability modifier.

`{"cost":["bonusAction","slot"],"targeting":"creatures","count":1,"side":"ally","resolution":"automatic","damage":[],"ability":null,"onSuccessDamage":null,"effects":["heal"]}`

Game: Affects 1 ally creature(s) within 60 feet. No roll. Each target regains 1d4 + the caster's spellcasting modifier hit points.
