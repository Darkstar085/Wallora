package com.darkstar.wallora.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManagerTest {
    @Test
    fun detectsNewerSemanticVersions() {
        assertTrue(UpdateManager.isNewerVersion("2.0", "2.1"))
        assertTrue(UpdateManager.isNewerVersion("v2.0.0", "v2.0.1"))
        assertFalse(UpdateManager.isNewerVersion("2.0", "2.0"))
        assertFalse(UpdateManager.isNewerVersion("2.1", "2.0"))
    }
}
