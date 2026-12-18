package dev.tripmory.feature.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import com.amap.api.maps.model.BitmapDescriptor
import com.amap.api.maps.model.BitmapDescriptorFactory
import kotlin.math.min

/**
 * Builds pleasant custom map markers for AMap: white rounded photo cards with a
 * small pointer (one per trip / focused place), plus tiny blue dots for each
 * photo. Replaces AMap's default red pins.
 */
internal object PhotoMarkerRenderer {
    suspend fun loadThumbnail(context: Context, contentUri: String?): Bitmap? {
        if (contentUri.isNullOrBlank()) return null
        return runCatching {
            val request = ImageRequest.Builder(context)
                .data(contentUri)
                .size(192)
                .allowHardware(false)
                .build()
            context.imageLoader.execute(request).drawable?.toBitmap()
        }.getOrNull()
    }

    fun photoMarker(context: Context, photo: Bitmap?, highlighted: Boolean): BitmapDescriptor {
        val d = context.resources.displayMetrics.density
        val card = 44f * d
        val pad = 6f * d
        val tail = 8f * d
        val width = (card + pad * 2).toInt()
        val height = (card + pad * 2 + tail).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cardRect = RectF(pad, pad, pad + card, pad + card)
        val radius = 13f * d

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33000000
        }
        canvas.drawRoundRect(
            RectF(cardRect.left, cardRect.top + 2f * d, cardRect.right, cardRect.bottom + 2f * d),
            radius,
            radius,
            shadowPaint,
        )

        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRoundRect(cardRect, radius, radius, whitePaint)

        // Small pointer below the card.
        val centerX = width / 2f
        val tailPath = Path().apply {
            moveTo(centerX - 6f * d, cardRect.bottom - 1f * d)
            lineTo(centerX + 6f * d, cardRect.bottom - 1f * d)
            lineTo(centerX, cardRect.bottom + tail)
            close()
        }
        canvas.drawPath(tailPath, whitePaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (if (highlighted) 2.5f else 1f) * d
            color = if (highlighted) 0xFF007AFF.toInt() else 0x33000000
        }
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

        val inner = RectF(
            cardRect.left + 3f * d,
            cardRect.top + 3f * d,
            cardRect.right - 3f * d,
            cardRect.bottom - 3f * d,
        )
        val innerRadius = 10f * d
        val clip = Path().apply {
            addRoundRect(inner, innerRadius, innerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clip)
        if (photo != null) {
            // Center-crop the thumbnail into the rounded square.
            val bw = photo.width.toFloat()
            val bh = photo.height.toFloat()
            val side = min(bw, bh)
            val src = Rect(
                ((bw - side) / 2f).toInt(),
                ((bh - side) / 2f).toInt(),
                ((bw + side) / 2f).toInt(),
                ((bh + side) / 2f).toInt(),
            )
            canvas.drawBitmap(photo, src, inner, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val fallback = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEAF2FF.toInt() }
            canvas.drawRect(inner, fallback)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF007AFF.toInt() }
            canvas.drawCircle(inner.centerX(), inner.centerY(), 7f * d, dotPaint)
        }
        canvas.restore()
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    fun dot(context: Context): BitmapDescriptor {
        val d = context.resources.displayMetrics.density
        val size = (12f * d).toInt().coerceAtLeast(12)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        canvas.drawCircle(center, center, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        canvas.drawCircle(center, center, size / 2.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF007AFF.toInt() })
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}
