package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.GeoPoint
import com.example.ui.theme.MonoFontFamily

@Composable
fun VertexOptionsCard(
    pointIndex: Int,
    point: GeoPoint,
    prevDistanceMeters: Double?,
    nextDistanceMeters: Double?,
    canInsertAfter: Boolean,
    canMoveToGps: Boolean,
    onEditCoordinates: () -> Unit,
    onInsertAfter: (() -> Unit)?,
    onCenterOnPoint: () -> Unit,
    onCopyCoordinates: () -> Unit,
    onMoveToGps: (() -> Unit)?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vertex_options_card"),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header row: numbered badge + title + coords + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (pointIndex + 1).toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colorScheme.onPrimary,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = stringResource(R.string.vertex_title, pointIndex + 1),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = "${AreaMath.formatCoordinate(point.latitude)}, ${AreaMath.formatCoordinate(point.longitude)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("vertex_options_close"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Adjacent distances summary when available
            if (prevDistanceMeters != null || nextDistanceMeters != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (prevDistanceMeters != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.vertex_prev_dist,
                                    AreaMath.formatLength(prevDistanceMeters),
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (nextDistanceMeters != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.vertex_next_dist,
                                    AreaMath.formatLength(nextDistanceMeters),
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Scrollable row of crisp 48.dp action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VertexActionChip(
                    icon = Icons.Outlined.EditLocationAlt,
                    label = stringResource(R.string.vertex_action_edit),
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    onClick = onEditCoordinates,
                    testTag = "vertex_action_edit",
                )
                if (canInsertAfter && onInsertAfter != null) {
                    VertexActionChip(
                        icon = Icons.Outlined.AddLocationAlt,
                        label = stringResource(R.string.vertex_action_insert_after),
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                        onClick = onInsertAfter,
                        testTag = "vertex_action_insert",
                    )
                }
                VertexActionChip(
                    icon = Icons.Outlined.CenterFocusStrong,
                    label = stringResource(R.string.vertex_action_center),
                    containerColor = colorScheme.surfaceVariant,
                    contentColor = colorScheme.onSurfaceVariant,
                    onClick = onCenterOnPoint,
                    testTag = "vertex_action_center",
                )
                VertexActionChip(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(R.string.vertex_action_copy),
                    containerColor = colorScheme.surfaceVariant,
                    contentColor = colorScheme.onSurfaceVariant,
                    onClick = onCopyCoordinates,
                    testTag = "vertex_action_copy",
                )
                if (canMoveToGps && onMoveToGps != null) {
                    VertexActionChip(
                        icon = Icons.Outlined.MyLocation,
                        label = stringResource(R.string.vertex_action_move_gps),
                        containerColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                        onClick = onMoveToGps,
                        testTag = "vertex_action_move_gps",
                    )
                }
                VertexActionChip(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.vertex_action_delete),
                    containerColor = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                    onClick = onDelete,
                    testTag = "vertex_action_delete",
                )
            }
        }
    }
}

@Composable
private fun VertexActionChip(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EditVertexCoordinatesDialog(
    pointIndex: Int,
    initialPoint: GeoPoint,
    onDismiss: () -> Unit,
    onConfirm: (GeoPoint) -> Unit,
) {
    var latText by remember(pointIndex, initialPoint) {
        mutableStateOf(AreaMath.formatCoordinate(initialPoint.latitude))
    }
    var lonText by remember(pointIndex, initialPoint) {
        mutableStateOf(AreaMath.formatCoordinate(initialPoint.longitude))
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vertex_edit_title, pointIndex + 1)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = {
                        latText = it
                        if (showError) showError = false
                    },
                    label = { Text(stringResource(R.string.vertex_latitude_label)) },
                    singleLine = true,
                    isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vertex_edit_lat_input"),
                )
                OutlinedTextField(
                    value = lonText,
                    onValueChange = {
                        lonText = it
                        if (showError) showError = false
                    },
                    label = { Text(stringResource(R.string.vertex_longitude_label)) },
                    singleLine = true,
                    isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.vertex_coord_invalid)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vertex_edit_lon_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.trim().replace(',', '.').toDoubleOrNull()
                    val lon = lonText.trim().replace(',', '.').toDoubleOrNull()
                    if (lat != null && lon != null && lat in -85.0..85.0 && lon in -180.0..180.0) {
                        onConfirm(GeoPoint(lat, lon))
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.testTag("vertex_edit_confirm_button"),
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
