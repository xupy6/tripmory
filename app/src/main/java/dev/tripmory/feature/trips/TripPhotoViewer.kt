package dev.tripmory.feature.trips

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.blur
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
 * Immersive photo viewer: rounded photo with pinch zoom/pan, a blurred
 * background made from a tiny (96px) copy of the photo plus its Palette theme
 * color, and an AI-caption action pinned at the top so it stays visible. The
 * main image is a single bounded AsyncImage; no full-size bitmap is blurred.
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
    val clipboard = remember { context.getSystemService(ClipboardManager::class.java) }

    LaunchedEffect(photo.mediaId) { captionViewModel.reset() }

    var themeColor by remember(photo.contentUri) { mutableStateOf<Color?>(null) }
    var aspect by remember(photo.contentUri) { mutableStateOf(3f / 4f) }
    val thumbRequest = remember(photo.contentUri) {
        ImageRequest.Builder(context)
            .data(photo.contentUri)
            .size(96)
            .allowHardware(false)
            .build()
    }
    LaunchedEffect(photo.contentUri) {
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = context.imageLoader.execute(thumbRequest).drawable?.toBitmap()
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
                // Only a tiny thumbnail is blurred; this gives the familiar
                // "photo colors around the photo" backdrop without the memory
                // spike that crashed the earlier full-size blur version.
                AsyncImage(
                    model = thumbRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.35f
                            scaleY = 1.35f
                        }
                        .blur(36.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Black.copy(alpha = 0.84f),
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(percent = 50))
                                .clickable(
                                    enabled = !captionState.generating,
                                    role = Role.Button,
                                ) {
                                    captionViewModel.generate(photo, locationText)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (captionState.generating) {
                                        R.string.photo_ai_caption_generating
                                    } else {
                                        R.string.photo_ai_caption_button
                                    },
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                        FloatingIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.trip_detail_photo_viewer_close),
                            onClick = onDismiss,
                            containerColor = Color.White.copy(alpha = 0.18f),
                            tint = Color.White,
                        )
                    }
                    // AI result/error lives at the top, above the photo, so it is
                    // never pushed below the visible area by the info card.
                    if (
                        captionState.caption != null ||
                        captionState.needsKey ||
                        captionState.failed ||
                        captionState.generating
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black.copy(alpha = 0.46f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            if (captionState.caption != null && !captionState.generating) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = captionState.caption.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(Color.White.copy(alpha = 0.18f))
                                            .clickable(role = Role.Button) {
                                                val caption = captionState.caption.orEmpty()
                                                clipboard?.setPrimaryClip(
                                                    ClipData.newPlainText("TripMory", caption),
                                                )
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.photo_ai_caption_copied),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.photo_ai_caption_copy),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            } else {
                                val captionMessage = when {
                                    captionState.generating -> stringResource(R.string.photo_ai_caption_generating)
                                    captionState.needsKey -> stringResource(R.string.photo_ai_caption_no_key)
                                    else -> stringResource(R.string.photo_ai_caption_failed)
                                }
                                Text(
                                    text = captionMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Keep the photo and its single timestamp together and
                        // fully inside the visible area. Location stays below,
                        // without a "位置：" label.
                        val footerReserve = 58.dp
                        val availableHeight = (maxHeight - footerReserve).coerceAtLeast(80.dp)
                        val imageWidth = minOf(maxWidth, availableHeight * aspect)
                        val imageHeight = imageWidth / aspect
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(imageWidth)
                                    .height(imageHeight)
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
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = photo.dateTimeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text(
                                text = locationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
