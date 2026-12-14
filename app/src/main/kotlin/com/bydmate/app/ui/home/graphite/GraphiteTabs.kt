package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bydmate.app.ui.home.common.px

/*
 * Tabbed cards (owner, 2026-12-10, variant A): an ordinary card with a whole top edge; its two titles
 * are the buttons, each centred in its half: the chosen one bright, the other grey. The choice is
 * remembered by the caller.
 */

/** The title row: the card's 30 above a header 40 high, as a plain card's header. */
private const val TITLE_TOP = 30f
private const val CARD_SIDE = 34f

/** At least this much between the two titles, so a shrunk title never runs into the other's icon. */
private const val TITLE_GAP = 16f

/** The pane under the titles: 10 top (so it starts where 2.0.x's tabs left it), 24 bottom. */
private const val PANE_TOP = 10f
private const val PANE_BOTTOM = 24f

/** A card with two titles; [content] draws the pane of the chosen one. */
@Composable
internal fun TabbedCard(
    modifier: Modifier,
    first: GrTab,
    second: GrTab,
    selected: Int,
    onSelect: (Int) -> Unit,
    content: @Composable ColumnScope.(Int) -> Unit,
) {
    Column(modifier.grCard(LocalGr.current)) {
        // The whole height above the pane takes the tap, not just the 40 of the title.
        Row(Modifier.fillMaxWidth().height(px(TITLE_TOP + CARD_HEADER_H)).padding(horizontal = px(CARD_SIDE))) {
            TabTitle(first, selected == 0, Modifier.weight(1f).fillMaxHeight()) { onSelect(0) }
            TabTitle(second, selected == 1, Modifier.weight(1f).fillMaxHeight()) { onSelect(1) }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f)
                .padding(start = px(CARD_SIDE), top = px(PANE_TOP), end = px(CARD_SIDE), bottom = px(PANE_BOTTOM)),
        ) { content(selected) }
    }
}

/** The icon and title centred in its half, under the card's 30; a title too wide for a narrow card shrinks. */
@Composable
private fun TabTitle(tab: GrTab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGr.current
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(start = px(TITLE_GAP / 2), top = px(TITLE_TOP), end = px(TITLE_GAP / 2)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GrIcon(tab.icon, 26f, tab.tint ?: GrTint.header(tab.icon) ?: p.textTertiary)
        Spacer(Modifier.width(px(12)))
        FitText(
            tab.title, grStyle(GrType.LABEL, GrType.W_LABEL, color = if (on) p.textPrimary else p.textTertiary, tnum = false),
            GrType.LABEL, 22f, Modifier.weight(1f, fill = false), lineBox = true,
        )
    }
}
