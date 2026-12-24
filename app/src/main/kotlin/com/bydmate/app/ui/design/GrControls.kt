package com.bydmate.app.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

/*
 * The app's controls (owner, 2026-12-24: «стиль, фон, цвет, текстура, шрифты одинаковые на всех вкладках»): the
 * dashboard, Automation, Settings and every window are built from these and the card. Sizes are mockup px.
 */

/** The gap between tiles. */
internal const val GR_GAP = 14f

private const val DISABLED_ALPHA = 0.4f

/** A lit tile: [color] at 16 % with a 2 px rim at 35 %. */
internal fun Modifier.grLitTile(color: Color): Modifier {
    val shape = RoundedCornerShape(px(GR_TILE_R))
    return clip(shape).background(color.copy(alpha = 0.16f)).border(px(2), color.copy(alpha = 0.35f), shape)
}

/** The one button: a grey tile at rest, [accent] when [on]. [content] gets its ink: the accent when lit, else the secondary text. */
@Composable
internal fun GrTile(
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = LocalGr.current.highlight,
    arrangement: Arrangement.Horizontal = Arrangement.Center,
    content: @Composable RowScope.(Color) -> Unit,
) {
    val rest = LocalGr.current.textSecondary
    Row(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .then(if (on) Modifier.grLitTile(accent) else Modifier.grTile(rest, grey = true))
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled, onClick = onClick),
        horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (on) accent else rest
        CompositionLocalProvider(LocalContentColor provides ink) { content(ink) }
    }
}

/** A tile with a name alone: one choice of a row, lit when chosen, or an action that needs no icon. */
@Composable
internal fun GrOption(
    text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, accent: Color = LocalGr.current.highlight,
) = GrTile(on, onClick, modifier, enabled, accent) { TileText(text, it, Modifier.padding(horizontal = px(10))) }

/** An action: [icon] in the scheme's highlight and its name; [on] marks the page's main one. */
@Composable
internal fun GrButton(
    icon: ImageVector, text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, on: Boolean = false, accent: Color = LocalGr.current.highlight,
) = GrTile(on, onClick, modifier, enabled, accent) { ink ->
    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(start = px(16)).size(px(34)))
    TileText(text, if (on) ink else LocalGr.current.textPrimary, Modifier.weight(1f, fill = false).padding(start = px(12), end = px(16)))
}

/** An action known by its [icon] alone; [description] is for the reader. */
@Composable
internal fun GrIconButton(
    icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, on: Boolean = false, enabled: Boolean = true,
) = GrTile(on, onClick, modifier, enabled) { Icon(icon, description, tint = it, modifier = Modifier.size(px(36))) }

/** A setting on one tile: [icon], [title] and what it is now ([note]); lit while [on]. */
@Composable
internal fun GrToggle(
    icon: ImageVector, title: String, note: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
) = GrTile(on, onClick, modifier, enabled, arrangement = Arrangement.Start) { ink ->
    val p = LocalGr.current
    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.padding(start = px(20)).size(px(38)))
    Column(Modifier.weight(1f).padding(horizontal = px(14))) {
        FitText(title, grStyle(GrType.TILE, GrType.W_LABEL, color = p.textPrimary, tnum = false), GrType.TILE, TILE_MIN, Modifier.fillMaxWidth(), lineBox = true)
        FitText(note, grStyle(GrType.NOTE, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.NOTE, NOTE_MIN, Modifier.fillMaxWidth(), lineBox = true)
    }
}

/** A figure on a tile: [caption] over [value] with its [unit]; [ink] colours a value that means something. */
@Composable
internal fun GrFigure(caption: String, value: String, unit: String, modifier: Modifier = Modifier, ink: Color = LocalGr.current.textPrimary) {
    val p = LocalGr.current
    Column(modifier.grTile(p.textSecondary, grey = true).padding(horizontal = px(22), vertical = px(14)), Arrangement.Center) {
        Text(caption, maxLines = 1, overflow = TextOverflow.Ellipsis, style = grStyle(GrType.NOTE, GrType.W_CAPTION, color = p.caption, tnum = false))
        Row(verticalAlignment = Alignment.Bottom) {
            FitText(value, grStyle(FIGURE, GrType.W_SMALL, color = ink), FIGURE, 24f, Modifier.weight(1f, fill = false), lineBox = true)
            Text(unit, maxLines = 1, style = grStyle(GrType.NOTE, GrType.W_CAPTION, color = p.caption), modifier = Modifier.padding(start = px(8), bottom = px(5)))
        }
    }
}

/** A line to type in, on a tile under its [label]; the rim turns red when [bad]. */
@Composable
internal fun GrField(
    value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, label: String = "",
    bad: Boolean = false, keyboard: KeyboardOptions = KeyboardOptions.Default,
) = Column(modifier) {
    val p = LocalGr.current
    if (label.isNotEmpty()) GrNote(label, Modifier.padding(bottom = px(8)))
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().height(px(FIELD_H)).grTile(if (bad) p.heat else p.textSecondary, grey = !bad), singleLine = true,
        textStyle = grStyle(GrType.TILE, GrType.W_LABEL, color = p.textPrimary), cursorBrush = SolidColor(p.highlight), keyboardOptions = keyboard,
        decorationBox = { field -> Box(Modifier.padding(horizontal = px(22)), contentAlignment = Alignment.CenterStart) { field() } },
    )
}

/** A quiet block inside a card or a window: a [color]'s tile around [content], grey by default. */
@Composable
internal fun GrBlock(modifier: Modifier = Modifier, color: Color? = null, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().grTile(color ?: LocalGr.current.textSecondary, grey = color == null).padding(horizontal = px(26), vertical = px(18)),
    Arrangement.spacedBy(px(10)), content = content,
)

/** The name of a part of a window, with a [note] beside it. */
@Composable
internal fun GrSection(title: String, modifier: Modifier = Modifier, note: String = "") = Row(
    modifier.padding(bottom = px(12)), horizontalArrangement = Arrangement.spacedBy(px(16)), verticalAlignment = Alignment.CenterVertically,
) {
    GrBody(title, color = LocalGr.current.textSecondary, maxLines = 1)
    GrNote(note, maxLines = 1)
}

/** Running text: a line of a rule, a fault's description, an explanation. */
@Composable
internal fun GrBody(text: String, modifier: Modifier = Modifier, color: Color = LocalGr.current.textPrimary, maxLines: Int = Int.MAX_VALUE) =
    Text(text, modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis, style = grStyle(GrType.TILE, GrType.W_CHIP, color = color, tnum = false))

/** The small print under or beside it. */
@Composable
internal fun GrNote(
    text: String, modifier: Modifier = Modifier, color: Color = LocalGr.current.caption, maxLines: Int = Int.MAX_VALUE, align: TextAlign? = null,
) = Text(
    text, modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align,
    style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = color, tnum = false),
)

@Composable
private fun TileText(text: String, color: Color, modifier: Modifier) =
    FitText(text, grStyle(GrType.TILE, GrType.W_LABEL, color = color, tnum = false), GrType.TILE, TILE_MIN, modifier, lineBox = true)

private const val TILE_MIN = 20f
private const val NOTE_MIN = 17f
private const val FIGURE = 38f
private const val FIELD_H = 84

/** A card of the board: the home's header, then rows of tiles. */
@Composable
internal fun BoardCard(icon: Int, title: String, modifier: Modifier = Modifier, aside: String = "", content: @Composable ColumnScope.() -> Unit) =
    CardBody(modifier.fillMaxWidth(), bottom = 28) {
        CardHeader(icon, title) { GrNote(aside, maxLines = 1) }
        Column(Modifier.padding(top = px(20)), Arrangement.spacedBy(px(GR_GAP)), content = content)
    }

/** A row of tiles as tall as its neighbours; each takes [tile] or its own share of the width. */
@Composable
internal fun ColumnScope.TileRow(content: @Composable RowScope.(tile: Modifier) -> Unit) =
    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(GR_GAP))) { content(Modifier.weight(1f).fillMaxHeight()) }

/** A file of a picker: its name over its date. */
@Composable
internal fun FileTile(file: File, onClick: () -> Unit) = GrTile(on = false, onClick, Modifier.fillMaxWidth(), arrangement = Arrangement.Start) {
    Column(Modifier.padding(horizontal = px(26), vertical = px(16))) {
        GrBody(file.name, maxLines = 1)
        GrNote(SimpleDateFormat("d MMM yyyy HH:mm", LocalConfiguration.current.locales[0]).format(Date(file.lastModified())))
    }
}

/** Width of both side columns (mockup px); the centre keeps what 790 + 820 left it. */
internal const val SIDE_COLUMN = 805f
