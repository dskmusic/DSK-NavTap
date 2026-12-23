package com.dskmusic.navtap

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout

/** HSV picker: a saturation/brightness square above a hue strip. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility", "DrawAllocation")
private class HsvView(context: Context, initial: Int) : View(context) {
    private val hsv = FloatArray(3).also { Color.colorToHSV(initial, it) }
    private var onStrip = false
    private val density = resources.displayMetrics.density
    private val strip get() = 40 * density
    private val gap get() = 16 * density
    private val square get() = height - strip - gap

    val color get() = Color.HSVToColor(hsv)

    override fun onMeasure(widthSpec: Int, heightSpec: Int) =
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), (280 * density).toInt())

    override fun onDraw(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = width.toFloat()
        val pure = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f))
        paint.shader = LinearGradient(0f, 0f, w, 0f, Color.WHITE, pure, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, square, paint)
        paint.shader = LinearGradient(0f, 0f, 0f, square, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, square, paint)
        val hues = IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f)) }
        paint.shader = LinearGradient(0f, 0f, w, 0f, hues, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, square + gap, w, height.toFloat(), paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3 * density
        paint.color = Color.WHITE
        canvas.drawCircle(hsv[1] * w, (1 - hsv[2]) * square, 10 * density, paint)
        canvas.drawCircle(hsv[0] / 360 * w, square + gap + strip / 2, strip / 2, paint)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            onStrip = e.y > square
            parent.requestDisallowInterceptTouchEvent(true)
        }
        val x = (e.x / width).coerceIn(0f, 1f)
        if (onStrip) {
            hsv[0] = x * 359.9f
        } else {
            hsv[1] = x
            hsv[2] = 1 - (e.y / square).coerceIn(0f, 1f)
        }
        invalidate()
        return true
    }
}

fun pickColor(context: Context, dialogTheme: Int, initial: Int, onPick: (Int) -> Unit) {
    val picker = HsvView(context, initial)
    val pad = (20 * context.resources.displayMetrics.density).toInt()
    val frame = LinearLayout(context).apply {
        setPadding(pad, pad, pad, 0)
        addView(picker, LinearLayout.LayoutParams(-1, -2))
    }
    AlertDialog.Builder(context, dialogTheme)
        .setTitle(tr("Pick a colour", "Elige un color"))
        .setView(frame)
        .setPositiveButton(tr("Use", "Usar")) { _, _ -> onPick(picker.color) }
        .setNegativeButton(tr("Cancel", "Cancelar"), null)
        .show()
}
