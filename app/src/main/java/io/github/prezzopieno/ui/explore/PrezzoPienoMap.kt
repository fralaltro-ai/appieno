package io.github.prezzopieno.ui.explore

import android.view.ViewGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.prezzopieno.domain.model.PriceTier
import io.github.prezzopieno.domain.model.StationWithPrice
import io.github.prezzopieno.ui.components.Formatters
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val SOURCE_ID = "stations-source"
private const val LAYER_CLUSTERS = "clusters-layer"
private const val LAYER_CLUSTER_COUNT = "cluster-count-layer"
private const val LAYER_STATION_CIRCLE = "station-circle-layer"
private const val LAYER_STATION_LABEL = "station-label-layer"

private const val STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val STYLE_DARK = "https://tiles.openfreemap.org/styles/fiord"

@Composable
fun PrezzoPienoMap(
    stations: List<StationWithPrice>,
    targetCenter: MapCenter,
    moveCameraToken: Int,
    onStationClick: (Long) -> Unit,
    onCameraIdle: (lat: Double, lon: Double, zoom: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()
    val styleUrl = if (isDark) STYLE_DARK else STYLE_LIGHT

    remember {
        MapLibre.getInstance(context.applicationContext)
        true
    }

    val mapView = remember {
        MapView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapLibreMap, styleUrl) {
        val map = mapLibreMap ?: return@LaunchedEffect
        styleReady = false
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            setupStationLayers(style, isDark)
            styleReady = true
            updateStationsGeoJson(style, stations)
        }
    }

    LaunchedEffect(mapLibreMap, styleReady, stations) {
        if (!styleReady) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        updateStationsGeoJson(style, stations)
    }

    LaunchedEffect(mapLibreMap, moveCameraToken) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (moveCameraToken > 0) {
            val pos = CameraPosition.Builder()
                .target(LatLng(targetCenter.lat, targetCenter.lon))
                .zoom(targetCenter.zoom)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 450)
        }
    }

    AndroidView(
        factory = {
            mapView.getMapAsync { map ->
                mapLibreMap = map
                map.uiSettings.isAttributionEnabled = true
                map.uiSettings.isLogoEnabled = false
                map.uiSettings.isRotateGesturesEnabled = false
                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(targetCenter.lat, targetCenter.lon))
                    .zoom(targetCenter.zoom)
                    .build()

                map.addOnCameraIdleListener {
                    val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                    onCameraIdle(target.latitude, target.longitude, map.cameraPosition.zoom)
                }

                map.addOnMapClickListener { point ->
                    val screenPoint = map.projection.toScreenLocation(point)
                    val stationFeatures = map.queryRenderedFeatures(
                        screenPoint,
                        LAYER_STATION_LABEL,
                        LAYER_STATION_CIRCLE
                    )
                    if (stationFeatures.isNotEmpty()) {
                        val id = stationFeatures.first().getNumberProperty("id")?.toLong()
                        if (id != null) {
                            onStationClick(id)
                            return@addOnMapClickListener true
                        }
                    }

                    val clusterFeatures = map.queryRenderedFeatures(screenPoint, LAYER_CLUSTERS)
                    if (clusterFeatures.isNotEmpty()) {
                        val nextZoom = (map.cameraPosition.zoom + 2.0).coerceAtMost(17.0)
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(point, nextZoom), 300)
                        return@addOnMapClickListener true
                    }
                    false
                }
            }
            mapView
        },
        modifier = modifier
    )
}

private fun setupStationLayers(style: Style, isDark: Boolean) {
    if (style.getSource(SOURCE_ID) == null) {
        val options = GeoJsonOptions()
            .withCluster(true)
            .withClusterMaxZoom(12)
            .withClusterRadius(42)
        style.addSource(GeoJsonSource(SOURCE_ID, FeatureCollection.fromFeatures(emptyArray()), options))
    }

    if (style.getLayer(LAYER_CLUSTERS) == null) {
        style.addLayer(
            CircleLayer(LAYER_CLUSTERS, SOURCE_ID).apply {
                setFilter(Expression.has("point_count"))
                setProperties(
                    PropertyFactory.circleColor(if (isDark) "#4DA8C9" else "#0F5C78"),
                    PropertyFactory.circleRadius(
                        Expression.step(
                            Expression.get("point_count"),
                            Expression.literal(16f),
                            Expression.stop(10, 20f),
                            Expression.stop(30, 25f)
                        )
                    ),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2f)
                )
            }
        )
    }

    if (style.getLayer(LAYER_CLUSTER_COUNT) == null) {
        style.addLayer(
            SymbolLayer(LAYER_CLUSTER_COUNT, SOURCE_ID).apply {
                setFilter(Expression.has("point_count"))
                setProperties(
                    PropertyFactory.textField(Expression.get("point_count_abbreviated")),
                    PropertyFactory.textSize(12f),
                    PropertyFactory.textColor(if (isDark) "#082029" else "#FFFFFF"),
                    PropertyFactory.textIgnorePlacement(true),
                    PropertyFactory.textAllowOverlap(true)
                )
            }
        )
    }

    if (style.getLayer(LAYER_STATION_CIRCLE) == null) {
        style.addLayer(
            CircleLayer(LAYER_STATION_CIRCLE, SOURCE_ID).apply {
                setFilter(Expression.not(Expression.has("point_count")))
                setProperties(
                    PropertyFactory.circleColor(
                        Expression.match(
                            Expression.get("tier"),
                            Expression.literal("CHEAP"), Expression.color(0xFF1E8E5A.toInt()),
                            Expression.literal("EXPENSIVE"), Expression.color(0xFFC84336.toInt()),
                            Expression.color(0xFFC9820B.toInt())
                        )
                    ),
                    PropertyFactory.circleRadius(18f),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2f)
                )
            }
        )
    }

    if (style.getLayer(LAYER_STATION_LABEL) == null) {
        style.addLayer(
            SymbolLayer(LAYER_STATION_LABEL, SOURCE_ID).apply {
                setFilter(Expression.not(Expression.has("point_count")))
                setProperties(
                    PropertyFactory.textField(Expression.get("priceLabel")),
                    PropertyFactory.textSize(10.5f),
                    PropertyFactory.textColor("#FFFFFF"),
                    PropertyFactory.textHaloColor("#141619"),
                    PropertyFactory.textHaloWidth(0.5f),
                    PropertyFactory.textAllowOverlap(true),
                    PropertyFactory.textIgnorePlacement(true)
                )
            }
        )
    }
}

private fun updateStationsGeoJson(style: Style, stations: List<StationWithPrice>) {
    val source = style.getSourceAs<GeoJsonSource>(SOURCE_ID) ?: return
    val features = stations.map { item ->
        val feature = Feature.fromGeometry(
            Point.fromLngLat(item.station.lon, item.station.lat)
        )
        feature.addNumberProperty("id", item.station.idImpianto)
        feature.addStringProperty("priceLabel", Formatters.formatPricePlain(item.selectedPrice.price))
        feature.addStringProperty(
            "tier",
            when (item.priceTier) {
                PriceTier.CHEAP -> "CHEAP"
                PriceTier.MEDIUM -> "MEDIUM"
                PriceTier.EXPENSIVE -> "EXPENSIVE"
            }
        )
        feature
    }
    source.setGeoJson(FeatureCollection.fromFeatures(features))
}
