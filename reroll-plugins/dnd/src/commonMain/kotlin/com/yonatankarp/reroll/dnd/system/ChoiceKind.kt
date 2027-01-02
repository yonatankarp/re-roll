package com.yonatankarp.reroll.dnd.system

// Picking a kind of choice out of those a turn offers, as the policies and the end of a turn look for one.

/** The kinds of turn choice the policies look for by kind, and every other choice. */
internal enum class ChoiceKind { StandUp, Move, Dash, Hide, Dodge, Escape, Flee, PickUp, Other }

/** Which kind of choice this is. */
internal val TurnChoice.kind: ChoiceKind
    get() = when (this) {
        is TurnChoice.StandUp -> ChoiceKind.StandUp
        is TurnChoice.Move -> ChoiceKind.Move
        is TurnChoice.Dash -> ChoiceKind.Dash
        is TurnChoice.Hide -> ChoiceKind.Hide
        is TurnChoice.Dodge -> ChoiceKind.Dodge
        is TurnChoice.Escape -> ChoiceKind.Escape
        is TurnChoice.Flee -> ChoiceKind.Flee
        is TurnChoice.PickUp -> ChoiceKind.PickUp
        is TurnChoice.Disengage, is TurnChoice.Door, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck,
        is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.Stabilise, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.OffHand,
        is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Use, is TurnChoice.Smash, is TurnChoice.Cast, is TurnChoice.Read, is TurnChoice.UseItem, TurnChoice.Pass,
        TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse,
        -> ChoiceKind.Other
    }

/** What part of the turn this tactic spends: its action or its Bonus Action; null for a choice that is no such tactic. */
internal val TurnChoice.tacticSpending: TurnChoice.Spending?
    get() = when (this) {
        is TurnChoice.Dash -> spending
        is TurnChoice.Disengage -> spending
        is TurnChoice.Dodge -> spending
        is TurnChoice.Hide -> spending
        is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Study, is TurnChoice.HelpAttack,
        is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash,
        is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand, is TurnChoice.Flee,
        is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Use, is TurnChoice.Smash, is TurnChoice.Cast, is TurnChoice.Read, is TurnChoice.UseItem, TurnChoice.Pass,
        TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse,
        -> null
    }
