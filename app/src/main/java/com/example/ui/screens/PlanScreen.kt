package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Polyline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SquareFoot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.PlanMode
import com.example.domain.Point2D
import com.example.ui.PlanUiState
import com.example.ui.components.HeroReadoutCard
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.components.buildShareReport
import com.example.ui.components.shareMeasurementText
import com.example.ui.theme.GridMajorDark
import com.example.ui.theme.GridMajorLight
import com.example.ui.theme.GridMinorDark
import com.example.ui.theme.GridMinorLight
import com.example.ui.theme.PolygonFillDark
import com.example.ui.theme.PolygonFillLight
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun PlanScreen(
    state: PlanUiState,
    onAddPoint: (Point2D) -> Unit,
    onMovePoint: (Int, Point2D) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onModeChange: (PlanMode) -> Unit,
    onUnitChange: (AreaUnit) -> Unit,
    onGridStepChange: (Double) -> Unit,
    onToggleSnap: () -> Unit,
    onToggleLengths: () -> Unit,
    onToggleAngles: () -> Unit,
    onSave: (name: String, note: String, groupId: Long?) -> Unit,
    onOpenSettings: () -> Unit,
    availableGroups: List<com.example.domain.MeasurementGroup> = emptyList(),
    onCreateGroup: (name: String, colorIndex: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showStepMenu by remember { mutableStateOf(false) }

    // Camera viewport state: pixels per meter + center offset in meters
    val density = LocalDensity.current
    val basePxPerGrid = with(density) { 46.dp.toPx() }
    var zoomFactor by remember { mutableFloatStateOf(1f) }
    var centerX by remember { mutableFloatStateOf(0f) }
    var centerY by remember { mutableFloatStateOf(0f) }

    val gridSteps = remember { listOf(1.0, 2.0, 5.0, 10.0, 25.0, 50.0, 100.0) }
    val canSave = if (state.mode == PlanMode.AREA) state.points.size >= 3 else state.points.size >= 2

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val minorGridColor = if (isDark) GridMinorDark else GridMinorLight
    val majorGridColor = if (isDark) GridMajorDark else GridMajorLight
    val polygonFillColor = if (isDark) PolygonFillDark else PolygonFillLight

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.plan_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.plan_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box {
                    Surface(
                        onClick = { showStepMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("plan_grid_step_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GridOn,
                                contentDescription = stringResource(R.string.plan_grid_step),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${AreaMath.formatNumber(state.gridStepMeters, 0)} m",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showStepMenu,
                        onDismissRequest = { showStepMenu = false },
                    ) {
                        gridSteps.forEach { step ->
                            DropdownMenuItem(
                                text = { Text("1 xana = ${AreaMath.formatNumber(step, 0)} m") },
                                onClick = {
                                    onGridStepChange(step)
                                    showStepMenu = false
                                },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Hero live readout
        HeroReadoutCard(
            areaSqMeters = state.areaSqMeters,
            perimeterMeters = state.perimeterMeters,
            selectedUnit = state.selectedUnit,
            onUnitSelected = onUnitChange,
            isClosedPolygon = state.mode == PlanMode.AREA,
            primaryLabel = if (state.mode == PlanMode.AREA) {
                stringResource(R.string.plan_mode_area)
            } else {
                stringResource(R.string.plan_mode_distance)
            },
            pointsBadge = stringResource(R.string.plan_points_count, state.points.size),
        )

        // Compact controls row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.mode == PlanMode.AREA,
                onClick = { onModeChange(PlanMode.AREA) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.SquareFoot,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_mode_area)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("plan_mode_area_chip"),
            )
            FilterChip(
                selected = state.mode == PlanMode.DISTANCE,
                onClick = { onModeChange(PlanMode.DISTANCE) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Polyline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_mode_distance)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("plan_mode_distance_chip"),
            )
            FilterChip(
                selected = state.snapToGrid,
                onClick = onToggleSnap,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.GridOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_snap_grid)) },
                modifier = Modifier.testTag("plan_snap_chip"),
            )
            FilterChip(
                selected = state.showLengths,
                onClick = onToggleLengths,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.LinearScale,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text(stringResource(R.string.plan_show_lengths)) },
                modifier = Modifier.testTag("plan_lengths_chip"),
            )
            if (state.mode == PlanMode.AREA) {
                FilterChip(
                    selected = state.showAngles,
                    onClick = onToggleAngles,
                    label = { Text(stringResource(R.string.plan_angles_toggle)) },
                    modifier = Modifier.testTag("plan_angles_chip"),
                )
            }
        }

        // Interactive Topographic Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color = surfaceColor,
            shadowElevation = 1.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val hitRadiusPx = with(density) { 26.dp.toPx() }
                val touchSlopPx = with(density) { 10.dp.toPx() }
                val pxPerMeter = (basePxPerGrid * zoomFactor) / state.gridStepMeters.toFloat()

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("plan_canvas")
                        .pointerInput(state.points, state.gridStepMeters, state.snapToGrid, zoomFactor, centerX, centerY) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()

                                fun toScreen(pt: Point2D): Offset = Offset(
                                    x = w / 2f + ((pt.x.toFloat() - centerX) * pxPerMeter),
                                    y = h / 2f - ((pt.y.toFloat() - centerY) * pxPerMeter),
                                )

                                fun toWorld(pos: Offset): Point2D = Point2D(
                                    x = (centerX + (pos.x - w / 2f) / pxPerMeter).toDouble(),
                                    y = (centerY - (pos.y - h / 2f) / pxPerMeter).toDouble(),
                                )

                                val hitIndex = state.points.indexOfFirst { pt ->
                                    val screen = toScreen(pt)
                                    hypot(screen.x - down.position.x, screen.y - down.position.y) <= hitRadiusPx
                                }

                                var totalDrag = 0f
                                var lastPos = down.position
                                var draggingVertex = hitIndex >= 0

                                if (draggingVertex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (!draggingVertex && totalDrag < touchSlopPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAddPoint(toWorld(down.position))
                                        }
                                        break
                                    }
                                    val delta = change.positionChange()
                                    totalDrag += hypot(delta.x, delta.y)
                                    lastPos = change.position

                                    if (draggingVertex) {
                                        change.consume()
                                        onMovePoint(hitIndex, toWorld(lastPos))
                                    } else if (totalDrag >= touchSlopPx) {
                                        change.consume()
                                        centerX -= delta.x / pxPerMeter
                                        centerY += delta.y / pxPerMeter
                                    }
                                }
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val stepM = state.gridStepMeters.toFloat()

                    fun toScreen(pt: Point2D): Offset = Offset(
                        x = w / 2f + ((pt.x.toFloat() - centerX) * pxPerMeter),
                        y = h / 2f - ((pt.y.toFloat() - centerY) * pxPerMeter),
                    )

                    // Visible world bounds for grid rendering
                    val minWorldX = centerX - (w / 2f) / pxPerMeter
                    val maxWorldX = centerX + (w / 2f) / pxPerMeter
                    val minWorldY = centerY - (h / 2f) / pxPerMeter
                    val maxWorldY = centerY + (h / 2f) / pxPerMeter

                    val startIx = floor(minWorldX / stepM).toInt() - 1
                    val endIx = ceil(maxWorldX / stepM).toInt() + 1
                    for (ix in startIx..endIx) {
                        val worldX = ix * stepM
                        val screenX = w / 2f + (worldX - centerX) * pxPerMeter
                        val isMajor = ix % 5 == 0
                        drawLine(
                            color = if (isMajor) majorGridColor else minorGridColor,
                            start = Offset(screenX, 0f),
                            end = Offset(screenX, h),
                            strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx(),
                        )
                    }

                    val startIy = floor(minWorldY / stepM).toInt() - 1
                    val endIy = ceil(maxWorldY / stepM).toInt() + 1
                    for (iy in startIy..endIy) {
                        val worldY = iy * stepM
                        val screenY = h / 2f - (worldY - centerY) * pxPerMeter
                        val isMajor = iy % 5 == 0
                        drawLine(
                            color = if (isMajor) majorGridColor else minorGridColor,
                            start = Offset(0f, screenY),
                            end = Offset(w, screenY),
                            strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx(),
                        )
                    }

                    // Origin crosshair
                    val origin = toScreen(Point2D(0.0, 0.0))
                    drawLine(
                        color = primaryColor.copy(alpha = 0.25f),
                        start = Offset(origin.x - 10.dp.toPx(), origin.y),
                        end = Offset(origin.x + 10.dp.toPx(), origin.y),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    drawLine(
                        color = primaryColor.copy(alpha = 0.25f),
                        start = Offset(origin.x, origin.y - 10.dp.toPx()),
                        end = Offset(origin.x, origin.y + 10.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                    )

                    val screenPoints = state.points.map(::toScreen)

                    // Draw filled polygon if area mode and >= 3 vertices
                    if (state.mode == PlanMode.AREA && screenPoints.size >= 3) {
                        val polyPath = Path().apply {
                            moveTo(screenPoints.first().x, screenPoints.first().y)
                            for (i in 1 until screenPoints.size) {
                                lineTo(screenPoints[i].x, screenPoints[i].y)
                            }
                            close()
                        }
                        drawPath(path = polyPath, color = polygonFillColor)
                    }

                    // Draw edges
                    val edgeLengths = state.edgeLengths
                    if (screenPoints.size >= 2) {
                        for (i in 0 until screenPoints.size - 1) {
                            drawLine(
                                color = primaryColor,
                                start = screenPoints[i],
                                end = screenPoints[i + 1],
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        if (state.mode == PlanMode.AREA && screenPoints.size >= 3) {
                            drawLine(
                                color = primaryColor,
                                start = screenPoints.last(),
                                end = screenPoints.first(),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                            )
                        }
                    }

                    // Native text paints for labels
                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textAlign = Paint.Align.CENTER
                        textSize = 11.dp.toPx()
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        color = onSurfaceColor.toArgb()
                    }
                    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = surfaceColor.copy(alpha = 0.92f).toArgb()
                    }
                    val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.dp.toPx()
                        color = primaryColor.copy(alpha = 0.45f).toArgb()
                    }
                    val vertexNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textAlign = Paint.Align.CENTER
                        textSize = 10.dp.toPx()
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        color = android.graphics.Color.WHITE
                    }

                    // Edge length badges
                    if (state.showLengths && edgeLengths.isNotEmpty()) {
                        edgeLengths.forEachIndexed { idx, lengthM ->
                            val a = screenPoints[idx]
                            val b = screenPoints[(idx + 1) % screenPoints.size]
                            val midX = (a.x + b.x) / 2f
                            val midY = (a.y + b.y) / 2f
                            val label = AreaMath.formatLength(lengthM)
                            val textW = labelPaint.measureText(label)
                            val padX = 6.dp.toPx()
                            val rectH = 17.dp.toPx()
                            val left = midX - textW / 2f - padX
                            val right = midX + textW / 2f + padX
                            val top = midY - rectH / 2f
                            val bottom = midY + rectH / 2f
                            val corner = 6.dp.toPx()
                            drawContext.canvas.nativeCanvas.drawRoundRect(
                                left, top, right, bottom, corner, corner, badgeBgPaint,
                            )
                            drawContext.canvas.nativeCanvas.drawRoundRect(
                                left, top, right, bottom, corner, corner, badgeBorderPaint,
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                label,
                                midX,
                                midY + 4.dp.toPx(),
                                labelPaint,
                            )
                        }
                    }

                    // Vertex interior angle labels
                    val angles = state.interiorAngles
                    if (state.showAngles && angles.size == screenPoints.size) {
                        val anglePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            textAlign = Paint.Align.CENTER
                            textSize = 10.dp.toPx()
                            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                            color = tertiaryColor.toArgb()
                        }
                        angles.forEachIndexed { idx, deg ->
                            val pt = screenPoints[idx]
                            drawContext.canvas.nativeCanvas.drawText(
                                "${deg.roundToInt()}°",
                                pt.x,
                                pt.y - 16.dp.toPx(),
                                anglePaint,
                            )
                        }
                    }

                    // Vertices
                    screenPoints.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = Color.White,
                            radius = 12.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = tertiaryColor,
                            radius = 10.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 12.dp.toPx(),
                            center = pt,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            "${idx + 1}",
                            pt.x,
                            pt.y + 3.5.dp.toPx(),
                            vertexNumPaint,
                        )
                    }
                }

                // Empty hint overlay
                if (state.points.size < (if (state.mode == PlanMode.AREA) 3 else 2)) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = if (state.mode == PlanMode.AREA) {
                                stringResource(R.string.plan_empty_hint)
                            } else {
                                stringResource(R.string.plan_line_hint)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }

                // Scale bar bottom-left
                val barPx = basePxPerGrid * zoomFactor
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${AreaMath.formatNumber(state.gridStepMeters, 0)} m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(with(density) { barPx.coerceIn(28f, 96f).toDp() })
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(primaryColor),
                        )
                    }
                }

                // Zoom & recenter controls bottom-right
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                    ) {
                        Column {
                            IconButton(
                                onClick = { zoomFactor = (zoomFactor * 1.25f).coerceAtMost(3.5f) },
                                modifier = Modifier.testTag("plan_zoom_in"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.plan_zoom_in),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { zoomFactor = (zoomFactor / 1.25f).coerceAtLeast(0.45f) },
                                modifier = Modifier.testTag("plan_zoom_out"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = stringResource(R.string.plan_zoom_out),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (state.points.isNotEmpty()) {
                                        val c = AreaMath.computeCentroid(state.points)
                                        centerX = c.x.toFloat()
                                        centerY = c.y.toFloat()
                                    } else {
                                        centerX = 0f
                                        centerY = 0f
                                    }
                                },
                                modifier = Modifier.testTag("plan_recenter"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusWeak,
                                    contentDescription = stringResource(R.string.plan_recenter),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom action toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onUndo,
                enabled = state.points.isNotEmpty(),
                modifier = Modifier.testTag("plan_undo_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = stringResource(R.string.action_undo),
                    modifier = Modifier.size(18.dp),
                )
            }
            OutlinedButton(
                onClick = onClear,
                enabled = state.points.isNotEmpty(),
                modifier = Modifier.testTag("plan_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = stringResource(R.string.action_clear),
                    modifier = Modifier.size(18.dp),
                )
            }
            OutlinedButton(
                onClick = {
                    val report = buildShareReport(
                        name = "Plan Ölçmə",
                        methodLabel = if (state.mode == PlanMode.AREA) "Plan — Sahə" else "Plan — Məsafə",
                        areaSqMeters = state.areaSqMeters,
                        perimeterMeters = state.perimeterMeters,
                        isClosed = state.mode == PlanMode.AREA,
                        sideLengthsMeters = state.edgeLengths,
                    )
                    shareMeasurementText(context, "Plan Ölçmə", report)
                },
                enabled = canSave,
                modifier = Modifier.testTag("plan_share_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.action_share),
                    modifier = Modifier.size(18.dp),
                )
            }
            Button(
                onClick = { showSaveDialog = true },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("plan_save_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (showSaveDialog) {
        val summary = if (state.mode == PlanMode.AREA) {
            "${AreaMath.formatArea(state.areaSqMeters, state.selectedUnit)} • ${AreaMath.formatLength(state.perimeterMeters)}"
        } else {
            "Uzunluq: ${AreaMath.formatLength(state.perimeterMeters)}"
        }
        SaveMeasurementDialog(
            dialogTitle = stringResource(R.string.dialog_save_title),
            summaryText = summary,
            groups = availableGroups,
            onCreateGroup = onCreateGroup,
            onDismiss = { showSaveDialog = false },
            onConfirmWithGroup = { name, note, groupId ->
                onSave(name, note, groupId)
                showSaveDialog = false
            },
        )
    }
}
