package dev.shebang.devboard.view

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * A keycap for keys that are views (the panels' bottom row), drawn as KeyboardView draws its keys: the face
 * raised on an edge in a deeper shade, sinking onto the edge in [pressedFace] while the view is pressed. The
 * panels' keys were flat faces that showed nothing when pressed (B31).
 */
class KeycapDrawable(
    private val face: Int,
    private val edge: Int,
    private val pressedFace: Int,
    private val radius: Float,
    /** How far the face stands above its edge. */
    private val lip: Float,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var pressed = false

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        val now = state.contains(android.R.attr.state_pressed)
        if (now == pressed) return false
        pressed = now
        invalidateSelf()
        return true
    }

    override fun draw(canvas: Canvas) {
        rect.set(bounds)
        if (pressed) {
            rect.top += lip
            paint.color = pressedFace
        } else {
            paint.color = edge
            canvas.drawRoundRect(rect, radius, radius, paint)
            rect.bottom -= lip
            paint.color = face
        }
        canvas.drawRoundRect(rect, radius, radius, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        /** The corner radius and the lip for keys in a row [rowHeight] tall, by the keys rule, as KeyboardView sizes them. */
        fun radiusFor(rowHeight: Float, density: Float) = (rowHeight * 0.16f).coerceIn(4 * density, 12 * density)
        fun lipFor(rowHeight: Float, density: Float) = (rowHeight * 0.045f).coerceIn(1.5f * density, 3f * density)
    }
}
