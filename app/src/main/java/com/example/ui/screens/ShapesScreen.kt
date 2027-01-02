package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.LengthUnit
import com.example.domain.Point2D
import com.example.domain.ShapeCalculationResult
import com.example.domain.ShapeType
import com.example.ui.ShapesUiState
import com.example.ui.components.HeroReadoutCard
import com.example.ui.components.MiniPolygonPreview
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.components.buildShareReport
import com.example.ui.components.shareMeasurementText
import com.example.ui.theme.MonoFontFamily

@Composable
fun ShapesScreen(
    state: ShapesUiState,
    onShowConverterChange: (Boolean) -> Unit,
    onShapeSelected: (ShapeType) -> Unit,
    onFieldValueChange: (String, String) -> Unit,
    onInputUnitChange: (LengthUnit) -> Unit,
    onOutputUnitChange: (AreaUnit) -> Unit,
    onConverterInputChange: (String) -> Unit,
    onConverterUnitChange: (AreaUnit) -> Unit,
    onSaveShape: (name: String, note: String, groupId: Long?) -> Unit,
    onOpenSettings: () -> Unit,
    availableGroups: List<com.example.domain.MeasurementGroup> = emptyList(),
    onCreateGroup: (name: String, colorIndex: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.shapes_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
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

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
        ) {
            SegmentedButton(
                selected = !state.showConverter,
                onClick = { onShowConverterChange(false) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                modifier = Modifier.testTag("shapes_tab_calculator"),
            ) {
                Text(stringResource(R.string.shapes_tab_calculator))
            }
            SegmentedButton(
                selected = state.showConverter,
                onClick = { onShowConverterChange(true) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                modifier = Modifier.testTag("shapes_tab_converter"),
            ) {
                Text(stringResource(R.string.shapes_tab_converter))
            }
        }

        if (!state.showConverter) {
            val calc = state.calculation
            val validResult = calc as? ShapeCalculationResult.Valid

            HeroReadoutCard(
                areaSqMeters = validResult?.areaSqMeters ?: 0.0,
                perimeterMeters = validResult?.perimeterMeters ?: 0.0,
                selectedUnit = state.outputUnit,
                onUnitSelected = onOutputUnitChange,
                isClosedPolygon = true,
                primaryLabel = state.selectedShape.labelAz,
                pointsBadge = state.selectedShape.formula,
            )

            // Shape selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShapeType.entries.forEach { shape ->
                    val selected = shape == state.selectedShape
                    Surface(
                        modifier = Modifier
                            .width(104.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onShapeSelected(shape) }
                            .testTag("shape_card_${shape.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ShapeIconCanvas(
                                shape = shape,
                                strokeColor = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fillColor = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = shape.labelAz,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Live proportional diagram + formula
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val previewPts = validResult?.previewPoints ?: defaultShapePreview(state.selectedShape)
                    MiniPolygonPreview(
                        points = previewPts,
                        isClosed = true,
                        modifier = Modifier
                            .width(120.dp)
                            .height(92.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.shapes_formula_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = state.selectedShape.formula,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (validResult != null) {
                            Text(
                                text = "${stringResource(R.string.shapes_perimeter_label)}: ${AreaMath.formatLength(validResult.perimeterMeters)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Input unit selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.shapes_input_unit),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LengthUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = unit == state.inputUnit,
                            onClick = { onInputUnitChange(unit) },
                            label = { Text("${unit.labelAz} (${unit.symbol})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("shape_input_unit_${unit.name.lowercase()}"),
                        )
                    }
                }
            }

            // Dimension inputs
            val rows = state.selectedShape.fields.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { field ->
                            OutlinedTextField(
                                value = state.fieldValues[field.key].orEmpty(),
                                onValueChange = { onFieldValueChange(field.key, it) },
                                label = { Text(field.labelAz) },
                                suffix = {
                                    Text(
                                        text = state.inputUnit.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shape_field_${field.key}"),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Validation message
            if (calc is ShapeCalculationResult.Invalid) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = if (calc.errorResKey == "triangle") {
                                stringResource(R.string.shapes_invalid_triangle)
                            } else {
                                stringResource(R.string.shapes_invalid_lshape)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val valid = validResult ?: return@OutlinedButton
                        val report = buildShareReport(
                            name = state.selectedShape.labelAz,
                            methodLabel = "Fiqur — ${state.selectedShape.formula}",
                            areaSqMeters = valid.areaSqMeters,
                            perimeterMeters = valid.perimeterMeters,
                            isClosed = true,
                        )
                        shareMeasurementText(context, state.selectedShape.labelAz, report)
                    },
                    enabled = validResult != null,
                    modifier = Modifier
                        .weight(0.42f)
                        .height(48.dp)
                        .testTag("shape_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share))
                }
                Button(
                    onClick = { showSaveDialog = true },
                    enabled = validResult != null,
                    modifier = Modifier
                        .weight(0.58f)
                        .height(48.dp)
                        .testTag("shape_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_save))
                }
            }

            if (showSaveDialog && validResult != null) {
                SaveMeasurementDialog(
                    dialogTitle = stringResource(R.string.dialog_save_title),
                    initialName = state.selectedShape.labelAz,
                    summaryText = "${AreaMath.formatArea(validResult.areaSqMeters, state.outputUnit)} • ${AreaMath.formatLength(validResult.perimeterMeters)}",
                    groups = availableGroups,
                    onCreateGroup = onCreateGroup,
                    onDismiss = { showSaveDialog = false },
                    onConfirmWithGroup = { name, note, groupId ->
                        onSaveShape(name, note, groupId)
                        showSaveDialog = false
                    },
                )
            }
        } else {
            // Unit Converter View
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.converter_from_unit),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = state.converterInput,
                        onValueChange = onConverterInputChange,
                        label = { Text(stringResource(R.string.converter_value_label)) },
                        suffix = {
                            Text(
                                text = state.converterUnit.symbol,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("converter_value_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AreaUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = unit == state.converterUnit,
                                onClick = { onConverterUnitChange(unit) },
                                label = { Text("${unit.symbol}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("converter_unit_${unit.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.converter_results_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            val sqM = state.converterSqMeters
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AreaUnit.entries.forEach { unit ->
                    val isBase = unit == state.converterUnit
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                val converted = AreaMath.convertArea(sqM, unit)
                                onConverterUnitChange(unit)
                                onConverterInputChange(
                                    if (converted == 0.0) "" else AreaMath.formatNumber(converted, 4).replace(" ", ""),
                                )
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isBase) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isBase) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = unit.labelAz,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = unit.symbol,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = AreaMath.formatAreaValueOnly(sqM, unit),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isBase) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ShapeIconCanvas(
    shape: ShapeType,
    strokeColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val p = 4.dp.toPx()
        val w = size.width - p * 2
        val h = size.height - p * 2
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (shape) {
            ShapeType.RECTANGLE -> {
                val path = Path().apply {
                    moveTo(p, p + h * 0.18f)
                    lineTo(p + w, p + h * 0.18f)
                    lineTo(p + w, p + h * 0.82f)
                    lineTo(p, p + h * 0.82f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = stroke)
            }
            ShapeType.SQUARE -> {
                val path = Path().apply {
                    moveTo(p + w * 0.12f, p + h * 0.12f)
                    lineTo(p + w * 0.88f, p + h * 0.12f)
                    lineTo(p + w * 0.88f, p + h * 0.88f)
                    lineTo(p + w * 0.12f, p + h * 0.88f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = stroke)
            }
            ShapeType.TRIANGLE_BASE, ShapeType.TRIANGLE_HERON -> {
                val path = Path().apply {
                    moveTo(p + w * 0.5f, p + h * 0.1f)
                    lineTo(p + w * 0.92f, p + h * 0.88f)
                    lineTo(p + w * 0.08f, p + h * 0.88f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = stroke)
            }
            ShapeType.CIRCLE -> {
                val r = minOf(w, h) * 0.44f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(fillColor, r, c)
                drawCircle(strokeColor, r, c, style = stroke)
            }
            ShapeType.TRAPEZOID -> {
                val path = Path().apply {
                    moveTo(p + w * 0.24f, p + h * 0.2f)
                    lineTo(p + w * 0.76f, p + h * 0.2f)
                    lineTo(p + w * 0.94f, p + h * 0.82f)
                    lineTo(p + w * 0.06f, p + h * 0.82f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = stroke)
            }
            ShapeType.PARALLELOGRAM -> {
                val path = Path().apply {
                    moveTo(p + w * 0.24f, p + h * 0.2f)
                    lineTo(p + w * 0.96f, p + h * 0.2f)
                    lineTo(p + w * 0.76f, p + h * 0.82f)
                    lineTo(p + w * 0.04f, p + h * 0.82f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = stroke)
            }
            ShapeType.L_SHAPE -> {
                val path = Path().apply {
                    moveTo(p + w * 0.1f, p + h * 0.1f)
                    lineTo(p + w * 0.55f, p + h * 0.1f)
                    lineTo(p + w * 0.55f, p + h * 0.5f)
                    lineTo(p + w * 0.9f, p + h * 0.5f)
                    lineTo(p + w * 0.9f, p + h * 0.9f)
                    lineTo(p + w * 0.1f, p + h * 0.9f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = stroke)
            }
        }
    }
}

private fun defaultShapePreview(shape: ShapeType): List<Point2D> = when (shape) {
    ShapeType.RECTANGLE -> listOf(Point2D(0.0, 0.0), Point2D(6.0, 0.0), Point2D(6.0, 4.0), Point2D(0.0, 4.0))
    ShapeType.SQUARE -> listOf(Point2D(0.0, 0.0), Point2D(5.0, 0.0), Point2D(5.0, 5.0), Point2D(0.0, 5.0))
    ShapeType.TRIANGLE_BASE, ShapeType.TRIANGLE_HERON -> listOf(Point2D(0.0, 0.0), Point2D(6.0, 0.0), Point2D(3.0, 5.0))
    ShapeType.CIRCLE -> List(24) { i ->
        val t = 2.0 * Math.PI * i / 24
        Point2D(kotlin.math.cos(t), kotlin.math.sin(t))
    }
    ShapeType.TRAPEZOID -> listOf(Point2D(0.0, 0.0), Point2D(10.0, 0.0), Point2D(8.0, 4.0), Point2D(2.0, 4.0))
    ShapeType.PARALLELOGRAM -> listOf(Point2D(0.0, 0.0), Point2D(8.0, 0.0), Point2D(9.5, 4.0), Point2D(1.5, 4.0))
    ShapeType.L_SHAPE -> listOf(
        Point2D(0.0, 0.0), Point2D(10.0, 0.0), Point2D(10.0, 5.0),
        Point2D(6.0, 5.0), Point2D(6.0, 8.0), Point2D(0.0, 8.0),
    )
}
