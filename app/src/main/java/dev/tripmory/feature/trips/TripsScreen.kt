package dev.tripmory.feature.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import dev.tripmory.core.domain.trip.TripTitleFormatter
import java.time.Instant
import java.time.ZoneId

@Composable
fun TripsScreen(
    uiState: TripsUiState,
    photoAccess: PhotoAccess,
    mediaLocationRequired: Boolean,
    mediaLocationGranted: Boolean,
    onPresetSelected: (ScanRangePreset) -> Unit,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrip: (String) -> Unit,
    onHideTrip: (TripCardUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.loading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.trips_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.trips_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            ScanCard(
                uiState = uiState,
                photoAccess = photoAccess,
                mediaLocationRequired = mediaLocationRequired,
                mediaLocationGranted = mediaLocationGranted,
                onPresetSelected = onPresetSelected,
                onStartScan = onStartScan,
                onCancelScan = onCancelScan,
                onOpenSettings = onOpenSettings,
            )
        }

        val hasTrips = uiState.trips.isNotEmpty()
        if (hasTrips) {
            item {
                Text(
                    text = if (uiState.isScanning) {
                        stringResource(R.string.trips_section_previous)
                    } else {
                        stringResource(R.string.trips_section_count, uiState.trips.size)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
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
}

@Composable
private fun ScanCard(
    uiState: TripsUiState,
    photoAccess: PhotoAccess,
    mediaLocationRequired: Boolean,
    mediaLocationGranted: Boolean,
    onPresetSelected: (ScanRangePreset) -> Unit,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.scan_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.scan_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.scan_range_label),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScanRangePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = uiState.selectedPreset == preset,
                        onClick = { onPresetSelected(preset) },
                        enabled = !uiState.isScanning,
                        label = { Text(scanRangeLabel(preset)) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            PermissionStatusLine(
                photoAccess = photoAccess,
                mediaLocationRequired = mediaLocationRequired,
                mediaLocationGranted = mediaLocationGranted,
                showSettings = !uiState.isScanning,
                onOpenSettings = onOpenSettings,
            )
            Spacer(modifier = Modifier.height(12.dp))

            val activeRun = uiState.scanRun?.takeIf {
                it.state == ScanRunState.ENQUEUED || it.state == ScanRunState.RUNNING
            }
            if (activeRun != null) {
                ScanProgress(activeRun)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCancelScan,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.scan_cancel))
                }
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
                            Spacer(modifier = Modifier.height(4.dp))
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
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    ScanRunState.CANCELED -> {
                        ScanMessage(
                            text = stringResource(R.string.scan_canceled),
                            isError = false,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    else -> Unit
                }

                Button(
                    onClick = onStartScan,
                    enabled = !uiState.isScanning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = when {
                            photoAccess == PhotoAccess.DENIED ->
                                stringResource(R.string.scan_start_authorize)
                            uiState.scanSummary != null ->
                                stringResource(R.string.scan_rescan)
                            else -> stringResource(R.string.scan_start)
                        },
                    )
                }

                uiState.scanSummary?.let { summary ->
                    Spacer(modifier = Modifier.height(10.dp))
                    ScanSummaryText(summary)
                }
                if (BuildConfig.DEBUG) {
                    uiState.scanRun?.debugSummary?.let { debug ->
                        Spacer(modifier = Modifier.height(4.dp))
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
            style = MaterialTheme.typography.labelMedium,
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
            TextButton(
                onClick = onOpenSettings,
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(stringResource(R.string.permission_open_settings))
            }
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
    Spacer(modifier = Modifier.height(6.dp))
    if (progress != null) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
        shape = RoundedCornerShape(10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TripCard(
    trip: TripCardUi,
    onOpen: () -> Unit,
    onHide: () -> Unit,
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 92.dp, height = 80.dp)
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (trip.locationCount != null) {
                            stringResource(
                                R.string.trips_days_photos_places,
                                trip.dayCount,
                                trip.photoCount,
                                trip.locationCount,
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
                    TextButton(
                        onClick = onHide,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.semantics {
                            contentDescription = hideDescription
                        },
                    ) {
                        Text(stringResource(R.string.trips_hide_action))
                    }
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
    },
)
