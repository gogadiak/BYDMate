package com.bydmate.app.ui.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.data.local.entity.RuleLogEntity
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBlock
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px

// --- Journal Dialog ---

/**
 * The journal: all rules (header «Журнал», each entry names its rule on top) or one rule
 * ([ruleName] set, opened from the card's status pill).
 */
@Composable
internal fun JournalDialog(logs: List<RuleLogEntity>, ruleName: String?, onDismiss: () -> Unit) {
    val title = if (ruleName != null) stringResource(R.string.auto_ui_journal_rule_title, ruleName) else stringResource(R.string.automation_journal_title)
    GrWindow(R.drawable.gr_ic_clock, title, onDismiss, JOURNAL_W) {
        if (logs.isEmpty()) GrBody(stringResource(R.string.automation_journal_empty), color = LocalGr.current.textSecondary)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(px(GR_GAP))) {
            items(logs, key = { it.id }) { log -> LogItem(log, showRuleName = ruleName == null) }
        }
    }
}

private const val JOURNAL_W = 1600

/** One entry: verdict and time, what ran, why; the icon in the verdict's colour. */
@Composable
private fun LogItem(log: RuleLogEntity, showRuleName: Boolean) {
    val p = LocalGr.current
    val context = LocalContext.current
    val today = rememberToday()
    val line = remember(log, today, context) { journalLine(log, context) }
    GrBlock {
        Row(horizontalArrangement = Arrangement.spacedBy(px(20))) {
            Icon(line.kind.icon(), contentDescription = null, tint = p.color(line.kind), modifier = Modifier.size(px(40)))
            Column(Modifier.weight(1f)) {
                if (showRuleName) GrBody(log.ruleName)
                GrBody(line.status, color = p.color(line.kind))
                if (line.what.isNotEmpty()) GrBody(line.what, color = p.textSecondary)
                line.why?.let { GrNote(it) }
            }
            GrNote(line.time)
        }
    }
}
