package com.bydmate.app.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bydmate.app.R

/**
 * The app's one window over a page: the home's card up to [width] mockup px, its header ([icon] and [title] as a card's,
 * [aside] at the right before the close tile) and [content] under it.
 */
@Composable
internal fun GrWindow(
    icon: Int, title: String, onClose: () -> Unit, width: Int = WINDOW_W, dismissOutside: Boolean = true,
    aside: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit,
) = Dialog(onDismissRequest = onClose, properties = DialogProperties(dismissOnClickOutside = dismissOutside, usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    FixedTextSize {
        CardBody(Modifier.systemBarsPadding().imePadding().padding(px(WINDOW_MARGIN)).widthIn(max = px(width)).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().height(px(CLOSE_H)),
                horizontalArrangement = Arrangement.spacedBy(px(GR_GAP)), verticalAlignment = Alignment.CenterVertically,
            ) {
                val p = LocalGr.current
                HeaderIcon(icon, p.headerTint(icon))
                FitText(title, grStyle(GrType.LABEL, GrType.W_LABEL, 0.1f, p.textPrimary, tnum = false), GrType.LABEL, GrType.CHIP, Modifier.weight(1f))
                aside()
                GrIconButton(Icons.Outlined.Close, stringResource(R.string.diag_close), onClose, Modifier.size(px(CLOSE_W), px(CLOSE_H)))
            }
            Column(Modifier.padding(top = px(20)), content = content)
        }
    }
}

/** A question over the page: [content], then «Отмена» and the [action]; [danger] colours an action that cannot be undone. */
@Composable
internal fun GrQuestion(
    icon: Int, title: String, actionIcon: ImageVector, action: String, onAction: () -> Unit, onDismiss: () -> Unit,
    enabled: Boolean = true, danger: Boolean = false, content: @Composable ColumnScope.() -> Unit,
) = GrWindow(icon, title, onDismiss, QUESTION_W) {
    content()
    Row(Modifier.padding(top = px(24)).height(px(GR_BUTTON_H)), Arrangement.spacedBy(px(GR_GAP))) {
        val p = LocalGr.current
        val button = Modifier.weight(1f).fillMaxHeight()
        GrButton(Icons.Outlined.Close, stringResource(R.string.settings_cancel_button), onDismiss, button, accent = p.textSecondary)
        GrButton(actionIcon, action, onAction, button, enabled, on = true, accent = if (danger) p.heat else p.highlight)
    }
}

/** The height of a window's own buttons. */
internal const val GR_BUTTON_H = 96

private const val WINDOW_W = 2304

/** The width of a question: a few lines and two buttons. */
internal const val QUESTION_W = 1240
private const val WINDOW_MARGIN = 40
private const val CLOSE_W = 100
private const val CLOSE_H = 72
