package com.bydmate.app.ui.automation

import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bydmate.app.R
import com.bydmate.app.data.automation.AutomationEngine
import com.bydmate.app.data.local.entity.ActionDef
import com.bydmate.app.data.local.entity.PlaceEntity
import com.bydmate.app.data.local.entity.TriggerDef
import com.bydmate.app.data.vehicle.RearSeat
import com.bydmate.app.ui.components.AppAlertDialog
import com.bydmate.app.ui.components.TextButton
import com.bydmate.app.ui.components.appTile
import com.bydmate.app.ui.design.AccentGreen
import com.bydmate.app.ui.design.FixedTextSize
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.TextPrimary
import com.bydmate.app.ui.design.TextSecondary
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.openOverlayPermissionOrToast
import com.bydmate.app.util.appLocalizedContext

// --- Catalog Dropdown (with category headers) ---

/**
 * Which category headers start open when the catalog is opened: only the one holding the
 * current pick, so the list opens as a short table of contents instead of a page the driver
 * has to scroll through. Nothing matches on a free-typed or empty selection — then every
 * category starts collapsed. Pure, so the rule is testable without a UI.
 */
internal fun expandedCategoriesFor(
    selected: String,
    items: List<String>,
    categories: List<String>,
): Set<String> {
    val index = items.indexOf(selected)
    if (index < 0 || index >= categories.size) return emptySet()
    return setOf(categories[index])
}

/**
 * The catalog of parameters or car commands, grouped by category; 48dp, 16sp items. An empty
 * [selected] shows [placeholder] instead, outlined orange when [highlight].
 */
@Composable
internal fun CatalogDropdown(
    selected: String,
    items: List<String>,
    categories: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    highlight: Boolean = false,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    // Rebuilt on every open: the driver always starts from the category of the current pick.
    val openCategories = remember(expanded, selected) {
        mutableStateMapOf<String, Boolean>().apply {
            expandedCategoriesFor(selected, items, categories).forEach { put(it, true) }
        }
    }
    Box(modifier = modifier.minimumInteractiveComponentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FIELD_HEIGHT)
                .appTile(needs = highlight)
                .clickable { expanded = true }
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                selected.ifEmpty { placeholder },
                fontSize = EDITOR_TEXT, color = if (selected.isEmpty()) TextSecondary else TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Icon(Icons.Outlined.KeyboardArrowDown, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxHeight(0.6f)
        ) {
            FixedTextSize {
                var lastCat = ""
                items.forEachIndexed { idx, item ->
                    val cat = categories[idx]
                    if (cat != lastCat) {
                        lastCat = cat
                        val open = openCategories[cat] == true
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (open) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        null, tint = AccentGreen, modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(cat, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                }
                            },
                            onClick = { openCategories[cat] = !open }
                        )
                    }
                    if (openCategories[cat] == true) {
                        DropdownMenuItem(
                            text = { Text(item, fontSize = EDITOR_TEXT, modifier = Modifier.padding(start = 28.dp)) },
                            onClick = { expanded = false; onSelect(idx) }
                        )
                    }
                }
            }
        }
    }
}

// --- «Добавить действие» ---

/** One tile of the action picker: its label and the action it adds. */
internal class PickerTile(val label: String, val needsOverlay: Boolean = false, val make: (Context) -> ActionDef)

private class PickerSection(val name: String, val tiles: List<PickerTile>)

/** Rear seats whose heat this car reports (#327), for the editor's catalog; none outside the editor. */
internal val LocalRearSeats = compositionLocalOf { emptySet<RearSeat>() }

/** Steering wheel heat level count reported by the car (0, 3 or 5) (#408); 0 defaults the editor to 1..3. */
internal val LocalSteeringHeatLevels = compositionLocalOf { 0 }

/** The section the picker opened on last time: it opens there again. */
private object ActionPickerMemory {
    var section = 0
}

/** The car's catalog sections ([catalogSections]), then messages, apps, screen, system and waits. */
@Composable
private fun pickerSections(): List<PickerSection> {
    val context = LocalContext.current
    val lc = context.appLocalizedContext()
    val rearSeats = LocalRearSeats.current
    return remember(lc, rearSeats) {
        val catalog = catalogSections(lc, rearSeats).map { (cat, entries) ->
            PickerSection(lc.getString(cat), entries.map { entry -> PickerTile(entry.label) { entry.make(it) } })
        }
        catalog + listOf(
            PickerSection(lc.getString(R.string.auto_ui_section_messages), listOf(
                PickerTile(lc.getString(R.string.automation_action_notification), needsOverlay = true) { newNotificationAction(it) },
            )),
            PickerSection(lc.getString(R.string.auto_ui_section_apps), listOf(
                PickerTile(lc.getString(R.string.automation_action_app_launch)) { newAppLaunchAction(it) },
                PickerTile(lc.getString(R.string.automation_action_app_close)) { newAppCloseAction(it) },
                PickerTile(lc.getString(R.string.automation_action_yandex_music)) { newYandexMusicAction(it) },
                PickerTile(lc.getString(R.string.yamusic_car_name)) { newYamusicCarAction(it) }, // fork: yamusic_car
                PickerTile(lc.getString(R.string.automation_action_media_play)) { newMediaKeyAction(it, "play") },
                PickerTile(lc.getString(R.string.automation_action_media_pause)) { newMediaKeyAction(it, "pause") },
                PickerTile(lc.getString(R.string.automation_action_media_play_pause)) { newMediaKeyAction(it, "play_pause") },
                PickerTile(lc.getString(R.string.automation_action_call)) { newCallAction(it) },
                PickerTile(lc.getString(R.string.automation_action_navigate)) { newNavigateAction(it) },
                PickerTile(lc.getString(R.string.automation_action_url)) { newUrlAction(it) },
            )),
            PickerSection(lc.getString(R.string.auto_ui_section_system), listOf(
                PickerTile(lc.getString(R.string.automation_action_sentry)) { newSentryAction(it) },
                PickerTile(lc.getString(R.string.automation_action_hotspot)) { newHotspotAction(it) },
                PickerTile(lc.getString(R.string.automation_action_screen_off)) { newScreenAction(it, on = false) },
                PickerTile(lc.getString(R.string.automation_action_screen_on)) { newScreenAction(it, on = true) },
                PickerTile(lc.getString(R.string.automation_action_media_volume)) { newMediaVolumeAction(it) },
                PickerTile(lc.getString(R.string.automation_action_go_back)) { newGoBackAction(it) },
                PickerTile(lc.getString(R.string.widget_button_icon_home)) { newGoHomeAction(it) },
            )),
            PickerSection(lc.getString(R.string.auto_ui_wait), DELAY_OPTION_MS.map { ms ->
                PickerTile(lc.getString(R.string.auto_ui_act_wait, durationText(ms, lc))) { delayAction(ms, it) }
            }),
        )
    }
}

/** «+ Добавить действие»: opens the picker; outlined orange while the rule has no action. */
@Composable
internal fun AddActionButton(
    highlight: Boolean,
    modifier: Modifier = Modifier,
    onAdd: (ActionDef) -> Unit,
) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var showOverlayPrompt by remember { mutableStateOf(false) }

    AddRowButton(stringResource(R.string.automation_add_action_button).removePrefix("+ ").removePrefix("+"), highlight, modifier) {
        picking = true
    }

    if (picking) {
        ActionPickerDialog(
            onPick = { tile ->
                picking = false
                onAdd(tile.make(context))
                if (tile.needsOverlay && !android.provider.Settings.canDrawOverlays(context)) {
                    showOverlayPrompt = true
                }
            },
            onDismiss = { picking = false },
        )
    }

    if (showOverlayPrompt) {
        AppAlertDialog(
            onDismissRequest = { showOverlayPrompt = false },
            title = stringResource(R.string.automation_overlay_permission_title),
            text = {
                Text(
                    stringResource(R.string.automation_overlay_permission_text),
                    fontSize = EDITOR_TEXT,
                    color = TextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showOverlayPrompt = false
                    context.openOverlayPermissionOrToast()
                }) {
                    Text(stringResource(R.string.automation_overlay_open_settings), color = AccentGreen, fontSize = EDITOR_TEXT)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayPrompt = false }) {
                    Text(stringResource(R.string.automation_overlay_later), color = TextSecondary, fontSize = EDITOR_TEXT)
                }
            }
        )
    }
}

/** «+ Добавить условие / действие»: a row across the column with a plus. */
@Composable
private fun AddRowButton(label: String, highlight: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalGr.current
    GrButton(Icons.Outlined.Add, label, onClick, modifier.fillMaxWidth().height(MIN_TOUCH), on = highlight, accent = if (highlight) p.fuel else p.highlight)
}

/**
 * «Добавить действие»: sections on the left, the section's actions as large tiles on the right.
 * A tap on a tile adds the action and closes the window; it opens on the section used last.
 */
@Composable
internal fun ActionPickerDialog(onPick: (PickerTile) -> Unit, onDismiss: () -> Unit) {
    val sections = pickerSections()
    var section by remember { mutableStateOf(ActionPickerMemory.section.coerceIn(0, sections.lastIndex)) }
    GrWindow(R.drawable.gr_ic_bolt, stringResource(R.string.auto_ui_add_action_title), onDismiss) {
        val gap = Arrangement.spacedBy(px(GR_GAP))
        Row(Modifier.fillMaxHeight(), Arrangement.spacedBy(px(28))) {
            LazyColumn(Modifier.width(px(560)).fillMaxHeight(), verticalArrangement = gap) {
                itemsIndexed(sections) { i, s ->
                    GrOption(s.name, i == section, {
                        section = i
                        ActionPickerMemory.section = i
                    }, Modifier.fillMaxWidth().height(px(PICKER_ROW)))
                }
            }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = gap, verticalArrangement = gap) {
                items(sections[section].tiles) { GrOption(it.label, false, { onPick(it) }, Modifier.height(px(PICKER_ROW))) }
            }
        }
    }
}

private const val PICKER_ROW = 104

// --- «Добавить условие» ---

/** «+ Добавить условие»: a list of condition kinds; outlined orange while the rule has none. */
@Composable
internal fun AddTriggerButton(
    places: List<PlaceEntity>,
    highlight: Boolean,
    modifier: Modifier = Modifier,
    onAdd: (TriggerDef) -> Unit,
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    Box(modifier) {
        AddRowButton(stringResource(R.string.automation_add_condition_button).removePrefix("+ ").removePrefix("+"), highlight) {
            menuExpanded = true
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            FixedTextSize {
                fun add(t: TriggerDef) {
                    menuExpanded = false
                    onAdd(t)
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_param), fontSize = EDITOR_TEXT) },
                    onClick = { add(newParamTrigger()) }
                )
                val firstPlace = places.firstOrNull()
                DropdownMenuItem(
                    text = {
                        if (firstPlace != null) {
                            Text(stringResource(R.string.automation_trigger_type_place), fontSize = EDITOR_TEXT)
                        } else {
                            Column {
                                Text(stringResource(R.string.automation_trigger_type_place), fontSize = EDITOR_TEXT, color = TextSecondary)
                                Text(stringResource(R.string.automation_trigger_type_place_empty_hint), fontSize = 14.sp, color = TextSecondary)
                            }
                        }
                    },
                    onClick = { if (firstPlace != null) add(newPlaceTrigger(firstPlace, context)) },
                    enabled = firstPlace != null
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_time_of_day), fontSize = EDITOR_TEXT) },
                    onClick = { add(newTimeOfDayTrigger(context)) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_schedule), fontSize = EDITOR_TEXT) },
                    onClick = { add(newScheduleTrigger()) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.auto_ui_trigger_once), fontSize = EDITOR_TEXT) },
                    onClick = { add(newOneShotTrigger(context)) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_service_start), fontSize = EDITOR_TEXT) },
                    onClick = { add(newServiceStartTrigger(context)) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_internet), fontSize = EDITOR_TEXT) },
                    onClick = { add(newNetworkAvailableTrigger(context)) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_steering_key), fontSize = EDITOR_TEXT) },
                    onClick = { add(newSteeringKeyTrigger(0)) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_bt_connected), fontSize = EDITOR_TEXT) },
                    onClick = { add(newBluetoothTrigger(AutomationEngine.TRIGGER_KIND_BT_CONNECTED)) }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.automation_trigger_type_bt_disconnected), fontSize = EDITOR_TEXT) },
                    onClick = { add(newBluetoothTrigger(AutomationEngine.TRIGGER_KIND_BT_DISCONNECTED)) }
                )
            }
        }
    }
}

/** How long a note at the bottom of the tab stays. */
internal const val MESSAGE_SHOW_MS = 4_000L

/** A short note at the bottom of the screen: info icon and one or two lines of text. */
@Composable
internal fun MessagePill(text: String, modifier: Modifier = Modifier) {
    val p = LocalGr.current
    Row(
        modifier.padding(px(48)).widthIn(max = px(1440)).grCard(p, GR_TILE_R).padding(horizontal = px(40), vertical = px(24)),
        Arrangement.spacedBy(px(24)), Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = p.fuel, modifier = Modifier.size(px(44)))
        GrBody(text)
    }
}
