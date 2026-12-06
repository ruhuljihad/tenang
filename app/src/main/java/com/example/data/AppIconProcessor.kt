package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Extracts clean app icon foregrounds:
 * 1. On API 26+, extracts only AdaptiveIconDrawable.foreground (discarding solid background layers).
 * 2. Performs edge-aware BFS flood-fill from outer borders to remove white/light squircle/circle
 *    backings while preserving enclosed interior white shapes (e.g. Gmail 'M', Calculator symbols).
 * 3. Applies subtle edge feathering/anti-aliasing and tight centered square cropping.
 */
object AppIconProcessor {

    private const val PROCESS_SIZE_PX = 112
    private const val OUTPUT_SIZE_PX = 96

    fun processLauncherIcon(rawDrawable: Drawable?): ImageBitmap? {
        if (rawDrawable == null) return null

        val foregroundDrawable: Drawable =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && rawDrawable is AdaptiveIconDrawable) {
                rawDrawable.foreground ?: rawDrawable
            } else {
                rawDrawable
            }

        val workingBitmap = renderDrawableToArgbBitmap(foregroundDrawable, PROCESS_SIZE_PX)
        val width = workingBitmap.width
        val height = workingBitmap.height
        val pixels = IntArray(width * height)
        workingBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        cleanWhiteBackgroundPixels(pixels, width, height)
        workingBitmap.setPixels(pixels, 0, width, 0, 0, width, height)

        val cropped = cropAndCenter(workingBitmap, OUTPUT_SIZE_PX)
        if (cropped !== workingBitmap) {
            workingBitmap.recycle()
        }
        return cropped.asImageBitmap()
    }

    private fun renderDrawableToArgbBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val oldBounds = Rect(drawable.bounds)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        drawable.bounds = oldBounds
        return bitmap
    }

    /**
     * Pure pixel-array flood-fill cleanup + edge feathering (safe on JVM unit tests).
     * Removes near-white / neutral light backgrounds connected from the outer perimeter,
     * while preserving enclosed interior whites and all-white monochrome vector glyphs.
     */
    internal fun cleanWhiteBackgroundPixels(pixels: IntArray, width: Int, height: Int) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return

        val total = width * height
        var opaqueCount = 0
        var coloredOrDarkCount = 0

        for (i in 0 until total) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a > 40) {
                opaqueCount++
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                if (r < 220 || g < 220 || b < 220) {
                    coloredOrDarkCount++
                }
            }
        }

        // Guard: if the foreground is already an all-white monochrome glyph on transparent canvas
        // (no colored/dark body to separate interior vs exterior), keep the white glyph intact.
        if (opaqueCount == 0 || coloredOrDarkCount * 50 < opaqueCount) {
            return
        }

        val backup = pixels.copyOf()
        val visited = BooleanArray(total)
        val cleared = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun tryEnqueueBorder(x: Int, y: Int) {
            val idx = y * width + x
            if (!visited[idx] && isRemovableEdgePixel(pixels[idx])) {
                visited[idx] = true
                cleared[idx] = true
                pixels[idx] = 0
                queue[tail++] = idx
            }
        }

        for (x in 0 until width) {
            tryEnqueueBorder(x, 0)
            if (height > 1) tryEnqueueBorder(x, height - 1)
        }
        for (y in 1 until height - 1) {
            tryEnqueueBorder(0, y)
            if (width > 1) tryEnqueueBorder(width - 1, y)
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % width
            val y = idx / width

            if (x > 0) {
                val n = idx - 1
                if (!visited[n] && isRemovableEdgePixel(pixels[n])) {
                    visited[n] = true
                    cleared[n] = true
                    pixels[n] = 0
                    queue[tail++] = n
                }
            }
            if (x + 1 < width) {
                val n = idx + 1
                if (!visited[n] && isRemovableEdgePixel(pixels[n])) {
                    visited[n] = true
                    cleared[n] = true
                    pixels[n] = 0
                    queue[tail++] = n
                }
            }
            if (y > 0) {
                val n = idx - width
                if (!visited[n] && isRemovableEdgePixel(pixels[n])) {
                    visited[n] = true
                    cleared[n] = true
                    pixels[n] = 0
                    queue[tail++] = n
                }
            }
            if (y + 1 < height) {
                val n = idx + width
                if (!visited[n] && isRemovableEdgePixel(pixels[n])) {
                    visited[n] = true
                    cleared[n] = true
                    pixels[n] = 0
                    queue[tail++] = n
                }
            }
        }

        // Safety check: if flood-fill erased nearly the entire icon, restore backup
        var remainingOpaque = 0
        for (i in 0 until total) {
            if (((pixels[i] ushr 24) and 0xFF) > 40) {
                remainingOpaque++
            }
        }
        if (remainingOpaque == 0 || remainingOpaque * 12 < opaqueCount) {
            backup.copyInto(pixels)
            return
        }

        // Edge feathering / anti-aliasing for pixels bordering the cleared background
        val feathered = pixels.copyOf()
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                if (cleared[idx]) continue
                val c = pixels[idx]
                val a = (c ushr 24) and 0xFF
                if (a <= 12) continue

                var clearedNeighbors = 0
                for (dy in -1..1) {
                    val ny = y + dy
                    if (ny !in 0 until height) continue
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx
                        if (nx !in 0 until width) continue
                        if (cleared[ny * width + nx]) clearedNeighbors++
                    }
                }

                if (clearedNeighbors > 0) {
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val minC = min(r, min(g, b))
                    val maxC = max(r, max(g, b))
                    val chroma = maxC - minC

                    // Soften white/light anti-aliased fringe halos along logo silhouettes
                    val newAlpha = when {
                        minC >= 195 && chroma <= 36 -> (a * 0.36f).toInt()
                        clearedNeighbors >= 4 -> (a * 0.65f).toInt()
                        clearedNeighbors >= 2 -> (a * 0.84f).toInt()
                        else -> a
                    }.coerceIn(0, 255)

                    feathered[idx] = (newAlpha shl 24) or (c and 0x00FFFFFF)
                }
            }
        }
        feathered.copyInto(pixels)
    }

    private fun isRemovableEdgePixel(argb: Int): Boolean {
        val a = (argb ushr 24) and 0xFF
        if (a <= 48) return true
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val chroma = maxC - minC

        // Translucent neutral outer drop-shadow halo around legacy squircle/circle icons
        if (a <= 145 && chroma <= 34) return true

        // Solid or near-white / off-white / light-gray card background
        return minC >= 222 && chroma <= 30
    }

    private fun cropAndCenter(source: Bitmap, targetSizePx: Int): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val a = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (a > 16) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return Bitmap.createScaledBitmap(source, targetSizePx, targetSizePx, true)
        }

        val contentW = (maxX - minX + 1).toFloat()
        val contentH = (maxY - minY + 1).toFloat()
        val maxSpan = max(contentW, contentH)

        val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Leave ~10% visual breathing room inside the cropped bitmap so logos float cleanly
        val destSpan = targetSizePx * 0.88f
        val scale = destSpan / maxSpan
        val drawW = contentW * scale
        val drawH = contentH * scale
        val destLeft = (targetSizePx - drawW) * 0.5f
        val destTop = (targetSizePx - drawH) * 0.5f

        val srcRect = Rect(minX, minY, maxX + 1, maxY + 1)
        val dstRect = Rect(
            destLeft.toInt(),
            destTop.toInt(),
            (destLeft + drawW).toInt().coerceAtLeast(destLeft.toInt() + 1),
            (destTop + drawH).toInt().coerceAtLeast(destTop.toInt() + 1)
        )
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return out
    }
}
