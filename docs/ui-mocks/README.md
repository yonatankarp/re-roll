# Re-roll screen mocks

The target look for the Kotlin Compose UI (decisions 16–18 in `../ui-decisions.md`). Each screen is a picture in `screens/`, drawn from the HTML in `source/`. `ART-DIRECTION.md` is the standard for these and for any new screen, and `FACTS.md` holds the game facts every screen agrees with.

- They show shipped content only: the two shipped adventures, SRD items and the engine's own wording. Some text is still a placeholder, such as save times and some fight rolls.
- A UI slice links the screens it builds and is checked against them and against the checklist at the end of `ART-DIRECTION.md`.
- To change a screen, edit its HTML in `source/`, render it at 1280×800 (a phone at 400×860, scale 2) and convert it to WebP.

## Menu, setup and saves

| Screen | Shows |
|---|---|
| [a-shelf](screens/a-shelf.webp) | The shelf: continue, or choose an adventure |
| [a-setup](screens/a-setup.webp) | New game: difficulty and variant rules |
| [a-saves](screens/a-saves.webp) | Load a game |
| [a-saves-delete](screens/a-saves-delete.webp) | Deleting a save asks first |
| [a-update](screens/a-update.webp) | An update is ready |
| [a-ending](screens/a-ending.webp) | An ending |
| [a-shelf-phone](screens/a-shelf-phone.webp) | The shelf on a phone |

## Making a hero

| Screen | Shows |
|---|---|
| [a-ways-in](screens/a-ways-in.webp) | Three ways in |
| [a-question](screens/a-question.webp) | Answer a question |
| [a-ready-heroes](screens/a-ready-heroes.webp) | Choose a ready hero |
| [a-species](screens/a-species.webp) | Species |
| [a-class](screens/a-class.webp) | Class |
| [a-abilities](screens/a-abilities.webp) | Abilities (point buy) |
| [a-skills](screens/a-skills.webp) | Skills, at the limit |
| [a-review](screens/a-review.webp) | Review the hero |
| [a-level-up](screens/a-level-up.webp) | Level up, a spell to prepare |
| [a-class-phone](screens/a-class-phone.webp) | Class on a phone |

## Story

| Screen | Shows |
|---|---|
| [a-play](screens/a-play.webp) | A scene and its choices |
| [a-play-night](screens/a-play-night.webp) | The same at night |
| [a-play-phone](screens/a-play-phone.webp) | A scene on a phone |
| [a-play-phone-scrolled](screens/a-play-phone-scrolled.webp) | Scrolled to its choices |

## Drawers and letters

| Screen | Shows |
|---|---|
| [a-sheet](screens/a-sheet.webp) | The party's sheets |
| [a-journal](screens/a-journal.webp) | Journal: the story |
| [a-journal-rolls](screens/a-journal-rolls.webp) | Journal: the rolls |
| [a-sound](screens/a-sound.webp) | Settings: sound and text |
| [a-rest](screens/a-rest.webp) | Rest |
| [a-confirm](screens/a-confirm.webp) | A confirmation letter |
| [a-shop](screens/a-shop.webp) | A shop |

## Fights: the fold-out map

| Screen | Shows |
|---|---|
| [a-fight](screens/a-fight.webp) | Moving, with the path and reach |
| [a-fight-target](screens/a-fight-target.webp) | Choosing a target |
| [a-death-saves](screens/a-death-saves.webp) | Death saves |
| [a-fight-phone](screens/a-fight-phone.webp) | A fight on a phone |

## Moments: rested and level up

| Screen | Shows |
|---|---|
| [u-rested-short](screens/u-rested-short.webp) | A short rest's card, with what it gave |
| [u-rested-short-bare](screens/u-rested-short-bare.webp) | The same, with only where each member ends up |
| [u-rested-long](screens/u-rested-long.webp) | A long rest's card |
| [u-rested-short-phone](screens/u-rested-short-phone.webp) | A short rest on a phone |
| [u-rested-long-phone](screens/u-rested-long-phone.webp) | A long rest on a phone |
| [u-levelup](screens/u-levelup.webp) | Level up! above the camp's choices |
| [u-levelup-phone](screens/u-levelup-phone.webp) | The same on a phone |
| [u-levelup-pick](screens/u-levelup-pick.webp) | Level up! leading into a level's pick |
| [u-levelup-pick-phone](screens/u-levelup-pick-phone.webp) | The same on a phone |

## Library and rules terms

| Screen | Shows |
|---|---|
| [u-library-shelf](screens/u-library-shelf.webp) | The shelf with Book library and Store |
| [u-library](screens/u-library.webp) | The library: books and search, a section |
| [u-library-phone](screens/u-library-phone.webp) | The library on a phone |
| [u-library-section-phone](screens/u-library-section-phone.webp) | A section on a phone |
| [u-glossary](screens/u-glossary.webp) | A term opened from the story |
| [u-glossary-phone](screens/u-glossary-phone.webp) | A term's sheet on a phone |
| [u-glossary-fight](screens/u-glossary-fight.webp) | A term opened in a fight |
| [u-glossary-fight-phone](screens/u-glossary-fight-phone.webp) | The same on a phone |

## Store and printing

| Screen | Shows |
|---|---|
| [u-store-shelf](screens/u-store-shelf.webp) | The shelf's Store button |
| [u-store](screens/u-store.webp) | The Store |
| [u-store-add](screens/u-store-add.webp) | Adding a store |
| [u-store-errors](screens/u-store-errors.webp) | A store that cannot be reached |
| [u-store-remove](screens/u-store-remove.webp) | Removing a store, asked in a letter |
| [u-print](screens/u-print.webp) | Printing a hero's sheet |
| [u-print-official](screens/u-print-official.webp) | Filling the official sheet |
| [u-print-page](screens/u-print-page.webp) | The printed page |

Each Store and printing screen also has a `-phone` picture.
