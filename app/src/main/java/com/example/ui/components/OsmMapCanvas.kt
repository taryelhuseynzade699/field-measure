package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.AreaMath
import com.example.domain.GeoPoint as DomainGeoPoint
import com.example.domain.MapLayer
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.io.File

private val EsriSatelliteTileSource = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    0,
    19,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$zoom/$y/$x"
    }
}

private var osmConfigured = false

private fun ensureOsmConfigured(context: Context) {
    if (osmConfigured) return
    val appCtx = context.applicationContext
    val config = Configuration.getInstance()
    config.userAgentValue = "${appCtx.packageName}/1.0"
    val basePath = File(appCtx.cacheDir, "osmdroid")
    val tileCache = File(basePath, "tiles")
    basePath.mkdirs()
    tileCache.mkdirs()
    config.osmdroidBasePath = basePath
    config.osmdroidTileCache = tileCache
    osmConfigured = true
}

@Composable
fun OsmMapCanvas(
    points: List<DomainGeoPoint>,
    layer: MapLayer,
    isClosedPolygon: Boolean,
    showLengths: Boolean,
    interactive: Boolean,
    userLocation: DomainGeoPoint? = null,
    initialCenter: DomainGeoPoint = DomainGeoPoint(40.4093, 49.8671),
    initialZoom: Double = 14.5,
    cameraTarget: DomainGeoPoint? = null,
    cameraTargetZoom: Double = 15.5,
    cameraCommandId: Long = 0L,
    fitBoundsCommandId: Long = 0L,
    zoomInCommandId: Long = 0L,
    zoomOutCommandId: Long = 0L,
    selectedPointIndex: Int? = null,
    onMapTap: (DomainGeoPoint) -> Unit = {},
    onMarkerClick: (Int) -> Unit = {},
    onMarkerDragEnd: (Int, DomainGeoPoint) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnTap by rememberUpdatedState(onMapTap)
    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
    val currentOnDragEnd by rememberUpdatedState(onMarkerDragEnd)

    val mapView = remember {
        ensureOsmConfigured(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 20.0
            isTilesScaledToDpi = true
            setTileSource(layer.toTileSource())
            controller.setZoom(initialZoom)
            controller.setCenter(OsmGeoPoint(initialCenter.latitude, initialCenter.longitude))
        }
    }

    var lastCameraCmd by remember { mutableLongStateOf(cameraCommandId) }
    var lastFitCmd by remember { mutableLongStateOf(fitBoundsCommandId) }
    var lastZoomInCmd by remember { mutableLongStateOf(zoomInCommandId) }
    var lastZoomOutCmd by remember { mutableLongStateOf(zoomOutCommandId) }

    val edgeLabelOverlay = remember(density) {
        EdgeLengthOverlay(densityPx = density.density)
    }

    val userDotDrawable = remember(context, density) {
        createUserLocationDrawable(context, density.density)
    }

    val tapOverlay = remember(interactive) {
        MapEventsOverlay(
            object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: OsmGeoPoint?): Boolean {
                    if (interactive && p != null) {
                        currentOnTap(
                            DomainGeoPoint(
                                latitude = p.latitude,
                                longitude = p.longitude,
                            ),
                        )
                        return true
                    }
                    return false
                }

                override fun longPressHelper(p: OsmGeoPoint?): Boolean = false
            },
        )
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(layer) {
        mapView.setTileSource(layer.toTileSource())
        mapView.tileProvider.clearTileCache()
        mapView.invalidate()
    }

    LaunchedEffect(cameraCommandId) {
        if (cameraCommandId != lastCameraCmd && cameraTarget != null) {
            lastCameraCmd = cameraCommandId
            val target = OsmGeoPoint(cameraTarget.latitude, cameraTarget.longitude)
            val zoom = cameraTargetZoom
            mapView.post {
                mapView.controller.animateTo(target, zoom, 450L)
            }
        }
    }

    LaunchedEffect(fitBoundsCommandId) {
        if (fitBoundsCommandId != lastFitCmd && points.isNotEmpty()) {
            lastFitCmd = fitBoundsCommandId
            if (points.size == 1) {
                mapView.controller.animateTo(
                    OsmGeoPoint(points.first().latitude, points.first().longitude),
                    17.0,
                    450L,
                )
            } else {
                val geoPts = points.map { OsmGeoPoint(it.latitude, it.longitude) }
                val box = BoundingBox.fromGeoPoints(geoPts)
                val padPx = (56f * density.density).toInt()
                mapView.post {
                    runCatching {
                        mapView.zoomToBoundingBox(box, true, padPx, 19.0, 450L)
                    }
                }
            }
        }
    }

    LaunchedEffect(zoomInCommandId) {
        if (zoomInCommandId != lastZoomInCmd) {
            lastZoomInCmd = zoomInCommandId
            mapView.controller.zoomIn()
        }
    }

    LaunchedEffect(zoomOutCommandId) {
        if (zoomOutCommandId != lastZoomOutCmd) {
            lastZoomOutCmd = zoomOutCommandId
            mapView.controller.zoomOut()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.clear()

            if (interactive) {
                view.overlays.add(tapOverlay)
            }

            val osmPoints = points.map { OsmGeoPoint(it.latitude, it.longitude) }

            // Polygon or Polyline overlay
            if (isClosedPolygon && osmPoints.size >= 3) {
                val polygon = Polygon(view).apply {
                    setPoints(osmPoints)
                    fillPaint.color = android.graphics.Color.argb(62, 22, 91, 67)
                    outlinePaint.color = android.graphics.Color.rgb(22, 91, 67)
                    outlinePaint.strokeWidth = 3f * density.density
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    infoWindow = null
                }
                view.overlays.add(polygon)
            } else if (osmPoints.size >= 2) {
                val line = Polyline(view).apply {
                    setPoints(osmPoints)
                    outlinePaint.color = android.graphics.Color.rgb(22, 91, 67)
                    outlinePaint.strokeWidth = 3.2f * density.density
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    infoWindow = null
                }
                view.overlays.add(line)
            }

            // Midpoint edge length badges
            if (showLengths && points.size >= 2 && points.size <= 24) {
                edgeLabelOverlay.points = points
                edgeLabelOverlay.isClosed = isClosedPolygon && points.size >= 3
                view.overlays.add(edgeLabelOverlay)
            }

            // Real user GPS location dot
            if (userLocation != null) {
                val userMarker = Marker(view).apply {
                    position = OsmGeoPoint(userLocation.latitude, userLocation.longitude)
                    icon = userDotDrawable
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    infoWindow = null
                    isDraggable = false
                    setOnMarkerClickListener { _, _ -> false }
                }
                view.overlays.add(userMarker)
            }

            // Vertex pin markers
            osmPoints.forEachIndexed { idx, osmPt ->
                val isSelected = idx == selectedPointIndex
                val marker = Marker(view).apply {
                    position = osmPt
                    icon = createVertexPinDrawable(context, idx + 1, density.density, isSelected)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    infoWindow = null
                    isDraggable = interactive
                    setOnMarkerClickListener { _, _ ->
                        currentOnMarkerClick(idx)
                        true
                    }
                    setOnMarkerDragListener(
                        object : Marker.OnMarkerDragListener {
                            override fun onMarkerDrag(marker: Marker) = Unit
                            override fun onMarkerDragStart(marker: Marker) = Unit
                            override fun onMarkerDragEnd(marker: Marker) {
                                currentOnDragEnd(
                                    idx,
                                    DomainGeoPoint(
                                        latitude = marker.position.latitude,
                                        longitude = marker.position.longitude,
                                    ),
                                )
                            }
                        },
                    )
                }
                view.overlays.add(marker)
            }

            view.invalidate()
        },
    )
}

private fun MapLayer.toTileSource() = when (this) {
    MapLayer.STREET -> TileSourceFactory.MAPNIK
    MapLayer.SATELLITE -> EsriSatelliteTileSource
    MapLayer.TOPO -> TileSourceFactory.OpenTopo
}

private class EdgeLengthOverlay(
    private val densityPx: Float,
) : Overlay() {
    var points: List<DomainGeoPoint> = emptyList()
    var isClosed: Boolean = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(235, 255, 255, 255)
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * densityPx
        color = android.graphics.Color.argb(140, 22, 91, 67)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 10.5f * densityPx
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        color = android.graphics.Color.rgb(23, 29, 26)
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || points.size < 2) return
        val proj = mapView.projection
        val edgeCount = if (isClosed && points.size >= 3) points.size else points.size - 1
        val screenA = android.graphics.Point()
        val screenB = android.graphics.Point()

        for (i in 0 until edgeCount) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            proj.toPixels(OsmGeoPoint(a.latitude, a.longitude), screenA)
            proj.toPixels(OsmGeoPoint(b.latitude, b.longitude), screenB)

            val dx = (screenB.x - screenA.x).toFloat()
            val dy = (screenB.y - screenA.y).toFloat()
            if (kotlin.math.hypot(dx, dy) < 42f * densityPx) continue

            val midX = (screenA.x + screenB.x) / 2f
            val midY = (screenA.y + screenB.y) / 2f
            val label = AreaMath.formatLength(AreaMath.haversineMeters(a, b))
            val textW = textPaint.measureText(label)
            val padX = 5.5f * densityPx
            val halfH = 8.5f * densityPx
            val corner = 5f * densityPx

            canvas.drawRoundRect(
                midX - textW / 2f - padX,
                midY - halfH,
                midX + textW / 2f + padX,
                midY + halfH,
                corner,
                corner,
                bgPaint,
            )
            canvas.drawRoundRect(
                midX - textW / 2f - padX,
                midY - halfH,
                midX + textW / 2f + padX,
                midY + halfH,
                corner,
                corner,
                borderPaint,
            )
            canvas.drawText(label, midX, midY + 3.5f * densityPx, textPaint)
        }
    }
}

private fun createVertexPinDrawable(
    context: Context,
    number: Int,
    densityPx: Float,
    isSelected: Boolean = false,
): BitmapDrawable {
    val sizeDp = if (isSelected) 38f else 28f
    val sizePx = (sizeDp * densityPx).toInt().coerceAtLeast(28)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f

    if (isSelected) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(95, 22, 91, 67)
        }
        canvas.drawCircle(center, center, center, haloPaint)
    }

    val coreRadius = if (isSelected) 13.5f * densityPx else center - 1.5f * densityPx
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2.2f else 1.6f) * densityPx
        color = android.graphics.Color.rgb(22, 91, 67)
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) {
            android.graphics.Color.rgb(22, 91, 67)
        } else {
            android.graphics.Color.rgb(217, 107, 39)
        }
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = (if (isSelected) 12f else 10.5f) * densityPx
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = android.graphics.Color.WHITE
    }

    canvas.drawCircle(center, center, coreRadius, whitePaint)
    canvas.drawCircle(center, center, coreRadius - 1.9f * densityPx, fillPaint)
    canvas.drawCircle(center, center, coreRadius, borderPaint)
    val textY = center - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(number.toString(), center, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createUserLocationDrawable(
    context: Context,
    densityPx: Float,
): BitmapDrawable {
    val sizePx = (24f * densityPx).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 29, 114, 232)
    }
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(29, 114, 232)
    }

    canvas.drawCircle(c, c, c, haloPaint)
    canvas.drawCircle(c, c, 7f * densityPx, whitePaint)
    canvas.drawCircle(c, c, 5f * densityPx, corePaint)

    return BitmapDrawable(context.resources, bitmap)
}
