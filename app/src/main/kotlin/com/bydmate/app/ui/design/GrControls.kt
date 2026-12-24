package com.bydmate.app.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/* Figures, fields and texts of the kit, on the tiles of GrTiles. Sizes are mockup px. */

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

private const val FIGURE = 38f
private const val FIELD_H = 84
