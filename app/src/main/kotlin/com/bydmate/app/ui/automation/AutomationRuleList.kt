package com.bydmate.app.ui.automation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bydmate.app.R
import com.bydmate.app.data.local.entity.RuleEntity
import com.bydmate.app.data.local.entity.RuleLogEntity
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import java.time.ZoneId
import kotlinx.coroutines.delay

/** One of a rule's four buttons: Изменить / Копия / Отправить / Удалить. */
internal class RuleAction(val label: Int, val icon: ImageVector, val enabled: Boolean = true, val onClick: () -> Unit)

/** What the page does with a rule. */
internal interface RuleActions {
    fun edit(rule: RuleEntity)
    fun duplicate(rule: RuleEntity)
    fun share(rule: RuleEntity)
    fun delete(rule: RuleEntity)
    fun toggle(rule: RuleEntity)

    /** The journal of [rule], from a tap on its last run. */
    fun journal(rule: RuleEntity)

    fun buttons(rule: RuleEntity, canShare: Boolean) = listOf(
        RuleAction(R.string.automation_menu_edit, Icons.Outlined.Edit) { edit(rule) },
        RuleAction(R.string.auto_ui_card_copy, Icons.Outlined.ContentCopy) { duplicate(rule) },
        RuleAction(R.string.auto_ui_card_share, Icons.Outlined.Share, canShare) { share(rule) },
        RuleAction(R.string.automation_menu_delete, Icons.Outlined.Delete) { delete(rule) },
    )
}

/**
 * Today's day number, re-read when the screen comes back and at every midnight: a remember key
 * for the words that say «сегодня» or «вчера».
 */
@Composable
internal fun rememberToday(): Long {
    var today by remember { mutableLongStateOf(epochDay(System.currentTimeMillis(), ZoneId.systemDefault())) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) today = epochDay(System.currentTimeMillis(), ZoneId.systemDefault())
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(msUntilNextDay(System.currentTimeMillis(), ZoneId.systemDefault()))
            today = epochDay(System.currentTimeMillis(), ZoneId.systemDefault())
        }
    }
    return today
}

/** A rule across the page: its name, last run and phrase, then its buttons and its switch. */
@Composable
internal fun RuleListRow(rule: RuleEntity, last: RuleLogEntity?, actions: RuleActions, canShare: Boolean, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().height(px(ROW_H)).grCard(LocalGr.current).clickable { actions.edit(rule) }
        .padding(start = px(34), top = px(28), end = px(28), bottom = px(28)),
    horizontalArrangement = Arrangement.spacedBy(px(GR_GAP)), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f), Arrangement.spacedBy(px(10))) {
        Row(horizontalArrangement = Arrangement.spacedBy(px(24)), verticalAlignment = Alignment.CenterVertically) {
            RuleName(rule, Modifier.weight(1f, fill = false))
            RuleLastRun(rule, last, actions)
        }
        RulePhraseLine(rule, maxLines = 2)
    }
    actions.buttons(rule, canShare).forEach { ActionTile(it, Modifier.width(px(130)).fillMaxHeight()) }
    RuleSwitch(rule, actions, Modifier.width(px(170)).fillMaxHeight())
}

/** The same rule as a card of the grid: the switch beside the name, the buttons along the foot. */
@Composable
internal fun RuleGridCard(rule: RuleEntity, last: RuleLogEntity?, actions: RuleActions, canShare: Boolean, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth().height(px(CARD_H)).grCard(LocalGr.current).clickable { actions.edit(rule) }.padding(px(28)),
) {
    Row(horizontalArrangement = Arrangement.spacedBy(px(16)), verticalAlignment = Alignment.CenterVertically) {
        RuleName(rule, Modifier.weight(1f))
        RuleSwitch(rule, actions, Modifier.width(px(170)).height(px(80)))
    }
    RulePhraseLine(rule, maxLines = 3, Modifier.weight(1f).padding(top = px(14)))
    RuleLastRun(rule, last, actions)
    Row(Modifier.fillMaxWidth().padding(top = px(16)).height(px(108)), Arrangement.spacedBy(px(GR_GAP))) {
        actions.buttons(rule, canShare).forEach { ActionTile(it, Modifier.weight(1f).fillMaxHeight()) }
    }
}

private const val ROW_H = 172
private const val CARD_H = 408

@Composable
private fun RuleName(rule: RuleEntity, modifier: Modifier) = Text(
    rule.name, modifier, maxLines = 1, overflow = TextOverflow.Ellipsis,
    style = grStyle(GrType.LABEL, GrType.W_LABEL, 0.1f, LocalGr.current.ink(rule), tnum = false),
)

private fun GrPalette.ink(rule: RuleEntity): Color = if (rule.enabled) textPrimary else textSecondary

/** The conditions in grey, the actions in the scheme's highlight; a disabled rule is all grey. */
@Composable
private fun RulePhraseLine(rule: RuleEntity, maxLines: Int, modifier: Modifier = Modifier) {
    val p = LocalGr.current
    val context = LocalContext.current
    val today = rememberToday()
    val phrase = remember(rule.triggers, rule.triggerLogic, rule.actions, today, context) { rulePhrase(rule, context) }
    val text = phrase.text(context)
    val at = if (rule.enabled && phrase.actions.isNotEmpty()) text.lastIndexOf(phrase.actions) else -1
    Text(
        buildAnnotatedString {
            append(text)
            if (at >= 0) addStyle(SpanStyle(color = p.highlight), at, at + phrase.actions.length)
        },
        modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = grStyle(GrType.TILE, GrType.W_CHIP, color = p.textSecondary, tnum = false),
    )
}

/** The rule's last result with its time; only the icon is coloured. A tap opens this rule's journal. */
@Composable
private fun RuleLastRun(rule: RuleEntity, last: RuleLogEntity?, actions: RuleActions) {
    val context = LocalContext.current
    val today = rememberToday()
    val status = remember(rule, last, today, context) { ruleStatus(rule, last, context) }
    Row(
        Modifier.clickable { actions.journal(rule) }.padding(vertical = px(6)),
        horizontalArrangement = Arrangement.spacedBy(px(10)), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(status.kind.icon(), contentDescription = null, tint = LocalGr.current.color(status.kind), modifier = Modifier.size(px(28)))
        GrNote(status.text, maxLines = 1)
    }
}

internal fun RuleStatusKind.icon(): ImageVector = when (this) {
    RuleStatusKind.OK -> Icons.Outlined.CheckCircle
    RuleStatusKind.CANCELLED -> Icons.Outlined.Block
    RuleStatusKind.SKIPPED -> Icons.Outlined.Block
    RuleStatusKind.ERROR -> Icons.Outlined.ErrorOutline
    RuleStatusKind.NEVER -> Icons.Outlined.RemoveCircleOutline
    RuleStatusKind.PLANNED -> Icons.Outlined.CalendarMonth
}

internal fun GrPalette.color(kind: RuleStatusKind): Color = when (kind) {
    RuleStatusKind.OK -> electric
    RuleStatusKind.CANCELLED, RuleStatusKind.SKIPPED -> fuel
    RuleStatusKind.ERROR -> heat
    RuleStatusKind.NEVER -> textSecondary
    RuleStatusKind.PLANNED -> cold
}

@Composable
private fun RuleSwitch(rule: RuleEntity, actions: RuleActions, modifier: Modifier) = GrTile(
    rule.enabled,
    {
        Trace.event(TraceArea.USER, "rule-toggle", "rule" to rule.id, "on" to !rule.enabled)
        actions.toggle(rule)
    },
    modifier,
) { ink ->
    Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null, tint = ink, modifier = Modifier.padding(end = px(12)).size(px(36)))
    GrBody(stringResource(if (rule.enabled) R.string.auto_enum_on else R.string.auto_enum_off), color = ink, maxLines = 1)
}

@Composable
private fun ActionTile(action: RuleAction, modifier: Modifier) = GrTile(on = false, action.onClick, modifier, action.enabled) { ink ->
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(px(8))) {
        val delete = action.icon == Icons.Outlined.Delete
        Icon(action.icon, contentDescription = null, tint = if (delete) LocalGr.current.heat else ink, modifier = Modifier.size(px(36)))
        GrNote(stringResource(action.label), color = ink, maxLines = 1)
    }
}
