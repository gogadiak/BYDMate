package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.bydmate.app.ui.design.px

/**
 * One line set the way the mockup's CSS sets it: the text keeps its natural line (grStyle's 1.2) and
 * the element reports [line] mockup px, the glyphs centred in it. Compose draws a line height under
 * the font's own a little lower than a browser does (0.1 em at 96 px); this keeps the big figures
 * exactly where the approved mockup has them.
 */
internal fun Modifier.cssLine(line: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val h = px(line).roundToPx()
    layout(placeable.width, h) { placeable.place(0, (h - placeable.height) / 2) }
}

/** A shape as the mockup writes it: an SVG path. */
internal fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()
