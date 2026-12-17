package dev.tripmory.feature.trips

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.core.domain.place.LocationSource

@Composable
fun TripPhotoViewer(
    photo: PhotoUi,
    onDismiss: () -> Unit,
) {
    val locationText = when (photo.locationSource) {
        LocationSource.UNKNOWN -> stringResource(R.string.trip_detail_location_unknown)
        LocationSource.INFERRED -> photo.placeLabel?.let { label ->
            stringResource(R.string.trip_detail_photo_location_inferred_with_label, label)
        } ?: stringResource(R.string.trip_detail_photo_location_inferred)
        LocationSource.EXACT -> photo.placeLabel
            ?: stringResource(R.string.trip_detail_location_unresolved)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.trip_detail_photo_viewer_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.trip_detail_photo_viewer_close))
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = photo.contentUri,
                        contentDescription = stringResource(
                            R.string.trip_detail_photo_viewer_image_description,
                        ),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Text(
                    text = stringResource(
                        R.string.trip_detail_photo_viewer_time,
                        photo.dateTimeLabel,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.trip_detail_photo_viewer_location,
                        locationText,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
