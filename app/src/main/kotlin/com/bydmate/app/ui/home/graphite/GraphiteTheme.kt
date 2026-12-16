package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.offset
import com.bydmate.app.R
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px

/*
 * The Graphite home's visual language: palette, Inter, the card and its parts. Every size is in
 * mockup pixels (tools/graphite/design/SPEC.md), converted by px()/fs() inside MockupFrame.
 */

/** The home palette of the chosen Graphite scheme; GraphiteHome provides it. */
val LocalGr = staticCompositionLocalOf { GrDark }

private val InterWeights = intArrayOf(250, 300, 400, 450, 500, 600)

/** Inter Variable at the weights the mockup uses; only for ui/home/graphite. */
@OptIn(ExperimentalTextApi::class)
val GrInter: FontFamily = FontFamily(
    InterWeights.map { w ->
        Font(R.font.gr_inter, weight = FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

/** Rajdhani Medium, the cluster's numerals (BYD DiLink); digits and Latin only, no Cyrillic. */
val GrRajdhani: FontFamily = FontFamily(Font(R.font.gr_rajdhani, weight = FontWeight.Medium))

/** Numbers this big (mockup px) take Rajdhani under the DiLink font. */
private const val NUMERAL_MIN_SIZE = 46f

/**
 * Inter text: [size] and [tracking] in mockup px. The mockup sets "cv11" and "ss01" on the whole
 * page; [tnum] adds tabular figures.
 */
fun grStyle(size: Float, weight: Int, tracking: Float = 0f, color: Color, tnum: Boolean = true): TextStyle {
    // DiLink: big tabular numbers in Rajdhani (as the cluster's speed), all other text in Roboto.
    val dilink = GraphiteLookState.font == GrFont.DILINK
    val numeral = dilink && tnum && size >= NUMERAL_MIN_SIZE
    return TextStyle(
        color = color,
        fontFamily = when {
            numeral -> GrRajdhani
            dilink -> FontFamily.Default
            else -> GrInter
        },
        fontWeight = FontWeight(if (numeral) 500 else weight),
        fontSize = fs(size),
        letterSpacing = fs(if (dilink) 0f else tracking),
        lineHeight = fs(size * 1.2f),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        fontFeatureSettings = if (tnum) "tnum, cv11, ss01" else "cv11, ss01",
    )
}

/**
 * Card with the common padding (30 top/bottom, 34 sides): every header sits at the same height.
 * [bottom] lets a crowded card take a little off its bottom only.
 */
@Composable
fun CardBody(modifier: Modifier, bottom: Int = 30, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.grCard(LocalGr.current).padding(start = px(34), top = px(30), end = px(34), bottom = px(bottom)),
        content = content,
    )
}

/** Card header 40 high: icon 26 in its own colour (GrTint), gap 12, title [GrType.LABEL] bright as an active tab's (owner, 2026-12-10); [trailing] on the right. */
@Composable
fun CardHeader(
    icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    titleColor: Color? = null,
    titleStyle: TextStyle? = null,
    iconTint: Color? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalGr.current
    Row(modifier.fillMaxWidth().height(px(CARD_HEADER_H)), verticalAlignment = Alignment.CenterVertically) {
        HeaderIcon(icon, iconTint ?: GrTint.header(icon) ?: p.textTertiary)
        Spacer(Modifier.width(px(12)))
        Text(
            title, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            style = titleStyle ?: grStyle(GrType.LABEL, GrType.W_LABEL, 0.1f, titleColor ?: p.textPrimary, tnum = false),
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/**
 * A card header's icon: bare, or on schemes with [GrPalette.iconTiles] in a 40 px tile of its own
 * colour at 18 % (the header keeps its 40 px height, so no card changes size).
 */
@Composable
fun HeaderIcon(icon: Int, tint: Color) {
    val p = LocalGr.current
    if (!p.iconTiles) {
        GrIcon(icon, 26f, tint)
        return
    }
    Box(
        Modifier.size(px(ICON_TILE)).clip(RoundedCornerShape(px(ICON_TILE_RADIUS))).background(tint.copy(alpha = ICON_TILE_ALPHA)),
        contentAlignment = Alignment.Center,
    ) { GrIcon(icon, 24f, tint) }
}

private const val ICON_TILE = 40f
private const val ICON_TILE_RADIUS = 11f
private const val ICON_TILE_ALPHA = 0.18f

/** Height of a card header (and of a tab's label row), mockup px. */
internal const val CARD_HEADER_H = 40f

/** A gr_ic_* vector, [size] mockup px, coloured by [tint]. */
@Composable
fun GrIcon(id: Int, size: Float, tint: Color) {
    Icon(painterResource(id), contentDescription = null, tint = tint, modifier = Modifier.size(px(size)))
}

/**
 * Top-bar chip (SPEC §5): height 56, radius 28, padding 18 left / 24 right, gap 12 after [lead];
 * [text] 22/500 TextPrimary, then [note] 19/400 TextTertiary after a space.
 */
@Composable
fun Chip(
    text: String, modifier: Modifier = Modifier, note: String? = null, tint: Color? = null, lead: (@Composable () -> Unit)? = null,
) {
    val p = LocalGr.current
    // [tint]: a highlighted chip (terrain mode) — tinted fill and edge, the text in the tint.
    val fill = tint?.copy(alpha = 0.10f) ?: p.chip
    val edge = tint?.copy(alpha = 0.35f) ?: p.chipEdge
    Row(
        modifier.height(px(56)).grPill(fill, edge, p.edgeStyle, 28f).padding(start = px(18), end = px(24)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (lead != null) {
            lead()
            Spacer(Modifier.width(px(12)))
        }
        Text(chipText(text, note, p), maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, 500, color = tint ?: p.textPrimary))
    }
}

private fun chipText(text: String, note: String?, p: GrPalette): AnnotatedString = buildAnnotatedString {
    append(text)
    if (note != null) {
        withStyle(SpanStyle(color = p.caption, fontWeight = FontWeight(GrType.W_CAPTION), fontSize = fs(GrType.CAPTION))) { append(" $note") }
    }
}

/**
 * A block inside a card (volume, period toggle, route strip, cover placeholder): no fill and no rim of
 * its own, the card shows through (owner, 2.0.1: an opaque inset differed from the card on some
 * schemes); the shape still clips its content.
 */
@Composable
fun InsetBox(radius: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.clip(RoundedCornerShape(px(radius))), content = content)
}

/** Radius of every tile on the home (owner, 2026-12-10: one tile style). */
internal const val GR_TILE_R = 24f

/**
 * The one tile (owner, 2026-12-10, «все рамки в едином стиле»): [color] at 6 % and a 1.5 px rim,
 * 30 % for a reading's colour, 10 % for a [grey] tile (the scheme's secondary text); radius 24.
 * No opaque fill, so the card and its material show through on every scheme.
 */
internal fun Modifier.grTile(color: Color, grey: Boolean = false): Modifier {
    val shape = RoundedCornerShape(px(GR_TILE_R))
    return clip(shape).background(color.copy(alpha = 0.06f)).border(px(1.5f), color.copy(alpha = if (grey) 0.10f else 0.30f), shape)
}

/**
 * Lets [input] take touches [margin] mockup px above and below this element without moving or
 * resizing anything: the element lays out at its own size and the input sits on a box taller by
 * the margins. Compose clips touches only at clip layers, not at a parent's bounds.
 */
internal fun Modifier.touchMarginVertical(margin: Float, input: Modifier): Modifier = this
    .layout { measurable, constraints ->
        val m = px(margin).roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = 2 * m))
        layout(placeable.width, (placeable.height - 2 * m).coerceAtLeast(0)) { placeable.place(0, -m) }
    }
    .then(input)
    .padding(vertical = px(margin))
