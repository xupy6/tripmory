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
import com.amap.api.maps.ExceptionLogger
import com.amap.api.maps.MapView
import com.amap.api.maps.MapsInitializer
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.maps.model.MultiPointItem
import com.amap.api.maps.model.MultiPointOverlayOptions
import com.amap.api.maps.model.PolylineOptions
import dev.tripmory.R
import dev.tripmory.core.domain.geo.Wgs84ToGcj02
import dev.tripmory.core.domain.map.FootprintTrip
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Draws only real-GPS points from the current trips. The AMap MapView is
 * created once (remembered), resumed only after it is attached and the screen
 * is resumed, and its internal errors are surfaced in the debug diagnostic
 * line while the map is being validated on real devices.
 */
@Composable
fun FootprintMap(
    trips: List<FootprintTrip>,
    modifier: Modifier = Modifier,
    onDebugInfo: (String) -> Unit = {},
    focusPlaceGroupId: String? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapViewResult = remember {
        runCatching {
            MapView(context).apply { onCreate(null) }
        }
    }
    val mapView = mapViewResult.getOrNull()
    val aMap = remember(mapView) { mapView?.let { runCatching { it.map }.getOrNull() } }

    val routeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f).toArgb()
    var mapLoaded by remember { mutableStateOf(false) }
    var viewState by remember { mutableStateOf("view=0x0 attached=false") }
    var exceptionText by remember { mutableStateOf<String?>(null) }
    val rawException = remember { AtomicReference<String?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val view = mapView
        if (view == null) {
            onDispose { }
        } else {
            var resumed = false
            fun startIfReady() {
                if (!resumed && view.isAttachedToWindow &&
                    lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                ) {
                    view.onResume()
                    resumed = true
                }
            }
            val attachListener = object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(attachedView: View) {
                    startIfReady()
                }

                override fun onViewDetachedFromWindow(detachedView: View) {
                    if (resumed) {
                        view.onPause()
                        resumed = false
                    }
                }
            }
            view.addOnAttachStateChangeListener(attachListener)
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> startIfReady()
                    Lifecycle.Event.ON_PAUSE -> {
                        if (resumed) {
                            view.onPause()
                            resumed = false
                        }
                    }

                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            startIfReady()
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view.removeOnAttachStateChangeListener(attachListener)
                if (resumed) {
                    view.onPause()
                    resumed = false
                }
                view.onDestroy()
            }
        }
    }

    if (mapView != null) {
        DisposableEffect(mapView) {
            val listener = View.OnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
                viewState = "view=${right - left}x${bottom - top} attached=${mapView.isAttachedToWindow}"
            }
            mapView.addOnLayoutChangeListener(listener)
            viewState = "view=${mapView.width}x${mapView.height} attached=${mapView.isAttachedToWindow}"
            onDispose { mapView.removeOnLayoutChangeListener(listener) }
        }
    }

    DisposableEffect(aMap) {
        val map = aMap
        map?.setOnMapLoadedListener { mapLoaded = true }
        onDispose { map?.setOnMapLoadedListener(null) }
    }

    DisposableEffect(Unit) {
        val logger = object : ExceptionLogger {
            override fun onException(throwable: Throwable) {
                rawException.set(
                    "${throwable.javaClass.simpleName}: ${throwable.message?.take(120)}",
                )
            }

            override fun onDownloaderException(code: Int, message: Int) {
                rawException.set("download $code/$message")
            }
        }
        MapsInitializer.setExceptionLogger(logger)
        onDispose { MapsInitializer.setExceptionLogger(null) }
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(500)
            exceptionText = rawException.get()
        }
    }

    val debugInfo = buildString {
        append("build=m2.12-mapdiag")
        append(" sdk=").append(runCatching { MapsInitializer.getVersion() }.getOrDefault("?"))
        append(' ').append(viewState)
        append(" loaded=").append(mapLoaded)
        exceptionText?.takeIf { it.isNotBlank() }?.let { append(" err=").append(it) }
    }
    LaunchedEffect(debugInfo) { onDebugInfo(debugInfo) }

    if (mapView == null) {
        val creationError = mapViewResult.exceptionOrNull()?.let {
            "${it.javaClass.simpleName}: ${it.message?.take(120)}"
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.map_render_failed) +
                    (creationError?.let { "\n$it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
    )

    LaunchedEffect(aMap, trips, focusPlaceGroupId, routeColor) {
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

            val allLatLngs = mutableListOf<LatLng>()
            val focusLatLngs = mutableListOf<LatLng>()
            val focusPoint = if (focusPlaceGroupId != null) {
                trips.asSequence()
                    .flatMap { it.points.asSequence() }
                    .firstOrNull { it.placeGroupId == focusPlaceGroupId }
            } else {
                null
            }
            trips.forEach { trip ->
                val latLngs = trip.points.map { point ->
                    val converted = Wgs84ToGcj02.convert(point.latitude, point.longitude)
                    LatLng(converted.latitude, converted.longitude)
                }
                allLatLngs += latLngs
                trip.points.forEachIndexed { index, point ->
                    if (focusPlaceGroupId != null && point.placeGroupId == focusPlaceGroupId) {
                        focusLatLngs += latLngs[index]
                    }
                }
                if (latLngs.size >= 2) {
                    map.addPolyline(
                        PolylineOptions()
                            .addAll(latLngs)
                            .color(routeColor)
                            .width(7f),
                    )
                }
            }

            if (allLatLngs.isNotEmpty()) {
                // Small custom dots mark every real GPS point; no default AMap pins.
                val dots = allLatLngs.map { MultiPointItem(it) }
                val dotOptions = MultiPointOverlayOptions()
                    .icon(PhotoMarkerRenderer.dot(context))
                    .anchor(0.5f, 0.5f)
                dotOptions.setMultiPointItems(dots)
                map.addMultiPointOverlay(dotOptions)?.setItems(dots)

                // One tasteful photo card per trip; the focused place gets a ringed card.
                trips.forEach { trip ->
                    val point = trip.points.firstOrNull() ?: return@forEach
                    val latLng = Wgs84ToGcj02.convert(point.latitude, point.longitude)
                    val thumbnail = PhotoMarkerRenderer.loadThumbnail(context, point.contentUri)
                    runCatching {
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(latLng.latitude, latLng.longitude))
                                .icon(PhotoMarkerRenderer.photoMarker(context, thumbnail, highlighted = false))
                                .anchor(0.5f, 1f)
                                .zIndex(1f),
                        )
                    }
                }
                if (focusPoint != null) {
                    val latLng = Wgs84ToGcj02.convert(focusPoint.latitude, focusPoint.longitude)
                    val thumbnail = PhotoMarkerRenderer.loadThumbnail(context, focusPoint.contentUri)
                    runCatching {
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(latLng.latitude, latLng.longitude))
                                .icon(PhotoMarkerRenderer.photoMarker(context, thumbnail, highlighted = true))
                                .anchor(0.5f, 1f)
                                .zIndex(3f),
                        )
                    }
                }

                val targetPoints = focusLatLngs.ifEmpty { allLatLngs }
                val distinctPoints = targetPoints.distinctBy { latLng ->
                    String.format(Locale.ROOT, "%.7f,%.7f", latLng.latitude, latLng.longitude)
                }
                if (distinctPoints.size == 1) {
                    map.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            distinctPoints.first(),
                            if (focusLatLngs.isNotEmpty()) 14f else 12f,
                        ),
                    )
                } else {
                    val builder = LatLngBounds.builder()
                    distinctPoints.forEach(builder::include)
                    map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 72))
                }
            }
        } catch (throwable: Throwable) {
            rawException.set("render: ${throwable.javaClass.simpleName}: ${throwable.message?.take(120)}")
        }
    }
}
