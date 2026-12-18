package dev.tripmory.feature.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.ui.components.FloatingIconButton

/**
 * Immersive photo viewer, kept deliberately simple and robust. An earlier
 * version decoded a huge photo and blurred a full-screen copy in a Dialog,
 * which crashed on real devices. This version uses one screen-sized AsyncImage
 * and a gradient backdrop only; rounded corners and a translucent info card
 * keep the design without the risky blur/large-bitmap path.
 */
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
            color = Color.Black,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF1B1B1D),
                                    Color(0xFF070708),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 10.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        FloatingIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.trip_detail_photo_viewer_close),
                            onClick = onDismiss,
                            containerColor = Color.White.copy(alpha = 0.18f),
                            tint = Color.White,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = photo.contentUri,
                            contentDescription = stringResource(
                                R.string.trip_detail_photo_viewer_image_description,
                            ),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp)),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.trip_detail_photo_viewer_time,
                                photo.dateTimeLabel,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(
                                R.string.trip_detail_photo_viewer_location,
                                locationText,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
