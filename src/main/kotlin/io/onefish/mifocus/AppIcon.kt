package io.onefish.mifocus

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Each screen owns its cache. Entry identity changes when the catalog is refreshed.
internal class AppIconLoader(
    private val manager: PackageManager,
    val size: Dp,
    private val pixels: Int,
) {
    private val cache = object : LruCache<Allowlist.Entry, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: Allowlist.Entry, value: Bitmap) = value.allocationByteCount
    }

    fun cached(entry: Allowlist.Entry): Bitmap? = cache.get(entry)

    suspend fun load(entry: Allowlist.Entry): Bitmap = withContext(Dispatchers.IO) {
        cached(entry) ?: entry.application.loadIcon(manager).toBitmap(pixels, pixels).also {
            cache.put(entry, it)
        }
    }
}

@Composable
internal fun rememberAppIconLoader(size: Dp): AppIconLoader {
    val manager = LocalContext.current.packageManager
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    return remember(manager, size, pixels) { AppIconLoader(manager, size, pixels) }
}

@Composable
internal fun AppIcon(app: Allowlist.Entry, icons: AppIconLoader) {
    key(app, icons) {
        val cached = remember(app, icons) { icons.cached(app) }
        val bitmap = cached ?: produceState<Bitmap?>(null, app, icons) {
            value = icons.load(app)
        }.value
        Box(Modifier.size(icons.size)) {
            if (bitmap != null) {
                Image(remember(bitmap) { bitmap.asImageBitmap() }, contentDescription = null,
                    modifier = Modifier.matchParentSize())
            }
        }
    }
}
