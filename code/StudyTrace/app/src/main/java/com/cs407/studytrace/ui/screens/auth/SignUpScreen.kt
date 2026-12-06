package com.cs407.studytrace.ui.screens.auth

import androidx.compose.ui.graphics.Brush
import com.cs407.studytrace.ui.theme.LocalAccentGradient
import com.cs407.studytrace.ui.theme.OnAccentGradient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.data.repository.AuthError
import com.cs407.studytrace.R
import com.cs407.studytrace.data.viewModel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(
    onSignUp: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel = viewModel(),
) {

    val state = viewModel.uiState
    var showPassword by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.signInUser) {
        if (state.signInUser != null) onSignUp()
    }
    val fieldColors = TextFieldDefaults.colors(
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )
    val passwordMask = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LogoPlaceholder(size = 24.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.signup_title), fontFamily = FontFamily.Serif)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(
                            R.string.back
                        ))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // logo placeholder
            LogoPlaceholder(size = 64.dp)
            Text(
                stringResource(R.string.signup_title),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Serif,
                /* CITE: For the text composables in this screen, Gemini suggested adding
                 * modifier headings to meet accessibility requirements. */
                modifier = Modifier.semantics { heading() }
            )
            Text(
                stringResource(R.string.signup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FieldLabel(stringResource(R.string.name_label))
                    TextField(
                        value = state.name.orEmpty(),
                        onValueChange = viewModel::onNameChange,
                        placeholder = { Text(stringResource(R.string.name_placeholder)) },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    FieldLabel(stringResource(R.string.email_label))
                    TextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        /* CITE: Gemini suggested to meet accessibility requirements for Talkback
                         * feature, add a label to the TextBox */
                        label = { Text(stringResource(R.string.email_label)) },
                        placeholder = { Text(stringResource(R.string.email_placeholder)) },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(8.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    FieldLabel(
                        stringResource(R.string.password_label),
                        hint = stringResource(R.string.password_requirement),
                    )
                    TextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) stringResource(R.string.hide_password_sign_up)
                                    else stringResource(R.string.show_password_sign_up),
                                )
                            }
                        },
                        singleLine = true,
                        enabled = !state.isLoading,
                        visualTransformation = passwordMask,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(8.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    FieldLabel(stringResource(R.string.confirm_password_label))
                    TextField(
                        value = state.passwordConfirmation,
                        onValueChange = viewModel::onPasswordConfirmationChange,
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        singleLine = true,
                        enabled = !state.isLoading,
                        // Follows the same eye button as Password, so both show or hide together.
                        visualTransformation = passwordMask,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.onSignUpSubmit() }),
                        shape = RoundedCornerShape(8.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    state.error?.let { error ->
                        Text(
                            text = error.signUpMessage(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Button(
                        onClick = { viewModel.onSignUpSubmit() },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(48.dp),
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.signup_button))
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.have_account), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onBack, enabled = !state.isLoading) {
                    Text(stringResource(R.string.log_in), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun AuthError.signUpMessage(): String = when (this) {
    AuthError.InvalidEmail, AuthError.WrongCredentials -> "Please enter a valid email"
    AuthError.WeakPassword -> "Password must be at least 8 characters"
    AuthError.InvalidPassword ->
        "Password should contain at least one lowercase letter, one uppercase letter, and one digit"
    AuthError.PasswordMismatch -> "Passwords don't match"
    AuthError.EmailInUse -> "An account with this email already exists"
    AuthError.TooManyAttempts -> "Too many attempts. Wait a minute and try again."
    else -> "Couldn't create the account. Try again."
}
@Composable
internal fun FieldLabel(text: String, hint: String? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
@Composable
internal fun LogoPlaceholder(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            // Cyan to yellow tile (T-40)
            .background(Brush.linearGradient(LocalAccentGradient.current), RoundedCornerShape(size / 4)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.School,
            contentDescription = null,
            tint = OnAccentGradient,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}