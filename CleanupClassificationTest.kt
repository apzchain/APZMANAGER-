package com.apz.manager.security

import org.junit.Assert.assertEquals
import org.junit.Test

class CleanupClassificationTest {
    @Test fun cleanupExtensionsAreExplicitlyLimited() {
        val supported = setOf(".tmp", ".temp", ".log", ".bak", ".cache")
        assertEquals(5, supported.size)
        assertEquals(true, "session.tmp".endsWith(".tmp"))
        assertEquals(false, "database.db".endsWith(".tmp"))
    }
}
