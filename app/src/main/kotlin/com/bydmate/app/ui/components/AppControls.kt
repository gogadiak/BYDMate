package com.bydmate.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bydmate.app.R
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.grLitTile
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px

/*
 * The dashboard's look for the rule editor's rows and small dialogs, and for the Material controls they keep (a
 * switch, a checkbox, a text field with a floating label).
 */

/** The tile under a row or a field: lit when [on], amber while it [needs] a value. */
@Composable
internal fun Modifier.appTile(on: Boolean = false, needs: Boolean = false): Modifier {
    val p = LocalGr.current
    return when {
        needs -> grTile(p.fuel)
        on -> grLitTile(p.highlight)
        else -> grTile(p.textSecondary, grey = true)
    }
}

/** A dialog's button around the caller's own text. */
@Composable
internal fun TextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    GrTile(on = false, onClick, modifier.heightIn(min = px(BUTTON_H)), enabled) {
        Row(Modifier.padding(horizontal = px(32)), verticalAlignment = Alignment.CenterVertically, content = content)
    }

/** A small dialog: what it is about in [text], then its buttons at the right. */
@Composable
internal fun AppAlertDialog(
    onDismissRequest: () -> Unit, title: String, confirmButton: @Composable () -> Unit,
    icon: Int = R.drawable.gr_ic_bolt, dismissButton: @Composable () -> Unit = {}, text: @Composable ColumnScope.() -> Unit,
) = GrWindow(icon, title, onDismissRequest, QUESTION_W) {
    Column(Modifier.weight(1f, fill = false).fillMaxWidth(), content = text)
    Row(Modifier.fillMaxWidth().padding(top = px(24)), Arrangement.spacedBy(px(GR_GAP), Alignment.End)) {
        dismissButton()
        confirmButton()
    }
}

private const val BUTTON_H = 88

@Composable
internal fun appSwitchColors(): SwitchColors {
    val p = LocalGr.current
    return SwitchDefaults.colors(
        checkedThumbColor = p.highlight, checkedTrackColor = p.highlight.copy(alpha = 0.16f), checkedBorderColor = p.highlight.copy(alpha = 0.35f),
        uncheckedThumbColor = p.textTertiary, uncheckedTrackColor = p.textSecondary.copy(alpha = 0.06f), uncheckedBorderColor = p.textSecondary.copy(alpha = 0.10f),
    )
}

@Composable
internal fun appCheckboxColors(): CheckboxColors {
    val p = LocalGr.current
    return CheckboxDefaults.colors(checkedColor = p.highlight, uncheckedColor = p.textTertiary, checkmarkColor = p.bg)
}

@Composable
internal fun appFieldColors(): TextFieldColors {
    val p = LocalGr.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.textPrimary, unfocusedTextColor = p.textPrimary, cursorColor = p.highlight, focusedBorderColor = p.highlight,
        unfocusedBorderColor = p.textSecondary.copy(alpha = 0.25f), focusedLabelColor = p.highlight, unfocusedLabelColor = p.textSecondary,
    )
}
