package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The fighters who have no seat at the table, the foes among them, in a slim column at the board's edge in the order
 * they act: each one's token from [pictures] with its place in the whole turn order of [fighters] tagged under it. Each
 * is read out as one: its token, how it stands, its place, and whether it is its turn; [compact], as played by touch, by
 * its name in place of its token's words. A column longer than its room scrolls.
 */
@Composable
fun TurnColumn(fighters: List<Combat.Fighter>, seated: Set<ActorId>, pictures: Map<PicturePath, ImageBitmap>, compact: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        fighters.forEachIndexed { at, fighter ->
            if (fighter.id !in seated) {
                key(fighter.id) {
                    val place = inTurn(at + 1)
                    val said = if (compact) {
                        Modifier.clearAndSetSemantics {
                            contentDescription = (listOf(fighter.name) + fighter.details + place).joinToString(", ")
                            if (fighter.acting) stateDescription = THEIR_TURN
                        }
                    } else {
                        Modifier.semantics(mergeDescendants = true) { if (fighter.acting) stateDescription = THEIR_TURN }
                    }
                    Column(
                        said,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Sizes.near / 2),
                    ) {
                        Token(fighter, fighter.picture?.let { pictures[it.path] }, Battle.orderToken)
                        TurnTag(at + 1, fighter.acting, Modifier.clearAndSetSemantics { contentDescription = (fighter.details + place).joinToString(", ") })
                    }
                }
            }
        }
    }
}
