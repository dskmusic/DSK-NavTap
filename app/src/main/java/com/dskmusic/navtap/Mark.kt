package com.dskmusic.navtap

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

/** Draws the chosen shape, [size] pixels across, centred at [x], [y]. */
fun Canvas.drawMark(settings: Settings, zone: Zone?, x: Float, y: Float, size: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val c = settings.color(zone)
    paint.color = Color.argb(settings.opacity(zone) * 255 / 100, Color.red(c), Color.green(c), Color.blue(c))
    val half = size / 2
    when (settings.shape(zone)) {
        Shape.SQUARE -> drawRoundRect(x - half, y - half, x + half, y + half, half / 4, half / 4, paint)
        Shape.CIRCLE -> drawCircle(x, y, half, paint)
        Shape.DOT -> drawCircle(x, y, half * 0.4f, paint)
        Shape.RING -> {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = half * 0.3f
            drawCircle(x, y, half * 0.85f, paint)
        }
        Shape.TRIANGLE -> drawPath(
            Path().apply {
                moveTo(x, y - half)
                lineTo(x + half, y + half * 0.8f)
                lineTo(x - half, y + half * 0.8f)
                close()
            },
            paint,
        )
    }
}
