package com.cs407.studytrace.ui.screens.courses

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cs407.studytrace.Helpers.COURSE_COLORS
import com.cs407.studytrace.Helpers.cleanCourseName
import com.cs407.studytrace.Helpers.cleanCourseTitle
import com.cs407.studytrace.Helpers.courseColorOrDefault
import com.cs407.studytrace.Helpers.courseNameFor
import com.cs407.studytrace.Helpers.isDuplicateCourseName
import com.cs407.studytrace.Helpers.nextCourseColor
import com.cs407.studytrace.R
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.viewModel.CourseMessage

// Pieces shared by the Courses hub, the course page, Home and the recap (T-38)

// Names read out by TalkBack for each color in COURSE_COLORS (same order)
private val courseColorNames = listOf(
    R.string.course_color_purple,
    R.string.course_color_green,
    R.string.course_color_blue,
    R.string.course_color_red,
    R.string.course_color_orange,
    R.string.course_color_teal,
    R.string.course_color_pink,
    R.string.course_color_brown,
)

/** The color this course is drawn with. */
fun Course.displayColor(): Color = Color(courseColorOrDefault(this))

/** The name to show for a course id, or "Other" for sessions whose course no longer exists. */
@Composable
fun courseLabel(courseId: String, courses: List<Course>): String =
    courseNameFor(courseId, courses) ?: stringResource(R.string.course_unknown)

/** The snackbar text for each course message. */
@StringRes
fun courseMessageText(message: CourseMessage): Int = when (message) {
    CourseMessage.Added -> R.string.course_added
    CourseMessage.Updated -> R.string.course_updated
    CourseMessage.Deleted -> R.string.course_deleted
    CourseMessage.NotSaved -> R.string.course_not_saved
    CourseMessage.InvalidName -> R.string.course_name_error
    CourseMessage.InvalidTitle -> R.string.course_title_error
    CourseMessage.DuplicateName -> R.string.course_name_duplicate
}

/** Shows each course message in the snackbar, then tells the ViewModel it was shown. */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun CourseMessageEffect(
    message: CourseMessage?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(courseMessageText(current)))
        // Cleared after the snackbar closes, like the Profile tab, so the snackbar isn't cancelled early
        onShown()
    }
}

/** Colored circle with the start of the course name, e.g. "CS" for "CS 407". */
@Composable
fun CourseAvatar(course: Course, size: Dp = 40.dp) {
    val letters = course.courseName.trim().substringBefore(' ').take(3).uppercase()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(course.displayColor(), CircleShape)
            // The name is already read out next to it, so TalkBack skips the avatar
            .clearAndSetSemantics { },
    ) {
        Text(
            letters,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (letters.length > 2) 12.sp else 14.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

/** A small labelled number, e.g. "Total studied / 4h 30m". */
@Composable
fun CourseStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
     * outlined cards in this screen. */
    // Allow Talkback to be enabled for users
    OutlinedCard(modifier = modifier.semantics(mergeDescendants = true) { }) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif)
        }
    }
}

/**
 * Dialog for adding a course ([course] is null) or editing one.
 * Checks the name as you type, so Save is only enabled for a valid, unused name.
 */
@Composable
fun CourseEditorDialog(
    course: Course?,
    existingCourses: List<Course>,
    canvasLabels: List<String>,
    onSave: (name: String, title: String, color: Int, canvasLabel: String) -> Unit,
    onDismiss: () -> Unit,
) {
    // Form fields (kept when the screen rotates)
    var name by rememberSaveable { mutableStateOf(course?.courseName.orEmpty()) }
    var title by rememberSaveable { mutableStateOf(course?.courseTitle.orEmpty()) }
    var color by rememberSaveable {
        mutableIntStateOf(course?.let { courseColorOrDefault(it) } ?: nextCourseColor(existingCourses))
    }
    var canvasLabel by rememberSaveable { mutableStateOf(course?.canvasLabel.orEmpty()) }

    // Only show the name error once something has been typed
    val nameError = when {
        name.isEmpty() -> null
        cleanCourseName(name) == null -> R.string.course_name_error
        isDuplicateCourseName(name, existingCourses, exceptCourseId = course?.courseId) -> R.string.course_name_duplicate
        else -> null
    }
    val titleError = if (cleanCourseTitle(title) == null) R.string.course_title_error else null
    val canSave = name.isNotBlank() && nameError == null && titleError == null

    // Keep a linked tag on the list even if it's no longer in the synced calendar
    val labelOptions = (canvasLabels + canvasLabel).filter { it.isNotBlank() }.distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (course == null) R.string.course_add_title else R.string.course_edit_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.course_name_label)) },
                    placeholder = { Text(stringResource(R.string.course_name_placeholder)) },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { error -> { Text(stringResource(error)) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.course_title_label)) },
                    placeholder = { Text(stringResource(R.string.course_title_placeholder)) },
                    singleLine = true,
                    isError = titleError != null,
                    supportingText = titleError?.let { error -> { Text(stringResource(error)) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(stringResource(R.string.course_color_label), style = MaterialTheme.typography.labelLarge)
                ColorPicker(selected = color, onSelect = { color = it })

                // Only offered once Canvas has been connected and synced
                if (labelOptions.isNotEmpty()) {
                    Text(stringResource(R.string.course_canvas_label), style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = canvasLabel.isBlank(),
                            onClick = { canvasLabel = "" },
                            label = { Text(stringResource(R.string.course_canvas_none)) },
                        )
                        labelOptions.forEach { label ->
                            FilterChip(
                                selected = label == canvasLabel,
                                onClick = { canvasLabel = label },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, title, color, canvasLabel) }, enabled = canSave) {
                Text(stringResource(R.string.course_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.course_cancel)) }
        },
    )
}

/** Row of color circles; the chosen one has a check mark. Works like radio buttons for TalkBack. */
@Composable
private fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        COURSE_COLORS.forEachIndexed { index, colorValue ->
            val isSelected = colorValue == selected
            val colorName = stringResource(courseColorNames[index])
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(colorValue), CircleShape)
                    .border(
                        width = if (isSelected) 3.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                        shape = CircleShape,
                    )
                    .selectable(selected = isSelected, onClick = { onSelect(colorValue) }, role = Role.RadioButton)
                    .semantics { contentDescription = colorName },
            ) {
                if (isSelected) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

/** Asks before deleting a course, and says how many sessions go with it. */
@Composable
fun DeleteCourseDialog(course: Course, sessionCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.course_delete_title, course.courseName)) },
        text = {
            Text(
                if (sessionCount > 0) {
                    pluralStringResource(R.plurals.course_delete_message, sessionCount, sessionCount)
                } else {
                    stringResource(R.string.course_delete_message_none)
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.course_delete_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.course_cancel)) }
        },
    )
}
