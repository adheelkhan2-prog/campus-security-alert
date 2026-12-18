package com.safecampus.dut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

data class MapPin(
    val lat: Double,
    val lng: Double,
    val title: String,
    val snippet: String = "",
    val color: Color,
    val radiusMeters: Int = 0,
    val onClick: (() -> Unit)? = null,
)

/** An OpenStreetMap view (no API key needed) showing [pins], with shaded circles for alert areas. */
@Composable
fun OsmMap(pins: List<MapPin>, centerLat: Double, centerLng: Double, zoom: Double, modifier: Modifier = Modifier, myLocation: Pair<Double, Double>? = null) {
    if (LocalInspectionMode.current) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Text("Map") }
        return
    }
    val context = LocalContext.current
    val map = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            controller.setZoom(zoom)
            controller.setCenter(GeoPoint(centerLat, centerLng))
        }
    }
    DisposableEffect(map) {
        map.onResume()
        onDispose { map.onPause(); map.onDetach() }
    }
    AndroidView(factory = { map }, modifier = modifier, update = { view ->
        view.overlays.clear()
        pins.forEach { pin ->
            if (pin.radiusMeters > 0) {
                view.overlays.add(Polygon(view).apply {
                    points = Polygon.pointsAsCircle(GeoPoint(pin.lat, pin.lng), pin.radiusMeters.toDouble())
                    fillPaint.color = pin.color.copy(alpha = 0.18f).toArgb()
                    outlinePaint.color = pin.color.copy(alpha = 0.7f).toArgb()
                    outlinePaint.strokeWidth = 3f
                    setOnClickListener { _, _, _ -> false }
                })
            }
        }
        pins.forEach { pin ->
            view.overlays.add(Marker(view).apply {
                position = GeoPoint(pin.lat, pin.lng)
                title = pin.title
                snippet = pin.snippet
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon?.mutate()?.setTint(pin.color.toArgb())
                if (pin.onClick != null) setOnMarkerClickListener { m, _ ->
                    if (m.isInfoWindowShown) pin.onClick.invoke() else m.showInfoWindow()
                    true
                }
            })
        }
        myLocation?.let { (lat, lng) ->
            view.overlays.add(Marker(view).apply {
                position = GeoPoint(lat, lng)
                title = "You are here"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = android.graphics.drawable.ShapeDrawable(android.graphics.drawable.shapes.OvalShape()).apply {
                    intrinsicWidth = 44; intrinsicHeight = 44
                    paint.color = android.graphics.Color.rgb(58, 123, 213)
                }
            })
        }
        view.invalidate()
    })
}
