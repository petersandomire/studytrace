package com.cs407.studytrace.ui.screens.recap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.Helpers.CourseStudyTime
import com.cs407.studytrace.Helpers.DayStudyTime
import com.cs407.studytrace.Helpers.WeekRecap
import com.cs407.studytrace.Helpers.chartGridStepHours
import com.cs407.studytrace.Helpers.chartMaxHours
import com.cs407.studytrace.Helpers.percentOf
import com.cs407.studytrace.R
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.viewModel.RecapState
import com.cs407.studytrace.data.viewModel.RecapViewModel
import com.cs407.studytrace.ui.components.GradientProgressBar
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.screens.courses.CourseStatTile
import com.cs407.studytrace.ui.screens.courses.courseLabel
import com.cs407.studytrace.ui.screens.courses.displayColor
import com.cs407.studytrace.ui.screens.session.SessionSectionLabel
import com.cs407.studytrace.ui.screens.session.formatStudyTime
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Height of the plot area in the hours-by-day chart
private val DayChartHeight = 160.dp

/**
 * Weekly recap (T-32): one week's study time with charts of hours by course and hours by day.
 * The arrows move between weeks, back to the week of the first saved session.
 */
@Composable
fun RecapScreen(
    onBack: () -> Unit,
    // The user's courses, from the shared CourseViewModel (names and colors for the charts)
    courses: List<Course>,
    viewModel: RecapViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Work out "this week" again whenever the screen comes back into view
    LifecycleStartEffect(Unit) {
        viewModel.refresh()
        onStopOrDispose { }
    }

    PlaceholderScaffold(title = stringResource(R.string.recap_title), onBack = onBack) {
        val recap = state.recap
        if (state.isLoading || recap == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            WeekSwitcher(
                state = state,
                recap = recap,
                onPrevious = viewModel::previousWeek,
                onNext = viewModel::nextWeek,
            )

            SummaryCard(recap, state.weeklyGoalHours)

            if (recap.totalSeconds == 0L) {
                // Nothing to chart for this week
                Text(
                    stringResource(if (state.weeksBack == 0) R.string.recap_empty else R.string.recap_empty_past),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                ChartTitle(stringResource(R.string.recap_by_course))
                CourseBars(recap.byCourse, recap.totalSeconds, courses)

                ChartTitle(stringResource(R.string.recap_by_day))
                DayChart(recap.byDay, courses, today = state.today)
                Text(
                    stringResource(R.string.recap_chart_colors),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Highlights(recap)
            }
        }
    }
}

/** "This week" with the dates, and arrows for the week before and after. */
@Composable
private fun WeekSwitcher(state: RecapState, recap: WeekRecap, onPrevious: () -> Unit, onNext: () -> Unit) {
    val dateFormat = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val range = stringResource(R.string.recap_week_range, recap.weekStart.format(dateFormat), recap.weekEnd.format(dateFormat))
    val label = when (state.weeksBack) {
        0 -> stringResource(R.string.recap_this_week)
        1 -> stringResource(R.string.recap_last_week)
        else -> range
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = state.canGoBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.recap_previous_week))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.semantics { heading() },
            )
            // The dates are already the label for older weeks
            if (state.weeksBack <= 1) {
                Text(range, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onNext, enabled = state.canGoForward) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.recap_next_week))
        }
    }
}

/** The week's total, sessions and days studied, goal progress, and the change from the week before. */
@Composable
private fun SummaryCard(recap: WeekRecap, goalHours: Int) {
    val goalPercent = percentOf(recap.totalSeconds, goalHours * 3600L)
    val change = recap.changeFromPreviousWeek
    val changeText = when {
        recap.totalSeconds == 0L && recap.previousWeekSeconds == 0L -> null
        change > 0 -> stringResource(R.string.recap_more_than_before, formatStudyTime(change))
        change < 0 -> stringResource(R.string.recap_less_than_before, formatStudyTime(-change))
        else -> stringResource(R.string.recap_same_as_before)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
             * outlined cards in this screen. */
            // Allow Talkback to be enabled for users
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) { },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.recap_total_label),
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(formatStudyTime(recap.totalSeconds), style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Serif)
            // e.g. "4 sessions · studied 3 of 7 days"
            Text(
                stringResource(
                    R.string.course_summary,
                    pluralStringResource(R.plurals.course_session_count, recap.sessionCount, recap.sessionCount),
                    stringResource(R.string.recap_days_studied, recap.daysStudied),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.recap_goal_progress, goalPercent, goalHours),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // How far along the weekly goal is, cyan to yellow (T-40)
            GradientProgressBar(
                progress = goalPercent / 100f,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            if (changeText != null) {
                Text(
                    changeText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (change < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ChartTitle(text: String) {
    Box(modifier = Modifier.semantics { heading() }) {
        SessionSectionLabel(text)
    }
}

/**
 * Hours by course: one bar per course, longest first. The longest bar fills the row and the others are
 * drawn to scale against it. Each row reads out as one sentence for TalkBack.
 */
@Composable
private fun CourseBars(byCourse: List<CourseStudyTime>, totalSeconds: Long, courses: List<Course>) {
    val longest = byCourse.maxOfOrNull { it.seconds } ?: 0L
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val otherColor = MaterialTheme.colorScheme.outline

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            byCourse.forEach { item ->
                val course = courses.firstOrNull { it.courseId == item.courseId }
                val color = course?.displayColor() ?: otherColor
                val name = courseLabel(item.courseId, courses)
                val time = formatStudyTime(item.seconds)
                val percent = percentOf(item.seconds, totalSeconds)
                val description = stringResource(R.string.recap_course_description, name, time, percent)
                val fraction = if (longest > 0) (item.seconds.toFloat() / longest).coerceIn(0.02f, 1f) else 0f

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { contentDescription = description },
                ) {
                    // Color dot, course name, and "2h 10m · 45%"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(color, CircleShape),
                        )
                        Text(
                            name,
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .weight(1f),
                        )
                        Text(
                            stringResource(R.string.recap_course_value, time, percent),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    // The bar itself
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(trackColor),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(color),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Hours by day: a column for each day of the week, stacked by course in each course's color, with hour
 * grid lines. TalkBack reads the whole chart as one list of days and times.
 */
@Composable
private fun DayChart(days: List<DayStudyTime>, courses: List<Course>, today: LocalDate) {
    val maxHours = chartMaxHours(days.maxOfOrNull { it.seconds } ?: 0L)
    val step = chartGridStepHours(maxHours)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val otherColor = MaterialTheme.colorScheme.outline
    // Course id -> bar color
    val colors = courses.associate { it.courseId to it.displayColor() }

    // One sentence for TalkBack, e.g. "Hours by day. Monday: 1h 20m. Tuesday: no study time. ..."
    val noTime = stringResource(R.string.recap_day_none)
    val dayDescriptions = days.map { day ->
        val dayName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        stringResource(R.string.recap_day_description, dayName, if (day.seconds > 0) formatStudyTime(day.seconds) else noTime)
    }
    val description = stringResource(R.string.recap_chart_description, dayDescriptions.joinToString(". "))

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = description },
        ) {
            // Hour labels, lined up with the grid lines
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(DayChartHeight),
            ) {
                for (hours in 0..maxHours step step) {
                    val fromTop = DayChartHeight * (1f - hours.toFloat() / maxHours)
                    Text(
                        stringResource(R.string.recap_hours_axis, hours),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.offset(y = fromTop - 8.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DayChartHeight),
                ) {
                    // Grid lines from 0h up to the top of the scale
                    for (hours in 0..maxHours step step) {
                        val y = size.height * (1f - hours.toFloat() / maxHours)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    // One stacked column per day, biggest course at the bottom
                    val slotWidth = size.width / days.size
                    val barWidth = slotWidth * 0.55f
                    val secondsAtTop = maxHours * 3600f
                    days.forEachIndexed { index, day ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2
                        var bottom = size.height
                        day.byCourse.forEach { part ->
                            val height = size.height * (part.seconds / secondsAtTop)
                            drawRoundRect(
                                color = colors[part.courseId] ?: otherColor,
                                topLeft = Offset(left, bottom - height),
                                size = Size(barWidth, height),
                                cornerRadius = CornerRadius(2.dp.toPx()),
                            )
                            bottom -= height
                        }
                    }
                }
                // Day names under the columns; today is bold
                Row(modifier = Modifier.fillMaxWidth()) {
                    days.forEach { day ->
                        val isToday = day.date == today
                        Text(
                            day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Best day and daily average. */
@Composable
private fun Highlights(recap: WeekRecap) {
    val best = recap.bestDay
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CourseStatTile(
            label = stringResource(R.string.recap_best_day),
            value = if (best != null) {
                stringResource(
                    R.string.recap_best_day_value,
                    best.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    formatStudyTime(best.seconds),
                )
            } else {
                "-"
            },
            modifier = Modifier.weight(1f),
        )
        CourseStatTile(
            label = stringResource(R.string.recap_daily_average),
            value = formatStudyTime(recap.dailyAverageSeconds),
            modifier = Modifier.weight(1f),
        )
    }
}
