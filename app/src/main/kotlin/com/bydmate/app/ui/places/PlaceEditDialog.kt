package com.bydmate.app.ui.places

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.data.local.entity.PlaceEntity
import com.bydmate.app.data.repository.parseNumericSetting
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrField
import com.bydmate.app.ui.design.GrOption
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.px
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

/**
 * Parse a coordinate the user sees. The text fields are seeded/updated with the device-locale
 * format ("%.6f"), which yields a comma decimal separator in ru/be ("52,069746"); a bare
 * toDoubleOrNull() returns null on the comma, so both validation and the map re-centre would fail.
 * Normalise the comma to a dot first (same fix as ChargeEditDialog / parseNumericSetting).
 */
internal fun parseCoordinate(text: String): Double? = text.parseNumericSetting()

@Composable
fun PlaceEditDialog(
    initial: PlaceEntity?,
    onDismiss: () -> Unit,
    onSave: (id: Long?, name: String, lat: Double, lon: Double, radiusM: Int) -> Unit
) {
    var nameText by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var latText by rememberSaveable { mutableStateOf(if (initial != null) initial.lat.toString() else "") }
    var lonText by rememberSaveable { mutableStateOf(if (initial != null) initial.lon.toString() else "") }
    var radiusText by rememberSaveable { mutableStateOf(initial?.radiusM?.toString() ?: "50") }

    // Observe live GPS location from TrackingService
    val lastLocation by TrackingService.lastLocation.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Resolve current GPS location: TrackingService → LocationManager → 深圳 fallback
    val currentLocation = remember { mutableStateOf<Pair<Double, Double>?>(null) }

    // Update when TrackingService provides a fix
    LaunchedEffect(lastLocation) {
        lastLocation?.let { currentLocation.value = it.latitude to it.longitude }
    }

    // If no live location, try Android LocationManager once
    LaunchedEffect(Unit) {
        if (currentLocation.value == null) {
            val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
            for (p in listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER)) {
                try {
                    @Suppress("MissingPermission")
                    val loc = lm.getLastKnownLocation(p)
                    if (loc != null) {
                        currentLocation.value = loc.latitude to loc.longitude
                        break
                    }
                } catch (_: SecurityException) { }
            }
        }
    }

    // Seed text fields once when location becomes available
    val loc = currentLocation.value
    // No GPS fix yet: open the map on Almaty.
    val fbLat = loc?.first ?: 43.2380
    val fbLon = loc?.second ?: 76.9450
    LaunchedEffect(loc) {
        if (initial == null && latText.isEmpty() && lonText.isEmpty() && loc != null) {
            latText = "%.6f".format(loc.first)
            lonText = "%.6f".format(loc.second)
        }
    }

    // Validation
    val nameValid = nameText.trim().isNotBlank() && nameText.trim().length <= 40
    val latValue = parseCoordinate(latText)
    val latValid = latValue != null && latValue in -90.0..90.0
    val lonValue = parseCoordinate(lonText)
    val lonValid = lonValue != null && lonValue in -180.0..180.0
    val radiusValid = radiusText.toIntOrNull() != null
    val canSave = nameValid && latValid && lonValid && radiusValid

    // Effective map coords (fallback to GPS location when text fields are unparseable).
    // Keep parseCoordinate so comma decimals (e.g. "55,75") still work, like the rest of this dialog.
    val effLat = parseCoordinate(latText) ?: fbLat
    val effLon = parseCoordinate(lonText) ?: fbLon
    val effR = radiusText.toIntOrNull()?.coerceIn(20, 500) ?: 50

    val title = stringResource(if (initial == null) R.string.place_edit_dialog_title_new else R.string.place_edit_dialog_title_edit)
    GrWindow(R.drawable.gr_ic_pin, title, onDismiss, dismissOutside = false) {
        Row(Modifier.fillMaxHeight(), Arrangement.spacedBy(px(28))) {
            // A tap on the map sets the point.
            PlacePickerMap(
                effLat, effLon, effR,
                onPick = { lat, lon ->
                    latText = "%.6f".format(lat)
                    lonText = "%.6f".format(lon)
                },
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(px(GR_TILE_R))),
            )
            Column(Modifier.width(px(FIELDS_W)).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(px(20))) {
                val field = Modifier.fillMaxWidth()
                val number = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                GrField(
                    nameText, { if (it.length <= NAME_MAX) nameText = it }, field, stringResource(R.string.place_edit_name_label),
                    bad = nameText.isNotEmpty() && !nameValid,
                )
                GrField(latText, { latText = it }, field, stringResource(R.string.place_edit_lat_label), bad = latText.isNotEmpty() && !latValid, number)
                GrField(lonText, { lonText = it }, field, stringResource(R.string.place_edit_lon_label), bad = lonText.isNotEmpty() && !lonValid, number)
                GrField(
                    radiusText, { radiusText = it }, field, stringResource(R.string.place_edit_radius_label), bad = radiusText.isNotEmpty() && !radiusValid,
                    KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                GrOption(
                    stringResource(R.string.charges_edit_save_button), true,
                    {
                        val raw = radiusText.toInt()
                        if (raw < 20) Toast.makeText(context, context.getString(R.string.place_edit_error_min_radius), Toast.LENGTH_SHORT).show()
                        onSave(initial?.id, nameText.trim(), latValue!!, lonValue!!, raw.coerceIn(20, 500))
                    },
                    Modifier.fillMaxWidth().height(px(GR_BUTTON_H)), canSave,
                )
            }
        }
    }
}

private const val FIELDS_W = 760
private const val NAME_MAX = 40

@Composable
private fun PlacePickerMap(
    lat: Double,
    lon: Double,
    radiusM: Int,
    onPick: (Double, Double) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(
                org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER
            )
            controller.setZoom(16.0)
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()

            val center = GeoPoint(lat, lon)

            // Tap handler: OpenStreetMap tiles are WGS-84, the same as the stored place.
            val receiver = object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    onPick(p.latitude, p.longitude)
                    return true
                }
                override fun longPressHelper(p: GeoPoint): Boolean = false
            }
            map.overlays.add(MapEventsOverlay(receiver))

            // Radius ring (polygon approximation of a circle)
            if (radiusM > 0) {
                val circle = Polygon().apply {
                    points = Polygon.pointsAsCircle(center, radiusM.toDouble())
                    fillPaint.color = android.graphics.Color.argb(60, 64, 220, 120)
                    outlinePaint.color = android.graphics.Color.argb(180, 64, 220, 120)
                    outlinePaint.strokeWidth = 3f
                    outlinePaint.isAntiAlias = true
                }
                map.overlays.add(circle)
            }

            // Marker at current point
            val marker = Marker(map).apply {
                position = center
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = null
                setInfoWindow(null)
            }
            map.overlays.add(marker)

            // Re-centre whenever lat/lon change
            map.controller.setCenter(center)
            map.invalidate()
        }
    )
}
