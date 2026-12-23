# Built screens

Copies of the screenshot tests' pictures of screens as built, beside the mocks they were built from, so the two can be compared without running the tests. They were rendered on Linux by the tests named below; the goldens the tests compare against are the ones in `reroll-adapters/input/ui-compose/src/jvmTest/screenshots/`, recorded on CI, which may differ from these by a pixel here and there.

U11b, the book library (`LibraryPicturesTest`, `RulingsDrawerPicturesTest`), against `u-library`, `u-library-phone`, `u-library-section-phone` and `u-library-shelf`:

- `library-desktop.png`: the open book, the SRD 5.2.1 open and searched for "prone", Prone [Condition] read on the right page with its rulings drawer opened.
- `library-phone.png`: the phone's first step, the books and the search of the open one's headings.
- `library-section-phone.png`: the phone's second step, the section read, Headings at the top and Back pinned at the foot.
- `library-failed-desktop.png`, `library-failed-phone.png`: a library that cannot be listed, with Try again.
- `shelf-library-desktop.png`, `shelf-library-phone.png`: the shelf's Book library button, on its own row above the content folder's two.
- `rulings-drawer-desktop.png`, `rulings-drawer-phone.png`: the rulings drawer, restyled to the mock's row.

The ruling in the pictures, "Crawling while Prone", is made up for the tests; the SRD text is the SRD 5.2.1's, CC BY 4.0.
