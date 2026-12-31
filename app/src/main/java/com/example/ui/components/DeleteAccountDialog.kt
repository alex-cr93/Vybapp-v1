package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AuthCredentialHelper
import com.example.ui.theme.LocalVybColors

@Composable
fun DeleteAccountDialog(
    hasPasswordProvider: Boolean,
    hasGoogleProvider: Boolean,
    isDeleting: Boolean,
    errorMessage: String?,
    onDeleteWithPassword: (String) -> Unit,
    onDeleteWithGoogle: () -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    var confirmWord by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val wordMatches = confirmWord.trim().equals("ELIMINAR", ignoreCase = true)
    val cleanPass = AuthCredentialHelper.sanitizePassword(currentPassword)
    val passwordReady = cleanPass.length >= AuthCredentialHelper.MIN_PASSWORD_LENGTH

    VybGlassAlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = vybColors.destructiveRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Eliminar cuenta",
                    fontWeight = FontWeight.Bold,
                    color = vybColors.destructiveRed
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_account_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = vybColors.destructiveRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, vybColors.destructiveRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Esta acción es permanente y no se puede deshacer. Se borrarán tu perfil, tus ajustes privados, tu @usuario del directorio y tu acceso a VYB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                OutlinedTextField(
                    value = confirmWord,
                    onValueChange = { confirmWord = it.take(20) },
                    label = { Text("Escribe ELIMINAR para confirmar") },
                    placeholder = { Text("ELIMINAR") },
                    singleLine = true,
                    enabled = !isDeleting,
                    isError = confirmWord.isNotBlank() && !wordMatches,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_confirm_word_input")
                )

                if (hasPasswordProvider) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it.take(128) },
                        label = { Text("Tu contraseña actual") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "Ocultar contraseña" else "Mostrar contraseña"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_password_input")
                    )

                    Button(
                        onClick = { onDeleteWithPassword(cleanPass) },
                        enabled = wordMatches && passwordReady && !isDeleting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vybColors.destructiveRed,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("delete_account_password_submit_button")
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Verificar y eliminar cuenta")
                    }
                }

                if (hasGoogleProvider) {
                    OutlinedButton(
                        onClick = onDeleteWithGoogle,
                        enabled = wordMatches && !isDeleting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = vybColors.destructiveRed),
                        border = BorderStroke(1.dp, vybColors.destructiveRed.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("delete_account_google_submit_button")
                    ) {
                        if (isDeleting && !hasPasswordProvider) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = vybColors.destructiveRed
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Confirmar con Google y eliminar")
                    }
                }

                if (!hasPasswordProvider && !hasGoogleProvider) {
                    Text(
                        text = "Para confirmar la eliminación, vincula primero tu cuenta de Google o una contraseña en esta misma pantalla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("delete_account_error_text")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("delete_account_cancel_button")
            ) {
                Text("Cancelar")
            }
        }
    )
}
