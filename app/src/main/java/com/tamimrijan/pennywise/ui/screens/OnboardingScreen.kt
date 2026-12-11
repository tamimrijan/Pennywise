package com.tamimrijan.pennywise.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.ui.components.MaxContentWidth
import com.tamimrijan.pennywise.ui.components.PennywiseLogo
import com.tamimrijan.pennywise.ui.components.ScreenPadding

@Composable
fun OnboardingScreen(
    hasNotificationPermission: Boolean,
    requestInProgress: Boolean = false,
    onRequestNotificationAndContinue: () -> Unit,
    onContinueWithoutPermission: () -> Unit
) {
    val needsRuntimeNotifPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = ScreenPadding, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PennywiseLogo(
                    size = 96.dp,
                    animateFlower = true
                )

                Spacer(Modifier.height(24.dp))

                Text(
                    text = "Pennywise",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Spend wisely. Live freely.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (needsRuntimeNotifPrompt) {
                    Button(
                        onClick = onRequestNotificationAndContinue,
                        enabled = !requestInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text("Enable notifications & continue")
                    }
                    OutlinedButton(
                        onClick = onContinueWithoutPermission,
                        enabled = !requestInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text("Not now, continue")
                    }
                } else {
                    Button(
                        onClick = onContinueWithoutPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text("Get started")
                    }
                }
            }
        }
    }
}
