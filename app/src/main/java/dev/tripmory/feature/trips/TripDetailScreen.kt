package dev.tripmory.feature.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.ui.components.FloatingIconButton
import dev.tripmory.ui.components.GlassPanel
import dev.tripmory.ui.components.IosPill
import dev.tripmory.ui.components.IosTextButton

@Composable
fun TripDetailScreen(
    uiState: TripDetailUiState,
    onBack: () -> Unit,
    onDaySelected: (Int) -> Unit,
    onPhotoClick: (PhotoUi) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaceOnMap: (placeGroupId: String, label: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        uiState.trip == null -> {
            TripNotFound(onBack = onBack, modifier = modifier)
        }

        else -> {
            TripDetailContent(
                trip = uiState.trip,
                selectedDayIndex = uiState.selectedDayIndex,
                amapHint = uiState.amapHint,
                onBack = onBack,
                onDaySelected = onDaySelected,
                onPhotoClick = onPhotoClick,
                onOpenSettings = onOpenSettings,
                onOpenPlaceOnMap = onOpenPlaceOnMap,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun TripNotFound(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 72.dp, bottom = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.trip_detail_not_found_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.trip_detail_not_found_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TripDetailContent(
    trip: TripDetailUi,
    selectedDayIndex: Int,
    amapHint: AmapSetupHint?,
    onBack: () -> Unit,
    onDaySelected: (Int) -> Unit,
    onPhotoClick: (PhotoUi) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaceOnMap: (placeGroupId: String, label: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = if (trip.days.isEmpty()) {
        0
    } else {
        selectedDayIndex.coerceIn(0, trip.days.lastIndex)
    }
    val selectedDay = trip.days.getOrNull(selectedIndex)
    val weekdays = stringArrayResource(R.array.trip_detail_weekdays)

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Leave room for the fixed floating back button (top) and the
            // floating day switcher at the bottom; content scrolls underneath.
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                TripDetailHeader(trip = trip)
            }

            if (amapHint != null) {
                item {
                    AmapSetupHintCard(
                        hint = amapHint,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            if (selectedDay == null) {
                item {
                    Text(
                        text = stringResource(R.string.trip_detail_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val weekday = weekdays.getOrElse(
                            selectedDay.dayKey.dayOfWeek.value - 1,
                        ) { "" }
                        Text(
                            text = stringResource(
                                R.string.trip_detail_date_label,
                                selectedDay.dayKey.monthValue,
                                selectedDay.dayKey.dayOfMonth,
                                weekday,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DaySummaryCard(selectedDay)
                    }
                }

                items(
                    items = selectedDay.groups,
                    key = { it.key },
                ) { group ->
                    PlaceGroupSection(
                        group = group,
                        onPhotoClick = onPhotoClick,
                        onOpenMap = group.placeGroupId?.let { placeGroupId ->
                            { onOpenPlaceOnMap(placeGroupId, group.label) }
                        },
                    )
                }
            }
        }

        // Fixed top day bar, positioned immediately to the right of the
        // floating back button pinned by TripmoryApp. Selected = black pill,
        // unselected = plain gray, matching the reference navigation style.
        if (trip.days.size > 1) {
            val barShape = RoundedCornerShape(percent = 50)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 76.dp, top = 8.dp, end = 20.dp)
                    // About three DAY pills at a time; more days scroll horizontally.
                    .widthIn(max = 206.dp)
                    .height(44.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = barShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.16f),
                    )
                    .clip(barShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.80f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                        shape = barShape,
                    )
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    trip.days.forEachIndexed { index, day ->
                        val selected = index == selectedIndex
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .clickable(role = Role.Button) { onDaySelected(index) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.trip_detail_day_tab,
                                    day.dayNumber,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Two separate oval day switchers pinned bottom-left and bottom-right.
        if (trip.days.size > 1) {
            DayOvalButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.trip_detail_previous_day),
                enabled = selectedIndex > 0,
                onClick = { onDaySelected(selectedIndex - 1) },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 18.dp),
            )
            DayOvalButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.trip_detail_next_day),
                enabled = selectedIndex < trip.days.lastIndex,
                onClick = { onDaySelected(selectedIndex + 1) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 18.dp),
            )
        }
    }
}

@Composable
private fun TripDetailHeader(
    trip: TripDetailUi,
) {
    Column {
        Text(
            text = trip.title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(
                R.string.trips_days_photos,
                trip.dayCount,
                trip.photoCount,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AmapSetupHintCard(
    hint: AmapSetupHint,
    onOpenSettings: () -> Unit,
) {
    val text = stringResource(
        when (hint) {
            AmapSetupHint.NO_KEY -> R.string.trip_detail_amap_hint_no_key
            AmapSetupHint.NO_CONSENT -> R.string.trip_detail_amap_hint_no_consent
            AmapSetupHint.NO_KEY_OR_CONSENT -> R.string.trip_detail_amap_hint_no_key_or_consent
        },
    )
    GlassPanel(contentPadding = PaddingValues(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            FloatingIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.trip_detail_amap_setup_action),
                onClick = onOpenSettings,
                size = 36.dp,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun DayOvalButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .width(64.dp)
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.36f)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.18f),
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape = shape,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun DaySummaryCard(day: DayUi) {
    val summary = if (day.resolvedPlaceCount != null) {
        stringResource(
            R.string.trip_detail_day_summary_with_places,
            day.resolvedPlaceCount,
            day.photoCount,
            day.firstPhotoTime,
            day.lastPhotoTime,
        )
    } else {
        stringResource(
            R.string.trip_detail_day_summary,
            day.photoCount,
            day.firstPhotoTime,
            day.lastPhotoTime,
        )
    }

    GlassPanel {
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlaceGroupSection(
    group: PlaceGroupUi,
    onPhotoClick: (PhotoUi) -> Unit,
    onOpenMap: (() -> Unit)? = null,
) {
    val title = group.label ?: if (group.isUnknownLocation) {
        stringResource(R.string.trip_detail_location_unknown)
    } else {
        stringResource(R.string.trip_detail_location_unresolved)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onOpenMap != null) {
                        Modifier.clickable(onClick = onOpenMap)
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (onOpenMap != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.Place,
                    contentDescription = stringResource(R.string.trip_detail_open_map),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = stringResource(
                R.string.trip_detail_group_meta,
                group.timeRangeLabel,
                group.photoCount,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp),
        )
        if (group.label == null && group.gpsCoordinates != null) {
            Text(
                text = stringResource(
                    R.string.trip_detail_gps_coordinates,
                    group.gpsCoordinates,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
        PhotoGrid(
            photos = group.photos,
            onPhotoClick = onPhotoClick,
        )
    }
}

@Composable
private fun PhotoGrid(
    photos: List<PhotoUi>,
    onPhotoClick: (PhotoUi) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        photos.chunked(3).forEach { rowPhotos ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowPhotos.forEach { photo ->
                    PhotoThumbnail(
                        photo = photo,
                        onClick = { onPhotoClick(photo) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowPhotos.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PhotoThumbnail(
    photo: PhotoUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeRes = when (photo.locationSource) {
        LocationSource.EXACT -> null
        LocationSource.INFERRED -> R.string.trip_detail_photo_badge_inferred
        LocationSource.UNKNOWN -> R.string.trip_detail_photo_badge_unknown
    }
    val badgeText = badgeRes?.let { stringResource(it) }
    val description = if (badgeText == null) {
        stringResource(R.string.trip_detail_photo_description, photo.timeLabel)
    } else {
        stringResource(
            R.string.trip_detail_photo_description_with_status,
            photo.timeLabel,
            badgeText,
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = photo.contentUri,
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (badgeText != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp),
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.65f),
                contentColor = Color.White,
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
        }
    }
}
