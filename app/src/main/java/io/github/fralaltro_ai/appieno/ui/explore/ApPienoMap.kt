package io.github.fralaltro_ai.appieno.ui.explore

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.ViewGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.fralaltro_ai.appieno.domain.model.ActiveRoute
import io.github.fralaltro_ai.appieno.domain.model.PriceTier
import io.github.fralaltro_ai.appieno.domain.model.RoutePoint
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.currentLanguage
import io.github.fralaltro_ai.appieno.ui.theme.Cream
import io.github.fralaltro_ai.appieno.ui.theme.Ink
import io.github.fralaltro_ai.appieno.ui.theme.Orange
import io.github.fralaltro_ai.appieno.ui.theme.PriceColors
import io.github.fralaltro_ai.appieno.ui.theme.priceColors
import java.util.Locale
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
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
private const val LAYER_ROUTE_CASING = "route-casing-layer"
private const val LAYER_ROUTE = "route-layer"
private const val LAYER_ROUTE_ESTIMATE = "route-estimate-layer"
private const val PROP_ESTIMATE = "estimate"

private const val SOURCE_ID = "stations-source"
private const val LAYER_CLUSTERS = "clusters-layer"
private const val LAYER_CLUSTER_COUNT = "cluster-count-layer"
private const val LAYER_STATION_PIN = "station-pin-layer"

private const val PLACES_SOURCE_ID = "places-source"
private const val LAYER_PLACES = "places-layer"
private const val COLOR_USER = "#2A6FDB"
private const val COLOR_DESTINATION = "#1C1917"

private const val MAP_FONT = "Noto Sans Bold"
private const val STYLE_LIGHT = "https://tiles.openfreemap.org/styles/positron"
private const val STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"

@Composable
fun ApPienoMap(
    stations: List<StationWithPrice>,
    targetCenter: MapCenter,
    moveCameraToken: Int,
    onStationClick: (Long) -> Unit,
    camera: MapCameraMemory,
    onCameraIdle: (MapCenter) -> Unit,
    onLongPress: (RoutePoint) -> Unit,
    userLocation: RoutePoint?,
    destination: RoutePoint?,
    route: ActiveRoute?,
    fitRouteBoundsToken: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()
    val styleUrl = if (isDark) STYLE_DARK else STYLE_LIGHT
    val density = context.resources.displayMetrics.density

    val priceColors = MaterialTheme.priceColors
    val locale = appLocale()
    // The map listeners are registered once and must always call the latest version of these.
    val latestOnStationClick by rememberUpdatedState(onStationClick)
    val latestOnCameraIdle by rememberUpdatedState(onCameraIdle)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    remember {
        MapLibre.getInstance(context.applicationContext)
        true
    }

    val loadColor = MaterialTheme.colorScheme.background.toArgb()
    val mapView = remember {
        // Shown until the style is loaded: the default is a bright grey, even in the dark theme.
        val options = MapLibreMapOptions.createFromAttributes(context).foregroundLoadColor(loadColor)
        MapView(context, options).apply {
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
            setupMapLayers(style, isDark, priceColors, density)
            styleReady = true
        }
    }

    LaunchedEffect(mapLibreMap, styleReady, stations, locale) {
        if (!styleReady) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        updateStationsGeoJson(style, stations, locale)
    }

    LaunchedEffect(mapLibreMap, styleReady, route) {
        if (!styleReady) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        updateRouteGeoJson(style, route)
    }

    LaunchedEffect(mapLibreMap, styleReady, userLocation, destination) {
        if (!styleReady) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        updatePlacesGeoJson(style, userLocation, destination)
    }

    LaunchedEffect(mapLibreMap, moveCameraToken) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (moveCameraToken == camera.handledMoveToken) return@LaunchedEffect
        camera.handledMoveToken = moveCameraToken
        map.animateCamera(CameraUpdateFactory.newCameraPosition(targetCenter.toCameraPosition()), 450)
    }

    LaunchedEffect(mapLibreMap, fitRouteBoundsToken) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (fitRouteBoundsToken == camera.handledFitToken) return@LaunchedEffect
        camera.handledFitToken = fitRouteBoundsToken
        val points = route?.points ?: return@LaunchedEffect
        val bounds = LatLngBounds.Builder()
        points.forEach { bounds.include(LatLng(it.lat, it.lon)) }
        // Building the bounds throws when start and destination are the same point.
        runCatching {
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), (48 * density).toInt()), 500)
        }
    }

    AndroidView(
        factory = {
            mapView.getMapAsync { map ->
                mapLibreMap = map
                map.uiSettings.isAttributionEnabled = true
                map.uiSettings.isLogoEnabled = false
                // Top corner: the buttons at the bottom must never cover the licence notice.
                map.uiSettings.attributionGravity = Gravity.TOP or Gravity.START
                (8 * density).toInt().let { map.uiSettings.setAttributionMargins(it, it, it, it) }
                map.uiSettings.isRotateGesturesEnabled = false
                map.cameraPosition = (camera.camera ?: targetCenter).toCameraPosition()

                map.addOnCameraIdleListener {
                    val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                    val center = MapCenter(target.latitude, target.longitude, map.cameraPosition.zoom)
                    camera.camera = center
                    latestOnCameraIdle(center)
                }

                map.addOnMapLongClickListener { point ->
                    latestOnLongPress(RoutePoint(point.latitude, point.longitude))
                    true
                }

                map.addOnMapClickListener { point ->
                    val screenPoint = map.projection.toScreenLocation(point)
                    val stationFeatures = map.queryRenderedFeatures(screenPoint, LAYER_STATION_PIN)
                    if (stationFeatures.isNotEmpty()) {
                        val id = stationFeatures.first().getNumberProperty("id")?.toLong()
                        if (id != null) {
                            latestOnStationClick(id)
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

private fun MapCenter.toCameraPosition(): CameraPosition =
    CameraPosition.Builder().target(LatLng(lat, lon)).zoom(zoom).build()

// Runs once on every freshly loaded style, so no source, layer or image exists yet.
private fun setupMapLayers(style: Style, isDark: Boolean, priceColors: PriceColors, density: Float) {
    val border = (if (isDark) Ink else Color.White).toArgb()
    val onFill = (if (isDark) Ink else Color.White).toArgb()
    val clusterFill = (if (isDark) Cream else Ink).toArgb()
    val clusterText = (if (isDark) Ink else Cream).toArgb()

    // The published styles always prefer the English names ("Milan", "Florence").
    val placeName = Expression.coalesce(Expression.get("name:${currentLanguage()}"), Expression.get("name"))
    style.layers.filterIsInstance<SymbolLayer>().filter { it.sourceLayer == "place" }.forEach { layer ->
        layer.setProperties(PropertyFactory.textField(placeName))
    }

    PriceTier.entries.forEach { tier ->
        style.addImage(pillImage(tier.name), createPricePillBitmap(priceColors[tier].toArgb(), border, density))
    }

    // The route goes first: clusters, pins and places are drawn above it.
    style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    style.addLayer(
        LineLayer(LAYER_ROUTE_CASING, ROUTE_SOURCE_ID).withProperties(
            PropertyFactory.lineColor(border),
            PropertyFactory.lineWidth(8f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer(LAYER_ROUTE, ROUTE_SOURCE_ID)
            .withFilter(Expression.not(Expression.get(PROP_ESTIMATE)))
            .withProperties(
                PropertyFactory.lineColor(Orange.toArgb()),
                PropertyFactory.lineWidth(5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
    )
    // Dashed when it is only a straight-line estimate and not a road.
    style.addLayer(
        LineLayer(LAYER_ROUTE_ESTIMATE, ROUTE_SOURCE_ID)
            .withFilter(Expression.get(PROP_ESTIMATE))
            .withProperties(
                PropertyFactory.lineColor(Orange.toArgb()),
                PropertyFactory.lineWidth(4f),
                PropertyFactory.lineDasharray(arrayOf(2f, 1.5f))
            )
    )

    val clustering = GeoJsonOptions()
        .withCluster(true)
        .withClusterMaxZoom(12)
        .withClusterRadius(42)
    style.addSource(GeoJsonSource(SOURCE_ID, FeatureCollection.fromFeatures(emptyArray()), clustering))
    style.addLayer(
        CircleLayer(LAYER_CLUSTERS, SOURCE_ID)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleColor(clusterFill),
                PropertyFactory.circleRadius(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal(16f),
                        Expression.stop(10, 20f),
                        Expression.stop(30, 25f)
                    )
                ),
                PropertyFactory.circleStrokeColor(border),
                PropertyFactory.circleStrokeWidth(2f)
            )
    )
    style.addLayer(
        SymbolLayer(LAYER_CLUSTER_COUNT, SOURCE_ID)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.textField(Expression.get("point_count_abbreviated")),
                PropertyFactory.textFont(arrayOf(MAP_FONT)),
                PropertyFactory.textSize(12f),
                PropertyFactory.textColor(clusterText),
                PropertyFactory.textIgnorePlacement(true),
                PropertyFactory.textAllowOverlap(true)
            )
    )
    style.addLayer(
        SymbolLayer(LAYER_STATION_PIN, SOURCE_ID)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.iconImage(Expression.get("pill")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.textField(Expression.get("priceLabel")),
                PropertyFactory.textFont(arrayOf(MAP_FONT)),
                PropertyFactory.textSize(12f),
                PropertyFactory.textColor(onFill),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true)
            )
    )

    style.addSource(GeoJsonSource(PLACES_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    style.addLayer(
        CircleLayer(LAYER_PLACES, PLACES_SOURCE_ID).withProperties(
            PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(3f)
        )
    )
}

private fun createPricePillBitmap(fillColor: Int, borderColor: Int, density: Float): Bitmap {
    val width = (50f * density).toInt()
    val height = (24f * density).toInt()
    val stroke = 1.5f * density
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.density = (density * DisplayMetrics.DENSITY_DEFAULT).toInt()
    val canvas = Canvas(bitmap)
    val rect = RectF(stroke / 2f, stroke / 2f, width - stroke / 2f, height - stroke / 2f)
    val radius = (height - stroke) / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = fillColor
    canvas.drawRoundRect(rect, radius, radius, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = stroke
    paint.color = borderColor
    canvas.drawRoundRect(rect, radius, radius, paint)
    return bitmap
}

private fun updateStationsGeoJson(style: Style, stations: List<StationWithPrice>, locale: Locale) {
    val source = style.getSourceAs<GeoJsonSource>(SOURCE_ID) ?: return
    val features = stations.map { item ->
        Feature.fromGeometry(Point.fromLngLat(item.station.lon, item.station.lat)).apply {
            addNumberProperty("id", item.station.idImpianto)
            addStringProperty("priceLabel", Formatters.price(item.selectedPrice.price, locale))
            addStringProperty("pill", pillImage(item.priceTier.name))
        }
    }
    source.setGeoJson(FeatureCollection.fromFeatures(features))
}

private fun updateRouteGeoJson(style: Style, route: ActiveRoute?) {
    val source = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID) ?: return
    if (route == null) {
        source.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        return
    }
    val line = LineString.fromLngLats(route.points.map { Point.fromLngLat(it.lon, it.lat) })
    val feature = Feature.fromGeometry(line)
    feature.addBooleanProperty(PROP_ESTIMATE, route.fallbackReason != null)
    source.setGeoJson(FeatureCollection.fromFeature(feature))
}

private fun updatePlacesGeoJson(style: Style, userLocation: RoutePoint?, destination: RoutePoint?) {
    val source = style.getSourceAs<GeoJsonSource>(PLACES_SOURCE_ID) ?: return
    val features = listOfNotNull(destination?.to(COLOR_DESTINATION), userLocation?.to(COLOR_USER))
        .map { (point, color) ->
            Feature.fromGeometry(Point.fromLngLat(point.lon, point.lat)).apply {
                addStringProperty("color", color)
            }
        }
    source.setGeoJson(FeatureCollection.fromFeatures(features))
}

private fun pillImage(tier: String) = "pill-$tier"
