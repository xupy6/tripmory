package dev.tripmory.feature.trips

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.core.domain.place.LocationSource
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
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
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
private fun IosBackButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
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
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        IosBackButton(
            text = stringResource(R.string.trip_detail_back),
            onClick = onBack,
        )
        Spacer(modifier = Modifier.height(16.dp))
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            TripDetailHeader(trip = trip, onBack = onBack)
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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        trip.days.forEachIndexed { index, day ->
                            IosPill(
                                text = stringResource(
                                    R.string.trip_detail_day_tab,
                                    day.dayNumber,
                                ),
                                selected = index == selectedIndex,
                                onClick = { onDaySelected(index) },
                            )
                        }
                    }
                    val weekday = weekdays.getOrElse(
                        selectedDay.dayKey.dayOfWeek.value - 1,
                    ) { "" }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IosTextButton(
                            text = stringResource(R.string.trip_detail_previous_day),
                            onClick = { onDaySelected(selectedIndex - 1) },
                            enabled = selectedIndex > 0,
                        )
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
                            modifier = Modifier.weight(1f),
                        )
                        IosTextButton(
                            text = stringResource(R.string.trip_detail_next_day),
                            onClick = { onDaySelected(selectedIndex + 1) },
                            enabled = selectedIndex < trip.days.lastIndex,
                        )
                    }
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
}

@Composable
private fun TripDetailHeader(
    trip: TripDetailUi,
    onBack: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IosBackButton(
                text = stringResource(R.string.trip_detail_back),
                onClick = onBack,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IosTextButton(
                text = stringResource(R.string.trip_detail_amap_setup_action),
                onClick = onOpenSettings,
            )
        }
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        photos.chunked(3).forEach { rowPhotos ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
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
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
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
