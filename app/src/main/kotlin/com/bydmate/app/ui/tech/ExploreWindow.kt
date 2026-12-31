package com.bydmate.app.ui.tech

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBlock
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrFigure
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrSection
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px

/** What a run found: the counts in the order of [DATA] and [MODULES], when, and the name of its file. */
internal data class ExploreReport(val data: List<Int>, val modules: List<Int>, val at: String, val file: String)

/** [progress]: done and total of the running step, [modules] when it is the modules' one. */
internal data class ExploreState(
    val onPark: Boolean, val progress: Pair<Int, Int>? = null, val modules: Boolean = false, val report: ExploreReport? = null,
)

private val DATA = listOf(R.string.explore_used, R.string.explore_new, R.string.explore_silent, R.string.explore_absent)
private val MODULES = listOf(R.string.explore_open, R.string.explore_locked, R.string.explore_refused, R.string.explore_no_answer)

/** «Разведка» (owner, 2026-12-31): one button finds what the car gives and the app does not take. */
@Composable
internal fun ExploreDialog(state: ExploreState, onStart: () -> Unit, onShare: () -> Unit, onDismiss: () -> Unit) = GrWindow(
    R.drawable.gr_ic_radar, stringResource(R.string.explore_title), onDismiss,
    aside = { GrNote(state.report?.at ?: stringResource(R.string.explore_never), maxLines = 1) },
) {
    val running = state.progress
    when {
        running != null -> Progress(stringResource(if (state.modules) R.string.tech_dtc_progress else R.string.explore_progress, running.first, running.second), running.first, running.second)
        state.report != null -> {
            Counts(R.string.explore_data, R.string.explore_data_sub, DATA, state.report.data)
            Counts(R.string.explore_modules, R.string.explore_modules_sub, MODULES, state.report.modules)
        }
        else -> GrBlock(Modifier.padding(bottom = px(GR_GAP))) {
            GrBody(stringResource(R.string.explore_never_title))
            GrNote(stringResource(R.string.explore_never_text))
        }
    }
    Footer(state, onStart, onShare)
}

/** Four figures under a name; what can be added stands out. */
@Composable
private fun Counts(title: Int, note: Int, names: List<Int>, counts: List<Int>) {
    val p = LocalGr.current
    GrSection(stringResource(title), note = stringResource(note))
    Row(Modifier.padding(bottom = px(28)).fillMaxWidth().height(px(FIGURE_H)), Arrangement.spacedBy(px(GR_GAP))) {
        names.zip(counts).forEach { (name, count) ->
            GrFigure(stringResource(name), "$count", "", Modifier.weight(1f).fillMaxHeight(), if (name == R.string.explore_new) p.highlight else p.textPrimary)
        }
    }
}

private const val FIGURE_H = 112

@Composable
private fun Footer(state: ExploreState, onStart: () -> Unit, onShare: () -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(px(GR_GAP)), Alignment.CenterVertically) {
        val p = LocalGr.current
        val report = state.report.takeIf { state.progress == null }
        val button = Modifier.width(px(300)).height(px(GR_BUTTON_H))
        val name = if (state.progress != null) R.string.explore_running else if (report != null) R.string.explore_again else R.string.explore_start
        if (report != null) GrButton(Icons.Outlined.Share, stringResource(R.string.explore_share), onShare, button, on = true)
        GrButton(
            if (report != null) Icons.Outlined.Refresh else Icons.Outlined.Radar, stringResource(name), onStart, button,
            enabled = state.onPark && state.progress == null, on = report == null,
        )
        Column(Modifier.weight(1f).padding(start = px(14))) {
            if (report != null) {
                GrNote(stringResource(R.string.explore_report, report.file), color = p.textPrimary)
                GrNote(stringResource(R.string.explore_report_note))
            } else {
                GrNote(stringResource(if (state.onPark) R.string.explore_only_p else R.string.explore_not_p), color = if (state.onPark) p.caption else p.fuel)
                GrNote(stringResource(R.string.explore_note))
            }
        }
    }
