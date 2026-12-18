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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.tripmory.BuildConfig
import dev.tripmory.R
import dev.tripmory.core.data.scan.PhotoAccess
import dev.tripmory.core.data.scan.ScanPhase
import dev.tripmory.core.data.scan.ScanRun
import dev.tripmory.core.data.scan.ScanRunState
import dev.tripmory.core.data.scan.ScanSummary
import dev.tripmory.core.domain.scan.ScanRangePreset
import dev.tripmory.core.domain.scan.ScanRangeSelection
import dev.tripmory.core.domain.trip.TripTitleFormatter
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosPill
import dev.tripmory.ui.components.IosPrimaryButton
import dev.tripmory.ui.components.IosScreenTitle
import dev.tripmory.ui.components.IosSecondaryButton
import dev.tripmory.ui.components.IosSectionHeader
import dev.tripmory.ui.components.IosTextButton
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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

    if (uiState.loading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            IosScreenTitle(
                title = stringResource(R.string.trips_title),
                subtitle = stringResource(R.string.trips_subtitle),
            )
        }

        item {
            ScanCard(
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

        val hasTrips = uiState.trips.isNotEmpty()
        if (hasTrips) {
            item {
                IosSectionHeader(
                    text = if (uiState.isScanning) {
                        stringResource(R.string.trips_section_previous)
                    } else {
                        stringResource(R.string.trips_section_count, uiState.trips.size)
                    },
                    modifier = Modifier.padding(top = 4.dp),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanCard(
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

    IosCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.scan_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.scan_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.scan_range_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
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
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = stringResource(R.string.scan_range_current),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatScanDateRange(rangeStart, rangeEnd),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        PermissionStatusLine(
            photoAccess = photoAccess,
            mediaLocationRequired = mediaLocationRequired,
            mediaLocationGranted = mediaLocationGranted,
            showSettings = !uiState.isScanning,
            onOpenSettings = onOpenSettings,
        )
        Spacer(modifier = Modifier.height(14.dp))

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
                    if (BuildConfig.DEBUG && run.error != "permission_revoked") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(
                                R.string.scan_debug_error,
                                run.error ?: stringResource(R.string.scan_debug_unknown_error),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.scan_debug_phase,
                                run.phase?.name ?: stringResource(R.string.scan_debug_no_phase),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        run.errorDetail?.takeIf { it.isNotBlank() }?.let { detail ->
                            Text(
                                text = stringResource(R.string.scan_debug_detail, detail),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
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
                Spacer(modifier = Modifier.height(12.dp))
                ScanSummaryText(summary)
            }
            if (BuildConfig.DEBUG) {
                uiState.scanRun?.debugSummary?.let { debug ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.scan_debug_summary, debug),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusLine(
    photoAccess: PhotoAccess,
    mediaLocationRequired: Boolean,
    mediaLocationGranted: Boolean,
    showSettings: Boolean,
    onOpenSettings: () -> Unit,
) {
    val photoLabel = stringResource(
        when (photoAccess) {
            PhotoAccess.FULL -> R.string.permission_photo_full
            PhotoAccess.PARTIAL -> R.string.permission_photo_partial
            PhotoAccess.DENIED -> R.string.permission_photo_denied
        },
    )
    val permissionLabel = if (mediaLocationRequired) {
        val locationLabel = stringResource(
            if (mediaLocationGranted) {
                R.string.permission_location_granted
            } else {
                R.string.permission_location_denied
            },
        )
        "$photoLabel · $locationLabel"
    } else {
        photoLabel
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = permissionLabel,
            style = MaterialTheme.typography.bodySmall,
            color = if (photoAccess == PhotoAccess.DENIED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        if (showSettings && (photoAccess != PhotoAccess.FULL ||
                (mediaLocationRequired && !mediaLocationGranted))
        ) {
            IosTextButton(
                text = stringResource(R.string.permission_open_settings),
                onClick = onOpenSettings,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            )
        }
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
    if (progress != null) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(percent = 50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    } else {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(percent = 50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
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
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        shape = RoundedCornerShape(12.dp),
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
    val rangeLabel = runCatching {
        TripTitleFormatter.fallbackTitle(
            startAt = Instant.ofEpochMilli(summary.rangeStartMs),
            endAt = Instant.ofEpochMilli(summary.rangeEndMs - 1),
            zoneId = ZoneId.systemDefault(),
        )
    }.getOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(
                R.string.scan_summary_counts,
                summary.scannedCount,
                summary.skippedCount,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!rangeLabel.isNullOrEmpty()) {
            Text(
                text = stringResource(R.string.scan_summary_range, rangeLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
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
    IosCard(
        onClick = onOpen,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (trip.coverContentUri != null) {
                    AsyncImage(
                        model = trip.coverContentUri,
                        contentDescription = stringResource(R.string.trips_cover_description),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val placeCount = trip.placeGroupCount ?: trip.locationCount
                    Text(
                        text = if (placeCount != null) {
                            stringResource(
                                R.string.trips_days_photos_places,
                                trip.dayCount,
                                trip.photoCount,
                                placeCount,
                            )
                        } else {
                            stringResource(
                                R.string.trips_days_photos,
                                trip.dayCount,
                                trip.photoCount,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    val hideDescription = stringResource(
                        R.string.trips_hide_content_description,
                        trip.title,
                    )
                    IosTextButton(
                        text = stringResource(R.string.trips_hide_action),
                        onClick = onHide,
                        color = MaterialTheme.colorScheme.error,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.semantics {
                            contentDescription = hideDescription
                        },
                    )
                }
            }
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
