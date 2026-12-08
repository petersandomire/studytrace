package com.cs407.studytrace.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.R
import com.cs407.studytrace.data.viewModel.ProfileMessage
import com.cs407.studytrace.data.viewModel.ProfileState
import com.cs407.studytrace.data.viewModel.ProfileViewModel
import com.cs407.studytrace.Helpers.ThemeMode
import com.cs407.studytrace.Helpers.cleanDisplayName
import com.cs407.studytrace.Helpers.initials
import com.cs407.studytrace.Helpers.parseWeeklyGoal
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.screens.session.SessionSectionLabel
import com.cs407.studytrace.ui.screens.session.formatStudyTime
import com.cs407.studytrace.ui.theme.LocalAccentGradient
import com.cs407.studytrace.ui.theme.OnAccentGradient
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Quick picks shown in the weekly goal dialog
private val goalPresetHours = listOf(5, 10, 15, 20)

// The label shown for each Appearance option
private fun themeModeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.System -> R.string.theme_mode_system
    ThemeMode.Light -> R.string.theme_mode_light
    ThemeMode.Dark -> R.string.theme_mode_dark
}

/**
 * Profile tab (#21): account details with an editable name, study totals,
 * the weekly study goal used by the Home dashboard, the Appearance setting (T-39), Canvas status, and sign out.
 */
@Composable
fun ProfileScreen(
    onSignOut: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenRecap: () -> Unit,
    viewModel: ProfileViewModel = viewModel(),
) {
    // Profile data and one-time messages from ProfileViewModel
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    // Which dialog is open
    var showNameDialog by rememberSaveable { mutableStateOf(false) }
    var showGoalDialog by rememberSaveable { mutableStateOf(false) }
    var showAppearanceDialog by rememberSaveable { mutableStateOf(false) }

    // Refresh the name and goal whenever the tab opens
    LifecycleStartEffect(Unit) {
        viewModel.refresh()
        onStopOrDispose { }
    }

    // Show save results in a snackbar
    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        val text = when (current) {
            ProfileMessage.NameSaved -> R.string.profile_name_saved
            ProfileMessage.NameNotSaved -> R.string.profile_name_not_saved
            ProfileMessage.InvalidName -> R.string.profile_name_error
            ProfileMessage.GoalSaved -> R.string.profile_goal_saved
            ProfileMessage.InvalidGoal -> R.string.profile_goal_error
        }
        snackbarHostState.showSnackbar(context.getString(text))
        // Cleared after the snackbar closes; clearing it first would restart this effect and cancel the snackbar
        viewModel.messageShown()
    }

    PlaceholderScaffold(
        title = stringResource(R.string.profile_title),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) {
        // Name, email and join date
        AccountCard(state, onEditName = { showNameDialog = true })

        SessionSectionLabel(stringResource(R.string.profile_your_study))
        // Study totals in a 2 x 2 grid
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = stringResource(R.string.profile_stat_week),
                value = formatStudyTime(state.weekSeconds),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.profile_stat_all_time),
                value = formatStudyTime(state.totalSeconds),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = stringResource(R.string.profile_stat_sessions),
                value = state.totalSessions.toString(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.profile_stat_streak),
                value = state.streakDays.toString(),
                modifier = Modifier.weight(1f),
            )
        }

        // Opens the weekly recap charts (T-32)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                modifier = Modifier.clickable(onClick = onOpenRecap),
                headlineContent = { Text(stringResource(R.string.recap_title)) },
                supportingContent = { Text(stringResource(R.string.recap_profile_row_body)) },
                leadingContent = { Icon(Icons.Outlined.BarChart, contentDescription = null) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }

        SessionSectionLabel(stringResource(R.string.profile_settings))
        // Settings: weekly goal, appearance and Canvas status
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
                 * outlined cards in this screen. */
                // Allow Talkback to be enabled for users
                .semantics(mergeDescendants = true) { }
        ) {
            ListItem(
                modifier = Modifier.clickable { showGoalDialog = true },
                headlineContent = { Text(stringResource(R.string.profile_weekly_goal)) },
                supportingContent = {
                    Text(stringResource(R.string.profile_weekly_goal_value, state.profile.weeklyGoalHours))
                },
                leadingContent = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                trailingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
            HorizontalDivider()
            // Light, dark, or follow the phone (T-39)
            ListItem(
                modifier = Modifier.clickable { showAppearanceDialog = true },
                headlineContent = { Text(stringResource(R.string.profile_appearance)) },
                supportingContent = { Text(stringResource(themeModeLabel(themeMode))) },
                leadingContent = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
            HorizontalDivider()
            ListItem(
                modifier = Modifier.clickable(onClick = onOpenCalendar),
                headlineContent = { Text(stringResource(R.string.profile_canvas)) },
                supportingContent = {
                    Text(
                        stringResource(
                            if (state.canvasConnected) R.string.profile_canvas_connected
                            else R.string.profile_canvas_not_connected
                        )
                    )
                },
                leadingContent = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }

        // Sign out
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.profile_sign_out), modifier = Modifier.padding(start = 8.dp))
        }
    }

    // Dialogs for editing the name and the weekly goal
    if (showNameDialog) {
        EditNameDialog(
            currentName = state.profile.displayName,
            onSave = { name ->
                viewModel.updateDisplayName(name)
                showNameDialog = false
            },
            onDismiss = { showNameDialog = false },
        )
    }

    if (showGoalDialog) {
        WeeklyGoalDialog(
            currentHours = state.profile.weeklyGoalHours,
            onSave = { hours ->
                viewModel.updateWeeklyGoal(hours)
                showGoalDialog = false
            },
            onDismiss = { showGoalDialog = false },
        )
    }

    if (showAppearanceDialog) {
        AppearanceDialog(
            currentMode = themeMode,
            onSelect = { mode ->
                viewModel.updateThemeMode(mode)
                showAppearanceDialog = false
            },
            onDismiss = { showAppearanceDialog = false },
        )
    }
}

/** Initials avatar, name, email and join date, with a button to change the name. */
@Composable
private fun AccountCard(state: ProfileState, onEditName: () -> Unit) {
    val profile = state.profile
    OutlinedCard(modifier = Modifier
        .fillMaxWidth()
        /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
         * outlined cards in this screen. */
        // Allow Talkback to be enabled for users
        .semantics(mergeDescendants = true) { }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Circle with the user's initials
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    // Cyan to yellow circle (T-40)
                    .background(Brush.linearGradient(LocalAccentGradient.current), CircleShape),
            ) {
                Text(
                    initials(profile.displayName),
                    style = MaterialTheme.typography.titleLarge,
                    color = OnAccentGradient,
                )
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    profile.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    profile.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // Join date, if Firebase has one
                if (profile.memberSinceMillis > 0) {
                    val joined = DateTimeFormatter.ofPattern("MMMM yyyy")
                        .withZone(ZoneId.systemDefault())
                        .format(Instant.ofEpochMilli(profile.memberSinceMillis))
                    Text(
                        stringResource(R.string.profile_member_since, joined),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Spinner while the new name saves, otherwise the edit button
            if (state.isSavingName) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onEditName) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.profile_edit_name))
                }
            }
        }
    }
}

/** A small labeled number, e.g. "This week" / "3h 20m". */
@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
     * outlined cards in this screen. */
    // Allow Talkback to be enabled for users
    OutlinedCard(modifier = modifier.semantics(mergeDescendants = true) { }) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(value, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif)
        }
    }
}

@Composable
private fun EditNameDialog(currentName: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    // Save is only enabled for a valid name
    val isValid = cleanDisplayName(name) != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_name_dialog_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.profile_name_hint)) },
                singleLine = true,
                isError = !isValid,
                supportingText = if (!isValid) {
                    { Text(stringResource(R.string.profile_name_error)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = isValid) {
                Text(stringResource(R.string.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel)) }
        },
    )
}

@Composable
private fun WeeklyGoalDialog(currentHours: Int, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var hoursText by rememberSaveable { mutableStateOf(currentHours.toString()) }
    // null until the field holds a valid number of hours
    val hours = parseWeeklyGoal(hoursText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_goal_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.profile_goal_dialog_body))
                // Quick-pick goals
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    goalPresetHours.forEach { preset ->
                        FilterChip(
                            selected = hours == preset,
                            onClick = { hoursText = preset.toString() },
                            label = { Text(stringResource(R.string.profile_goal_preset, preset)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = hoursText,
                    // Digits only, at most two
                    onValueChange = { newValue ->
                        if (newValue.length <= 2 && newValue.all { it.isDigit() }) hoursText = newValue
                    },
                    label = { Text(stringResource(R.string.profile_goal_hint)) },
                    singleLine = true,
                    isError = hours == null,
                    supportingText = if (hours == null) {
                        { Text(stringResource(R.string.profile_goal_error)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(hoursText) }, enabled = hours != null) {
                Text(stringResource(R.string.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel)) }
        },
    )
}

/** Lets the user pick System default, Light or Dark. Picking one applies it right away. */
@Composable
private fun AppearanceDialog(currentMode: ThemeMode, onSelect: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_appearance_dialog_title)) },
        text = {
            // selectableGroup lets TalkBack read these as one set of radio buttons
            Column(modifier = Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = mode == currentMode,
                                onClick = { onSelect(mode) },
                                role = Role.RadioButton,
                            ),
                    ) {
                        // The whole row handles the tap, so the button itself has no onClick
                        RadioButton(selected = mode == currentMode, onClick = null)
                        Text(
                            stringResource(themeModeLabel(mode)),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel)) }
        },
    )
}