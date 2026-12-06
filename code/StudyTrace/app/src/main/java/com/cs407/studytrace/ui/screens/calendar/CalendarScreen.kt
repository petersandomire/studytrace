package com.cs407.studytrace.ui.screens.calendar

import com.cs407.studytrace.ui.components.AccentGradientLine
import com.cs407.studytrace.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.data.viewModel.CalendarItem
import com.cs407.studytrace.data.viewModel.CalenderViewModel
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType
import com.cs407.studytrace.ui.screens.session.formatClock

// CITE: Month grid uses the Kizitonwose Calendar library (com.kizitonwose.calendar:compose 2.10.1) by Kizito Nwose, MIT License — https://github.com/kizitonwose/Calendar

import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale


import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import java.time.format.TextStyle
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.semantics.heading
import com.cs407.studytrace.ui.components.TopBarLogo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(viewModel: CalenderViewModel= viewModel()) {

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showConnect by rememberSaveable{ mutableStateOf(false) }
    val dayItems = state.itemsByDate[state.selectedDate].orEmpty()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.calendar_title)) },
                    navigationIcon = { TopBarLogo() },
                    actions = {
                        TextButton(onClick = viewModel::goToToday) { Text(stringResource(R.string.calendar_today)) }
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                Modifier.padding(12.dp).size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            IconButton(onClick = {
                                if (state.feedConnected) viewModel.refresh() else showConnect = true
                            }) {
                                Icon(
                                    Icons.Outlined.Sync,
                                    contentDescription = stringResource(R.string.calendar_sync)
                                )
                            }
                        }

                    },
                )
                // Cyan to yellow accent under the bar (T-40)
                AccentGradientLine()
            }
        }
    ){
        innerPadding->
        LazyColumn(Modifier.fillMaxSize().padding(innerPadding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!state.feedConnected) {
                item { ConnectCanvasCard(onClick = { showConnect = true }) }
            }
            if (state.error != null) {
                item { Text(stringResource(R.string.calendar_sync_error), color = MaterialTheme.colorScheme.error) }
            }
            item {
                MonthCalendar(
                    visibleMonth = state.visibleMonth,
                    selected = state.selectedDate,
                    itemsByDate = state.itemsByDate,
                    onSelect = viewModel::selectDate,
                    onMonthChange = viewModel::showMonth,
                )
            }
            item {
                Text(
                    state.selectedDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                    style = MaterialTheme.typography.titleMedium,
                    /* CITE: For the text composables in this screen, Gemini suggested adding
                    * modifier headings to meet accessibility requirements. */
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (dayItems.isEmpty()) {
                item { Text(stringResource(R.string.calendar_nothing_scheduled), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(dayItems, key = { it.id }) { DayItemRow(it) }
            }
        }
    }

    if (showConnect) {
        ConnectCanvasDialog(
            onConnect = { link -> viewModel.connectCanvas(link); showConnect = false },
            onDismiss = { showConnect = false },
        )
    }
}
private const val MONTHS_EACH_WAY = 12L

// CITE: HorizontalCalendar, rememberCalendarState, DayPosition, daysOfWeek and firstDayOfWeekFromLocale come from
// Kizitonwose Calendar (https://github.com/kizitonwose/Calendar/blob/main/docs/Compose.md). Our code supplies the day cells, dots, //
// header and month syncing with the ViewModel.
//
// Swipeable month grid (Kizitonwose) kept in sync with the ViewModel's visible month, ±12 months.
@Composable
private fun MonthCalendar(
    visibleMonth: YearMonth,
    selected: LocalDate,
    itemsByDate: Map<LocalDate, List<CalendarItem>>,
    onSelect: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
){
    val thisMonth  = remember{ YearMonth.now() }
    val startMonth = remember {thisMonth.minusMonths(MONTHS_EACH_WAY)}
    val endMonth = remember { thisMonth.plusMonths(MONTHS_EACH_WAY) }
    val daysOfWeek = remember { daysOfWeek(firstDayOfWeekFromLocale()) }
    val calendarState = rememberCalendarState(
        startMonth = startMonth,
        endMonth = endMonth,
        firstVisibleMonth = visibleMonth,
        firstDayOfWeek = daysOfWeek.first(),
    )
    val today = LocalDate.now()

    LaunchedEffect(calendarState) {
        snapshotFlow { calendarState.firstVisibleMonth.yearMonth }.collect { onMonthChange(it) }
    }
    LaunchedEffect(visibleMonth) {
        val inRange = visibleMonth in startMonth..endMonth
        if(inRange && calendarState.firstVisibleMonth.yearMonth!=visibleMonth){
            calendarState.animateScrollToMonth(visibleMonth)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)){
        MonthHeader(
            month = visibleMonth,
            canGoBack = visibleMonth>startMonth,
            canGoForward = visibleMonth<endMonth,
            onPrevious = {onMonthChange(visibleMonth.minusMonths(1))},
            onNext = {onMonthChange(visibleMonth.plusMonths(1))}
        )
        Row(Modifier.fillMaxWidth()){
            daysOfWeek.forEach { day->
                Text(
                    day.getDisplayName(TextStyle.NARROW, LocalConfiguration.current.locales[0]),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalCalendar(
            state = calendarState,
            dayContent = {day->
                if(day.position == DayPosition.MonthDate){
                    DayCell(
                        date = day.date,
                        isSelected = day.date == selected,
                        isToday = day.date == today,
                        items = itemsByDate[day.date].orEmpty(),
                        onClick = { onSelect(day.date) }
                    )
                }
                else{
                    Spacer(Modifier.aspectRatio(1f))
                }
            }
        )
    }
}


// A round day cell; highlights selected/today and shows up to 3 coloured dots for item types.
@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    items: List<CalendarItem>,
    onClick:()-> Unit,
    modifier: Modifier = Modifier
){
    val scheme = MaterialTheme.colorScheme
    val container = when {
        isSelected->scheme.primary
        isToday->scheme.secondaryContainer
        else->Color.Transparent
    }
    val content = when{
        isSelected->scheme.onPrimary
        isToday->scheme.onSecondaryContainer
        else->scheme.onSurface
    }
    /* CITE: In order to meet Accessibility requirements, use Talkback feature to read specific
       deadlines. Gemini provided the following formatted implementation. */
    // Format the date, then if there are any deadlines, post to the user
    val formattedDate = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
    val typesSummary = items.map { it.type.name.lowercase() }.distinct().joinToString(", ")
    val label = if (items.isEmpty()) {
        formattedDate
    } else {
        "$formattedDate, ${items.size} items: $typesSummary"
    }
    Column(
        modifier=modifier.aspectRatio(1f)
            .clip(CircleShape).background(container)
            .selectable(selected = isSelected,onClick = onClick)
            .semantics{contentDescription = label},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = content,
            style = MaterialTheme.typography.bodyMedium
        )
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            items.map { it.type }.distinct().sorted().take(3).forEach { type ->
                Box(
                    Modifier.size(5.dp)
                        .background(if (isSelected) content else type.color(), CircleShape)
                )
            }
        }
    }
}

//Cite:Claude used in order to implement this function, helped in debug
@Composable
fun MonthHeader(
    month:YearMonth,
    canGoBack:Boolean,
    canGoForward: Boolean,
    onPrevious:()->Unit,
    onNext:()->Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = canGoBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(com.cs407.studytrace.R.string.calendar_prev_month))
        }
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            /* CITE: For the text composables in this screen, Gemini suggested adding
             * modifier headings to meet accessibility requirements. */
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        IconButton(onClick = onNext, enabled = canGoForward) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(com.cs407.studytrace.R.string.calendar_next_month))
        }
    }
}



//CITE: Claude used to  find out  the icons and colors used
@Composable
private fun CalendarItemType.color(): Color = when (this) {
    CalendarItemType.ASSIGNMENT -> MaterialTheme.colorScheme.primary
    CalendarItemType.EXAM -> MaterialTheme.colorScheme.error
    CalendarItemType.EVENT -> MaterialTheme.colorScheme.tertiary
    CalendarItemType.SESSION -> MaterialTheme.colorScheme.secondary
}

private fun CalendarItemType.icon(): ImageVector = when (this) {
    CalendarItemType.ASSIGNMENT -> Icons.AutoMirrored.Outlined.Assignment
    CalendarItemType.EXAM -> Icons.Outlined.School
    CalendarItemType.EVENT -> Icons.Outlined.Event
    CalendarItemType.SESSION -> Icons.Outlined.Timer
}

// A card for one calendar item: title, plus due time or session length, and the course.
@Composable
private fun DayItemRow(item: CalendarItem){
    val time = item.timeMillis?.let{
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(
            Instant.ofEpochMilli(it))
    }
    val detail = when(item.type){
        CalendarItemType.SESSION-> stringResource(R.string.session_row_summary_no_date,
            formatClock(item.durationSeconds.toInt()))

        CalendarItemType.EVENT->time.orEmpty()
        else -> if (time != null) stringResource(R.string.calendar_due_at, time)
        else stringResource(R.string.calendar_due_all_day)
    }
    val defaultTitle = stringResource(R.string.session_default_title)

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
             * outlined cards in this screen. */
            // Allow Talkback to be enabled for users
            .semantics(mergeDescendants = true) { }
    ){
        ListItem(
            headlineContent = {Text(item.title.ifBlank{defaultTitle})},
            supportingContent = {
                Text(listOf(detail, item.courseLabel).filter { it.isNotBlank() }.joinToString(" · "))
            },
            leadingContent = { Icon(item.type.icon(), contentDescription = null, tint = item.type.color()) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

//// Prompt card shown until a Canvas feed is connected.
@Composable
private fun ConnectCanvasCard(onClick: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.calendar_connect_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.calendar_connect_body), style = MaterialTheme.typography.bodySmall)
            Button(onClick = onClick) { Text(stringResource(R.string.calendar_connect_action)) }
        }
    }
}


// Dialog for pasting the Canvas feed link; Connect is disabled until something is typed.
@Composable
private fun ConnectCanvasDialog(onConnect: (String) -> Unit, onDismiss: () -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.calendar_connect_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.calendar_connect_body))
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text(stringResource(R.string.calendar_connect_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConnect(link) }, enabled = link.isNotBlank()) {
                Text(stringResource(R.string.calendar_connect_action))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}
