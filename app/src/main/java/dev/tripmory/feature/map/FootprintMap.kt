package dev.tripmory.feature.map

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.MultiPointItem
import com.amap.api.maps.model.MultiPointOverlayOptions
import com.amap.api.maps.model.PolylineOptions
import dev.tripmory.R
import dev.tripmory.core.domain.geo.Wgs84ToGcj02
import dev.tripmory.core.domain.map.FootprintTrip
import java.util.Locale

@Composable
fun FootprintMap(
    trips: List<FootprintTrip>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var aMap by remember { mutableStateOf<AMap?>(null) }
    var failed by remember { mutableStateOf(false) }

    if (failed) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.map_render_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            try {
                    MapView(ctx).also { view ->
                        view.onCreate(null)
                        mapView = view
                        aMap = view.map
                    }
                } catch (_: Throwable) {
                    failed = true
                    View(ctx)
                }
            },
        )

        DisposableEffect(lifecycleOwner, mapView) {
            val view = mapView
            if (view == null) {
                onDispose { }
            } else {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> view.onResume()
                        Lifecycle.Event.ON_PAUSE -> view.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    view.onResume()
                }
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    view.onPause()
                    view.onDestroy()
                }
            }
        }

        LaunchedEffect(aMap, trips) {
            val map = aMap ?: return@LaunchedEffect
            try {
            map.setMyLocationEnabled(false)
            map.uiSettings.apply {
                setMyLocationButtonEnabled(false)
                setZoomControlsEnabled(false)
                setCompassEnabled(true)
                setScaleControlsEnabled(true)
            }
            map.clear()

            val routeColor = Color(0x99B3261E).toArgb()
            val allLatLngs = mutableListOf<LatLng>()
            trips.forEach { trip ->
                val latLngs = trip.points.map { point ->
                    val converted = Wgs84ToGcj02.convert(point.latitude, point.longitude)
                    LatLng(converted.latitude, converted.longitude)
                }
                allLatLngs += latLngs
                if (latLngs.size >= 2) {
                    map.addPolyline(
                        PolylineOptions()
                            .addAll(latLngs)
                            .color(routeColor)
                            .width(8f),
                    )
                }
            }

            if (allLatLngs.isNotEmpty()) {
                val items = allLatLngs.map { MultiPointItem(it) }
                val options = MultiPointOverlayOptions()
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                    .anchor(0.5f, 1.0f)
                options.setMultiPointItems(items)
                map.addMultiPointOverlay(options)?.setItems(items)

                val distinctPoints = allLatLngs.distinctBy { latLng ->
                    String.format(Locale.ROOT, "%.7f,%.7f", latLng.latitude, latLng.longitude)
                }
                if (distinctPoints.size == 1) {
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(distinctPoints.first(), 12f))
                } else {
                    val builder = LatLngBounds.builder()
                    distinctPoints.forEach(builder::include)
                    map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 72))
                }
            }
        } catch (_: Throwable) {
            failed = true
        }
    }
}
