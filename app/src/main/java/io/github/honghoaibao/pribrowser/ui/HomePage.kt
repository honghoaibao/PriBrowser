package io.github.honghoaibao.pribrowser.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.data.PageEntry

private const val COLUMNS = 4
private const val MAX_SHORTCUTS = 8

/** Start page: a large search box and the user's saved pages. Nothing is fetched from a server. */
@Composable
fun HomePage(
    isPrivate: Boolean,
    protection: Int,
    bookmarks: List<PageEntry>,
    onSearch: () -> Unit,
    onOpen: (String) -> Unit,
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    onPrivateTab: () -> Unit,
) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrance.animateTo(1f, tween(durationMillis = 280)) }
    val accent = if (isPrivate) Color(0xFF7C3AED) else MaterialTheme.colorScheme.primary

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0f to accent.copy(alpha = 0.16f), 0.55f to Color.Transparent)),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 36.dp)
                    .graphicsLayer {
                        alpha = entrance.value
                        translationY = (1f - entrance.value) * 24.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GradientIcon(
                    if (isPrivate) R.drawable.ic_private else R.drawable.ic_shield,
                    size = 76,
                    brush = if (isPrivate) PrivateGradient else BrandGradient,
                )
                Text(
                    stringResource(if (isPrivate) R.string.private_hint else R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp),
                )
                if (!isPrivate) Muted(R.string.tagline)
                SearchBox(onSearch)
                Status(protection)
                if (isPrivate) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.padding(top = 20.dp),
                    ) {
                        Box(Modifier.padding(20.dp)) { Muted(R.string.private_explanation) }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val tile = Modifier.weight(1f)
                        QuickAction(R.drawable.ic_bookmarks, R.string.bookmarks, tile, onBookmarks)
                        QuickAction(R.drawable.ic_history, R.string.history, tile, onHistory)
                        QuickAction(R.drawable.ic_private, R.string.private_tab, tile, onPrivateTab)
                    }
                    SavedPages(bookmarks, onOpen)
                }
            }
        }
    }
}

@Composable
private fun SearchBox(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
    ) {
        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.address_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

@Composable
private fun Status(message: Int) {
    Row(modifier = Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.ic_shield),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            stringResource(message),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun QuickAction(icon: Int, label: Int, modifier: Modifier, onClick: () -> Unit) {
    PressableSurface(onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun SavedPages(bookmarks: List<PageEntry>, onOpen: (String) -> Unit) {
    Text(
        stringResource(R.string.saved_pages),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 12.dp),
    )
    if (bookmarks.isEmpty()) {
        Muted(R.string.home_hint)
        return
    }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
            bookmarks.take(MAX_SHORTCUTS).chunked(COLUMNS).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { entry -> Shortcut(entry, Modifier.weight(1f)) { onOpen(entry.url) } }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Muted(message: Int) {
    Text(
        stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Shortcut(entry: PageEntry, modifier: Modifier, onClick: () -> Unit) {
    PressableSurface(onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SiteBadge(entry.url, size = 48)
            Text(
                entry.title,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
