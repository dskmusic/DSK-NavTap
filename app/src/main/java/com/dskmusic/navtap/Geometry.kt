package com.dskmusic.navtap

/** Horizontal icon centres (fraction of the screen width) and their height inside the bar. */
data class Layout(val recents: Float, val home: Float, val back: Float, val y: Float) {
    fun mirrored() = Layout(1 - recents, 1 - home, 1 - back, y)

    /**
     * Burn-in protection moves the icons a few pixels now and then, so a reading that close to
     * the measured centre of that drift is better taken as the centre itself.
     */
    fun snapped(width: Int, height: Int): Layout {
        fun near(a: Float, b: Float, size: Int, px: Int) = kotlin.math.abs(a - b) * size <= px
        val d = DEFAULT
        val same = near(recents, d.recents, width, 6) && near(home, d.home, width, 6) &&
            near(back, d.back, width, 6) && near(y, d.y, height, 4)
        return if (same) d else this
    }

    /** Left edge and width, in pixels, of [zone] on a screen [width] pixels wide. */
    fun span(zone: Zone, width: Int): Pair<Int, Int> {
        val step = kotlin.math.abs(home - recents) * width
        val half = step / 2
        val first = minOf(recents, back) * width
        val last = maxOf(recents, back) * width
        val (from, to) = when (zone) {
            Zone.RECENTS -> recents * width - half to recents * width + half
            Zone.HOME -> home * width - half to home * width + half
            Zone.BACK -> back * width - half to back * width + half
            Zone.LEFT -> 0f to first - half
            Zone.RIGHT -> last + half to width.toFloat()
        }
        val left = from.toInt().coerceIn(0, width)
        return left to (to.toInt().coerceIn(0, width) - left)
    }

    companion object {
        // Measured on a 1220 px wide Xiaomi with a 153 px bar.
        val DEFAULT = Layout(350f / 1220, 607f / 1220, 864f / 1220, 74.5f / 153)

        /**
         * Finds the three buttons in a picture of the navigation bar, or null if it does not look
         * like one. The back triangle is the end icon whose ink leans to one side.
         */
        fun detect(pixels: IntArray, width: Int, height: Int): Layout? {
            fun light(c: Int) = ((c shr 16 and 255) * 3 + (c shr 8 and 255) * 6 + (c and 255)) / 10
            val background = light(pixels[0])
            fun ink(x: Int, y: Int) = kotlin.math.abs(light(pixels[y * width + x]) - background) > 14 // light bars: barely 28

            val columns = BooleanArray(width) { x -> (0 until height).any { ink(x, it) } }
            val icons = mutableListOf<IntRange>()
            var x = 0
            while (x < width) {
                if (!columns[x]) {
                    x++
                    continue
                }
                val start = x
                var end = x
                // Outlined icons and rings have small holes: bridge them.
                while (x < width && x - end <= width / 40) {
                    if (columns[x]) end = x
                    x++
                }
                if (end - start > width / 200) icons += start..end
            }
            if (icons.size != 3 || icons.any { it.last - it.first > width / 8 }) return null

            // How far the ink's centre of mass sits from the middle of the icon.
            fun lean(icon: IntRange): Float {
                var sum = 0L
                var count = 0
                for (i in icon) for (j in 0 until height) if (ink(i, j)) {
                    sum += i
                    count++
                }
                return kotlin.math.abs(sum.toFloat() / count - (icon.first + icon.last) / 2f) /
                    (icon.last - icon.first + 1)
            }

            val recentsFirst = lean(icons[0]) <= lean(icons[2])
            val recents = if (recentsFirst) icons[0] else icons[2]
            val back = if (recentsFirst) icons[2] else icons[0]
            val rows = (0 until height).filter { y -> recents.any { ink(it, y) } }
            fun centre(icon: IntRange) = (icon.first + icon.last + 1) / 2f / width
            return Layout(
                centre(recents), centre(icons[1]), centre(back),
                (rows.first() + rows.last() + 1) / 2f / height,
            )
        }
    }
}
