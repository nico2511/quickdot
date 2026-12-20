package dev.octoshrimpy.quik.feature.themepicker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Saturation (horizontal) and value (vertical) gradients for the theme HSV picker.
 * Drawn inside a rounded clip so nothing bleeds onto the hue bar below.
 */
class SaturationValuePanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var hue: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    private val cornerRadiusPx = 16f * resources.displayMetrics.density
    private val clipPath = Path()
    private val drawRect = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        drawRect.set(0f, 0f, w.toFloat(), h.toFloat())
        clipPath.reset()
        clipPath.addRoundRect(drawRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(clipPath)

        val hueColor = Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
        canvas.drawColor(hueColor)

        paint.shader = LinearGradient(
            drawRect.left,
            drawRect.top,
            drawRect.right,
            drawRect.top,
            Color.WHITE,
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(drawRect, paint)

        paint.shader = LinearGradient(
            drawRect.left,
            drawRect.top,
            drawRect.left,
            drawRect.bottom,
            Color.TRANSPARENT,
            Color.BLACK,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(drawRect, paint)
        paint.shader = null

        canvas.restore()
    }
}