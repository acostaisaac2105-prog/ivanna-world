package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BioluminescentFlowerArtwork
import com.example.ui.components.CosmicPrimaryButton
import com.example.ui.components.CosmicUniverseBackground
import com.example.ui.components.FlowerSpecies
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import kotlinx.coroutines.delay

@Composable
fun WelcomeScreen(
    appTitle: String,
    subtitle: String,
    onEnterClick: () -> Unit
) {
    var showFlower by remember { mutableStateOf(false) }
    var showTitle by remember { mutableStateOf(false) }
    var showSubtitle by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(220)
        showFlower = true
        delay(420)
        showTitle = true
        delay(260)
        showSubtitle = true
        delay(280)
        showButton = true
    }

    CosmicUniverseBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = showFlower,
                enter = fadeIn(tween(750))
            ) {
                BioluminescentFlowerArtwork(
                    species = FlowerSpecies.LOTO_ESTELAR,
                    isDiscovered = true,
                    size = 190.dp,
                    contentDescriptionText = stringResource(R.string.cd_cosmic_flower)
                )
            }

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(tween(650)) + slideInVertically(tween(650)) { it / 4 }
            ) {
                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 5.sp),
                    color = ColdWhite,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(
                visible = showSubtitle,
                enter = fadeIn(tween(600))
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.5.sp),
                    color = LuminousBlue,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(14.dp))

            AnimatedVisibility(
                visible = showSubtitle,
                enter = fadeIn(tween(700))
            ) {
                Text(
                    text = "Un universo privado creado con calma, luz y memoria.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIceMuted,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(42.dp))

            AnimatedVisibility(
                visible = showButton,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }
            ) {
                CosmicPrimaryButton(
                    text = stringResource(R.string.action_enter),
                    onClick = onEnterClick,
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .testTag("enter_universe_button")
                )
            }
        }
    }
}
