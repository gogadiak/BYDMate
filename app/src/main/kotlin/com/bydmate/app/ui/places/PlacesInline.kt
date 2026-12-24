package com.bydmate.app.ui.places

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.data.local.entity.PlaceEntity
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_GAP
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrIconButton
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px

/** The places rules can wait for: a tap edits one, the button adds one. */
@Composable
fun PlacesInlineContent(viewModel: PlacesViewModel = hiltViewModel()) {
    val places by viewModel.places.collectAsStateWithLifecycle()
    val usageCounts by viewModel.usageCounts.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Show Toast when deletion is blocked because place is in use.
    // The delete button is also disabled (inUse guard), so this branch is purely protective.
    LaunchedEffect(viewModel.deleteBlocked) {
        viewModel.deleteBlocked.collect { count ->
            Toast.makeText(
                context,
                context.getString(R.string.places_delete_blocked_message, count),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // null = not editing; non-null = editing that entity
    var editing by remember { mutableStateOf<PlaceEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Show dialog when editing an existing place or adding a new one
    if (editing != null) {
        PlaceEditDialog(
            initial = editing,
            onDismiss = { editing = null },
            onSave = { id, name, lat, lon, r ->
                viewModel.save(id, name, lat, lon, r)
                editing = null
            }
        )
    } else if (showAddDialog) {
        PlaceEditDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { id, name, lat, lon, r ->
                viewModel.save(id, name, lat, lon, r)
                showAddDialog = false
            }
        )
    }

    GrNote(stringResource(R.string.settings_places_inline_hint))
    if (places.isEmpty()) GrBody(stringResource(R.string.places_empty), Modifier.padding(vertical = px(24)), LocalGr.current.textSecondary)
    Column(Modifier.padding(vertical = px(20)).heightIn(max = px(LIST_H)).verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(GR_GAP))) {
        places.forEach { place -> PlaceRow(place, usageCounts[place.id] ?: 0, onEdit = { editing = place }, onDelete = { viewModel.delete(place) }) }
    }
    GrButton(Icons.Outlined.Add, stringResource(R.string.places_add_button), { showAddDialog = true }, Modifier.fillMaxWidth().height(px(GR_BUTTON_H)), on = true)
}

private const val LIST_H = 640

/** A place; one that rules use cannot be deleted. */
@Composable
private fun PlaceRow(place: PlaceEntity, usageCount: Int, onEdit: () -> Unit, onDelete: () -> Unit) =
    GrTile(on = false, onEdit, Modifier.fillMaxWidth(), arrangement = Arrangement.spacedBy(px(GR_GAP))) {
        Column(Modifier.weight(1f).padding(horizontal = px(26), vertical = px(16))) {
            GrBody(place.name, maxLines = 1)
            GrNote(stringResource(R.string.places_row_coords, place.lat, place.lon, place.radiusM))
            if (usageCount > 0) GrNote(stringResource(R.string.places_row_in_use, usageCount))
        }
        GrIconButton(
            Icons.Outlined.Delete, stringResource(R.string.places_delete_content_description), onDelete,
            Modifier.padding(end = px(16)).size(px(100), px(80)), enabled = usageCount == 0,
        )
    }
