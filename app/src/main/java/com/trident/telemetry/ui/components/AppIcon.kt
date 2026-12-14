package com.trident.telemetry.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import com.trident.telemetry.ui.theme.CardElevated2
import com.trident.telemetry.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-wide cache of decoded app icons keyed by package name, so a [androidx.compose.foundation.lazy.LazyColumn]
 * of hundreds of app rows never re-decodes a Drawable while scrolling.
 */
object AppIconCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun cached(packageName: String): ImageBitmap? = cache[packageName]

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        cache[packageName]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toBitmapSafe()
                val image = bitmap.asImageBitmap()
                cache[packageName] = image
                image
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun Drawable.toBitmapSafe(): Bitmap {
        if (this is BitmapDrawable && bitmap != null) return bitmap
        val width = (intrinsicWidth.takeIf { it > 0 } ?: 96)
        val height = (intrinsicHeight.takeIf { it > 0 } ?: 96)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bmp
    }
}

/**
 * Renders an installed app's real launcher icon, loading it lazily and showing a lettered
 * fallback tile until (or unless) the drawable resolves.
 */
@Composable
fun AppIcon(
    packageName: String,
    appName: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val context = LocalContext.current
    var image by remember(packageName) { mutableStateOf(AppIconCache.cached(packageName)) }

    LaunchedEffect(packageName) {
        if (image == null) {
            image = AppIconCache.load(context, packageName)
        }
    }

    val shape = RoundedCornerShape(10.dp)
    val current = image
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = appName,
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(CardElevated2),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.take(1).uppercase(),
                color = TextSecondary,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
