package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AreaMath
import com.example.domain.AreaUnit
import com.example.domain.GroupFilter
import com.example.domain.MeasurementGroup
import com.example.domain.MeasurementMethod
import com.example.domain.SavedMeasurement
import com.example.ui.HistoryUiState
import com.example.ui.components.CreateOrEditGroupDialog
import com.example.ui.components.GroupBadgePill
import com.example.ui.components.GroupPickerRow
import com.example.ui.components.ManageGroupsSheet
import com.example.ui.components.MiniPolygonPreview
import com.example.ui.components.SaveMeasurementDialog
import com.example.ui.components.buildShareReport
import com.example.ui.components.groupPaletteColor
import com.example.ui.components.shareMeasurementText
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (MeasurementMethod?) -> Unit,
    onGroupFilterChange: (GroupFilter) -> Unit = {},
    onPreferredUnitChange: (AreaUnit) -> Unit,
    onUpdateMeta: (SavedMeasurement, String, String, Long?) -> Unit,
    onDelete: (SavedMeasurement) -> Unit,
    onOpenOnPlan: (SavedMeasurement) -> Unit,
    onOpenOnMap: (SavedMeasurement) -> Unit,
    onCreateGroup: (name: String, colorIndex: Int) -> Unit = { _, _ -> },
    onUpdateGroup: (MeasurementGroup, name: String, colorIndex: Int) -> Unit = { _, _, _ -> },
    onDeleteGroup: (MeasurementGroup) -> Unit = {},
    onAssignGroup: (SavedMeasurement, Long?) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedItemId by remember { mutableStateOf<Long?>(null) }
    var editingItem by remember { mutableStateOf<SavedMeasurement?>(null) }
    var pendingDelete by remember { mutableStateOf<SavedMeasurement?>(null) }
    var showManageGroupsSheet by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    val selectedItem = selectedItemId?.let { id -> state.allItems.firstOrNull { it.id == id } }
    val groupById = remember(state.groups) { state.groups.associateBy { it.id } }
    val activeGroup = (state.selectedGroupFilter as? GroupFilter.ByGroup)?.let { groupById[it.groupId] }
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { showManageGroupsSheet = true },
                modifier = Modifier.testTag("manage_groups_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = stringResource(R.string.groups_manage),
                    tint = MaterialTheme.colorScheme.primary,
                )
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

        // Summary header banner
        if (state.allItems.isNotEmpty()) {
            val colorScheme = MaterialTheme.colorScheme
            val isDark = colorScheme.background.luminance() < 0.5f
            val brush = if (isDark) {
                Brush.linearGradient(
                    listOf(
                        colorScheme.primaryContainer,
                        lerp(colorScheme.primaryContainer, colorScheme.surface, 0.35f),
                    ),
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        colorScheme.primary,
                        lerp(colorScheme.primary, Color.Black, 0.24f),
                    ),
                )
            }
            val bannerContentColor = if (isDark) colorScheme.onPrimaryContainer else colorScheme.onPrimary
            val chipSelectedBg = if (isDark) colorScheme.onPrimaryContainer else colorScheme.onPrimary
            val chipSelectedText = if (isDark) colorScheme.primaryContainer else colorScheme.primary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .background(brush)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val scopeLabel = when (state.selectedGroupFilter) {
                            GroupFilter.All -> stringResource(R.string.history_total_area)
                            GroupFilter.Ungrouped -> "${stringResource(R.string.groups_ungrouped)} — ${stringResource(R.string.history_total_area)}"
                            is GroupFilter.ByGroup -> activeGroup?.name ?: stringResource(R.string.history_total_area)
                        }
                        val scopeCount = when (state.selectedGroupFilter) {
                            GroupFilter.All -> state.allItems.size
                            GroupFilter.Ungrouped -> state.ungroupedCount
                            is GroupFilter.ByGroup -> state.groupCounts[state.selectedGroupFilter.groupId] ?: 0
                        }
                        Text(
                            text = scopeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = bannerContentColor.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = AreaMath.formatArea(state.totalAreaSqMeters, state.preferredUnit),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = bannerContentColor,
                        )
                        Text(
                            text = stringResource(R.string.history_total_count, scopeCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerContentColor.copy(alpha = 0.8f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(AreaUnit.SQ_METER, AreaUnit.SOT, AreaUnit.HECTARE).forEach { unit ->
                            val selected = unit == state.preferredUnit
                            Surface(
                                onClick = { onPreferredUnitChange(unit) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) chipSelectedBg else bannerContentColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = unit.symbol,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) chipSelectedText else bannerContentColor,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.history_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input"),
        )

        // Groups strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = state.selectedGroupFilter == GroupFilter.All,
                onClick = { onGroupFilterChange(GroupFilter.All) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("${stringResource(R.string.history_filter_all)} (${state.allItems.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("history_group_all"),
            )

            state.groups.forEach { group ->
                val dotColor = groupPaletteColor(group.colorIndex)
                val selected = state.selectedGroupFilter == GroupFilter.ByGroup(group.id)
                val count = state.groupCounts[group.id] ?: 0
                FilterChip(
                    selected = selected,
                    onClick = { onGroupFilterChange(GroupFilter.ByGroup(group.id)) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    },
                    label = {
                        Text(
                            text = "${group.name} ($count)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = dotColor.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        selectedBorderColor = dotColor,
                        selectedBorderWidth = 1.5.dp,
                    ),
                    modifier = Modifier.testTag("history_group_${group.id}"),
                )
            }

            if (state.groups.isNotEmpty() && state.ungroupedCount > 0) {
                FilterChip(
                    selected = state.selectedGroupFilter == GroupFilter.Ungrouped,
                    onClick = { onGroupFilterChange(GroupFilter.Ungrouped) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.FolderOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("${stringResource(R.string.groups_ungrouped)} (${state.ungroupedCount})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.testTag("history_group_ungrouped"),
                )
            }

            Surface(
                onClick = { showCreateGroupDialog = true },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("history_add_group_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.groups_new),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        // Method filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.selectedFilter == null,
                onClick = { onFilterChange(null) },
                label = { Text(stringResource(R.string.history_filter_all)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.testTag("history_filter_all"),
            )
            MeasurementMethod.entries.forEach { method ->
                FilterChip(
                    selected = state.selectedFilter == method,
                    onClick = { onFilterChange(method) },
                    label = { Text(method.labelAz) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.testTag("history_filter_${method.name.lowercase()}"),
                )
            }
        }

        // Empty state or list
        if (state.filteredItems.isEmpty()) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_empty_history_1798267896187)
            } else {
                null
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AsyncImage(
                    model = R.drawable.img_empty_history_1798267896187,
                    contentDescription = stringResource(R.string.history_empty_title),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(22.dp)),
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.history_empty_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.history_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(state.filteredItems, key = { it.id }) { item ->
                    MeasurementHistoryCard(
                        item = item,
                        group = item.groupId?.let { groupById[it] },
                        unit = state.preferredUnit,
                        formattedDate = dateFormatter.format(Date(item.createdAt)),
                        onClick = { selectedItemId = item.id },
                    )
                }
            }
        }
    }

    // Detail Bottom Sheet
    selectedItem?.let { item ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedItemId = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${item.shapeType?.labelAz ?: item.method.labelAz} • ${dateFormatter.format(Date(item.createdAt))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { selectedItemId = null }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                        )
                    }
                }

                // Quick group assignment strip
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.history_group_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    GroupPickerRow(
                        groups = state.groups,
                        selectedGroupId = item.groupId?.takeIf { it in groupById },
                        onSelectGroup = { newGroupId ->
                            if (newGroupId != item.groupId) {
                                onAssignGroup(item, newGroupId)
                            }
                        },
                        onRequestCreateGroup = { showCreateGroupDialog = true },
                    )
                }

                MiniPolygonPreview(
                    points = item.planPoints,
                    isClosed = item.isClosedPolygon,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                )

                if (item.isClosedPolygon) {
                    Text(
                        text = stringResource(R.string.history_all_units),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val unitPairs = listOf(
                            AreaUnit.SQ_METER,
                            AreaUnit.SOT,
                            AreaUnit.HECTARE,
                            AreaUnit.SQ_KILOMETER,
                            AreaUnit.ACRE,
                            AreaUnit.SQ_FOOT,
                        ).chunked(2)
                        unitPairs.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { unit ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        ) {
                                            Text(
                                                text = unit.labelAz,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = AreaMath.formatArea(item.areaSqMeters, unit),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (item.isClosedPolygon) {
                                stringResource(R.string.plan_perimeter)
                            } else {
                                stringResource(R.string.plan_total_length)
                            },
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = AreaMath.formatLength(item.perimeterMeters),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                if (item.sideLengthsMeters.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.history_sides_label),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = item.sideLengthsMeters.mapIndexed { idx, len ->
                            "${idx + 1}: ${AreaMath.formatLength(len)}"
                        }.joinToString("   •   "),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (item.gpsPoints.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.history_coordinates_label),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        item.gpsPoints.take(8).forEachIndexed { idx, pt ->
                            Text(
                                text = "${idx + 1}. ${AreaMath.formatCoordinate(pt.latitude)}, ${AreaMath.formatCoordinate(pt.longitude)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (item.note.isNotBlank()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.history_notes_label),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = item.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (item.gpsPoints.size >= 2) {
                        Button(
                            onClick = {
                                selectedItemId = null
                                onOpenOnMap(item)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_on_map))
                        }
                    } else if (item.planPoints.size >= 2 && item.method != MeasurementMethod.SHAPE) {
                        Button(
                            onClick = {
                                selectedItemId = null
                                onOpenOnPlan(item)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_on_plan))
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            shareMeasurementText(context, item.name, buildShareReport(item))
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_share))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            editingItem = item
                            selectedItemId = null
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_edit))
                    }
                    OutlinedButton(
                        onClick = {
                            pendingDelete = item
                            selectedItemId = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete))
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        SaveMeasurementDialog(
            dialogTitle = stringResource(R.string.dialog_edit_title),
            initialName = item.name,
            initialNote = item.note,
            groups = state.groups,
            initialGroupId = item.groupId?.takeIf { it in groupById },
            onCreateGroup = onCreateGroup,
            summaryText = if (item.isClosedPolygon) {
                AreaMath.formatArea(item.areaSqMeters, state.preferredUnit)
            } else {
                AreaMath.formatLength(item.perimeterMeters)
            },
            onDismiss = { editingItem = null },
            onConfirmWithGroup = { name, note, groupId ->
                onUpdateMeta(item, name, note, groupId)
                editingItem = null
            },
        )
    }

    if (showManageGroupsSheet) {
        ManageGroupsSheet(
            groups = state.groups,
            groupCounts = state.groupCounts,
            onDismiss = { showManageGroupsSheet = false },
            onCreateGroup = onCreateGroup,
            onUpdateGroup = onUpdateGroup,
            onDeleteGroup = onDeleteGroup,
        )
    }

    if (showCreateGroupDialog) {
        CreateOrEditGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { name, colorIndex ->
                onCreateGroup(name, colorIndex)
                showCreateGroupDialog = false
            },
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_confirm_title)) },
            text = { Text(item.name) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(item)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun MeasurementHistoryCard(
    item: SavedMeasurement,
    group: MeasurementGroup?,
    unit: AreaUnit,
    formattedDate: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("history_item_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MiniPolygonPreview(
                points = item.planPoints,
                isClosed = item.isClosedPolygon,
                modifier = Modifier.size(68.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = item.shapeType?.labelAz ?: item.method.labelAz,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (group != null) {
                    GroupBadgePill(group = group)
                }
                Text(
                    text = if (item.isClosedPolygon) {
                        AreaMath.formatArea(item.areaSqMeters, unit)
                    } else {
                        AreaMath.formatLength(item.perimeterMeters)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (item.isClosedPolygon) {
                        Text(
                            text = "P: ${AreaMath.formatLength(item.perimeterMeters)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
