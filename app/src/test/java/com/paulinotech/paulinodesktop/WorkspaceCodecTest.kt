package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceCodecTest {
    @Test fun roundTripPreservesNamesAndOrderedApplications() {
        val profiles = listOf(WorkspaceProfile("x", "Security | Lab\nA", listOf("0:com.a/.Main", "0:com.b/.Main")))
        assertEquals(profiles, WorkspaceCodec.decode(WorkspaceCodec.encode(profiles)))
    }

    @Test fun emptyListIsDistinctFromDefaults() {
        assertEquals(emptyList<WorkspaceProfile>(), WorkspaceCodec.decode(WorkspaceCodec.encode(emptyList())))
    }
}
