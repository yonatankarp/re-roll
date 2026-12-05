import type { SheetView } from "./system-ui.ts";
import { el } from "./dom.ts";
import { renderSection } from "./sheet-view.ts";

// The character sheet on paper, through the platform's own print dialog, which also saves a PDF. Tauri's
// macOS webview answers window.print() with a promise and lays the pages out after it returns, so the sheet
// stays in the page, hidden on screen (print.css), until the next print replaces it.
export async function printSheet(sheet: SheetView): Promise<void> {
  const bands = sheet.print?.bands ?? [{ columns: [sheet.sections] }];
  const node = el(
    "article",
    { class: "print-sheet" },
    el(
      "header",
      { class: "print-head" },
      el("h1", { text: sheet.title }),
      el(
        "dl",
        {},
        ...(sheet.print?.fields ?? []).map((field) =>
          el(
            "div",
            {},
            el("dt", { text: field.label }),
            el("dd", { text: field.value }),
          ),
        ),
      ),
    ),
    ...bands.map((band) => {
      const row = el(
        "div",
        { class: band.newPage ? "print-band new-page" : "print-band" },
        ...band.columns.map((column) =>
          el(
            "div",
            { class: "print-column" },
            ...column
              .filter((section) => section.rows.length > 0)
              .map((section) =>
                renderSection(
                  section,
                  () => [],
                  () => [],
                ),
              ),
          ),
        ),
      );
      row.style.gridTemplateColumns = (band.widths ?? band.columns.map(() => 1))
        .map((share) => `minmax(0, ${String(share)}fr)`)
        .join(" ");
      return row;
    }),
  );
  // Paper can't open a row, so each detail prints open.
  for (const details of node.querySelectorAll("details")) details.open = true;
  document.querySelector("body > .print-sheet")?.remove();
  document.body.append(node);
  // A promise in Tauri's macOS webview, nothing elsewhere.
  const printed = (window as { print: () => unknown }).print();
  await printed;
}
