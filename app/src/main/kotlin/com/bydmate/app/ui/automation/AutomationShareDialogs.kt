package com.bydmate.app.ui.automation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bydmate.app.R
import com.bydmate.app.data.local.entity.PlaceEntity
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.components.TextButton
import com.bydmate.app.ui.components.appCheckboxColors
import com.bydmate.app.ui.components.appTile
import com.bydmate.app.ui.design.AccentBlue
import com.bydmate.app.ui.design.AccentGreen
import com.bydmate.app.ui.design.AccentOrange
import com.bydmate.app.ui.design.FileTile
import com.bydmate.app.ui.design.FixedTextSize
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrQuestion
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.SocRed
import com.bydmate.app.ui.design.TextMuted
import com.bydmate.app.ui.design.TextPrimary
import com.bydmate.app.ui.design.TextSecondary
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.places.PlacesInlineContent
import java.io.File
import java.util.Locale

/** «Места» from the Automation header: the list that used to live in Settings. */
@Composable
internal fun PlacesDialog(onDismiss: () -> Unit) {
    GrWindow(R.drawable.gr_ic_pin, stringResource(R.string.settings_section_places_title), onDismiss, QUESTION_W) { PlacesInlineContent() }
}

/**
 * After «Поделиться», before anything is written: what the file keeps and what to check.
 * «Продолжить» writes the file and opens the system share sheet.
 */
@Composable
internal fun ShareNoteDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    GrQuestion(
        R.drawable.gr_ic_bolt, stringResource(R.string.automation_share_button), Icons.Outlined.Share, stringResource(R.string.automation_share_continue),
        onContinue, onDismiss,
    ) { GrBody(stringResource(R.string.automation_share_note)) }
}

/**
 * «Сохранить» on a rule deleted while it was open in the editor: nothing was saved yet.
 * «Сохранить как новое» adds the draft as a new rule, «Закрыть» drops it, Back or a tap
 * outside only hides this dialog and keeps the draft in the editor.
 */
@Composable
internal fun RuleDeletedDialog(onSaveAsNew: () -> Unit, onClose: () -> Unit, onDismiss: () -> Unit) {
    GrWindow(R.drawable.gr_ic_bolt, stringResource(R.string.automation_rule_deleted), onDismiss, QUESTION_W) {
        Row(Modifier.height(px(GR_BUTTON_H)), Arrangement.spacedBy(px(GR_GAP))) {
            val button = Modifier.weight(1f).fillMaxHeight()
            GrOption(stringResource(R.string.settings_backup_close), false, onClose, button)
            GrOption(stringResource(R.string.automation_rule_deleted_save_new), true, onSaveAsNew, button)
        }
    }
}

/** Import step 1: `bydmate_rule_*.json` in Download, newest first, with the date. */
@Composable
internal fun ImportPickDialog(
    files: List<File>,
    error: String?,
    onPick: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    GrWindow(R.drawable.gr_ic_bolt, stringResource(R.string.automation_import_pick_title), onDismiss, QUESTION_W) {
        if (files.isEmpty()) GrBody(stringResource(R.string.automation_import_pick_empty), color = LocalGr.current.textSecondary)
        Column(Modifier.heightIn(max = px(FILES_H)).verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(GR_GAP))) {
            files.forEach { FileTile(it) { onPick(it) } }
        }
        if (error != null) GrBody(error, Modifier.padding(top = px(16)), LocalGr.current.heat)
    }
}

private const val FILES_H = 800

/**
 * Import step 2: the rule as it will be added. Every row is built from what will run
 * ([RuleImportSummary], via [RuleImportDraft.preview]), not from the labels in the file, and
 * the settings come in one line. Places not found by name (or found twice) and numbers of
 * calls and tel/sms links (never in the file) are asked for under «Нужно уточнить», links
 * emptied on export are listed there too (fixed later in the editor); while any stays open the
 * rule can only be added switched off. While the insert runs every control waits.
 */
@Composable
internal fun ImportPreviewDialog(
    draft: RuleImportDraft,
    places: List<PlaceEntity>,
    onPickPlace: (index: Int, place: PlaceEntity) -> Unit,
    onPickContact: (index: Int, phone: String, name: String, autoDial: Boolean) -> Unit,
    onEnableNowChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rule = draft.rule
    val preview = draft.preview
    val unresolvedPlaces = rule.unresolvedPlaceIndexes()
    val unresolvedCalls = rule.unresolvedCallIndexes()
    val unresolvedUrls = rule.unresolvedUrlIndexes()
    val strippedUrls = rule.strippedUrlIndexes()
    val canEnable = !rule.hasUnresolved()
    val idle = !draft.saving
    var contactFor by remember { mutableStateOf<Int?>(null) }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.automation_import_preview_title),
        text = {
            Column(
                modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    rule.name,
                    color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .appTile()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
                Text(stringResource(R.string.automation_import_conditions), color = TextPrimary, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                Text(preview.logic, color = TextSecondary, fontSize = 14.sp)
                preview.triggers.forEach { line ->
                    Text(
                        line,
                        color = AccentBlue,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .appTile()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(stringResource(R.string.automation_import_actions), color = TextPrimary, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                preview.actions.forEach { line ->
                    Text(line, color = AccentGreen, fontSize = 14.sp)
                }
                Text(preview.flags, color = TextSecondary, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp))

                if (!canEnable || strippedUrls.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .drawBehind {
                                drawLine(AccentOrange, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 3.dp.toPx())
                            }
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringResource(R.string.automation_import_need_attention), color = AccentOrange,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        unresolvedPlaces.forEach { index ->
                            UnresolvedRow(
                                text = stringResource(R.string.automation_import_place_missing, rule.triggers[index].placeName.orEmpty()),
                            ) {
                                PlacePickButton(places = places, enabled = idle, onPick = { onPickPlace(index, it) })
                            }
                        }
                        unresolvedCalls.forEach { index ->
                            UnresolvedRow(text = stringResource(R.string.automation_import_contact_missing)) {
                                TextButton(onClick = { contactFor = index }, enabled = idle) {
                                    Text(stringResource(R.string.automation_import_pick_contact) + " ▾", color = TextPrimary, fontSize = 14.sp)
                                }
                            }
                        }
                        if (unresolvedUrls.isNotEmpty()) {
                            Text(stringResource(R.string.automation_import_url_required), color = TextPrimary, fontSize = 14.sp)
                        }
                        // Softer than the rows above: the rule may still be enabled right away.
                        if (strippedUrls.isNotEmpty()) {
                            Text(stringResource(R.string.automation_import_url_params_stripped), color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = canEnable && idle) { onEnableNowChange(!draft.enableNow) }
                        .padding(top = 4.dp)
                ) {
                    Checkbox(
                        checked = draft.enableNow,
                        onCheckedChange = { onEnableNowChange(it) },
                        enabled = canEnable && idle,
                        colors = appCheckboxColors()
                    )
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        Text(stringResource(R.string.automation_import_enable_now), fontSize = 14.sp,
                            color = if (canEnable) TextPrimary else TextMuted)
                        Text(stringResource(R.string.automation_import_enable_now_hint), fontSize = 14.sp, color = TextSecondary)
                    }
                }

                if (draft.error != null) {
                    Text(draft.error, color = SocRed, fontSize = 14.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onConfirm, enabled = idle) { Text(stringResource(R.string.automation_import_add), color = AccentGreen, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = idle) {
                Text(stringResource(R.string.automation_cancel_button), color = TextSecondary)
            }
        },
    )

    contactFor?.let { index ->
        val action = rule.actions.getOrNull(index)
        CallEditDialog(
            initialPhone = "",
            initialName = "",
            initialAutoDial = action?.callAutoDial() ?: false,
            onDismiss = { contactFor = null },
            onSave = { phone, name, autoDial ->
                onPickContact(index, phone, name, autoDial)
                contactFor = null
            },
            showAutoDial = action?.kind == "call",
        )
    }
}

@Composable
private fun UnresolvedRow(text: String, button: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
        button()
    }
}

@Composable
private fun PlacePickButton(places: List<PlaceEntity>, enabled: Boolean, onPick: (PlaceEntity) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) {
            Text(stringResource(R.string.automation_import_pick_place) + " ▾", color = TextPrimary, fontSize = 14.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FixedTextSize {
                if (places.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.automation_trigger_type_place_empty_hint), fontSize = 14.sp, color = TextSecondary)
                        },
                        onClick = { expanded = false },
                    )
                }
                places.forEach { place ->
                    DropdownMenuItem(
                        // Coordinates tell apart two places with the same name.
                        text = {
                            Column {
                                Text(place.name, fontSize = 14.sp)
                                Text(
                                    String.format(Locale.US, "%.5f, %.5f", place.lat, place.lon),
                                    fontSize = 14.sp, color = TextSecondary,
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onPick(place)
                        },
                    )
                }
            }
        }
    }
}
