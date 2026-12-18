package dev.tripmory.feature.trips

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import dev.tripmory.R
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.ui.components.FloatingIconButton

/**
 * Immersive photo viewer. The backdrop is a blurred, tinted copy of the photo
 * itself (so the glow around the photo comes from its own colors); the photo is
 * framed as a rounded card. Controls are icon-only.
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
    val context = LocalContext.current
    // Decode once at a bounded size and reuse the same bitmap for both the
    // blurred backdrop and the foreground card. The previous version decoded
    // the full-resolution photo twice plus a blur layer, which could OOM and
    // crash the app when a large camera photo was opened.
    val request = remember(photo.contentUri) {
        ImageRequest.Builder(context)
            .data(photo.contentUri)
            .size(VIEWER_DECODE_PX)
            .allowHardware(false)
            .build()
    }
    val painter = rememberAsyncImagePainter(model = request)
    val intrinsic = painter.intrinsicSize
    val aspect = if (intrinsic.width > 0f && intrinsic.height > 0f) {
        (intrinsic.width / intrinsic.height).coerceIn(0.55f, 1.8f)
    } else {
        3f / 4f
    }
    val photoShape = RoundedCornerShape(28.dp)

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
                // The same photo, heavily blurred and slightly enlarged: the
                // ambient glow therefore comes from the photo's own colors.
                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.28f, scaleY = 1.28f)
                        .blur(38.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.34f),
                                    Color.Black.copy(alpha = 0.50f),
                                    Color.Black.copy(alpha = 0.82f),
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
                        Image(
                            painter = painter,
                            contentDescription = stringResource(
                                R.string.trip_detail_photo_viewer_image_description,
                            ),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspect)
                                .shadow(
                                    elevation = 24.dp,
                                    shape = photoShape,
                                    clip = false,
                                    ambientColor = Color.Black,
                                    spotColor = Color.Black,
                                )
                                .clip(photoShape)
                                .border(1.dp, Color.White.copy(alpha = 0.28f), photoShape),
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

private const val VIEWER_DECODE_PX = 1280
