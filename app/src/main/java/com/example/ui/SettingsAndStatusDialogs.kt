package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun SettingsModal(
    snapshot: GameStateSnapshot,
    settings: GameSettings,
    fpsFlow: StateFlow<Int>,
    onDismiss: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSyncCloud: () -> Unit,
    onExitToTitle: () -> Unit,
    onSignOut: () -> Unit,
) {
    val fps by fpsFlow.collectAsStateWithLifecycle()
    val storagePrefix = if (snapshot.isGuestMode) "Device Save" else "Cloud"
    LandscapeModalShell(
        title = stringResource(R.string.settings_title),
        subtitle = "Render FPS: $fps • $storagePrefix: ${snapshot.lastCloudSyncLabel}",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingsControlsColumn(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onSyncCloud, modifier = Modifier.height(48.dp).testTag("sync_cloud_button")) {
                            Text(
                                when {
                                    snapshot.isSyncingCloud -> if (snapshot.isGuestMode) "Saving…" else "Syncing…"
                                    snapshot.isGuestMode -> stringResource(R.string.settings_save_local)
                                    else -> stringResource(R.string.settings_save_now)
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onExitToTitle,
                            modifier = Modifier.height(48.dp).testTag("exit_to_title_button"),
                        ) {
                            Text(stringResource(R.string.settings_exit_title), color = HarvestGold)
                        }
                        if (!snapshot.isGuestMode) {
                            OutlinedButton(
                                onClick = onSignOut,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCrimson),
                                modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                            ) {
                                Text(stringResource(R.string.settings_sign_out))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TitleSettingsModal(
    settings: GameSettings,
    hasLocalSave: Boolean,
    onDismiss: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onDeleteLocalSave: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    LandscapeModalShell(
        title = stringResource(R.string.settings_title),
        subtitle = if (hasLocalSave) "Local Device Save Active • Graphics, FPS & Audio" else "Graphics, FPS & Audio",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingsControlsColumn(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            if (hasLocalSave) {
                item {
                    Surface(
                        color = WarmWoodCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Device Guest World File", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text(
                                    "Your Guest homestead auto-saves automatically to this device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParchmentMuted,
                                )
                            }
                            OutlinedButton(
                                onClick = { confirmReset = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCrimson),
                                modifier = Modifier.height(48.dp).testTag("reset_local_save_button"),
                            ) {
                                Text("Reset Save")
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset Guest World?", color = CoralCrimson) },
            text = {
                Text(
                    "This will delete your local device save file so your next Guest session starts fresh on Year 1 Spring Day 1.",
                    color = ParchmentMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onDeleteLocalSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson),
                    modifier = Modifier.height(48.dp).testTag("confirm_reset_local_save_button"),
                ) {
                    Text("Delete Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmReset = false }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel")
                }
            },
            containerColor = WarmWoodSurface,
        )
    }
}

@Composable
internal fun SleepPromptDialog(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onConfirmSleep: () -> Unit,
) {
    val beforeMidnight = snapshot.time.minuteOfDay < 1440f
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_title), color = ParchmentLight) },
        text = {
            Text(
                text = buildString {
                    append(
                        if (snapshot.isGuestMode) "Rest until morning and save your Homestead to this device?\n\n"
                        else "Rest until morning and sync your Homestead to Cloud Firestore?\n\n"
                    )
                    val deepLabel = if (snapshot.houseNurseryUnlocked) "Nursery Rest (+25% efficiency)" else "Deep Sleep (+15% work efficiency)"
                    append(
                        if (beforeMidnight) "Before Midnight: Wake at 06:00 AM with 100% HP & Stamina + $deepLabel."
                        else "Past Midnight: Wake at 06:00 AM with 75% Stamina."
                    )
                    if (snapshot.shippingBinGoldPending > 0) {
                        append("\nPending Shipping Bin payout: +${snapshot.shippingBinGoldPending} G (${snapshot.shippingBinItems.sumOf { it.quantity }} items)")
                    }
                },
                color = ParchmentMuted,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmSleep, modifier = Modifier.height(48.dp).testTag("confirm_sleep_button")) {
                Text("Sleep & Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Stay Awake")
            }
        },
        containerColor = WarmWoodSurface,
    )
}

@Composable
internal fun ClinicReportDialog(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
) {
    val rep = snapshot.clinicReport ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(rep.title, color = CoralCrimson) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(rep.summary, color = ParchmentLight)
                if (rep.goldLost > 0) {
                    Text("Gold Deducted: -${rep.goldLost} G", color = HarvestGold)
                }
                Text(rep.recoveredNote, color = ParchmentMuted)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Continue")
            }
        },
        containerColor = WarmWoodSurface,
    )
}
