package com.nxedark.tv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin

class RibbonView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val startTime = SystemClock.uptimeMillis()
    private val handler = Handler(Looper.getMainLooper())

    private data class Spec(
        val color: Int, val alpha: Int, val amp: Float,
        val freq: Float, val speed: Float, val offset: Float
    )

    private val ribbons = listOf(
        Spec(0xFF39FF14.toInt(), 170, 120f, 0.0030f, 0.00028f, 0f),
        Spec(0xFF1F7A0A.toInt(), 140, 90f, 0.0040f, 0.00022f, 120f),
        Spec(0xFF39FF14.toInt(), 100, 60f, 0.0050f, 0.00035f, 250f),
        Spec(0xFF2AB814.toInt(), 110, 150f, 0.0020f, 0.00015f, 380f),
        Spec(0xFF39FF14.toInt(), 70, 40f, 0.0060f, 0.00045f, 500f),
        Spec(0xFF1F7A0A.toInt(), 90, 100f, 0.0035f, 0.00020f, 620f)
    )

    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            handler.postDelayed(this, 40)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.post(tick)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(tick)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w < 1 || h < 1) return

        val t = SystemClock.uptimeMillis() - startTime
        val step = 24f

        for (spec in ribbons) {
            paint.color = spec.color
            paint.alpha = spec.alpha
            path.reset()
            val yCenter = h * 0.5f + (spec.offset - 300f)
            var x = -step
            var first = true
            while (x <= w + step) {
                val phase = x * spec.freq + t * spec.speed + spec.offset * 0.01f
                val y = yCenter + sin(phase) * spec.amp
                if (first) {
                    path.moveTo(x, y); first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            canvas.drawPath(path, paint)
        }
    }
}
