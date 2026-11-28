package dev.androidtv.twitch.ui

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.ImageRequest
import coil.size.Size as CoilSize
import dev.androidtv.twitch.data.Category
import dev.androidtv.twitch.data.Channel
import dev.androidtv.twitch.data.Video
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun Label(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified, maxLines: Int = 1) {
    BasicText(
        text = text,
        modifier = modifier,
        style = if (color == Color.Unspecified) style else style.copy(color = color),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The focus indicator shared by every focusable element: a white ring around it, 2 dp away from it
 * (the border is drawn over the padding, so it takes no room of its own).
 */
fun Modifier.focusRing(focused: Boolean, shape: Shape): Modifier =
    border(2.dp, if (focused) Palette.Text else Color.Transparent, shape).padding(4.dp)

private val TileRadius = 14.dp

/**
 * The frame of every card: a dark tile that lightens, takes the white ring and grows slightly when
 * focused. [content] gets whether the tile is focused, to read only where it is needed.
 *
 * The focus state is read only while drawing, so moving the focus recomposes no card. The scale
 * comes after the focus target: the scrolling lists bring the unscaled bounds into view, otherwise
 * the growing card would scroll them by a few pixels on the other axis.
 */
@Composable
private fun Tile(
    onClick: () -> Unit,
    modifier: Modifier,
    spacing: Dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.(focused: () -> Boolean) -> Unit,
) {
    val focusState = remember { mutableStateOf(false) }
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Column(
        modifier = modifier
            .onFocusChanged {
                val focused = it.isFocused
                if (focused != (scale.targetValue > 1f)) {
                    scope.launch { scale.animateTo(if (focused) 1.04f else 1f) }
                    // Shown one frame later. The first frame after a key press has a single vsync to
                    // finish, and it already starts the scroll: redrawing the two cards' textures in it
                    // too makes it miss. The next frames have two vsyncs.
                    scope.launch {
                        withFrameNanos {}
                        withFrameNanos {}
                        focusState.value = focused
                    }
                }
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                // Rendered once into a texture: scrolling and scaling then move a texture instead of
                // replaying every text and image, which a Chromecast's render thread can't do at 60 fps.
                // The background stays inside: drawn apart, it would cost the GPU a second fill.
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                // Drawn as shapes rather than clipped: clipping layers are costly on a Chromecast's GPU.
                val radius = CornerRadius(TileRadius.toPx())
                val width = 2.dp.toPx()
                val ringRadius = CornerRadius(radius.x - width / 2)
                onDrawBehind {
                    val focused = focusState.value
                    drawRoundRect(if (focused) Palette.Placeholder else Palette.Surface, cornerRadius = radius)
                    if (focused) {
                        drawRoundRect(
                            Palette.Text,
                            topLeft = Offset(width / 2, width / 2),
                            size = Size(size.width - width, size.height - width),
                            cornerRadius = ringRadius,
                            style = Stroke(width),
                        )
                    }
                }
            }
            .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = horizontalAlignment,
    ) {
        content { focusState.value }
    }
}

/** A name that brightens with its card's focus; only it recomposes when the focus moves. */
@Composable
private fun FocusLabel(text: String, focused: () -> Boolean) {
    Label(text, Type.Label, color = if (focused()) Palette.Text else Palette.TextSecondary)
}

/** Pill-shaped button. [filled] marks the primary or selected one. */
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    leading: (@Composable RowScope.(Color) -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val content = if (filled) Palette.Background else Palette.TextSecondary
    Row(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .focusRing(focused, CircleShape)
            .background(if (filled) Palette.Text else Palette.SurfaceHigh, CircleShape)
            .defaultMinSize(minHeight = 36.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke(this, content)
        Label(text, Type.Button, color = content)
    }
}

@Composable
fun Avatar(url: String?, size: Dp, modifier: Modifier = Modifier) {
    RoundedImage(url, corner = null, modifier.size(size), Palette.Placeholder)
}

/**
 * An image cropped to fill [modifier]'s size, its corners rounded by [corner], or cut to a circle
 * when it is null. Cards are cached GPU layers, so the clip is paid only when a card is redrawn.
 *
 * Lighter than Coil's AsyncImage, which a scrolling row creates and disposes by the dozen: an image
 * already in memory is drawn at once without a coroutine, and the image is drawn straight onto the
 * node, without a painter or a size resolver.
 */
@Composable
fun RoundedImage(url: String?, corner: Dp?, modifier: Modifier = Modifier, placeholder: Color = Palette.SurfaceHigh) {
    val context = LocalContext.current
    val image = remember(url) { mutableStateOf(url?.let { context.imageLoader.memoryCache?.get(MemoryCache.Key(it))?.bitmap?.asImageBitmap() }) }
    if (url != null && image.value == null) {
        DisposableEffect(url) {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(CoilSize.ORIGINAL)
                .target { image.value = (it as? BitmapDrawable)?.bitmap?.asImageBitmap() }
                .build()
            val disposable = context.imageLoader.enqueue(request)
            onDispose { disposable.dispose() }
        }
    }
    val shape = if (corner == null) CircleShape else RoundedCornerShape(corner)
    Spacer(
        modifier.clip(shape).drawBehind {
            val bitmap = image.value
            if (bitmap == null) {
                drawRect(placeholder)
                return@drawBehind
            }
            // Center crop: the largest part of the bitmap with the node's aspect ratio.
            val scale = maxOf(size.width / bitmap.width, size.height / bitmap.height)
            val srcWidth = (size.width / scale).roundToInt().coerceAtMost(bitmap.width)
            val srcHeight = (size.height / scale).roundToInt().coerceAtMost(bitmap.height)
            drawImage(
                bitmap,
                srcOffset = IntOffset((bitmap.width - srcWidth) / 2, (bitmap.height - srcHeight) / 2),
                srcSize = IntSize(srcWidth, srcHeight),
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            )
        },
    )
}

/** A channel's avatar as a button, with the usual focus ring around it. */
@Composable
fun AvatarButton(url: String?, size: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .focusRing(focused, CircleShape),
    ) {
        Avatar(url, size)
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Label("LIVE", Type.Badge, modifier.background(Palette.Live, RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
}

/** Card for one channel: stream preview, then avatar, name, title and category. */
@Composable
fun ChannelCard(channel: Channel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val stream = channel.stream
    Tile(onClick, modifier, spacing = 6.dp) {
        Box(Modifier.fillMaxWidth()) {
            RoundedImage(stream?.previewUrl, 8.dp, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            if (stream != null) {
                LiveBadge(Modifier.align(Alignment.TopStart).padding(6.dp))
                Label(
                    formatViewers(stream.viewers),
                    Type.Small,
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .background(Palette.Background, RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    color = Palette.Text,
                )
            }
        }
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Avatar(channel.avatarUrl, 28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Label(channel.displayName, Type.Label)
                Label(stream?.title ?: "Offline", Type.Small, color = Palette.TextSecondary)
                // Always there, so the tiles of a row keep the same height.
                Label(stream?.game.orEmpty(), Type.Small)
            }
        }
    }
}

/** Tile for a followed channel that is offline: its avatar and name. */
@Composable
fun OfflineChannelTile(channel: Channel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Tile(onClick, modifier, spacing = 5.dp, horizontalAlignment = Alignment.CenterHorizontally) { focused ->
        Avatar(channel.avatarUrl, 84.dp)
        FocusLabel(channel.displayName, focused)
    }
}

/**
 * Card for a past broadcast: preview with [badge] (its duration by default) and the watched share,
 * then title, date and category. With [channel], the card also names the channel, for lists that
 * mix several of them.
 */
@Composable
fun VideoCard(
    video: Video,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    channel: Channel? = null,
    badge: String = formatDuration(video.lengthSeconds.toLong()),
) {
    Tile(onClick, modifier, spacing = 6.dp) {
        Box(Modifier.fillMaxWidth()) {
            RoundedImage(video.previewUrl, 8.dp, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            Label(
                badge,
                Type.Small,
                Modifier
                    .align(Alignment.BottomEnd)
                    // Above the progress bar when there is one.
                    .padding(start = 6.dp, top = 6.dp, end = 6.dp, bottom = if (progress > 0f) 18.dp else 6.dp)
                    .background(Palette.Background, RoundedCornerShape(3.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                color = Palette.Text,
            )
            // How far the broadcast was watched: a rounded bar inside the preview, clear of its edges.
            if (progress > 0f) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Palette.Scrim, CircleShape),
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(Palette.Accent, CircleShape))
                }
            }
        }
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (channel != null) Avatar(channel.avatarUrl, 28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Label(video.title, Type.Label)
                Label(if (channel == null) videoDetails(video) else listOf(channel.displayName, videoDetails(video)).joinToString(" · "), Type.Small)
            }
        }
    }
}

/** Card for a category: its box art, name and audience. */
@Composable
fun CategoryCard(category: Category, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Tile(onClick, modifier, spacing = 4.dp) {
        Box(Modifier.fillMaxWidth()) {
            RoundedImage(category.boxArtUrl, 7.dp, Modifier.fillMaxWidth().aspectRatio(3f / 4f))
        }
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Label(category.displayName, Type.Label)
            Label(formatViewers(category.viewers), Type.Small)
        }
    }
}

/** "2 days ago · Category". */
fun videoDetails(video: Video): String =
    listOfNotNull(video.publishedAt.takeIf { it > 0 }?.let { formatRelativeDate(it) }, video.game).joinToString(" · ")

/** A pause symbol (two bars) shown over the video while it is paused. */
@Composable
fun PauseGlyph(modifier: Modifier = Modifier) {
    Row(
        modifier
            .size(84.dp)
            .background(Palette.Scrim, CircleShape),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) {
            Box(Modifier.size(width = 10.dp, height = 34.dp).background(Palette.Text, RoundedCornerShape(3.dp)))
        }
    }
}

@Composable
fun Spinner(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val angle by rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "spinnerAngle",
    )
    Canvas(modifier.size(size)) {
        drawArc(Palette.Text, startAngle = angle, sweepAngle = 270f, useCenter = false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** A chevron pointing left, for "Back". */
@Composable
fun BackIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(13.dp)) {
        val stroke = 1.8.dp.toPx()
        val tip = Offset(size.width * 0.3f, size.height * 0.5f)
        drawLine(color, Offset(size.width * 0.7f, size.height * 0.12f), tip, stroke, StrokeCap.Round)
        drawLine(color, tip, Offset(size.width * 0.7f, size.height * 0.88f), stroke, StrokeCap.Round)
    }
}

@Composable
fun SearchIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(15.dp)) {
        val stroke = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)
        val radius = size.minDimension * 0.34f
        val center = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(color, radius, center, style = stroke)
        drawLine(color, Offset(center.x + radius * 0.75f, center.y + radius * 0.75f), Offset(size.width * 0.92f, size.height * 0.92f), stroke.width, StrokeCap.Round)
    }
}

/** Centered message with an optional action, for loading failures and empty lists. */
@Composable
fun Message(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label(text, Type.Body, maxLines = 3)
        if (action != null) Pill(action, onAction, filled = true)
    }
}
