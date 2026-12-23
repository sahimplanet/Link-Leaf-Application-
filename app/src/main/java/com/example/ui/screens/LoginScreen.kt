package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AuthUiState
import com.example.data.LinkLeafValidation
import com.example.data.UsernameCheckResponse
import com.example.ui.components.AppVersionFooter
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    supabaseConfigured: Boolean,
    supabaseConfigError: String? = null,
    authState: AuthUiState,
    usernameCheck: UsernameCheckResponse?,
    onCheckUsername: (String) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String, username: String, displayName: String) -> Unit,
    onForgotPasswordClick: (email: String) -> Unit,
    onOpenLocalWorkspace: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDataUse: () -> Unit = {},
    onOpenAgeRequirement: () -> Unit = {},
    onClearAuthState: () -> Unit,
) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val normalizedHandle = LinkLeafValidation.normalizeUsername(username)
    val formatError = if (isSignUp && normalizedHandle.isNotEmpty()) {
        LinkLeafValidation.validateUsernameFormat(normalizedHandle)
    } else {
        null
    }

    LaunchedEffect(normalizedHandle, isSignUp, supabaseConfigured) {
        if (isSignUp && normalizedHandle.isNotEmpty() && formatError == null && supabaseConfigured) {
            delay(320)
            onCheckUsername(normalizedHandle)
        }
    }

    val isLoading = authState is AuthUiState.Loading

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // App icon badge (solid flat border, zero gradients)
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.linkleaf_icon_fg_1798012788521),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp)),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.login_welcome_copy),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // Main Auth Card (flat surface + 1.dp outline)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Continue with Google
                    OutlinedButton(
                        onClick = {
                            localError = null
                            onContinueWithGoogle()
                        },
                        enabled = !isLoading,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_google_button"),
                    ) {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_continue_google),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    // Divider: OR EMAIL ADDRESS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = stringResource(R.string.login_or_email),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    if (isSignUp) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = LinkLeafValidation.normalizeUsername(it)
                                localError = null
                            },
                            label = { Text(stringResource(R.string.label_username)) },
                            placeholder = { Text("yourhandle") },
                            leadingIcon = {
                                Icon(Icons.Outlined.AlternateEmail, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = when {
                                formatError != null -> ({
                                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                })
                                usernameCheck?.username == normalizedHandle && normalizedHandle.isNotEmpty() -> ({
                                    Icon(
                                        imageVector = if (usernameCheck.available) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (usernameCheck.available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                })
                                else -> null
                            },
                            isError = formatError != null ||
                                (usernameCheck?.username == normalizedHandle && !usernameCheck.available && usernameCheck.unconfigured != true),
                            supportingText = {
                                val msg = when {
                                    formatError != null -> formatError
                                    usernameCheck?.username == normalizedHandle && !usernameCheck.available ->
                                        usernameCheck.reason ?: "@$normalizedHandle is unavailable."
                                    usernameCheck?.username == normalizedHandle && usernameCheck.available && usernameCheck.unconfigured != true ->
                                        "@$normalizedHandle is available"
                                    else -> null
                                }
                                if (msg != null) Text(msg)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_username_input"),
                        )

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(stringResource(R.string.label_display_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_display_name_input"),
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            localError = null
                        },
                        label = { Text(stringResource(R.string.label_email)) },
                        placeholder = { Text("you@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input"),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            localError = null
                        },
                        label = { Text(stringResource(R.string.label_password)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(if (showPassword) R.string.cd_hide_password else R.string.cd_show_password),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                    )

                    if (!isSignUp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = { onForgotPasswordClick(email) },
                                modifier = Modifier.testTag("login_forgot_password"),
                            ) {
                                Text(stringResource(R.string.login_forgot_password))
                            }
                        }
                    }

                    val displayError = localError ?: (authState as? AuthUiState.Error)?.message
                    if (displayError != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = displayError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    if (authState is AuthUiState.Notice) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = authState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val trimmedEmail = email.trim()
                            if (trimmedEmail.isEmpty() || !trimmedEmail.contains("@")) {
                                localError = "Enter a valid email address."
                                return@Button
                            }
                            if (password.length < 6) {
                                localError = "Password must be at least 6 characters."
                                return@Button
                            }
                            if (isSignUp) {
                                val err = LinkLeafValidation.validateUsernameFormat(normalizedHandle)
                                if (err != null) {
                                    localError = err
                                    return@Button
                                }
                                onSignUp(trimmedEmail, password, normalizedHandle, displayName)
                            } else {
                                onSignIn(trimmedEmail, password)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_submit_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(
                                if (isSignUp) R.string.action_create_account else R.string.action_sign_in,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    // Toggle new LinkLeaf handle / sign in
                    TextButton(
                        onClick = {
                            isSignUp = !isSignUp
                            localError = null
                            onClearAuthState()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_toggle_signup"),
                    ) {
                        Text(
                            text = stringResource(
                                if (isSignUp) R.string.login_have_account else R.string.login_new_handle,
                            ),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Local workspace access when backend isn't configured yet
            OutlinedButton(
                onClick = onOpenLocalWorkspace,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("login_local_workspace_button"),
            ) {
                Text(stringResource(R.string.login_open_local))
            }

            if (!supabaseConfigured) {
                Text(
                    text = supabaseConfigError ?: "Backend sync requires NEXT_PUBLIC_SUPABASE_URL & key in AI Studio Secrets. You can still use the full studio locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }

            // Terms, Privacy, Data Use & Age Requirement links
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.login_terms_agreement),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.Center,
                ) {
                    TextButton(
                        onClick = onOpenTerms,
                        modifier = Modifier.testTag("login_terms_link"),
                    ) {
                        Text(stringResource(R.string.label_terms), style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = onOpenPrivacy,
                        modifier = Modifier.testTag("login_privacy_link"),
                    ) {
                        Text(stringResource(R.string.label_privacy_policy), style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = onOpenDataUse,
                        modifier = Modifier.testTag("login_data_use_link"),
                    ) {
                        Text("How Data Is Used", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = onOpenAgeRequirement,
                        modifier = Modifier.testTag("login_age_req_link"),
                    ) {
                        Text("Age Requirement", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            AppVersionFooter()
        }
    }
}
