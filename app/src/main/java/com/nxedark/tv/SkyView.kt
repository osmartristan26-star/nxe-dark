package com.nxedark.tv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import java.util.Calendar
import java.util.Random

class SkyView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val lat = 19.2826f
    private val lon = -99.6557f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        setShadowLayer(8f, 0f, 0f, Color.argb(220, 0, 0, 0))
    }

    private data class Star(val x: Float, val y: Float, val size: Float, val brightness: Float)
    private data class Cloud(val x: Float, val y: Float, val w: Float, val h: Float, val speed: Float)

    private val stars: List<Star>
    private val clouds: List<Cloud>

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            handler.postDelayed(this, 1000)
        }
    }

    init {
        val rng = Random(42)
        stars = List(140) {
            Star(rng.nextFloat(), rng.nextFloat() * 0.75f,
                1f + rng.nextFloat() * 2f, 0.4f + rng.nextFloat() * 0.6f)
        }
        val rng2 = Random(7)
        clouds = List(4) {
            Cloud(rng2.nextFloat(), 0.15f + rng2.nextFloat() * 0.35f,
                0.15f + rng2.nextFloat() * 0.15f,
                0.04f + rng2.nextFloat() * 0.04f,
                0.00002f + rng2.nextFloat() * 0.00003f)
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
        val w = width.toFloat()
        val h = height.toFloat()
        if (w < 1 || h < 1) return

        val now = Calendar.getInstance()
        val pos = SolarCalc.sunPosition(now, lat, lon)
        val (sunrise, sunset) = SolarCalc.sunriseSunset(now, lat, lon)

        drawSky(canvas, w, h, pos.altitude)
        drawStars(canvas, w, h, pos.altitude)
        if (pos.altitude <= 5f) drawMoon(canvas, w, h, pos)
        if (pos.altitude > -1f) drawSun(canvas, w, h, pos)
        drawClouds(canvas, w, h, pos.altitude, SystemClock.uptimeMillis())
        drawMountain(canvas, w, h, pos.altitude)
        drawOverlay(canvas, w, h, now, sunrise, sunset)
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float, alt: Float) {
        val top: Int
        val bottom: Int
        when {
            alt < -18f -> { top = Color.rgb(2, 4, 12); bottom = Color.rgb(6, 10, 22) }
            alt < -6f -> {
                val t = (alt + 18f) / 12f
                top = lerp(Color.rgb(2, 4, 12), Color.rgb(20, 20, 40), t)
                bottom = lerp(Color.rgb(6, 10, 22), Color.rgb(80, 40, 60), t)
            }
            alt < 0f -> {
                val t = (alt + 6f) / 6f
                top = lerp(Color.rgb(20, 20, 40), Color.rgb(60, 80, 140), t)
                bottom = lerp(Color.rgb(80, 40, 60), Color.rgb(220, 100, 40), t)
            }
            alt < 15f -> {
                val t = alt / 15f
                top = lerp(Color.rgb(60, 80, 140), Color.rgb(80, 140, 200), t)
                bottom = lerp(Color.rgb(220, 100, 40), Color.rgb(180, 200, 230), t)
            }
            else -> { top = Color.rgb(80, 140, 200); bottom = Color.rgb(180, 200, 230) }
        }
        paint.shader = LinearGradient(0f, 0f, 0f, h, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, alt: Float) {
        val vis = when {
            alt > -6f -> 0f
            alt < -18f -> 1f
            else -> (-6f - alt) / 12f
        }
        if (vis <= 0f) return
        paint.color = Color.WHITE
        for (s in stars) {
            paint.alpha = (s.brightness * vis * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(s.x * w, s.y * h, s.size, paint)
        }
        paint.alpha = 255
    }

    private fun drawSun(canvas: Canvas, w: Float, h: Float, pos: SolarCalc.SunPosition) {
        val azNorm = ((pos.azimuth - 90f) / 180f).coerceIn(-0.5f, 1.5f)
        val cx = azNorm * w
        val horizonY = h * 0.55f
        val topY = h * 0.15f
        val altN = (pos.altitude / 90f).coerceIn(0f, 1f)
        val cy = horizonY - altN * (horizonY - topY)
        val radius = 40f + 30f * (1f - altN)

        paint.shader = RadialGradient(cx, cy, radius * 4,
            intArrayOf(Color.argb(180, 255, 240, 180), Color.argb(0, 255, 200, 100)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 4, paint)
        paint.shader = null

        paint.color = Color.rgb(255, 245, 200)
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawMoon(canvas: Canvas, w: Float, h: Float, pos: SolarCalc.SunPosition) {
        val moonAz = (pos.azimuth + 180f) % 360f
        val azNorm = ((moonAz - 90f) / 180f).coerceIn(-0.5f, 1.5f)
        val cx = azNorm * w
        val horizonY = h * 0.55f
        val topY = h * 0.15f
        val moonAlt = (60f - pos.altitude * 0.5f).coerceIn(10f, 80f)
        val cy = horizonY - (moonAlt / 90f) * (horizonY - topY)
        val radius = 32f

        paint.shader = RadialGradient(cx, cy, radius * 3,
            intArrayOf(Color.argb(120, 220, 230, 255), Color.argb(0, 200, 210, 240)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 3, paint)
        paint.shader = null

        paint.color = Color.rgb(235, 240, 255)
        canvas.drawCircle(cx, cy, radius, paint)

        paint.color = Color.argb(255, 40, 50, 70)
        canvas.drawCircle(cx + radius * 0.45f, cy - radius * 0.15f, radius * 0.85f, paint)
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float, alt: Float, time: Long) {
        val tint = when {
            alt < -6f -> Color.rgb(30, 35, 50)
            alt < 10f -> lerp(Color.rgb(40, 45, 65), Color.rgb(230, 160, 120),
                ((alt + 6f) / 16f).coerceIn(0f, 1f))
            else -> Color.rgb(240, 240, 250)
        }
        paint.color = tint
        paint.alpha = 170
        for (c in clouds) {
            val drift = (time * c.speed) % 1f
            val cx = ((c.x + drift) % 1.2f - 0.1f) * w
            val cy = c.y * h
            val cw = c.w * w
            val ch = c.h * h
            canvas.drawOval(cx - cw / 2, cy - ch / 2, cx + cw / 2, cy + ch / 2, paint)
            canvas.drawOval(cx - cw / 2 + cw * 0.3f, cy - ch, cx + cw / 2 - cw * 0.3f, cy + ch * 0.2f, paint)
            canvas.drawOval(cx - cw / 2 - cw * 0.2f, cy - ch * 0.7f, cx + cw / 2 - cw * 0.1f, cy + ch * 0.3f, paint)
        }
        paint.alpha = 255
    }

    private fun drawMountain(canvas: Canvas, w: Float, h: Float, alt: Float) {
        val base = when {
            alt < -6f -> Color.rgb(8, 10, 18)
            alt < 5f -> lerp(Color.rgb(15, 18, 30), Color.rgb(30, 40, 70),
                ((alt + 6f) / 11f).coerceIn(0f, 1f))
            else -> Color.rgb(40, 55, 85)
        }
        val baseY = h * 0.62f
        val p1x = w * 0.35f
        val p2x = w * 0.62f
        val ph = h * 0.22f

        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY)
            lineTo(w * 0.15f, baseY - ph * 0.30f)
            lineTo(p1x - w * 0.05f, baseY - ph * 0.85f)
            lineTo(p1x, baseY - ph)
            lineTo(p1x + w * 0.04f, baseY - ph * 0.92f)
            lineTo(p1x + w * 0.08f, baseY - ph * 0.85f)
            lineTo(p2x - w * 0.03f, baseY - ph * 0.90f)
            lineTo(p2x, baseY - ph * 1.02f)
            lineTo(p2x + w * 0.05f, baseY - ph * 0.95f)
            lineTo(w * 0.85f, baseY - ph * 0.40f)
            lineTo(w, baseY)
            lineTo(w, h)
            close()
        }
        paint.color = base
        paint.style = Paint.Style.FILL
        canvas.drawPath(path, paint)

        val snow = when {
            alt < -6f -> Color.rgb(30, 40, 60)
            alt < 5f -> lerp(Color.rgb(60, 70, 90), Color.rgb(200, 180, 160),
                ((alt + 6f) / 11f).coerceIn(0f, 1f))
            else -> Color.rgb(230, 235, 245)
        }
        paint.color = snow
        val snowPath = Path().apply {
            moveTo(p2x - w * 0.02f, baseY - ph * 0.95f)
            lineTo(p2x, baseY - ph * 1.02f)
            lineTo(p2x + w * 0.04f, baseY - ph * 0.96f)
            lineTo(p2x + w * 0.02f, baseY - ph * 0.88f)
            lineTo(p2x - w * 0.01f, baseY - ph * 0.88f)
            close()
        }
        canvas.drawPath(snowPath, paint)
    }

    private fun drawOverlay(canvas: Canvas, w: Float, h: Float, now: Calendar, sunrise: Float, sunset: Float) {
        val hh = now.get(Calendar.HOUR_OF_DAY)
        val mm = now.get(Calendar.MINUTE)
        textPaint.textSize = 110f
        textPaint.color = Color.WHITE
        textPaint.alpha = 235
        canvas.drawText("%02d:%02d".format(hh, mm), w * 0.5f, h * 0.86f, textPaint)

        val month = when (now.get(Calendar.MONTH)) {
            Calendar.JANUARY -> "Enero"; Calendar.FEBRUARY -> "Febrero"
            Calendar.MARCH -> "Marzo"; Calendar.APRIL -> "Abril"
            Calendar.MAY -> "Mayo"; Calendar.JUNE -> "Junio"
            Calendar.JULY -> "Julio"; Calendar.AUGUST -> "Agosto"
            Calendar.SEPTEMBER -> "Septiembre"; Calendar.OCTOBER -> "Octubre"
            Calendar.NOVEMBER -> "Noviembre"; else -> "Diciembre"
        }
        textPaint.textSize = 30f
        textPaint.alpha = 190
        canvas.drawText("$month ${now.get(Calendar.DAY_OF_MONTH)}", w * 0.5f, h * 0.91f, textPaint)

        textPaint.textSize = 24f
        textPaint.alpha = 170
        canvas.drawText("Amanecer ${fmt(sunrise)}", w * 0.15f, h * 0.96f, textPaint)
        canvas.drawText("Atardecer ${fmt(sunset)}", w * 0.85f, h * 0.96f, textPaint)
    }

    private fun fmt(h: Float): String {
        val m = (h * 60).toInt().coerceIn(0, 24 * 60)
        return "%02d:%02d".format(m / 60, m % 60)
    }

    private fun lerp(a: Int, b: Int, t: Float): Int {
        val tt = t.coerceIn(0f, 1f)
        val ar = (a shr 16) and 0xFF; val ag = (a shr 8) and 0xFF; val ab = a and 0xFF
        val br = (b shr 16) and 0xFF; val bg = (b shr 8) and 0xFF; val bb = b and 0xFF
        return Color.rgb(
            (ar + (br - ar) * tt).toInt(),
            (ag + (bg - ag) * tt).toInt(),
            (ab + (bb - ab) * tt).toInt()
        )
    }
}
