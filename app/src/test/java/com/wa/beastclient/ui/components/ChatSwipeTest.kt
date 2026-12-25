package com.wa.beastclient.ui.components

import com.wa.beastclient.domain.security.AppLockManager
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatSwipeTest {
    @Test
    fun onlyAFullSwipeDoesSomething() {
        assertEquals(ChatSwipe.NONE, chatSwipeFor(99f, 100f))
        assertEquals(ChatSwipe.PIN, chatSwipeFor(100f, 100f))
        assertEquals(ChatSwipe.NONE, chatSwipeFor(-99f, 100f))
        assertEquals(ChatSwipe.ARCHIVE, chatSwipeFor(-100f, 100f))
    }

    @Test
    fun aLockedChatLocksAgainWhenItIsLeft() {
        AppLockManager.openLockedChat("a")
        AppLockManager.openLockedChat("b")
        AppLockManager.keepLockedChatsOpen(setOf("b", "c"))
        assertEquals(setOf("b"), AppLockManager.openedLockedChats.value)
        AppLockManager.keepLockedChatsOpen(emptySet())
        assertEquals(emptySet<String>(), AppLockManager.openedLockedChats.value)
    }
}
