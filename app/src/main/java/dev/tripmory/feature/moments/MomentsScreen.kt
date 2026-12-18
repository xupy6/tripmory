package dev.tripmory.feature.moments

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.feature.trips.PhotoUi
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosPill
import dev.tripmory.ui.components.IosPrimaryButton
import dev.tripmory.ui.components.IosScreenTitle
import dev.tripmory.ui.components.IosSecondaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MomentsScreen(
    uiState: MomentsUiState,
    onOptionSelected: (Int) -> Unit,
    onGenerateAi: () -> Unit,
    onOpenSettings: () -> Unit,
    onPhotoClick: (PhotoUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAiKeyDialog by remember { mutableStateOf(false) }
    var savingPhotos by remember { mutableStateOf(false) }
    val styleLabels = listOf(
        stringResource(R.string.moments_style_gentle),
        stringResource(R.string.moments_style_concise),
        stringResource(R.string.moments_style_daily),
    )

    if (uiState.loading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IosScreenTitle(
                title = stringResource(R.string.moments_title),
                subtitle = uiState.tripTitle,
            )
        }
        if (uiState.hasPhotoSelection) {
            item {
                Text(
                    text = stringResource(R.string.moments_photo_label, uiState.photos.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.photos.chunked(3).forEach { rowPhotos ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowPhotos.forEach { photo ->
                                AsyncImage(
                                    model = photo.contentUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clickable { onPhotoClick(photo) },
                                )
                            }
                            repeat(3 - rowPhotos.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        if (uiState.hasPhotoSelection) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IosSecondaryButton(
                        text = if (savingPhotos) {
                            stringResource(R.string.moments_saving_photos)
                        } else {
                            stringResource(R.string.moments_save_n_photos, uiState.photos.size)
                        },
                        onClick = {
                            if (savingPhotos) return@IosSecondaryButton
                            savingPhotos = true
                            scope.launch {
                                val saved = runCatching {
                                    withContext(Dispatchers.IO) {
                                        savePhotosToGallery(context, uiState.photos, uiState.tripTitle)
                                    }
                                }.getOrDefault(-1)
                                savingPhotos = false
                                val message = when {
                                    saved > 0 -> context.getString(R.string.moments_saved_photos, saved)
                                    saved == 0 -> context.getString(R.string.moments_save_failed)
                                    else -> context.getString(R.string.moments_save_unsupported)
                                }
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        },
                        enabled = !savingPhotos,
                        modifier = Modifier.weight(1f),
                    )
                    IosSecondaryButton(
                        text = stringResource(R.string.moments_share_n_photos, uiState.photos.size),
                        onClick = {
                            val uris = ArrayList<Uri>(uiState.photos.map { Uri.parse(it.contentUri) })
                            val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = "image/*"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(send, context.getString(R.string.moments_share_photos)),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.moments_save_hint, uiState.photos.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                uiState.options.indices.forEach { index ->
                    IosPill(
                        text = styleLabels.getOrElse(index) { "文案${index + 1}" },
                        selected = uiState.selectedOption == index,
                        enabled = !uiState.generating,
                        onClick = { onOptionSelected(index) },
                    )
                }
            }
        }
        item {
            IosCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = stringResource(
                        if (uiState.source == MomentsSource.AI) {
                            R.string.insights_source_ai
                        } else {
                            R.string.insights_source_local
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.selectedText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (uiState.aiError) {
            item {
                Text(
                    text = stringResource(R.string.moments_ai_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IosPrimaryButton(
                    text = stringResource(R.string.moments_copy),
                    onClick = {
                        val clip = ClipData.newPlainText("Tripmory", uiState.selectedText)
                        runCatching {
                            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
                        }
                        Toast.makeText(
                            context,
                            context.getString(R.string.moments_copied),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    enabled = uiState.selectedText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                )
                IosSecondaryButton(
                    text = stringResource(R.string.moments_share),
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, uiState.selectedText)
                        }
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(send, context.getString(R.string.moments_share)),
                            )
                        }
                    },
                    enabled = uiState.selectedText.isNotBlank(),
                )
            }
        }
        item {
            IosSecondaryButton(
                text = stringResource(
                    if (uiState.generating) R.string.moments_ai_generating else R.string.moments_ai_generate,
                ),
                onClick = {
                    if (uiState.aiKeyConfigured) {
                        onGenerateAi()
                    } else {
                        showAiKeyDialog = true
                    }
                },
                enabled = !uiState.generating,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                text = stringResource(R.string.moments_ai_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showAiKeyDialog) {
        AlertDialog(
            onDismissRequest = { showAiKeyDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.moments_ai_key_title)) },
            text = { Text(stringResource(R.string.moments_ai_key_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAiKeyDialog = false
                        onOpenSettings()
                    },
                ) {
                    Text(stringResource(R.string.insights_ai_key_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiKeyDialog = false }) {
                    Text(stringResource(R.string.insights_ai_key_offline))
                }
            },
        )
    }
}
