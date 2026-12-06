import type { Game } from "./session.ts";
import type { FormSheet } from "./system-ui.ts";
import { el } from "./dom.ts";

// A form's fields are drawn in a standard PDF font, which holds only WinAnsi: anything else would stop the save.
const NOT_WIN_ANSI = /[^\n\x20-\x7e\u00a0-\u00ff€‚ƒ„…†‡ˆ‰Š‹ŒŽ‘’“”•–—˜™š›œžŸ]/gu;

export function drawable(text: string): string {
  return text.replace(NOT_WIN_ANSI, "");
}

// The form with its fields filled, and the names it has no such field for, such as one renamed in another copy.
export async function fillForm(
  pdf: ArrayBuffer | Uint8Array,
  form: FormSheet,
): Promise<{
  readonly bytes: Uint8Array;
  readonly missing: readonly string[];
}> {
  const { PDFCheckBox, PDFDocument, PDFName, PDFString, PDFTextField } =
    await import("pdf-lib");
  const doc = await PDFDocument.load(pdf);
  const fields = doc.getForm();
  // Many forms keep one default appearance for every field, such as "/Helv 0 Tf 0 g", where 0 grows the text.
  const shared = fields.acroForm.dict.lookup(PDFName.of("DA"));
  const missing: string[] = [];
  for (const [fieldName, value] of Object.entries(form.fields)) {
    const field = fields.getFieldMaybe(fieldName);
    if (field instanceof PDFCheckBox && typeof value === "boolean") {
      if (value) field.check();
      else field.uncheck();
    } else if (field instanceof PDFTextField && typeof value === "string") {
      field.setText(drawable(value));
      if (form.textSize && field.isMultiline()) {
        const appearance =
          field.acroField.getDefaultAppearance() ??
          (shared instanceof PDFString
            ? shared.decodeText()
            : "/Helv 0 Tf 0 g");
        field.acroField.setDefaultAppearance(
          appearance.replace(/[\d.]+ Tf/, `${String(form.textSize)} Tf`),
        );
      }
    } else {
      missing.push(fieldName);
    }
  }
  return { bytes: await doc.save(), missing };
}

// Fills the player's copy of the form and saves it, named for the character. False when there's no copy to fill.
export async function fillSheet(
  game: Game,
  form: FormSheet,
  name: string,
): Promise<boolean> {
  const url = await game.imageUrl(form.path);
  if (!url) return false;
  const response = await fetch(url);
  if (!response.ok) return false;
  const { bytes } = await fillForm(await response.arrayBuffer(), form);
  const link = el("a");
  link.href = URL.createObjectURL(
    new Blob([new Uint8Array(bytes)], { type: "application/pdf" }),
  );
  link.download = `${name}.pdf`;
  link.click();
  setTimeout(() => {
    URL.revokeObjectURL(link.href);
  }, 60_000);
  return true;
}
