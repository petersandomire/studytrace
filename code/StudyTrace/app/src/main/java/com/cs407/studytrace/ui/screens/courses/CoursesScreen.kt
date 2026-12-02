package com.cs407.studytrace.ui.screens.courses

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.Helpers.CourseTotals
import com.cs407.studytrace.R
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.viewModel.CourseViewModel
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.screens.session.formatStudyTime

/** Courses hub (T-38): the user's courses from Firestore. Tap one to open it, or add, edit and delete courses. */
@Composable
fun CoursesScreen(
    onCourseClick: (courseId: String) -> Unit,
    courseViewModel: CourseViewModel = viewModel(),
) {
    // Courses and one-time messages from CourseViewModel
    val state by courseViewModel.uiState.collectAsStateWithLifecycle()
    val message by courseViewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    // Which dialog is open. Courses are kept by id so the dialog survives rotation.
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingCourseId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingCourseId by rememberSaveable { mutableStateOf<String?>(null) }

    CourseMessageEffect(message, snackbarHostState, onShown = courseViewModel::messageShown)

    PlaceholderScaffold(
        title = stringResource(R.string.courses_title),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // Hidden while loading or after an error, and when the empty state already shows its own button
            if (!state.isLoading && !state.loadFailed && state.courses.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.courses_add)) },
                )
            }
        },
    ) {
        // Loading, error, empty, or the list of courses
        when {
            state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            state.loadFailed -> LoadError(onRetry = courseViewModel::retry)
            state.courses.isEmpty() -> EmptyCourses(onAdd = { showAddDialog = true })
            else -> {
                state.courses.forEach { course ->
                    CourseRow(
                        course = course,
                        totals = state.totals[course.courseId] ?: CourseTotals(),
                        onClick = { onCourseClick(course.courseId) },
                        onEdit = { editingCourseId = course.courseId },
                        onDelete = { deletingCourseId = course.courseId },
                    )
                }
                // Room under the last course so the Add button doesn't cover it
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // Add, edit and delete dialogs
    if (showAddDialog) {
        CourseEditorDialog(
            course = null,
            existingCourses = state.courses,
            canvasLabels = state.canvasLabels,
            onSave = { name, title, color, canvasLabel ->
                courseViewModel.addCourse(name, title, color, canvasLabel)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }

    val editing = editingCourseId?.let { state.courseById(it) }
    if (editing != null) {
        CourseEditorDialog(
            course = editing,
            existingCourses = state.courses,
            canvasLabels = state.canvasLabels,
            onSave = { name, title, color, canvasLabel ->
                courseViewModel.updateCourse(editing, name, title, color, canvasLabel)
                editingCourseId = null
            },
            onDismiss = { editingCourseId = null },
        )
    }

    val deleting = deletingCourseId?.let { state.courseById(it) }
    if (deleting != null) {
        DeleteCourseDialog(
            course = deleting,
            sessionCount = state.totals[deleting.courseId]?.sessionCount ?: 0,
            onConfirm = {
                courseViewModel.deleteCourse(deleting)
                deletingCourseId = null
            },
            onDismiss = { deletingCourseId = null },
        )
    }
}

/** One course: avatar, name, title, and how much has been studied, with an Edit/Delete menu. */
@Composable
private fun CourseRow(
    course: Course,
    totals: CourseTotals,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    // e.g. "3 sessions · 2h 15m"
    val summary = stringResource(
        R.string.course_summary,
        pluralStringResource(R.plurals.course_session_count, totals.sessionCount, totals.sessionCount),
        formatStudyTime(totals.seconds),
    )

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
            * outlined cards in this screen. */
            // Allow Talkback to be enabled for users
            .semantics(mergeDescendants = true) { }
    ) {
        ListItem(
            leadingContent = { CourseAvatar(course) },
            headlineContent = {
                Text(course.courseName, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            supportingContent = {
                Column {
                    if (course.courseTitle.isNotBlank()) {
                        Text(course.courseTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            trailingContent = {
                // Overflow menu with Edit and Delete
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.course_more_options, course.courseName),
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.course_edit)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.course_delete)) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

/** Shown before the user has added any courses. */
@Composable
private fun EmptyCourses(onAdd: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.courses_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.courses_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.courses_add), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Shown when the course list couldn't be loaded. */
@Composable
private fun LoadError(onRetry: () -> Unit) {
    Text(
        stringResource(R.string.courses_load_error),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
    OutlinedButton(onClick = onRetry) {
        Text(stringResource(R.string.courses_retry))
    }
}
