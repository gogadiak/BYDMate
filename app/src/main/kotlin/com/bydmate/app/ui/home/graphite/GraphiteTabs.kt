package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import com.bydmate.app.ui.home.common.px

/*
 * Tabbed cards (owner, 2026-12-09: «как вкладки в Chrome»): two tabs split the top 64 px of the
 * card exactly in half; the chosen one is part of the card, the other a darker tab beside it, 6 px
 * apart. The choice is remembered by the caller.
 */

/** One tab: its icon (tinted like a card header's) and title. */
internal class GrTab(val icon: Int, val title: String, val tint: Color? = null)

/** Height of the tab row, mockup px. */
internal const val TAB_ROW_H = 64f

/** Gap between the two tabs. */
private const val TAB_GAP = 6f

/** The pane under the tabs: 16 top, 34 sides, 24 bottom. */
private const val PANE_TOP = 16f
private const val PANE_SIDE = 34f
private const val PANE_BOTTOM = 24f

/**
 * Where the screen's background lies, so a cut-out (the gap between tabs) paints it exactly: the
 * background's own coordinates, set by [GraphiteScreen].
 */
internal class GrBackdrop {
    var coords: LayoutCoordinates? = null
}

internal val LocalGrBackdrop = compositionLocalOf<GrBackdrop?> { null }

/**
 * A card with two tabs; [content] draws the pane of the tab given to it. The card surface is the
 * usual Graphite card; the part of the tab row that is not the chosen tab is painted back to the
 * screen's background, and the other tab is drawn on it.
 */
@Composable
internal fun TabbedCard(
    modifier: Modifier,
    first: GrTab,
    second: GrTab,
    selected: Int,
    onSelect: (Int) -> Unit,
    content: @Composable ColumnScope.(Int) -> Unit,
) {
    val p = LocalGr.current
    val backdrop = LocalGrBackdrop.current
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Box(modifier) {
        Box(Modifier.matchParentSize().grCard(p))
        Box(
            Modifier.matchParentSize()
                .clip(RoundedCornerShape(px(GR_CARD_RADIUS)))
                .onGloballyPositioned { holder[0] = it }
                .drawBehind { drawTabCutout(p, selected, backdrop?.coords, holder[0]) },
        )
        Column(Modifier.matchParentSize()) {
            Row(Modifier.fillMaxWidth().height(px(TAB_ROW_H)), horizontalArrangement = Arrangement.spacedBy(px(TAB_GAP))) {
                TabLabel(first, selected == 0, Modifier.weight(1f).fillMaxHeight()) { onSelect(0) }
                TabLabel(second, selected == 1, Modifier.weight(1f).fillMaxHeight()) { onSelect(1) }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f)
                    .padding(start = px(PANE_SIDE), top = px(PANE_TOP), end = px(PANE_SIDE), bottom = px(PANE_BOTTOM)),
            ) { content(selected) }
        }
    }
}

/** The icon and title, centred in the tab; the whole tab takes the tap. */
@Composable
private fun TabLabel(tab: GrTab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGr.current
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = tab.tint ?: GrTint.header(tab.icon) ?: p.textTertiary
        GrIcon(tab.icon, 26f, if (on) tint else tint.copy(alpha = 0.55f))
        Spacer(Modifier.width(px(12)))
        Text(
            tab.title, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            style = grStyle(GrType.LABEL, GrType.W_LABEL, color = if (on) p.textPrimary else p.textTertiary, tnum = false),
        )
    }
}

/**
 * Paints the screen's background over the tab row outside the chosen tab (its top corners rounded
 * like the card's), then the other tab on it: the inset colour, rounded top corners, a faint top rim.
 */
private fun DrawScope.drawTabCutout(p: GrPalette, selected: Int, bgCoords: LayoutCoordinates?, mine: LayoutCoordinates?) {
    val u = px(1).toPx()
    val r = GR_CARD_RADIUS * u
    val rowH = TAB_ROW_H * u
    val gap = TAB_GAP * u
    val half = (size.width - gap) / 2
    val activeLeft = if (selected == 0) 0f else half + gap
    val otherLeft = if (selected == 0) half + gap else 0f
    val topRound = CornerRadius(r)
    val active = Path().apply {
        addRoundRect(RoundRect(activeLeft, 0f, activeLeft + half, rowH + r, topRound, topRound, CornerRadius.Zero, CornerRadius.Zero))
    }
    val row = Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, rowH)) }
    val cut = Path().apply { op(row, active, PathOperation.Difference) }
    clipPath(cut) { drawBackdrop(p, bgCoords, mine) }
    val other = Path().apply {
        addRoundRect(RoundRect(otherLeft, 0f, otherLeft + half, rowH, topRound, topRound, CornerRadius.Zero, CornerRadius.Zero))
    }
    drawPath(other, p.inset)
    clipPath(other) { drawRect(p.textPrimary.copy(alpha = 0.04f), topLeft = Offset(otherLeft, 0f), size = Size(half, u)) }
}

/**
 * The screen's background (the scheme's Bg and its glow, as [grBackground] draws it) at this
 * element's place, so the cut-out matches what is around the card.
 */
private fun DrawScope.drawBackdrop(p: GrPalette, bgCoords: LayoutCoordinates?, mine: LayoutCoordinates?) {
    drawRect(p.bg)
    if (p.bgGlow == p.bg || bgCoords == null || mine == null || !bgCoords.isAttached || !mine.isAttached) return
    val off = bgCoords.localPositionOf(mine, Offset.Zero)
    val bgSize = bgCoords.size
    val u = px(1).toPx()
    val c = Offset(bgSize.width * 0.5f, bgSize.height * 0.4f)
    val rx = 1600 * u
    val glow = Brush.radialGradient(0f to p.bgGlow, 0.7f to p.bg, 1f to p.bg, center = c, radius = rx)
    translate(-off.x, -off.y) {
        scale(1f, 900f / 1600f, pivot = c) { drawCircle(glow, radius = rx, center = c) }
    }
}
