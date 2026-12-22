package com.polychat.app

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polychat.app.data.CharacterEntity
import com.polychat.app.ui.theme.Chip
import com.polychat.app.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

fun formatCount(n: Long): String {
    return when {
        n >= 1_000_000 -> {
            val v = n / 1_000_000.0
            if (v % 1.0 == 0.0) "${v.toInt()}M" else String.format(Locale.US, "%.1fM", v)
        }
        n >= 1_000 -> {
            val v = n / 1000.0
            if (v % 1.0 == 0.0) "${v.toInt()}K" else String.format(Locale.US, "%.1fK", v)
        }
        else -> n.toString()
    }
}

fun lighten(c: Color, f: Float): Color = Color(
    red = c.red + (1f - c.red) * f,
    green = c.green + (1f - c.green) * f,
    blue = c.blue + (1f - c.blue) * f,
    alpha = c.alpha
)

fun darken(c: Color, f: Float): Color = Color(
    red = c.red * (1f - f),
    green = c.green * (1f - f),
    blue = c.blue * (1f - f),
    alpha = c.alpha
)

@Composable
fun rememberUriBitmap(uri: String?): ImageBitmap? {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, uri) {
        value = null
        if (!uri.isNullOrBlank()) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    val stream = when {
                        uri.startsWith("file:///android_asset/") ->
                            context.assets.open(uri.removePrefix("file:///android_asset/"))
                        uri.startsWith("asset://") ->
                            context.assets.open(uri.removePrefix("asset://"))
                        else -> context.contentResolver.openInputStream(Uri.parse(uri))
                    }
                    stream?.use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
                }.getOrNull()
            }
        }
    }.value
}

@Composable
fun Avatar(
    name: String,
    color: Color,
    size: Int,
    modifier: Modifier = Modifier,
    emoji: String = "",
    uri: String = ""
) {
    val bitmap = rememberUriBitmap(uri.ifBlank { null })
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(lighten(color, 0.18f), color, darken(color, 0.35f)))),
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> Image(
                bitmap = bitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            emoji.isNotBlank() -> Text(emoji, fontSize = (size * 0.46f).sp)
            else -> Text(
                text = name.trim().firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size * 0.38f).sp
            )
        }
    }
}

@Composable
fun CharacterPhoto(
    c: CharacterEntity,
    modifier: Modifier = Modifier,
    emojiSize: Int = 62,
    cornerRadius: Dp = 0.dp,
    showCount: Boolean = true
) {
    val base = Color(c.avatarColor)
    val bitmap = rememberUriBitmap(c.avatarUri.ifBlank { null })
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(listOf(lighten(base, 0.22f), base, darken(base, 0.55f))))
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 26.dp, y = (-20).dp)
                .size(120.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-28).dp, y = 8.dp)
                .size(96.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = c.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Text(
                text = c.avatarEmoji.ifBlank { c.name.trim().firstOrNull()?.uppercase() ?: "?" },
                fontSize = emojiSize.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        if (showCount) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.6f)
                        )
                    )
            )
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = formatCount(c.chatCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsRow(tags: String, modifier: Modifier = Modifier, max: Int = 4) {
    val list = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(max)
    if (list.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        list.forEach { tag ->
            Surface(color = Chip, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = tag,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

fun shareCharacter(context: Context, c: CharacterEntity) {
    val text = buildString {
        append("«${c.name}»")
        val about = c.description.ifBlank { c.tagline }
        if (about.isNotBlank()) append(" — $about")
        append("\nОбщайся со мной в PolyChat!")
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Поделиться персонажем"))
}
