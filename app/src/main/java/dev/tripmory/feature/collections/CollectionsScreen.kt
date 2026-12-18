package dev.tripmory.feature.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.tripmory.R
import dev.tripmory.core.data.collections.MemoryCollection
import dev.tripmory.ui.components.GlassPanel
import dev.tripmory.ui.components.GlassTabBarDefaults
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosScreenTitle

@Composable
fun CollectionsScreen(
    uiState: CollectionsUiState,
    onOpenCollection: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.loading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val visible = uiState.visibleCollections
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = GlassTabBarDefaults.contentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            IosScreenTitle(
                title = stringResource(R.string.collections_title),
                subtitle = stringResource(R.string.collections_subtitle),
            )
        }
        if (uiState.remaining > 0) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ClassifyingRow(remaining = uiState.remaining)
            }
        }
        if (visible.isEmpty() && uiState.remaining == 0) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassPanel(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = stringResource(R.string.collections_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.collections_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(
            items = visible,
            key = { it.category.id },
        ) { collection ->
            CollectionCard(
                collection = collection,
                onClick = { onOpenCollection(collection.category.id) },
            )
        }
    }
}

@Composable
private fun ClassifyingRow(remaining: Int) {
    GlassPanel(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = stringResource(R.string.collections_classifying, remaining),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CollectionCard(
    collection: MemoryCollection,
    onClick: () -> Unit,
) {
    val accent = memoryCategoryAccent(collection.category.id)
    IosCard(
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
    ) {
        CollectionCollage(
            covers = collection.covers,
            accent = accent,
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(accent, CircleShape),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(memoryCategoryTitleRes(collection.category.id)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(
                R.string.collections_count,
                collection.photoCount,
                collection.tripCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 2.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun CollectionCollage(
    covers: List<String>,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.20f)),
    ) {
        when {
            covers.isEmpty() -> Unit
            covers.size == 1 -> CollageImage(covers[0], Modifier.fillMaxSize())
            covers.size == 2 -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                CollageImage(covers[0], Modifier.weight(1f).fillMaxHeight())
                CollageImage(covers[1], Modifier.weight(1f).fillMaxHeight())
            }
            covers.size == 3 -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                CollageImage(covers[0], Modifier.weight(1.35f).fillMaxHeight())
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CollageImage(covers[1], Modifier.weight(1f).fillMaxWidth())
                    CollageImage(covers[2], Modifier.weight(1f).fillMaxWidth())
                }
            }
            else -> Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CollageImage(covers[0], Modifier.weight(1f).fillMaxHeight())
                    CollageImage(covers[1], Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CollageImage(covers[2], Modifier.weight(1f).fillMaxHeight())
                    CollageImage(covers[3], Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun CollageImage(
    uri: String,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = uri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}
