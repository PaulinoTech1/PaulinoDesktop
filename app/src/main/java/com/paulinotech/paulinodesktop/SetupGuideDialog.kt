package com.paulinotech.paulinodesktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun SetupGuideDialog(
    status: LaptopSetupStatus,
    sessionOn: Boolean = false,
    onToggleSession: () -> Unit = {},
    onBluetooth: () -> Unit,
    onDisplaySettings: () -> Unit,
    onToggleMirroring: () -> Unit,
    onChooseFolder: () -> Unit,
    onInstallStarterWebApps: () -> Unit,
    onOpenWorkspaces: () -> Unit,
    onDismissBannerForever: () -> Unit,
    usbHeadline: String = "No USB cable",
    usbDetail: String = "No USB cable is connected.",
    usbReady: Boolean = false,
    onOpenUsbSettings: () -> Unit = {},
    companionStatuses: List<CompanionStatus> = emptyList(),
    onOpenTouchpad: () -> Unit = {},
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f).widthIn(max = 840.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Laptop setup guide", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${status.progressLabel()} · Works with any phone, keyboard, TV, or monitor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onClose) { Text("Close") }
                }

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SetupStepCard(
                        done = status.hardwareKeyboard,
                        title = "1. Connect a keyboard & mouse",
                        detail = if (status.hardwareKeyboard) {
                            "Hardware keyboard detected. Type anywhere to search, or press Ctrl+Space for Commands, Calculator, and Unit Converter."
                        } else {
                            "Pair an affordable Bluetooth keyboard/mouse or plug in a USB adapter. Once paired, typing stays fast without the on-screen keyboard."
                        },
                        actions = {
                            OutlinedButton(onClick = onBluetooth) { Text("Bluetooth settings") }
                        }
                    )

                    SetupStepCard(
                        done = status.displayReady,
                        title = "2. Choose your screen setup",
                        detail = "${status.displayHeadline()}. Have a USB-C/HDMI monitor? Plug it in for Desktop Mode. Using a basic phone or mirrored TV/projector? Turn on Screen Mirroring for a landscape laptop layout.",
                        actions = {
                            Button(onClick = onToggleMirroring) {
                                Text(if (status.screenMirroring) "Mirroring: On" else "Turn on Mirroring")
                            }
                            OutlinedButton(onClick = onDisplaySettings) { Text("Display settings") }
                        }
                    )

                    SetupStepCard(
                        done = status.hasFolder,
                        title = "3. Connect a Files folder",
                        detail = if (status.hasFolder) {
                            "Your folder is connected. Press Ctrl+E anytime to browse subfolders, open PDFs, or save offline Notes as .txt files."
                        } else {
                            "Pick Documents or Downloads so Paulino Desktop can browse subfolders, search files in Ctrl+Space, and save Notes as .txt files."
                        },
                        actions = {
                            Button(onClick = { onClose(); onChooseFolder() }) {
                                Text(if (status.hasFolder) "Change folder" else "Choose folder")
                            }
                        }
                    )

                    SetupStepCard(
                        done = status.webReady,
                        title = "4. Pin essential Web Apps (zero storage)",
                        detail = if (status.webReady) {
                            "${status.webShortcutCount} web app(s) pinned. They open directly in your browser without using phone storage."
                        } else {
                            "Save space on your phone by pinning Docs, Sheets, Gmail, and Wikipedia right onto your desktop."
                        },
                        actions = {
                            Button(onClick = onInstallStarterWebApps) {
                                Text(if (status.webReady) "Add more starter web apps" else "Add starter pack (Docs, Sheets, Mail, Wiki)")
                            }
                        }
                    )

                    SetupStepCard(
                        done = status.workspacesReady,
                        title = "5. Set up one-click Workspaces",
                        detail = if (status.workspacesReady) {
                            "${status.populatedWorkspaceCount} workspace(s) ready. Launch them with Ctrl+1, Ctrl+2, or Ctrl+3."
                        } else {
                            "Group apps and pinned Web Apps for Study, Writing, Job Search, or Linux & Dev. Open Workspaces and tap a template to auto-fill with apps already on this phone."
                        },
                        actions = {
                            Button(onClick = { onClose(); onOpenWorkspaces() }) { Text("Open Workspaces") }
                        }
                    )

                    SetupStepCard(
                        done = usbReady,
                        title = "USB to a computer",
                        detail = "$usbHeadline. $usbDetail",
                        actions = {
                            OutlinedButton(onClick = onOpenUsbSettings) { Text("USB settings") }
                        }
                    )

                    if (companionStatuses.isNotEmpty()) {
                        Text(
                            "Companion and secondary apps",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        companionStatuses.forEach { item ->
                            SetupStepCard(
                                done = item.installed,
                                title = item.recommendation.title,
                                detail = item.recommendation.summary,
                                actions = {
                                    if (item.recommendation.category == CompanionCategory.COMPANION && item.installed) {
                                        Button(onClick = { onClose(); onOpenTouchpad() }) { Text("Open Phone Touchpad") }
                                    }
                                }
                            )
                        }
                    }

                    SetupStepCard(
                        done = sessionOn,
                        title = "Tip: Quick switcher from any app",
                        detail = "On a phone or mirrored TV, turn on the Session notification so Commands, Files, and Notes stay 1 tap away in the notification shade while using Chrome or Docs.",
                        actions = {
                            OutlinedButton(onClick = onToggleSession) {
                                Text(if (sessionOn) "Session notification: On" else "Turn on Session notification")
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { onDismissBannerForever(); onClose() }) {
                        Text("Hide setup card on desktop")
                    }
                    Button(onClick = onClose) { Text("Done") }
                }
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    done: Boolean,
    title: String,
    detail: String,
    actions: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (done) "Ready" else "Optional",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(detail, style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions()
            }
        }
    }
}
