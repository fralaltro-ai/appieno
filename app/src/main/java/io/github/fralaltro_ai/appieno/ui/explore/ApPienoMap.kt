package io.github.fralaltro_ai.appieno.ui.explore

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.ViewGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val ROUTE_SOURCE_ID = "route-source"
private const val LAYER_ROUTE = "route-layer"

private const val SOURCE_ID = "stations-source"
private const val LAYER_CLUSTERS = "clusters-layer"
private const val LAYER_CLUSTER_COUNT = "cluster-count-layer"
private const val LAYER_STATION_PIN = "station-pin-layer"

private const val IMG_PILL_CHEAP = "pill-cheap"
private const val IMG_PILL_MEDIUM = "pill-medium"
private const val IMG_PILL_EXPENSIVE = "pill-expensive"

private const val OPENFREEMAP_FONT = "Noto Sans Regular"
private const val STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val STYLE_DARK = "https://tiles.openfreemap.org/styles/fiord"

@Composable
fun ApPienoMap(
    stations: List<StationWithPrice>,
    targetCenter: MapCenter,
    moveCameraToken: Int,
    onStationClick: (Long) -> Unit,
    onCameraIdle: (lat: Double, lon: Double, zoom: Double) -> Unit,
    modifier: Modifier = Modifier,
    routePoints: List<RoutePoint> = emptyList(),
    fitRouteBoundsToken: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()
    val styleUrl = if (isDark) STYLE_DARK else STYLE_LIGHT
    val density = context.resources.displayMetrics.density

    val latestStations by rememberUpdatedState(stations)
    val latestRoutePoints by rememberUpdatedState(routePoints)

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
            setupMapLayers(style, isDark, density)
            styleReady = true
            updateRouteGeoJson(style, latestRoutePoints)
            updateStationsGeoJson(style, latestStations)
        }
    }

    LaunchedEffect(mapLibreMap, styleReady, stations) {
        if (!styleReady) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        updateStationsGeoJson(style, stations)
    }

    LaunchedEffect(mapLibreMap, styleReady, routePoints) {
        if (!styleReady) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        updateRouteGeoJson(style, routePoints)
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

    LaunchedEffect(mapLibreMap, fitRouteBoundsToken) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (fitRouteBoundsToken > 0 && latestRoutePoints.size >= 2) {
            val boundsBuilder = LatLngBounds.Builder()
            latestRoutePoints.forEach { pt ->
                boundsBuilder.include(LatLng(pt.lat, pt.lon))
            }
            runCatching {
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80), 500)
            }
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
                    val stationFeatures = map.queryRenderedFeatures(screenPoint, LAYER_STATION_PIN)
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

private fun setupMapLayers(style: Style, isDark: Boolean, density: Float) {
    if (style.getImage(IMG_PILL_CHEAP) == null) {
        style.addImage(IMG_PILL_CHEAP, createPricePillBitmap(0xFF1E8E5A.toInt(), density))
    }
    if (style.getImage(IMG_PILL_MEDIUM) == null) {
        style.addImage(IMG_PILL_MEDIUM, createPricePillBitmap(0xFFC9820B.toInt(), density))
    }
    if (style.getImage(IMG_PILL_EXPENSIVE) == null) {
        style.addImage(IMG_PILL_EXPENSIVE, createPricePillBitmap(0xFFC84336.toInt(), density))
    }

    // Route polyline source & layer added first so clusters and pins render on top
    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }
    if (style.getLayer(LAYER_ROUTE) == null) {
        style.addLayer(
            LineLayer(LAYER_ROUTE, ROUTE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(if (isDark) "#4DA8C9" else "#0F5C78"),
                    PropertyFactory.lineWidth(4.5f),
                    PropertyFactory.lineOpacity(0.85f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )
    }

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
                    PropertyFactory.textFont(arrayOf(OPENFREEMAP_FONT)),
                    PropertyFactory.textSize(12f),
                    PropertyFactory.textColor(if (isDark) "#082029" else "#FFFFFF"),
                    PropertyFactory.textIgnorePlacement(true),
                    PropertyFactory.textAllowOverlap(true)
                )
            }
        )
    }

    if (style.getLayer(LAYER_STATION_PIN) == null) {
        style.addLayer(
            SymbolLayer(LAYER_STATION_PIN, SOURCE_ID).apply {
                setFilter(Expression.not(Expression.has("point_count")))
                setProperties(
                    PropertyFactory.iconImage(
                        Expression.match(
                            Expression.get("tier"),
                            Expression.literal(IMG_PILL_MEDIUM),
                            Expression.stop("CHEAP", Expression.literal(IMG_PILL_CHEAP)),
                            Expression.stop("EXPENSIVE", Expression.literal(IMG_PILL_EXPENSIVE))
                        )
                    ),
                    PropertyFactory.iconSize(1f),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.textField(Expression.get("priceLabel")),
                    PropertyFactory.textFont(arrayOf(OPENFREEMAP_FONT)),
                    PropertyFactory.textSize(11f),
                    PropertyFactory.textColor("#FFFFFF"),
                    PropertyFactory.textAllowOverlap(true),
                    PropertyFactory.textIgnorePlacement(true)
                )
            }
        )
    }
}

private fun createPricePillBitmap(fillColor: Int, density: Float): Bitmap {
    val scale = density.coerceIn(1.5f, 3.0f)
    val width = (46f * scale).toInt()
    val height = (22f * scale).toInt()
    val stroke = 1.6f * scale
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val rect = RectF(stroke / 2f, stroke / 2f, width - stroke / 2f, height - stroke / 2f)
    val radius = (height - stroke) / 2f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor
    }
    canvas.drawRoundRect(rect, radius, radius, fillPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = 0xFFFFFFFF.toInt()
    }
    canvas.drawRoundRect(rect, radius, radius, strokePaint)

    return bitmap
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

private fun updateRouteGeoJson(style: Style, routePoints: List<RoutePoint>) {
    val source = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID) ?: return
    if (routePoints.size < 2) {
        source.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        return
    }
    val linePoints = routePoints.map { Point.fromLngLat(it.lon, it.lat) }
    val feature = Feature.fromGeometry(LineString.fromLngLats(linePoints))
    source.setGeoJson(FeatureCollection.fromFeature(feature))
}
