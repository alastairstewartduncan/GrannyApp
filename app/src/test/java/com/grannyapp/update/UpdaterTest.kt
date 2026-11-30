package com.grannyapp.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdaterTest {
    @Test
    fun readsVersionFromReleaseTag() {
        assertEquals(57, Updater.versionFromTag("v57"))
        assertEquals(3, Updater.versionFromTag("3"))
        assertNull(Updater.versionFromTag("latest"))
    }
}
