import { expect, test } from "./fixtures.ts";
import { playUntil } from "./onward.ts";

// Explains a rules term in a fight from a made-up library, as the owner's books would, by hover,
// by "?" on a focused choice, and through More into the book and back.
const BOOK = "fixture-book";
const FILES: Readonly<Record<string, string>> = {
  "books/library/glossary.json": JSON.stringify({
    system: "dnd5.5e",
    terms: {
      "action:dodge": {
        book: BOOK,
        file: "0001-dodge.md",
        entity: "actions/dodge.yaml",
      },
    },
    missing: [],
  }),
  [`books/library/${BOOK}/index.json`]: JSON.stringify({
    plugin: BOOK,
    title: "Fixture Book",
    entries: [{ path: ["Rules Glossary", "Dodge"], file: "0001-dodge.md" }],
  }),
  // The book's entity for the term, which the quick answer reads (#132), and the section More opens.
  [`books/rules/${BOOK}/actions/dodge.yaml`]:
    "- id: fixture-book:action/dodge\n  name: Ducking\n  source: Fixture Book\n  text: You bob and weave like a fixture.\n",
  [`books/library/${BOOK}/0001-dodge.md`]:
    "### Ducking [Made Up]\n\nA fixture section.\n\nA second fixture line.",
};

test("explains a term in a fight and opens its book section", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.route("**/__content/read?*", (route) => {
    const path = new URL(route.request().url()).searchParams.get("path") ?? "";
    const text = FILES[path];
    return text === undefined
      ? route.fallback()
      : route.fulfill({ body: text, contentType: "text/plain" });
  });

  await page.route("**/__content/list?*", (route) =>
    new URL(route.request().url()).searchParams.get("path") === "books/library"
      ? route.fulfill({
          json: Object.keys(FILES)
            .filter((path) => path.startsWith("books/library/"))
            .map((path) => ({ path, symlink: false })),
        })
      : route.fallback(),
  );

  // A monster's first sight covers the page with its picture until a click, as a player would dismiss it.
  await page.addLocatorHandler(page.locator(".art-plate"), (plate) =>
    plate.click(),
  );
  await page.goto("/");
  await page.getByRole("button", { name: "Ambush on the Old Road" }).click();
  await page.getByRole("button", { name: "Begin the adventure" }).click();
  await page.getByRole("button", { name: /^Pick a ready hero/ }).click();
  await page.getByRole("button", { name: /^Human Fighter/ }).click();
  await page
    .getByRole("button", { name: /Perception ?\] Check the treeline$/ })
    .click();
  const actions = page.getByRole("button", { name: "Actions", exact: true });
  await playUntil(page, () => actions.isVisible());
  await actions.click();

  const dodge = page.locator(".option > button", { hasText: /^Dodge/ });
  const term = dodge.locator(".term[data-term='action:dodge']");
  const pop = page.locator(".term-pop");
  // The choices drawn again from their words under the resting pointer, before and after it opens. The
  // browser may or may not send the new term a pointerover (and the old one a pointerout) then, so
  // neither gets through here.
  const redraw = () =>
    term.evaluate((span) => {
      span.replaceWith(document.createTextNode(span.textContent));
    });
  const blockOver = (block: boolean) =>
    page.evaluate((on) => {
      const stop = (event: Event) => {
        event.stopImmediatePropagation();
      };
      const holder = window as unknown as { stopOver?: typeof stop };
      for (const kind of ["pointerover", "pointerout"]) {
        if (on) addEventListener(kind, stop, true);
        else if (holder.stopOver)
          removeEventListener(kind, holder.stopOver, true);
      }
      holder.stopOver = stop;
    }, block);
  const settled = () =>
    page.evaluate(() =>
      Promise.all(
        document
          .getAnimations()
          .filter((run) => run.effect?.getComputedTiming().endTime !== Infinity)
          .map((run) => run.finished.catch(() => undefined)),
      ),
    );
  // Hovered only once the choices stop sliding in, or the resting pointer ends up beside the term.
  await settled();
  await term.hover();
  await blockOver(true);
  await redraw();
  await expect(pop).toBeVisible();
  await expect(pop.locator("h4")).toHaveText("Ducking");
  await expect(pop).toContainText("You bob and weave like a fixture.");
  await redraw();
  await expect(term).toBeVisible();
  await expect(pop).toBeVisible();
  await blockOver(false);

  // By keyboard: "?" on the focused choice, then Escape back to it.
  await page.mouse.move(0, 0);
  await expect(pop).toBeHidden();
  await dodge.focus();
  await page.keyboard.press("?");
  await expect(pop).toBeVisible();
  await expect(pop.getByRole("button", { name: "More" })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(pop).toBeHidden();
  await expect(dodge).toBeFocused();

  await page.keyboard.press("?");
  await pop.getByRole("button", { name: "More" }).click();
  await expect(page.locator(".book-text")).toContainText(
    "A second fixture line.",
  );
  await page.getByRole("button", { name: "Back to the game" }).click();
  await expect(actions).toBeVisible();

  // Dodging shows in the turn order, where Tab reaches it, Enter opens it and Escape goes back to it.
  await actions.click();
  await dodge.click();
  // Clicked once the line telling the Dodge is in: it lands above the turn order, and a click before it leaves
  // the resting pointer on that line's "dodging", whose answer then opens instead.
  await expect(
    page.locator(".ticker .term[data-term='action:dodge']"),
  ).toBeVisible();
  await settled();
  await page.getByText("Turn order and conditions").click();
  // The first, as a monster may be dodging too.
  const dodging = page
    .locator(".initiative .term[data-term='action:dodge']")
    .first();
  await dodging.focus();
  await expect(pop).toBeVisible();
  await page.keyboard.press("Enter");
  await expect(pop.getByRole("button", { name: "More" })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(pop).toBeHidden();
  await expect(dodging).toBeFocused();

  // On the character sheet, a modal drawer, the answer opens inside the drawer, where More can be
  // reached, and Escape puts away the answer before the drawer.
  await page.getByRole("button", { name: "Open the character sheet" }).click();
  const drawer = page.locator("dialog.drawer[open]");
  const onSheet = drawer.locator(".term[data-term='action:dodge']").first();
  await onSheet.focus();
  await page.keyboard.press("Enter");
  await expect(drawer.locator(".term-pop")).toBeVisible();
  await expect(pop.getByRole("button", { name: "More" })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(pop).toBeHidden();
  await expect(drawer).toBeVisible();
  await onSheet.click();
  await pop.getByRole("button", { name: "More" }).click();
  await expect(page.locator(".book-text")).toContainText(
    "A second fixture line.",
  );

  expect(errors).toEqual([]);
});
