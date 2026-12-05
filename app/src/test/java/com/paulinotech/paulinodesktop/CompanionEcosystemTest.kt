package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionEcosystemTest {
    @Test fun detectsCompanionAndThirdPartyCategories() {
        val installed = setOf(
            CompanionEcosystem.COMPANION_PACKAGE,
            "org.mozilla.firefox",
            "com.termux"
        )
        assertTrue(CompanionEcosystem.hasCompanionApp(installed))
        val statuses = CompanionEcosystem.evaluate(installed)
        val byCat = statuses.associateBy { it.recommendation.category }
        assertTrue(byCat.getValue(CompanionCategory.COMPANION).installed)
        assertEquals("org.mozilla.firefox", byCat.getValue(CompanionCategory.DESKTOP_BROWSER).installedPackage)
        assertFalse(byCat.getValue(CompanionCategory.OFFLINE_OFFICE).installed)
        assertEquals("com.termux", byCat.getValue(CompanionCategory.LINUX_TERMINAL).installedPackage)
        assertFalse(byCat.getValue(CompanionCategory.FILE_SYNC).installed)
    }

    @Test fun handlesEmptyPackageSetCleanly() {
        assertFalse(CompanionEcosystem.hasCompanionApp(emptySet()))
        assertTrue(CompanionEcosystem.evaluate(emptySet()).none { it.installed })
    }
}
