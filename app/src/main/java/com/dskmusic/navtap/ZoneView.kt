package com.dskmusic.navtap

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/** One touch zone: paints its mark and turns touches into gestures. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class ZoneView(
    context: Context,
    private val zone: Zone,
    private val settings: Settings,
    private val onGesture: (Zone, Gesture) -> Unit,
) : View(context) {
    private var taps = 0
    private var consumed = false // this touch already did something (long press, swipe)
    private var downY = 0f

    private val tapsDone = Runnable {
        val gesture = when (taps) {
            1 -> Gesture.TAP
            2 -> Gesture.DOUBLE_TAP
            else -> Gesture.TRIPLE_TAP
        }
        taps = 0
        onGesture(zone, gesture)
    }
    private val longPress = Runnable {
        finishGesture()
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onGesture(zone, Gesture.LONG_PRESS)
    }

    private fun assigned(gesture: Gesture) =
        Action.of(settings.action(zone, gesture)) != Action.NONE

    override fun onDraw(canvas: Canvas) {
        if (!settings.markOn(zone)) return
        val layout = settings.layout
        canvas.drawMark(
            settings, zone,
            width / 2f + settings.offset(Settings.OFFSET_X, null) + settings.offset(Settings.OFFSET_X, zone),
            height * layout.y + settings.offset(Settings.OFFSET_Y, null) + settings.offset(Settings.OFFSET_Y, zone),
            settings.markDp(zone) * resources.displayMetrics.density,
        )
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                removeCallbacks(tapsDone)
                consumed = false
                downY = e.rawY
                if (assigned(Gesture.LONG_PRESS)) {
                    postDelayed(longPress, settings.longPressMs.toLong())
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val swipe = 30 * resources.displayMetrics.density
                if (!consumed && assigned(Gesture.SWIPE_UP) && downY - e.rawY > swipe) {
                    finishGesture()
                    onGesture(zone, Gesture.SWIPE_UP)
                }
            }
            MotionEvent.ACTION_CANCEL -> finishGesture()
            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPress)
                if (consumed) return true
                taps++
                // Answer at once when no longer tap sequence has anything assigned.
                val most = when {
                    assigned(Gesture.TRIPLE_TAP) -> 3
                    assigned(Gesture.DOUBLE_TAP) -> 2
                    else -> 1
                }
                if (taps >= most) tapsDone.run()
                else postDelayed(tapsDone, settings.doubleTapMs.toLong())
            }
        }
        return true
    }

    /** Long press, swipe or cancel: whatever taps were pending are dropped. */
    private fun finishGesture() {
        consumed = true
        taps = 0
        removeCallbacks(longPress)
    }
}
