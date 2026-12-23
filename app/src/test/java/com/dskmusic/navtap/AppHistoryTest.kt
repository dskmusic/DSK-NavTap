package com.dskmusic.navtap

import org.junit.Assert.assertEquals
import org.junit.Test

class AppHistoryTest {
    @Test
    fun target() {
        val h = AppHistory()
        h.app("a"); h.app("b"); h.app("b")
        assertEquals("a", h.target())
        h.home()
        assertEquals(null, h.target())
        h.app("a")
        assertEquals("b", h.target())
        h.other()
        assertEquals("a", h.target())
    }

    @Test
    fun closedAppsAreSkipped() {
        val h = AppHistory(listOf("browser", "chat", "phone", "old"))
        h.keepRecents(listOf(setOf("browser"), setOf("phone")))
        assertEquals(listOf("browser", "phone", "old"), h.apps)
        assertEquals("phone", h.target())
        // The app in front was closed: the next one is the newest left.
        h.keepRecents(listOf(setOf("phone")))
        assertEquals("phone", h.target())
        h.keepRecents(emptyList())
        assertEquals(null, h.target())
    }
}
