package com.vezcerta.saudedigital.screens.unidades.componentes

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vezcerta.saudedigital.R
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point
import java.io.File

private const val MBTILES_FILE_NAME = "cidade.mbtiles"
private const val MBTILES_PATH_PLACEHOLDER = "__MBTILES_PATH__"
private const val MARKER_IMAGE_ID = "ubs-marker"
private const val MARKER_SOURCE_ID = "ubs-source"
private const val MARKER_LAYER_ID = "ubs-layer"

/**
 * Exibe um card com mapa vetorial MapLibre 100% offline e um pino no ponto informado.
 */
@Composable
fun OfflineMapCard(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier,
    zoom: Double = 16.5,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        if (LocalInspectionMode.current) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "Mapa Offline (Preview)", color = Color(0xFF475569))
            }
        } else {
            val mapView = rememberOfflineMapView(
                latitude = latitude,
                longitude = longitude,
                zoom = zoom,
            )
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { mapView },
            )
        }
    }
}

@Composable
private fun rememberOfflineMapView(
    latitude: Double,
    longitude: Double,
    zoom: Double,
): MapView {
    val context = LocalContext.current
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        val mapFile = carregarMapaRaw(context)
        val initialCamera = CameraPosition.Builder()
            .target(LatLng(latitude, longitude))
            .zoom(zoom)
            .build()
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true)
            .camera(initialCamera)

        MapView(context, options).apply {
            onCreate(null)
            getMapAsync { mapLibreMap ->
                mapLibreMap.moveCamera(CameraUpdateFactory.newCameraPosition(initialCamera))
                val styleJson = carregarEstiloOffline(context, mapFile.absolutePath)
                val styleBuilder = Style.Builder()
                    .fromJson(styleJson)
                    .registrarIconesMapa(context)
                mapLibreMap.setStyle(styleBuilder) { style ->
                    style.adicionarMarcador(context, latitude, longitude)
                    mapLibreMap.moveCamera(CameraUpdateFactory.newCameraPosition(initialCamera))
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        var destroyed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    if (!destroyed) {
                        destroyed = true
                        mapView.onDestroy()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!destroyed) {
                mapView.onPause()
                mapView.onStop()
                destroyed = true
                mapView.onDestroy()
            }
        }
    }

    return mapView
}

private fun carregarMapaRaw(context: Context): File {
    val destino = File(context.filesDir, MBTILES_FILE_NAME)
    if (!destino.exists() || destino.length() == 0L) {
        context.resources.openRawResource(R.raw.cidade).use { input ->
            destino.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }
    return destino
}

private fun carregarEstiloOffline(context: Context, mbtilesPath: String): String {
    return context.resources
        .openRawResource(R.raw.mapa_offline_style)
        .bufferedReader()
        .use { it.readText() }
        .replace(MBTILES_PATH_PLACEHOLDER, mbtilesPath)
}

private fun Style.adicionarMarcador(context: Context, latitude: Double, longitude: Double) {
    val drawable = ContextCompat.getDrawable(context, R.drawable.location)?.mutate()
    drawable?.let {
        it.setTint(android.graphics.Color.RED)
        val bitmap = it.toBitmap()
        addImage(MARKER_IMAGE_ID, bitmap)
    }

    val point = Point.fromLngLat(longitude, latitude)
    val geoJsonSource = GeoJsonSource(MARKER_SOURCE_ID, point)
    addSource(geoJsonSource)

    val symbolLayer = SymbolLayer(MARKER_LAYER_ID, MARKER_SOURCE_ID).apply {
        withProperties(
            PropertyFactory.iconImage(MARKER_IMAGE_ID),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
        )
    }
    addLayer(symbolLayer)
}