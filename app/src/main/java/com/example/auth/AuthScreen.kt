package com.example.auth

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWood
import com.example.ui.theme.WarmWoodSurface

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        AuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(ForestDeep, Color(0xFF1A3426), WarmWood),
                    start = Offset.Zero,
                    end = Offset(1600f, 900f),
                )
            )
    ) {
        // Stylized TerraVale mountain & sunrise vista backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(HarvestGold.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.28f, h * 0.34f),
                    radius = h * 0.6f,
                ),
                radius = h * 0.6f,
                center = Offset(w * 0.28f, h * 0.34f),
            )
            val farRidge = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.18f, h * 0.44f)
                lineTo(w * 0.36f, h * 0.62f)
                lineTo(w * 0.56f, h * 0.38f)
                lineTo(w * 0.78f, h * 0.64f)
                lineTo(w, h * 0.48f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(farRidge, color = ForestPrimary.copy(alpha = 0.32f))
            val nearRidge = Path().apply {
                moveTo(0f, h * 0.84f)
                lineTo(w * 0.26f, h * 0.65f)
                lineTo(w * 0.52f, h * 0.80f)
                lineTo(w * 0.80f, h * 0.66f)
                lineTo(w, h * 0.78f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(nearRidge, color = ForestDeep.copy(alpha = 0.75f))
        }

        // Landscape split hero + sign-in panel respecting safe cutouts
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Hero Vista & Features
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    color = ForestPrimary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.border(1.dp, EmeraldBright.copy(alpha = 0.45f), RoundedCornerShape(999.dp)),
                ) {
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = ParchmentLight,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentMuted,
                )
                Spacer(Modifier.height(18.dp))
                FeatureRow(Icons.Default.Favorite, stringResource(R.string.auth_feature_survival))
                Spacer(Modifier.height(8.dp))
                FeatureRow(Icons.Default.GraphicEq, stringResource(R.string.auth_feature_engine))
                Spacer(Modifier.height(8.dp))
                FeatureRow(Icons.Default.CloudDone, stringResource(R.string.auth_feature_cloud))
            }

            // Right Timber Sign-In Card
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .border(1.5.dp, OutlineEarth, RoundedCornerShape(20.dp)),
                color = WarmWoodSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = HarvestGold,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Enter the Frontier",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ParchmentLight,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your homestead, vitals, and progress sync seamlessly across devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                    )
                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = {
                            errorMsg = null
                            isLoading = true
                            AuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarvestGold,
                            contentColor = WarmWood,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = WarmWood,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.auth_signing_in))
                        } else {
                            Text(
                                text = stringResource(R.string.auth_sign_in_google),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }

                    if (errorMsg != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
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
