package com.pankqx.gallery.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pankqx.gallery.data.MediaItem

// ---------- shared element plumbing ----------

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

fun mediaKey(item: MediaItem) = "media-${item.uri}"
fun thumbKey(item: MediaItem) = "thumb-${item.uri}"

/** Makes a photo fly between the grid and the full-screen viewer. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedMedia(key: String): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val anim = LocalNavAnimScope.current ?: return this
    return with(shared) {
        this@sharedMedia.sharedElement(
            rememberSharedContentState(key = key),
            animatedVisibilityScope = anim,
        )
    }
}

// ---------- pieces used across screens ----------

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = if (navigationIcon != null) 4.dp else 20.dp,
                end = 8.dp, top = 10.dp, bottom = 6.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigationIcon?.invoke()
        Column(Modifier.weight(1f).padding(start = if (navigationIcon != null) 4.dp else 0.dp)) {
            Text(
                title,
                style = if (navigationIcon != null) MaterialTheme.typography.titleLarge
                else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        actions()
    }
}

@Composable
fun PhotoThumb(item: MediaItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val request = remember(item.uri) {
        ImageRequest.Builder(ctx)
            .data(item.uri)
            .memoryCacheKey(thumbKey(item))
            .size(360)
            .crossfade(180)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = item.name,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(1f)
            .sharedMedia(mediaKey(item))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    )
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(72.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The app's mark: a little fan of three photos. [spread] 0..1 opens the fan. */
@Composable
fun GalleryLogo(spread: Float, size: Dp, modifier: Modifier = Modifier) {
    val left = Color(0xFF7C6CF2)
    val right = Color(0xFFFF8A65)
    val front = MaterialTheme.colorScheme.surfaceContainerHighest
    val sun = Color(0xFFFFC447)
    val hill = Color(0xFF4C8DF6)
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val cardW = w * 0.56f
        val cardH = w * 0.62f
        val topLeft = Offset((w - cardW) / 2f, w * 0.16f)
        val pivot = Offset(w / 2f, topLeft.y + cardH)
        val r = CornerRadius(w * 0.07f)
        val angle = 6f + 12f * spread
        rotate(-angle, pivot) { drawRoundRect(left, topLeft, Size(cardW, cardH), r) }
        rotate(angle, pivot) { drawRoundRect(right, topLeft, Size(cardW, cardH), r) }
        drawRoundRect(front, topLeft, Size(cardW, cardH), r)
        drawCircle(sun, radius = cardW * 0.11f, center = Offset(topLeft.x + cardW * 0.7f, topLeft.y + cardH * 0.28f))
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(topLeft.x + cardW * 0.06f, topLeft.y + cardH * 0.9f)
            lineTo(topLeft.x + cardW * 0.38f, topLeft.y + cardH * 0.5f)
            lineTo(topLeft.x + cardW * 0.6f, topLeft.y + cardH * 0.74f)
            lineTo(topLeft.x + cardW * 0.74f, topLeft.y + cardH * 0.6f)
            lineTo(topLeft.x + cardW * 0.94f, topLeft.y + cardH * 0.9f)
            close()
        }
        drawPath(path, hill)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
