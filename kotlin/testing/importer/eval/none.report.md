# Import evaluation

## Summary

| Measure | Value |
|---|---|
| Hand-encoded spells matched exactly | 3 of 8 |
| Spells found in the source | 12 |
| Unreadable overall | 1 |
| Duplicates | 1 |
| Spells run | 7 |
| With mechanics | 6 |
| Text only | 1 |
| Unreadable in this run | 0 |
| Invalid | 0 |
| Seconds per entry | 1 |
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
