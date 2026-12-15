package com.arvex.gaming.core.data.game

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.arvex.gaming.core.model.PackageName
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Read one cached icon: the bitmap, or `null` when the package had no readable icon.
 *
 * A wrapper is needed because a missing icon is a legitimate cached answer, and a bare `null` in the
 * map could not be told apart from "not cached yet".
 */
private data class CachedIcon(val bitmap: Bitmap?)

/** One cache entry: a package rendered in one style. */
private data class IconKey(val packageName: PackageName, val style: GameIconStyle)

/** One in-flight load, shared by every caller that asked for the same package and style. */
private class IconRequest(val deferred: CompletableDeferred<CachedIcon>, val isOwner: Boolean)

/**
 * Reads launcher icons from [PackageManager] and keeps the most recent ones in memory.
 *
 * **Off the main thread.** The actual `getApplicationIcon` call and the drawable rasterisation run
 * on [dispatcher], never on the caller's thread.
 *
 * **Bounded memory.** At most [maxCachedIcons] icons are kept in an access-ordered LRU. Icons are
 * clipped to [MAX_ICON_PX] so one oversized icon cannot dominate the cache; with 48 entries of
 * ~144 px ARGB_8888 that is roughly 4 MB in the common case.
 *
 * **One load per package and style.** Concurrent requests for the same pair share one in-flight load
 * instead of hitting [PackageManager] twice, so a grid of tiles that composes together does not
 * trigger a burst of duplicate binder calls.
 *
 * **Two shapes.** [GameIconStyle.Masked] keeps the launcher's own mask and is what Game Space's
 * circular card expects. [GameIconStyle.FullBleed] draws an adaptive icon's layers edge to edge so a
 * rounded-square caller can clip it, and fits a legacy icon without stretching it (ADR 0010).
 *
 * **Failure is normal.** A removed package, a missing icon and a broken drawable all return `null`,
 * which the UI renders with the approved fallback artwork. Cancellation is never reported as a
 * missing icon: it propagates, and nothing is cached for a load that was cancelled.
 *
 * The context is reduced to the application context immediately, so no Activity or View is retained.
 */
class AndroidGameIconProvider(
    context: Context,
    maxCachedIcons: Int = DEFAULT_MAX_CACHED_ICONS,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : GameIconProvider {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val targetPx: Int = (ICON_TARGET_DP * appContext.resources.displayMetrics.density)
        .roundToInt()
        .coerceIn(MIN_ICON_PX, MAX_ICON_PX)

    private val cache = LruCache<IconKey, CachedIcon>(maxCachedIcons)
    private val mutex = Mutex()
    private val inFlight = mutableMapOf<IconKey, CompletableDeferred<CachedIcon>>()

    override suspend fun icon(packageName: PackageName, style: GameIconStyle): Bitmap? {
        val key = IconKey(packageName, style)
        mutex.withLock { cache.get(key) }?.let { return it.bitmap }

        val request = mutex.withLock {
            val pending = inFlight[key]
            if (pending != null) {
                IconRequest(pending, isOwner = false)
            } else {
                val created = CompletableDeferred<CachedIcon>()
                inFlight[key] = created
                IconRequest(created, isOwner = true)
            }
        }
        if (!request.isOwner) return request.deferred.await().bitmap

        var loaded: CachedIcon? = null
        try {
            loaded = CachedIcon(loadBitmap(packageName, style))
            return loaded.bitmap
        } finally {
            // A cancelled load must not be cached as "this package has no icon".
            val completed = loaded
            mutex.withLock {
                if (completed != null) cache.put(key, completed)
                inFlight.remove(key)
            }
            // Waiters are released even if this caller was cancelled, so they can never hang.
            request.deferred.complete(completed ?: CachedIcon(bitmap = null))
        }
    }

    private suspend fun loadBitmap(
        packageName: PackageName,
        style: GameIconStyle,
    ): Bitmap? = withContext(dispatcher) {
        val drawable = try {
            packageManager.getApplicationIcon(packageName.value)
        } catch (exception: PackageManager.NameNotFoundException) {
            return@withContext null
        } catch (exception: RuntimeException) {
            return@withContext null
        }

        try {
            when (style) {
                GameIconStyle.Masked -> drawable.toMaskedBitmap(targetPx)
                GameIconStyle.FullBleed -> drawable.toFullBleedBitmap(targetPx)
            }
        } catch (exception: RuntimeException) {
            // A broken or unusual drawable must not crash the library screen.
            null
        } catch (error: OutOfMemoryError) {
            // Rasterising a hostile icon is not worth killing the app for.
            null
        }
    }

    private companion object {
        /** Roughly a 64 dp tile at 3x; enough for the grid without wasting memory. */
        const val ICON_TARGET_DP = 64
        const val MIN_ICON_PX = 72
        const val MAX_ICON_PX = 192

        /**
         * 48 icons is more than a phone grid shows at once, and stays within a few megabytes.
         */
        const val DEFAULT_MAX_CACHED_ICONS = 48
    }
}

/**
 * Rasterises a launcher drawable into a square [Bitmap] of at most [targetPx], keeping the
 * launcher's own mask.
 *
 * A [BitmapDrawable] already owns a bitmap, so it is returned directly instead of being copied. An
 * adaptive icon has no intrinsic size, so the target size is used and the drawable is drawn into
 * those bounds.
 */
private fun Drawable.toMaskedBitmap(targetPx: Int): Bitmap {
    if (this is BitmapDrawable) {
        val existing = bitmap
        if (existing != null && !existing.isRecycled) return existing
    }

    val width = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(targetPx) else targetPx
    val height = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(targetPx) else targetPx

    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}

/**
 * Rasterises a launcher drawable into a square [Bitmap] that fills its bounds, so a rounded-square
 * caller does not also get the launcher's circular mask.
 *
 * An adaptive icon is defined on a 108-unit layer grid whose visible area is the middle 72 units.
 * Both layers are drawn scaled by 108/72 and offset by the 18-unit inset, so exactly the visible
 * area lands in the bitmap. Layer edges outside the visible area are clipped, which is what the
 * adaptive-icon format expects; artwork in the 66-unit safe zone stays visible.
 *
 * A legacy bitmap icon has no layers, so it is scaled to fit the square and centred. It is never
 * stretched and never cropped.
 */
private fun Drawable.toFullBleedBitmap(targetPx: Int): Bitmap {
    val bitmap = createBitmap(targetPx, targetPx)
    val canvas = Canvas(bitmap)

    if (this is AdaptiveIconDrawable) {
        val scale = targetPx / ADAPTIVE_VISIBLE_SIZE
        canvas.withTranslation(-ADAPTIVE_INSET * scale, -ADAPTIVE_INSET * scale) {
            withScale(scale, scale) {
                listOf(background, foreground).forEach { layer ->
                    layer?.let {
                        it.setBounds(
                            0,
                            0,
                            ADAPTIVE_LAYER_SIZE.toInt(),
                            ADAPTIVE_LAYER_SIZE.toInt(),
                        )
                        it.draw(this)
                    }
                }
            }
        }
        return bitmap
    }

    val width = if (intrinsicWidth > 0) intrinsicWidth else targetPx
    val height = if (intrinsicHeight > 0) intrinsicHeight else targetPx
    val scale = min(targetPx.toFloat() / width, targetPx.toFloat() / height)
    val drawnWidth = width * scale
    val drawnHeight = height * scale

    canvas.withTranslation(
        (targetPx - drawnWidth) / 2f,
        (targetPx - drawnHeight) / 2f,
    ) {
        withScale(scale, scale) {
            setBounds(0, 0, width, height)
            draw(this)
        }
    }
    return bitmap
}

/** Adaptive icon layers are defined on this grid. */
private const val ADAPTIVE_LAYER_SIZE = 108f

/** The part of the layer grid the launcher shows. */
private const val ADAPTIVE_VISIBLE_SIZE = 72f

/** Half of the difference between the layer grid and the visible area. */
private const val ADAPTIVE_INSET = (ADAPTIVE_LAYER_SIZE - ADAPTIVE_VISIBLE_SIZE) / 2f
