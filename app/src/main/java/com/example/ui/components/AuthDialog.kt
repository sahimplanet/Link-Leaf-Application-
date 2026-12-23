package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AuthUiState
import com.example.data.LinkLeafValidation
import com.example.data.UsernameCheckResponse
import kotlinx.coroutines.delay

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
}

@Composable
fun AuthDialog(
    initialMode: AuthMode = AuthMode.SIGN_IN,
    avatarEmoji: String,
    supabaseConfigured: Boolean,
    authState: AuthUiState,
    usernameCheck: UsernameCheckResponse?,
    onCheckUsername: (String) -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String, username: String, displayName: String) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onClearAuthState: () -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val normalizedHandle = LinkLeafValidation.normalizeUsername(username)
    val formatError = if (mode == AuthMode.SIGN_UP && normalizedHandle.isNotEmpty()) {
        LinkLeafValidation.validateUsernameFormat(normalizedHandle)
    } else {
        null
    }

    LaunchedEffect(normalizedHandle, mode, supabaseConfigured) {
        if (mode == AuthMode.SIGN_UP && normalizedHandle.isNotEmpty() && formatError == null && supabaseConfigured) {
            delay(320)
            onCheckUsername(normalizedHandle)
        }
    }

    val isLoading = authState is AuthUiState.Loading

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EmojiAvatar(
                        emoji = avatarEmoji,
                        contentDescription = stringResource(R.string.app_name),
                        size = 48.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (mode == AuthMode.SIGN_IN) R.string.auth_signin_title else R.string.auth_signup_title,
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.auth_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = mode == AuthMode.SIGN_IN,
                        onClick = {
                            mode = AuthMode.SIGN_IN
                            localError = null
                            onClearAuthState()
                        },
                        label = { Text(stringResource(R.string.action_sign_in)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_mode_signin"),
                    )
                    FilterChip(
                        selected = mode == AuthMode.SIGN_UP,
                        onClick = {
                            mode = AuthMode.SIGN_UP
                            localError = null
                            onClearAuthState()
                        },
                        label = { Text(stringResource(R.string.action_sign_up)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_mode_signup"),
                    )
                }

                if (!supabaseConfigured) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.auth_supabase_missing_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Continue with Google (Supabase OAuth PKCE)
                OutlinedButton(
                    onClick = {
                        localError = null
                        onContinueWithGoogle()
                    },
                    enabled = !isLoading,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auth_google_button"),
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
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Text(
                        text = stringResource(R.string.auth_or_email),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }

                if (mode == AuthMode.SIGN_UP) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = LinkLeafValidation.normalizeUsername(it)
                            localError = null
                        },
                        label = { Text(stringResource(R.string.label_username)) },
                        placeholder = { Text("yourhandle") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AlternateEmail,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = when {
                            formatError != null -> ({
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            })
                            usernameCheck?.username == normalizedHandle && normalizedHandle.isNotEmpty() -> ({
                                Icon(
                                    imageVector = if (usernameCheck.available) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.ErrorOutline
                                    },
                                    contentDescription = null,
                                    tint = if (usernameCheck.available) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            })
                            else -> null
                        },
                        isError = formatError != null ||
                            (usernameCheck?.username == normalizedHandle && usernameCheck.available.not() && usernameCheck.unconfigured != true),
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
                            .testTag("auth_username_input"),
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(stringResource(R.string.label_display_name)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_display_name_input"),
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
                        .testTag("auth_email_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        localError = null
                    },
                    label = { Text(stringResource(R.string.label_password)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = stringResource(
                                    if (showPassword) R.string.cd_hide_password else R.string.cd_show_password,
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                )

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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("auth_close_button"),
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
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
                            if (mode == AuthMode.SIGN_UP) {
                                val handleErr = LinkLeafValidation.validateUsernameFormat(normalizedHandle)
                                if (handleErr != null) {
                                    localError = handleErr
                                    return@Button
                                }
                                onSignUp(trimmedEmail, password, normalizedHandle, displayName)
                            } else {
                                onSignIn(trimmedEmail, password)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("auth_submit_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            stringResource(
                                if (mode == AuthMode.SIGN_IN) R.string.action_sign_in else R.string.action_create_account,
                            ),
                        )
                    }
                }
            }
        }
    }
}
