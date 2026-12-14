package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BioluminescentFlowerArtwork
import com.example.ui.components.CosmicPrimaryButton
import com.example.ui.components.CosmicTextField
import com.example.ui.components.CosmicUniverseBackground
import com.example.ui.components.FlowerSpecies
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CrimsonNebula
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldAurora
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted

@Composable
fun AuthScreen(
    isBackendConfigured: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    recoveryMessage: String?,
    onSignIn: (String, String) -> Unit,
    onRecoverPassword: (String) -> Unit,
    onClearMessages: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showRecoverDialog by rememberSaveable { mutableStateOf(false) }
    var recoveryEmail by rememberSaveable { mutableStateOf("") }

    CosmicUniverseBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
            BioluminescentFlowerArtwork(
                species = FlowerSpecies.ORQUIDEA_COSMICA,
                isDiscovered = true,
                size = 96.dp
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = ColdWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = LuminousBlue,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            if (!isBackendConfigured) {
                GlassCard(
                    glowHighlighted = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = LuminousBlue
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Conexión Supabase pendiente",
                            style = MaterialTheme.typography.titleMedium,
                            color = ColdWhite
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Para activar el inicio de sesión y almacenamiento privado, agrega SUPABASE_URL y SUPABASE_ANON_KEY en el panel Secrets de AI Studio y ejecuta supabase/schema.sql en tu proyecto Supabase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIceMuted
                    )
                }
                Spacer(Modifier.height(18.dp))
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Acceso privado",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ColdWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ingresa con tu cuenta asignada para explorar este universo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIceMuted
                )

                Spacer(Modifier.height(18.dp))

                CosmicTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        onClearMessages()
                    },
                    label = stringResource(R.string.label_email),
                    placeholder = "ivanna@ejemplo.com",
                    leadingIcon = Icons.Default.Email,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("auth_email_input")
                )

                Spacer(Modifier.height(14.dp))

                CosmicTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearMessages()
                    },
                    label = stringResource(R.string.label_password),
                    leadingIcon = Icons.Default.Lock,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingContent = {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.testTag("toggle_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password),
                                tint = LuminousBlue
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isLoading && isBackendConfigured) {
                                onSignIn(email, password)
                            }
                        }
                    ),
                    modifier = Modifier.testTag("auth_password_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonNebula,
                        modifier = Modifier.testTag("auth_error_text")
                    )
                }

                if (!recoveryMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = recoveryMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldAurora
                    )
                }

                Spacer(Modifier.height(20.dp))

                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = LuminousBlue,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                } else {
                    CosmicPrimaryButton(
                        text = stringResource(R.string.action_sign_in),
                        enabled = isBackendConfigured,
                        onClick = { onSignIn(email, password) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_in_button")
                    )
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = {
                        recoveryEmail = email
                        showRecoverDialog = true
                    },
                    enabled = isBackendConfigured,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("forgot_password_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_recover_password),
                        color = LuminousBlue
                    )
                }
            }
            }
        }
    }

    if (showRecoverDialog) {
        AlertDialog(
            onDismissRequest = { showRecoverDialog = false },
            containerColor = DeepSapphire,
            titleContentColor = ColdWhite,
            textContentColor = SoftIceMuted,
            title = { Text("Recuperar contraseña") },
            text = {
                Column {
                    Text("Enviaremos un enlace de recuperación a tu correo registrado.")
                    Spacer(Modifier.height(12.dp))
                    CosmicTextField(
                        value = recoveryEmail,
                        onValueChange = { recoveryEmail = it },
                        label = stringResource(R.string.label_email),
                        leadingIcon = Icons.Default.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRecoverPassword(recoveryEmail)
                        showRecoverDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_send_recovery), color = LuminousBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoverDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = SoftIceMuted)
                }
            }
        )
    }
}
