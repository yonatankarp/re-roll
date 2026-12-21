import { formsOnly, shapesIn, shapeShiftActions } from "./plugins/systems/dnd5.5e/core/import/shapes.ts";
const ashwolf = ["Ashwolf", "Speed 30 ft., 40 ft. (Wolf Form Only), Climb 20 ft. (Hybrid Form Only)", "Traits",
  "Shape-Shift. The ashwolf shape-shifts into a Large wolf-humanoid hybrid or a Medium wolf, or it returns to its true humanoid form. Its statistics, other than its size and Speed, are the same in each form.",
  "Actions", "Multiattack (Humanoid or Hybrid Form Only). The ashwolf makes two attacks.", "Bite (Wolf or Hybrid Form Only). Melee Attack Roll: +4."];
const witch = ["Cinder Witch", "Speed 30 ft., Fly 60 ft.", "Bonus Actions",
  "Shape-Shift. The cinder witch shape-shifts into a Tiny cinder moth (Speed 5 ft., Fly Speed 30 ft.), or back into her true form (that of a Medium humanoid). Its Fly Speed is available only in its true form."];
const unread = ["Speed 30 ft.", "Actions", "Shape-Shift. The thing changes."];
const none = ["Speed 30 ft.", "Actions", "Claw. Melee Attack Roll: +3."];
const out = {
  forms: ["Bite (Wolf or Hybrid Form Only)", "Magic Allergy (Individual Form Only; 1/Day)", "Claw", "Gust (Bat, Mist, or Wolf Forms Only)"].map((l) => formsOnly(l) ?? null),
  ashwolf: shapesIn(ashwolf, "medium"),
  witch: shapesIn(witch, undefined),
  unread: shapesIn(unread, "small"),
  none: shapesIn(none, "small"),
  actions: shapeShiftActions(shapesIn(witch, undefined)!.shapes, "bonusAction"),
};
process.stdout.write(JSON.stringify(out, null, 2) + "\n");
