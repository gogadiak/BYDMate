package com.bydmate.app.ui.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CardDefaults
import com.bydmate.app.ui.skin.Card // fork: skin
import com.bydmate.app.ui.theme.CardSurface
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.bydmate.app.ui.skin.RoundedCornerShape // fork: skin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import com.bydmate.app.ui.skin.Button // fork: skin
import androidx.compose.material3.ButtonDefaults
import com.bydmate.app.ui.skin.FilterChip // fork: skin
import androidx.compose.material3.FilterChipDefaults
import com.bydmate.app.ui.skin.HorizontalDivider // fork: skin
import androidx.compose.material3.Icon
import com.bydmate.app.ui.skin.Switch // fork: skin
import com.bydmate.app.ui.skin.Text // fork: skin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import com.bydmate.app.R
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import com.bydmate.app.ui.components.bydSwitchColors
import com.bydmate.app.ui.theme.AccentGreen
import com.bydmate.app.ui.theme.CardBorder
import com.bydmate.app.ui.theme.CardSurfaceElevated
import com.bydmate.app.ui.theme.NavyDark
import com.bydmate.app.ui.theme.TextMuted
import com.bydmate.app.ui.theme.TextPrimary
import com.bydmate.app.ui.theme.TextSecondary

/** Button styles for [SettingActionRow]. */
enum class SettingButtonStyle { Primary, Secondary }

/** The label column of every row: the controls of all rows start right after it, on one line (owner, 2026-12-24). */
private val LABEL_WIDTH = 250.dp

/** A settings card: rows one under another. */
@Composable
internal fun SettingCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp), content = content)
    }
}

/** The one shape of a settings row: title and hint on the left, [control] right after the label column. */
@Composable
private fun SettingRow(
    title: String,
    description: String?,
    enabled: Boolean,
    onHelp: (() -> Unit)?,
    modifier: Modifier = Modifier,
    control: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(LABEL_WIDTH).padding(end = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = if (enabled) TextPrimary else TextMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // Optional "?" next to the title (not the switch) — the badge explains the feature.
                if (onHelp != null) SettingHelpBadge(onHelp)
            }
            if (description != null) {
                Text(
                    text = description,
                    color = if (enabled) TextSecondary else TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        control()
    }
}

/** Row "title + hint, then a Switch". The whole row toggles. */
@Composable
fun SettingToggleRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    onHelp: (() -> Unit)? = null,
    // Names the toggle in the trace; the title is translated text and never goes there.
    traceId: String? = null,
) {
    val onChange: (Boolean) -> Unit = { on ->
        if (traceId != null) Trace.event(TraceArea.USER, "toggle", "id" to traceId, "on" to on)
        onCheckedChange(on)
    }
    SettingRow(title, description, enabled, onHelp, Modifier.clickable(enabled = enabled) { onChange(!checked) }) {
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled, colors = bydSwitchColors())
    }
}

/** Row "title + hint, then one or two buttons". */
@Composable
fun SettingActionRow(
    title: String,
    description: String? = null,
    buttonLabel: String,
    onClick: () -> Unit,
    style: SettingButtonStyle = SettingButtonStyle.Secondary,
    enabled: Boolean = true,
    secondButtonLabel: String? = null,
    onSecondClick: (() -> Unit)? = null,
) {
    SettingRow(title, description, enabled, onHelp = null) {
        SettingRowButton(buttonLabel, onClick, style, enabled)
        if (secondButtonLabel != null && onSecondClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            SettingRowButton(secondButtonLabel, onSecondClick, SettingButtonStyle.Secondary, enabled)
        }
    }
}

@Composable
private fun SettingRowButton(label: String, onClick: () -> Unit, style: SettingButtonStyle, enabled: Boolean) {
    val primary = style == SettingButtonStyle.Primary
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.widthIn(min = 140.dp).heightIn(min = 46.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) AccentGreen else CardSurface,
            contentColor = if (primary) NavyDark else TextPrimary,
        ),
        border = if (primary) null else BorderStroke(1.dp, CardBorder),
    ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/** Row "title + hint, then a chip group"; a long set wraps inside its own column. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingChipRow(
    title: String,
    description: String? = null,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    SettingRow(title, description, enabled = true, onHelp = null) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEachIndexed { index, label ->
                UnitChip(label = label, selected = index == selectedIndex, onClick = { onSelect(index) })
            }
        }
    }
}

/** Small "?" badge that toggles an explanatory SettingHint below the row (BatteryHealthDialog idiom). */
@Composable
fun SettingHelpBadge(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    // A vector icon sized in dp: the glyph never outgrows its circle at a larger text size.
    Icon(
        Icons.AutoMirrored.Outlined.HelpOutline,
        contentDescription = stringResource(R.string.help_badge_content_description),
        tint = TextMuted,
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .size(20.dp)
            .clickable(indication = null, interactionSource = source, onClick = onClick),
    )
}

/** Muted multi-line hint inside a card (replaces ad-hoc Text hints). */
@Composable
fun SettingHint(text: String) {
    Text(
        text = text,
        color = TextMuted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    )
}

/** Thin divider between rows inside a settings card. */
@Composable
fun SettingDivider() {
    HorizontalDivider(color = CardBorder.copy(alpha = 0.55f), thickness = 1.dp)
}

@Composable
internal fun UnitChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        },
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = AccentGreen,
            selectedLabelColor = Color.White,
            containerColor = CardSurfaceElevated,
            labelColor = TextSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
            enabled = true,
            selected = selected
        )
    )
}
