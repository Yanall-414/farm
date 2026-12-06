package com.example.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.LocalSaveSummary
import com.example.domain.GameSettings
import com.example.ui.TitleSettingsModal
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWood
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
fun AuthScreen(
    signedInUserEmail: String?,
    localSaveSummary: LocalSaveSummary?,
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onDeleteLocalSave: () -> Unit,
    onPlayClick: () -> Unit,
    onAuthStateChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        AuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthStateChanged,
            onUnauthenticated = {},
        )
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_title_vista_1796580672981),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xDC0E1912),
                        0.48f to Color(0x99121E16),
                        1.0f to Color(0xD815120E),
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 26.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1.22f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    color = ForestPrimary.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.border(1.dp, EmeraldBright.copy(alpha = 0.55f), RoundedCornerShape(999.dp)),
                ) {
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = ParchmentLight,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentMuted,
                )
                Spacer(Modifier.height(14.dp))

                SaveStatusBadge(
                    signedInUserEmail = signedInUserEmail,
                    localSaveSummary = localSaveSummary,
                )

                Spacer(Modifier.height(14.dp))
                FeatureRow(Icons.Default.Favorite, stringResource(R.string.auth_feature_survival))
                Spacer(Modifier.height(6.dp))
                FeatureRow(Icons.Default.GraphicEq, stringResource(R.string.auth_feature_engine))
                Spacer(Modifier.height(6.dp))
                FeatureRow(Icons.Default.CloudDone, stringResource(R.string.auth_feature_cloud))
            }

            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .widthIn(max = 420.dp)
                    .border(1.5.dp, OutlineEarth, RoundedCornerShape(20.dp)),
                color = WarmWoodSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = HarvestGold,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = if (signedInUserEmail != null) "Cloud Frontier" else "Homestead Ready",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ParchmentLight,
                        )
                    }

                    // 1. PLAY (Guest auto-save OR Signed-In Cloud world)
                    Button(
                        onClick = onPlayClick,
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarvestGold,
                            contentColor = WarmWood,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("play_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (signedInUserEmail != null || localSaveSummary != null) {
                                stringResource(R.string.title_continue)
                            } else {
                                stringResource(R.string.title_play)
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    // 2. SETTINGS
                    OutlinedButton(
                        onClick = { showSettings = true },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("title_settings_button"),
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = ParchmentLight, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.title_settings),
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentLight,
                        )
                    }

                    HorizontalDivider(
                        color = OutlineEarth.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 2.dp),
                    )

                    // 3. SIGN IN WITH GOOGLE (Bottom optional cloud sync)
                    if (signedInUserEmail == null) {
                        OutlinedButton(
                            onClick = {
                                errorMsg = null
                                isLoading = true
                                AuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthStateChanged()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMsg = msg
                                    },
                                    onAuthCancelled = {
                                        isLoading = false
                                    },
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_sign_in_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = HarvestGold,
                                    strokeWidth = 2.2.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.auth_signing_in), color = ParchmentLight)
                            } else {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.auth_sign_in_google),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ParchmentLight,
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = WarmWoodCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, EmeraldBright.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.CloudDone, null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = signedInUserEmail,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ParchmentLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        isLoading = true
                                        AuthHelper.signOut(credentialManager, scope) {
                                            isLoading = false
                                            onAuthStateChanged()
                                        }
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCrimson),
                                    modifier = Modifier.height(48.dp).testTag("title_sign_out_button"),
                                ) {
                                    Text("Guest")
                                }
                            }
                        }
                    }

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        TitleSettingsModal(
            settings = settings,
            hasLocalSave = localSaveSummary != null,
            onDismiss = { showSettings = false },
            onUpdateSettings = onUpdateSettings,
            onDeleteLocalSave = onDeleteLocalSave,
        )
    }
}

@Composable
private fun SaveStatusBadge(
    signedInUserEmail: String?,
    localSaveSummary: LocalSaveSummary?,
) {
    val (icon, tint, label) = when {
        signedInUserEmail != null -> Triple(
            Icons.Default.CloudDone,
            EmeraldBright,
            stringResource(R.string.title_cloud_badge),
        )
        localSaveSummary != null -> Triple(
            Icons.Default.Save,
            HarvestGold,
            "Auto-Saved on Device • Y${localSaveSummary.year} ${localSaveSummary.season.displayName} D${localSaveSummary.day} • ${localSaveSummary.gold} G",
        )
        else -> Triple(
            Icons.Default.Save,
            EmeraldBright,
            stringResource(R.string.title_guest_badge_new),
        )
    }

    Surface(
        color = WarmWoodCard.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.border(1.dp, tint.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ParchmentLight,
            )
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = HarvestGold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ParchmentLight,
        )
    }
}
