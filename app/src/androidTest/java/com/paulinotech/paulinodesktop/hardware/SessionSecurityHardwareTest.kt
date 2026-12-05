package com.paulinotech.paulinodesktop.hardware

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The launcher activity is exported. A start that carries a session extra but not this process's
 * token must not open Notes, Files, or the command palette.
 */
@RunWith(AndroidJUnit4::class)
class SessionSecurityHardwareTest {
    @Before fun setUp() = Desk.launch()

    @After fun tearDown() = Desk.backToDesktop()

    @Test fun aNotesExtraDoesNotOpenTheScratchpad() {
        Desk.startMain { putExtra("session", "notes") }
        assertFalse(Desk.hasText("Offline scratchpad"))
        assertFalse(Desk.hasText("New note"))
    }

    @Test fun aFilesExtraDoesNotOpenTheBrowser() {
        Desk.startMain { putExtra("session", "files") }
        assertFalse(Desk.hasText("No folder connected yet."))
        assertFalse(Desk.hasText("+ Add folder"))
    }

    @Test fun aCommandsExtraDoesNotOpenThePalette() {
        Desk.startMain { putExtra("session", "commands") }
        assertFalse(Desk.hasText("Command palette"))
    }

    @Test fun aWorkspaceExtraDoesNotLeaveTheCatalog() {
        Desk.startMain {
            putExtra("session", "workspace")
            putExtra("index", 0)
        }
        assertFalse(Desk.hasText("Command palette"))
        assertTrue(Desk.hasText("Search applications") || Desk.hasText("Type to search") || Desk.hasTextContaining("Paulino"))
    }

    @Test fun aFakeTokenDoesNotOpenNotes() {
        Desk.startMain {
            putExtra("session", "notes")
            putExtra("com.paulinotech.paulinodesktop.SESSION_TOKEN", "ab".repeat(16))
        }
        assertFalse(Desk.hasText("Offline scratchpad"))
    }

    @Test fun theCatalogStillSearchesAfterAForgedIntent() {
        Desk.startMain { putExtra("session", "notes") }
        Desk.typeIntoSearch("zzzzqqqpd")
        assertTrue(Desk.hasText("No matching applications") || Desk.applicationCount() == 0)
    }

    @Test fun anotherPackageNameIsNotThisActivity() {
        val intent = Intent().setClassName("com.example.other", "com.example.other.MainActivity")
        assertFalse(intent.component?.packageName == Desk.PKG)
    }
}
