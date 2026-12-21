import { ContentEntrySchema, ContentIdSchema } from "#sdk";
import { z } from "zod";
import { AbilitySchema, SkillSchema } from "./basics.ts";

// A puzzle the DM runs, as Tasha's: what the characters find, its answer, and the checks that earn a hint. Nothing
// here plays; the DM reads it. `text` is its setup and features, as printed.
export const PuzzleSchema = ContentEntrySchema.extend({
  name: z.string().min(1),
  difficulty: z.enum(["easy", "medium", "hard"]).optional(),
  text: z.string().min(1),
  solution: z.string().min(1),
  hints: z
    .array(
      z.strictObject({
        ability: AbilitySchema,
        skills: z.array(SkillSchema).default([]), // either one serves, as Intimidation or Persuasion
        dc: z.number().int().min(1),
        text: z.string().min(1), // what the hint tells
      }),
    )
    .default([]),
  customizing: z.string().min(1).optional(), // how to change it, where the book says
}).strict();
export type Puzzle = z.infer<typeof PuzzleSchema>;

// A class only a sidekick takes, as Tasha's Expert, Spellcaster and Warrior: a creature's stat block gains its
// features by level, so it has no hit dice, multiclassing or subclasses, which ClassSchema needs. Each level's
// features are feature entries; `values` holds the level table's other columns, as the Spellcaster's slots.
export const SidekickClassSchema = ContentEntrySchema.extend({
  name: z.string().min(1),
  text: z.string().min(1), // its description and who can take it, as printed
  levels: z
    .array(
      z.strictObject({
        level: z.number().int().min(1).max(20),
        proficiencyBonus: z.number().int().min(2),
        features: z.array(ContentIdSchema).default([]),
        values: z.record(z.string(), z.string()).default({}),
      }),
    )
    .min(1),
}).strict();
export type SidekickClass = z.infer<typeof SidekickClassSchema>;
