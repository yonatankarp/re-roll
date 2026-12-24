# Built screens

Pictures of screens as the Compose UI draws them, to set beside the mocks in `../` (`../u-store*.webp`). Each is a copy of a screenshot golden, converted to WebP, from `reroll-adapters/input/ui-compose/src/jvmTest/screenshots/`. The goldens are the ones CI checks; these copies are not checked and can go stale, so record them again whenever the goldens change.

## U11 Store

Recorded on Linux by `StorePicturesTest`, over three made-up stores: `oldroad-press/tales` (three packages, its token in the keychain), `lantern-guild/maps` (two packages, public) and `mere-press/private-tales` (its token refused by GitHub). A desktop is 1280×800, a phone 400×860.

| Screen | Shows | Mock |
|---|---|---|
| [u-shelf-store-desktop](u-shelf-store-desktop.webp), [phone](u-shelf-store-phone.webp) | The shelf's Store button on its own row, above Open content folder and Install from a zip (C1a) | `u-store-shelf` |
| [u-store-desktop](u-store-desktop.webp), [phone](u-store-phone.webp) | The stores listed; on a desktop the first opened on the right page | `u-store` |
| [u-store-opened-phone](u-store-opened-phone.webp) | A store's own page on a phone | `u-store-phone` |
| [u-store-empty-desktop](u-store-empty-desktop.webp) | No stores yet: the form to add one opens | none |
| [u-store-add-desktop](u-store-add-desktop.webp), [phone](u-store-add-phone.webp) | Adding a store, its repository refused under the field | `u-store-add` |
| [u-store-errors-desktop](u-store-errors-desktop.webp), [phone](u-store-errors-phone.webp) | A store whose token GitHub refused, with a field for a new one | `u-store-errors` |
| [u-store-installing-desktop](u-store-installing-desktop.webp), [phone](u-store-installing-phone.webp) | A package going in: its row says Installing and nothing else is pressable | `u-store` |
| [u-store-installed-desktop](u-store-installed-desktop.webp) | A package installed, told under the page, its row now Installed | `u-store` |
| [u-store-remove-desktop](u-store-remove-desktop.webp), [phone](u-store-remove-phone.webp) | Removing a store asks first in a letter (C2a) | `u-store-remove` |

Where they differ from the mocks, on purpose:

- **No Book library button** beside Store on the shelf: that belongs to the library's lane.
- **Sizes to a tenth below 10 MB** ("1.2 MB"), whole from there.
- **"Device"** on a phone where a desktop says "computer" ("this device's keychain").
- **The remove letter** names the token only when one is kept.
- **The keys** a desktop names (the arrows' hint, Esc on Cancel) are named because the test window is a desktop's; a phone names none, which `StoreTest` checks.
