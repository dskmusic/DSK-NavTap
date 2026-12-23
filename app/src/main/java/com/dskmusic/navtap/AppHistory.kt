package com.dskmusic.navtap

/** Apps in order of use (most recent first), plus what is in front right now. */
class AppHistory(saved: List<String> = emptyList()) {
    private enum class Front { APP, HOME, OTHER }

    private val used = saved.toMutableList()
    val apps: List<String> get() = used
    private var front = Front.APP

    fun app(pkg: String) {
        used.remove(pkg)
        used.add(0, pkg)
        while (used.size > MAX) used.removeAt(used.lastIndex)
        front = Front.APP
    }

    fun home() {
        front = Front.HOME
    }

    /** A screen that is not a switchable app (NavTap itself, system pages). */
    fun other() {
        front = Front.OTHER
    }

    /**
     * [cards] is what the recents screen shows, each card as the packages its title can mean.
     * It lists the newest tasks first, so an app used more recently than a visible card and not
     * on screen has been closed.
     */
    // ponytail: only the visible cards are readable, so scrolling recents forgets the newest
    // apps until they are used again. Tracking scroll position would fix it.
    fun keepRecents(cards: List<Set<String>>) {
        if (cards.isEmpty()) {
            used.clear()
            return
        }
        val front = used.firstOrNull()
        var found = 0
        val entries = used.iterator()
        while (entries.hasNext() && found < cards.size) {
            val pkg = entries.next()
            if (cards.any { pkg in it }) found++ else entries.remove()
        }
        if (front != used.firstOrNull() && this.front == Front.APP) this.front = Front.OTHER
    }

    /** The app to switch to; none on the home screen, where recents opens instead. */
    fun target(): String? = when (front) {
        Front.APP -> used.getOrNull(1)
        Front.HOME -> null
        Front.OTHER -> used.firstOrNull()
    }

    override fun toString() = "apps=$used front=$front"

    private companion object {
        const val MAX = 10
    }
}
