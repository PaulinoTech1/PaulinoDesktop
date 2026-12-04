package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceTemplatesTest {
    @Test fun matchesInstalledAppsWithoutDuplicates() {
        val installed = listOf(
            AppCandidate("chrome", "Chrome", "com.android.chrome"),
            AppCandidate("docs", "Google Docs", "com.google.android.apps.docs.editors.docs"),
            AppCandidate("calc", "Calculator", "com.google.android.calculator"),
            AppCandidate("gmail", "Gmail", "com.google.android.gm"),
            AppCandidate("files", "Files", "com.google.android.documentsui")
        )
        val study = WorkspaceTemplates.all.first { it.id == "study" }
        assertEquals(listOf("chrome", "docs", "calc"), WorkspaceTemplates.matchApps(study, installed))

        val writing = WorkspaceTemplates.all.first { it.id == "writing" }
        assertEquals(listOf("docs", "chrome", "files"), WorkspaceTemplates.matchApps(writing, installed))
    }

    @Test fun handlesPhoneWithNoMatchingAppsGracefully() {
        val study = WorkspaceTemplates.all.first { it.id == "study" }
        assertTrue(WorkspaceTemplates.matchApps(study, emptyList()).isEmpty())
    }
}
