package com.example.myttrpgapp.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import myttrpgapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val PRIVACY_POLICY_URL =
    "https://docs.google.com/document/d/1wZPUsxijno9Ann0lH8aZuroVbEFkjcVkrQ_-moZupS4/edit?usp=sharing"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthRoute(
    state: AuthUiState,
    onEvent: (AuthEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val usernameFocus = remember { FocusRequester() }
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (state.isRegisterMode) {
                        stringResource(Res.string.auth_title_register)
                    } else {
                        stringResource(Res.string.auth_title_login)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (state.isRegisterMode) {
                        stringResource(Res.string.auth_subtitle_register)
                    } else {
                        stringResource(Res.string.auth_subtitle_login)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )

                if (!state.isRegisterMode && state.rememberedAccounts.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.auth_remembered_accounts),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.rememberedAccounts.forEach { account ->
                            InputChip(
                                selected = state.username == account,
                                onClick = { onEvent(AuthEvent.OnSelectRememberedAccount(account)) },
                                label = { Text("@$account") },
                                enabled = !state.isLoading,
                                trailingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.remove),
                                        contentDescription = stringResource(Res.string.auth_forget_account, account),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable {
                                                onEvent(AuthEvent.OnForgetAccount(account))
                                            }
                                            .padding(2.dp),
                                    )
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.username,
                    onValueChange = { onEvent(AuthEvent.OnUsernameChange(it)) },
                    label = { Text(stringResource(Res.string.auth_username)) },
                    singleLine = true,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            if (state.isRegisterMode) {
                                emailFocus.requestFocus()
                            } else {
                                passwordFocus.requestFocus()
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(usernameFocus),
                )

                if (state.isRegisterMode) {
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = { onEvent(AuthEvent.OnEmailChange(it)) },
                        label = { Text(stringResource(Res.string.auth_email)) },
                        singleLine = true,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(onNext = { passwordFocus.requestFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(emailFocus),
                    )
                }

                OutlinedTextField(
                    value = state.password,
                    onValueChange = { onEvent(AuthEvent.OnPasswordChange(it)) },
                    label = { Text(stringResource(Res.string.auth_password)) },
                    singleLine = true,
                    enabled = !state.isLoading,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onEvent(AuthEvent.OnSubmit)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(passwordFocus),
                )

                if (state.isRegisterMode) {
                    val uriHandler = LocalUriHandler.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = state.privacyAccepted,
                            onCheckedChange = { onEvent(AuthEvent.OnPrivacyAcceptedChange(it)) },
                            enabled = !state.isLoading,
                        )
                        Text(
                            text = stringResource(Res.string.auth_privacy_consent),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { uriHandler.openUri(PRIVACY_POLICY_URL) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = state.rememberAccount,
                        onCheckedChange = { onEvent(AuthEvent.OnRememberAccountChange(it)) },
                        enabled = !state.isLoading,
                    )
                    Text(
                        text = stringResource(Res.string.auth_remember_account),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Button(
                    onClick = { onEvent(AuthEvent.OnSubmit) },
                    enabled = !state.isLoading && (!state.isRegisterMode || state.privacyAccepted),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(
                            if (state.isRegisterMode) {
                                stringResource(Res.string.auth_create_account)
                            } else {
                                stringResource(Res.string.auth_sign_in)
                            },
                        )
                    }
                }

                if (state.isGoogleSignInAvailable) {
                    OutlinedButton(
                        onClick = { onEvent(AuthEvent.OnGoogleSignIn) },
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(Res.string.auth_continue_google))
                    }
                }

                TextButton(
                    onClick = { onEvent(AuthEvent.OnToggleMode) },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (state.isRegisterMode) {
                            stringResource(Res.string.auth_switch_to_login)
                        } else {
                            stringResource(Res.string.auth_switch_to_register)
                        },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun AuthRoutePreview() {
    TTRPGAppTheme {
        AuthRoute(state = AuthUiState(), onEvent = {})
    }
}
