package dev.tripmory.feature.trips

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import dev.tripmory.R
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.ui.components.FloatingIconButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Immersive photo viewer: rounded photo with pinch zoom/pan, a background
 * tinted from the photo itself (Palette), and an AI-caption button. The image
 * is loaded through one bounded AsyncImage request (no full-screen blur layer),
 * keeping it stable on real devices.
 */
@Composable
fun TripPhotoViewer(
    photo: PhotoUi,
    onDismiss: () -> Unit,
    captionViewModel: PhotoCaptionViewModel = hiltViewModel(),
) {
    val locationText = when (photo.locationSource) {
        LocationSource.UNKNOWN -> stringResource(R.string.trip_detail_location_unknown)
        LocationSource.INFERRED -> photo.placeLabel?.let { label ->
            stringResource(R.string.trip_detail_photo_location_inferred_with_label, label)
        } ?: stringResource(R.string.trip_detail_photo_location_inferred)
        LocationSource.EXACT -> photo.placeLabel
            ?: stringResource(R.string.trip_detail_location_unresolved)
    }
    val captionState by captionViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(photo.mediaId) { captionViewModel.reset() }

    var themeColor by remember(photo.contentUri) { mutableStateOf<Color?>(null) }
    var aspect by remember(photo.contentUri) { mutableStateOf(3f / 4f) }
    LaunchedEffect(photo.contentUri) {
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(photo.contentUri)
                    .size(96)
                    .allowHardware(false)
                    .build()
                val bitmap = context.imageLoader.execute(request).drawable?.toBitmap()
                    ?: return@runCatching null
                val palette = Palette.from(bitmap).generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.dominantSwatch
                    ?: palette.mutedSwatch
                val ratio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
                Pair(swatch?.rgb?.let(::Color), ratio)
            }.getOrNull()
        }
        if (extracted != null) {
            extracted.first?.let { themeColor = it }
            extracted.second.takeIf { it > 0f }?.let { aspect = it.coerceIn(0.5f, 2f) }
        }
    }
    val background by animateColorAsState(
        targetValue = themeColor ?: Color(0xFF151517),
        label = "photo_theme_background",
    )

    var scale by remember(photo.mediaId) { mutableStateOf(1f) }
    var offset by remember(photo.mediaId) { mutableStateOf(Offset.Zero) }
    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
        scale = newScale
        offset = if (newScale > 1f) offset + panChange else Offset.Zero
    }
    val request = remember(photo.contentUri) {
        ImageRequest.Builder(context)
            .data(photo.contentUri)
            .size(1600)
            .allowHardware(false)
            .build()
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
                                    lerp(background, Color.Black, 0.28f),
                                    lerp(background, Color.Black, 0.72f),
                                    Color.Black.copy(alpha = 0.94f),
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(28.dp))
                                .transformable(state = transformableState),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = request,
                                contentDescription = stringResource(
                                    R.string.trip_detail_photo_viewer_image_description,
                                ),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
                                    },
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.34f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(percent = 50))
                                    .clickable(
                                        enabled = !captionState.generating,
                                        role = Role.Button,
                                    ) {
                                        captionViewModel.generate(photo, locationText)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (captionState.generating) {
                                            R.string.photo_ai_caption_generating
                                        } else {
                                            R.string.photo_ai_caption_button
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                        captionState.caption?.let { caption ->
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                        if (captionState.needsKey) {
                            Text(
                                text = stringResource(R.string.photo_ai_caption_no_key),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else if (captionState.failed) {
                            Text(
                                text = stringResource(R.string.photo_ai_caption_failed),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
