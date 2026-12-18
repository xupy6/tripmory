package dev.tripmory.feature.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.core.data.scan.PhotoAccess
import dev.tripmory.core.data.scan.ScanPhase
import dev.tripmory.core.data.scan.ScanRun
import dev.tripmory.core.data.scan.ScanRunState
import dev.tripmory.core.data.scan.ScanSummary
import dev.tripmory.core.domain.scan.ScanRangePreset
import dev.tripmory.core.domain.scan.ScanRangeSelection
import dev.tripmory.ui.components.FloatingIconButton
import dev.tripmory.ui.components.GlassTabBarDefaults
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosPill
import dev.tripmory.ui.components.IosPrimaryButton
import dev.tripmory.ui.components.IosScreenTitle
import dev.tripmory.ui.components.IosSecondaryButton
import dev.tripmory.ui.components.IosSectionHeader
import dev.tripmory.ui.components.IosTextButton
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(
    uiState: TripsUiState,
    photoAccess: PhotoAccess,
    mediaLocationRequired: Boolean,
    mediaLocationGranted: Boolean,
    onPresetSelected: (ScanRangePreset) -> Unit,
    onCustomRangeSelected: (LocalDate, LocalDate) -> Unit,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrip: (String) -> Unit,
    onHideTrip: (TripCardUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCustomRangePicker by rememberSaveable { mutableStateOf(false) }
    var showScanSheet by rememberSaveable { mutableStateOf(false) }

    if (uiState.loading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    // The list runs underneath the floating glass bar; [GlassTabBarDefaults.contentClearance]
    // lets the last card scroll clear of it, and navigationBarsPadding keeps the
    // list viewport above the system navigation bar.
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = GlassTabBarDefaults.contentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.brand_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.surface,
                        )
                    }
                }
                FloatingIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.scan_open_action),
                    onClick = { showScanSheet = true },
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        val hasTrips = uiState.trips.isNotEmpty()
        if (hasTrips) {
            item {
                IosSectionHeader(
                    text = if (uiState.isScanning) {
                        stringResource(R.string.trips_section_previous)
                    } else {
                        stringResource(R.string.trips_section_count, uiState.trips.size)
                    },
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(
                items = uiState.trips,
                key = { it.id },
            ) { trip ->
                TripCard(
                    trip = trip,
                    onOpen = { onOpenTrip(trip.id) },
                    onHide = { onHideTrip(trip) },
                )
            }
        } else {
            item {
                EmptyTripsCard(uiState)
            }
        }
    }

    if (showCustomRangePicker) {
        val today = LocalDate.now()
        val (startDate, endDateInclusive) = uiState.selectedRange.dates(today)
        ScanRangePickerDialog(
            initialStartDate = startDate,
            initialEndDateInclusive = endDateInclusive,
            onDismiss = { showCustomRangePicker = false },
            onConfirm = { start, end ->
                showCustomRangePicker = false
                onCustomRangeSelected(start, end)
            },
        )
    }

    if (showScanSheet) {
        ModalBottomSheet(
            onDismissRequest = { showScanSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            ScanSheetContent(
                uiState = uiState,
                photoAccess = photoAccess,
                mediaLocationRequired = mediaLocationRequired,
                mediaLocationGranted = mediaLocationGranted,
                onPresetSelected = onPresetSelected,
                onCustomRangeClick = { showCustomRangePicker = true },
                onStartScan = onStartScan,
                onCancelScan = onCancelScan,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanSheetContent(
    uiState: TripsUiState,
    photoAccess: PhotoAccess,
    mediaLocationRequired: Boolean,
    mediaLocationGranted: Boolean,
    onPresetSelected: (ScanRangePreset) -> Unit,
    onCustomRangeClick: () -> Unit,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val today = LocalDate.now()
    val (rangeStart, rangeEnd) = uiState.selectedRange.dates(today)
    val needsPermissionHint = photoAccess != PhotoAccess.FULL ||
        (mediaLocationRequired && !mediaLocationGranted)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
    ) {
        Text(
            text = stringResource(R.string.scan_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScanRangePreset.entries.forEach { preset ->
                IosPill(
                    text = scanRangeLabel(preset),
                    selected = uiState.selectedRange == ScanRangeSelection.Preset(preset),
                    enabled = !uiState.isScanning,
                    onClick = { onPresetSelected(preset) },
                )
            }
            IosPill(
                text = stringResource(R.string.scan_range_custom),
                selected = uiState.selectedRange is ScanRangeSelection.Custom,
                enabled = !uiState.isScanning,
                onClick = onCustomRangeClick,
            )
        }
        if (uiState.selectedRange is ScanRangeSelection.Custom) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatScanDateRange(rangeStart, rangeEnd),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (needsPermissionHint && !uiState.isScanning) {
            Spacer(modifier = Modifier.height(8.dp))
            PermissionHintRow(
                photoAccess = photoAccess,
                mediaLocationRequired = mediaLocationRequired,
                mediaLocationGranted = mediaLocationGranted,
                onOpenSettings = onOpenSettings,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        val activeRun = uiState.scanRun?.takeIf {
            it.state == ScanRunState.ENQUEUED || it.state == ScanRunState.RUNNING
        }
        if (activeRun != null) {
            ScanProgress(activeRun)
            Spacer(modifier = Modifier.height(12.dp))
            IosSecondaryButton(
                text = stringResource(R.string.scan_cancel),
                onClick = onCancelScan,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val run = uiState.scanRun
            when (run?.state) {
                ScanRunState.FAILED -> {
                    ScanMessage(
                        text = if (run.error == "permission_revoked") {
                            stringResource(R.string.scan_failed_permission)
                        } else {
                            stringResource(R.string.scan_failed_generic)
                        },
                        isError = true,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ScanRunState.CANCELED -> {
                    ScanMessage(
                        text = stringResource(R.string.scan_canceled),
                        isError = false,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                else -> Unit
            }

            IosPrimaryButton(
                text = when {
                    photoAccess == PhotoAccess.DENIED ->
                        stringResource(R.string.scan_start_authorize)
                    uiState.scanSummary != null ->
                        stringResource(R.string.scan_rescan)
                    else -> stringResource(R.string.scan_start)
                },
                onClick = onStartScan,
                enabled = !uiState.isScanning,
                modifier = Modifier.fillMaxWidth(),
            )

            uiState.scanSummary?.let { summary ->
                Spacer(modifier = Modifier.height(10.dp))
                ScanSummaryText(summary)
            }
        }
    }
}

/** Only surfaces permission problems; fully granted state stays out of the UI. */
@Composable
private fun PermissionHintRow(
    photoAccess: PhotoAccess,
    mediaLocationRequired: Boolean,
    mediaLocationGranted: Boolean,
    onOpenSettings: () -> Unit,
) {
    val photoHint = when (photoAccess) {
        PhotoAccess.FULL -> null
        PhotoAccess.PARTIAL -> stringResource(R.string.permission_photo_partial)
        PhotoAccess.DENIED -> stringResource(R.string.permission_photo_denied)
    }
    val locationHint = if (mediaLocationRequired && !mediaLocationGranted) {
        stringResource(R.string.permission_location_denied)
    } else {
        null
    }
    val hint = listOfNotNull(photoHint, locationHint).joinToString(" · ")
    if (hint.isEmpty()) return

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = if (photoAccess == PhotoAccess.DENIED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        FloatingIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.permission_open_settings),
            onClick = onOpenSettings,
            size = 32.dp,
            iconSize = 16.dp,
        )
    }
}

@Composable
private fun ScanProgress(run: ScanRun) {
    val done = run.done
    val total = run.total
    val progress = if (run.phase == ScanPhase.READING && done != null && total != null && total > 0) {
        (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }

    Text(
        text = scanProgressText(run),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    if (progress != null) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(percent = 50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = trackColor,
        )
    } else {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(percent = 50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = trackColor,
        )
    }
}

@Composable
private fun scanProgressText(run: ScanRun): String {
    if (run.state == ScanRunState.ENQUEUED) {
        return stringResource(R.string.scan_enqueued)
    }
    return when (run.phase) {
        ScanPhase.READING -> {
            val done = run.done
            val total = run.total
            if (done != null && total != null && total > 0) {
                stringResource(R.string.scan_reading_progress, done, total)
            } else if (done != null) {
                stringResource(R.string.scan_reading_progress_unknown, done)
            } else {
                stringResource(R.string.scan_reading)
            }
        }
        ScanPhase.DETECTING -> stringResource(R.string.scan_detecting)
        ScanPhase.SAVING -> stringResource(R.string.scan_saving)
        null -> stringResource(R.string.scan_running)
    }
}

@Composable
private fun ScanMessage(text: String, isError: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
        },
        contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun ScanSummaryText(summary: ScanSummary) {
    Text(
        text = stringResource(R.string.scan_summary_counts, summary.scannedCount),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EmptyTripsCard(uiState: TripsUiState) {
    val summary = uiState.scanSummary
    val (title, body) = when {
        uiState.isScanning -> {
            stringResource(R.string.trips_empty_scanning_title) to
                stringResource(R.string.trips_empty_scanning)
        }
        summary == null -> {
            stringResource(R.string.trips_empty_not_scanned_title) to
                stringResource(R.string.trips_empty_not_scanned_body)
        }
        summary.scannedCount == 0 -> {
            stringResource(R.string.trips_empty_no_photos_title) to
                stringResource(R.string.trips_empty_no_photos_body)
        }
        else -> {
            stringResource(R.string.trips_empty_no_trips_title) to
                stringResource(R.string.trips_empty_no_trips_body)
        }
    }

    IosCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TripCard(
    trip: TripCardUi,
    onOpen: () -> Unit,
    onHide: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val collage = trip.photoContentUris.ifEmpty {
        listOfNotNull(trip.coverContentUri)
    }
    IosCard(
        onClick = onOpen,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    val placeCount = trip.placeGroupCount ?: trip.locationCount
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = trip.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (placeCount != null) {
                                stringResource(
                                    R.string.trips_photos_places,
                                    trip.photoCount,
                                    placeCount,
                                )
                            } else {
                                stringResource(
                                    R.string.trips_photos_only,
                                    trip.photoCount,
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Box {
                    FloatingIconButton(
                        icon = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.trips_more_action),
                        onClick = { menuExpanded = true },
                        size = 32.dp,
                        iconSize = 18.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trips_hide_action)) },
                            onClick = {
                                menuExpanded = false
                                onHide()
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            TripPhotoCollage(uris = collage)
        }
    }
}

/**
 * A deliberately staggered strip of up to four rounded photos, with slight
 * rotations and varied heights, so trip cards feel like travel memories rather
 * than a neat grid.
 */
@Composable
private fun TripPhotoCollage(
    uris: List<String>,
    modifier: Modifier = Modifier,
) {
    val images = uris.take(4)
    if (images.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(100.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    if (images.size == 1) {
        AsyncImage(
            model = images.first(),
            contentDescription = stringResource(R.string.trips_cover_description),
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(20.dp)),
        )
        return
    }
    val weights = listOf(1.12f, 1.0f, 1.12f, 1.0f)
    val heights = listOf(102.dp, 86.dp, 108.dp, 92.dp)
    val rotations = listOf(-3f, 2f, -2f, 3f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        images.forEachIndexed { index, uri ->
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(weights.getOrElse(index) { 1f })
                    .height(heights.getOrElse(index) { 128.dp })
                    .graphicsLayer(rotationZ = rotations.getOrElse(index) { 0f })
                    .clip(RoundedCornerShape(18.dp)),
            )
        }
    }
}

@Composable
private fun scanRangeLabel(preset: ScanRangePreset): String = stringResource(
    when (preset) {
        ScanRangePreset.ONE_MONTH -> R.string.scan_range_one_month
        ScanRangePreset.THREE_MONTHS -> R.string.scan_range_three_months
        ScanRangePreset.SIX_MONTHS -> R.string.scan_range_six_months
        ScanRangePreset.ONE_YEAR -> R.string.scan_range_one_year
    },
)
