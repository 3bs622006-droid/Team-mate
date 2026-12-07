package com.example.teammate.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.teammate.state.TeamMateState
import com.example.teammate.ui.theme.BorderLight
import com.example.teammate.ui.theme.CardWhite
import com.example.teammate.ui.theme.DarkGreen
import com.example.teammate.ui.theme.LightGreenBg
import com.example.teammate.ui.theme.PrimaryGreen
import com.example.teammate.ui.theme.SoftGreenAccent
import com.example.teammate.ui.theme.StatusErrorBg
import com.example.teammate.ui.theme.StatusErrorText
import com.example.teammate.ui.theme.StatusInfoBg
import com.example.teammate.ui.theme.StatusInfoText
import com.example.teammate.ui.theme.StatusWarningBg
import com.example.teammate.ui.theme.StatusWarningText
import com.example.teammate.ui.theme.SurfaceVariantLight
import com.example.teammate.ui.theme.TextPrimary
import com.example.teammate.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.TextStyle
import java.util.Locale

enum class CalendarEventType(
    val label: String,
    val dotColor: Color,
    val chipBg: Color,
    val chipText: Color
) {
    TASK_DEADLINE(
        label = "Task deadlines",
        dotColor = SoftGreenAccent,
        chipBg = LightGreenBg,
        chipText = DarkGreen
    ),
    MILESTONE(
        label = "Milestones",
        dotColor = StatusWarningText,
        chipBg = StatusWarningBg,
        chipText = StatusWarningText
    ),
    MEETING(
        label = "Meetings",
        dotColor = StatusInfoText,
        chipBg = StatusInfoBg,
        chipText = StatusInfoText
    ),
    REMINDER(
        label = "Reminders",
        dotColor = StatusErrorText,
        chipBg = StatusErrorBg,
        chipText = StatusErrorText
    )
}

data class CalendarAgendaItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val date: LocalDate,
    val type: CalendarEventType,
    val taskId: String? = null,
    val isCompleted: Boolean = false
)

data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val activeFilter: CalendarEventType? = null,
    val events: List<CalendarAgendaItem> = emptyList()
)

class CalendarViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    fun previousMonth() {
        _uiState.update { state ->
            val nextMonth = state.visibleMonth.minusMonths(1)
            val clampedDay = state.selectedDate.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth())
            state.copy(
                visibleMonth = nextMonth,
                selectedDate = nextMonth.atDay(clampedDay)
            )
        }
    }

    fun nextMonth() {
        _uiState.update { state ->
            val nextMonth = state.visibleMonth.plusMonths(1)
            val clampedDay = state.selectedDate.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth())
            state.copy(
                visibleMonth = nextMonth,
                selectedDate = nextMonth.atDay(clampedDay)
            )
        }
    }

    fun selectDate(date: LocalDate) {
        _uiState.update { state ->
            state.copy(
                selectedDate = date,
                visibleMonth = YearMonth.from(date)
            )
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        _uiState.update { state ->
            state.copy(
                selectedDate = today,
                visibleMonth = YearMonth.from(today)
            )
        }
    }

    fun toggleFilter(type: CalendarEventType) {
        _uiState.update { state ->
            state.copy(activeFilter = if (state.activeFilter == type) null else type)
        }
    }

    fun addEvent(item: CalendarAgendaItem) {
        _uiState.update { state ->
            state.copy(events = state.events + item)
        }
    }
}

private fun parseFlexibleDate(rawDate: String): LocalDate {
    val clean = rawDate.trim()
    val patterns = listOf(
        "d MMMM yyyy",
        "dd MMMM yyyy",
        "d MMM yyyy",
        "dd MMM yyyy",
        "yyyy-MM-dd",
        "d/M/yyyy",
        "dd/MM/yyyy"
    )
    for (pattern in patterns) {
        try {
            val formatter = DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(pattern)
                .toFormatter(Locale.ENGLISH)
            return LocalDate.parse(clean, formatter)
        } catch (_: Exception) {
        }
    }
    return LocalDate.now()
}

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = viewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        TeamMateState.startFirestoreSync(context)
    }

    val state by viewModel.uiState.collectAsState()
    val projects = TeamMateState.projects
    val tasks = TeamMateState.tasks

    var showAddEventDialog by remember { mutableStateOf(false) }
    var eventTitleInput by remember { mutableStateOf("") }
    var eventNoteInput by remember { mutableStateOf("") }
    var selectedEventType by remember { mutableStateOf(CalendarEventType.MEETING) }

    val syncedEvents = remember(projects.toList(), tasks.toList()) {
        val activeProjectIds = projects.map { it.id }.toSet()

        val taskEvents = tasks
            .filter { it.projectId in activeProjectIds }
            .map { task ->
                val project = projects.find { it.id == task.projectId }
                val projectLabel = project?.title ?: "Team Project"
                CalendarAgendaItem(
                    id = "task_${task.id}",
                    title = task.title,
                    subtitle = "$projectLabel · ${task.assigneeName}",
                    date = parseFlexibleDate(task.dueDate),
                    type = CalendarEventType.TASK_DEADLINE,
                    taskId = task.id,
                    isCompleted = task.isCompleted
                )
            }

        val milestoneEvents = projects.map { project ->
            CalendarAgendaItem(
                id = "project_${project.id}",
                title = "${project.title} (${project.code}) Deadline",
                subtitle = "Project Milestone · ${project.memberIds.size} members",
                date = parseFlexibleDate(project.deadline),
                type = CalendarEventType.MILESTONE
            )
        }

        taskEvents + milestoneEvents
    }

    val mergedState = state.copy(events = syncedEvents + state.events)

    CalendarScreenContent(
        state = mergedState,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onJumpToToday = viewModel::jumpToToday,
        onAddEventClick = { showAddEventDialog = true },
        onSelectDate = viewModel::selectDate,
        onToggleFilter = viewModel::toggleFilter,
        onToggleTask = { taskId -> TeamMateState.toggleTaskCompletion(taskId) },
        modifier = modifier
    )

    if (showAddEventDialog) {
        val formattedDate = state.selectedDate.format(
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
        )
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = {
                showAddEventDialog = false
                eventTitleInput = ""
                eventNoteInput = ""
            },
            title = {
                Text(
                    text = "Add Event ($formattedDate)",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = eventTitleInput,
                        onValueChange = { eventTitleInput = it },
                        label = { Text("Event Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = eventNoteInput,
                        onValueChange = { eventNoteInput = it },
                        label = { Text("Details (optional)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(CalendarEventType.MEETING, CalendarEventType.REMINDER).forEach { type ->
                            val selected = selectedEventType == type
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) type.chipText else type.chipBg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedEventType = type }
                            ) {
                                Text(
                                    text = type.label.removeSuffix("s"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) CardWhite else type.chipText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanTitle = eventTitleInput.trim()
                        if (cleanTitle.isNotEmpty()) {
                            viewModel.addEvent(
                                CalendarAgendaItem(
                                    id = "custom_${System.currentTimeMillis()}",
                                    title = cleanTitle,
                                    subtitle = eventNoteInput.trim().ifEmpty { selectedEventType.label.removeSuffix("s") },
                                    date = state.selectedDate,
                                    type = selectedEventType
                                )
                            )
                            eventTitleInput = ""
                            eventNoteInput = ""
                            showAddEventDialog = false
                        }
                    }
                ) {
                    Text("Add", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddEventDialog = false
                        eventTitleInput = ""
                        eventNoteInput = ""
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun CalendarScreenContent(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit = {},
    onAddEventClick: () -> Unit = {},
    onSelectDate: (LocalDate) -> Unit,
    onToggleFilter: (CalendarEventType) -> Unit,
    onToggleTask: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filteredEvents by remember(state.events, state.activeFilter) {
        derivedStateOf {
            state.activeFilter?.let { filter ->
                state.events.filter { it.type == filter }
            } ?: state.events
        }
    }

    val eventsByDate by remember(filteredEvents) {
        derivedStateOf {
            filteredEvents.groupBy { it.date }
        }
    }

    val selectedDayEvents = eventsByDate[state.selectedDate].orEmpty()

    val monthTitle = remember(state.visibleMonth) {
        val monthName = state.visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        "$monthName ${state.visibleMonth.year}"
    }

    val selectedDateTitle = remember(state.selectedDate) {
        val formatter = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
        state.selectedDate.format(formatter)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceVariantLight),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = monthTitle,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = TextPrimary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.selectedDate != LocalDate.now()) {
                        TextButton(onClick = onJumpToToday) {
                            Text(
                                text = "Today",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryGreen
                            )
                        }
                    }
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = TextPrimary
                        )
                    }
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = TextPrimary
                        )
                    }
                    IconButton(onClick = onAddEventClick) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add event",
                            tint = PrimaryGreen
                        )
                    }
                }
            }
        }

        item {
            CalendarMonthCard(
                visibleMonth = state.visibleMonth,
                selectedDate = state.selectedDate,
                eventsByDate = eventsByDate,
                onSelectDate = onSelectDate
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(CalendarEventType.entries, key = { it.name }) { type ->
                    val isSelected = state.activeFilter == type
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) type.chipText else type.chipBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) type.chipText else Color.Transparent
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onToggleFilter(type) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) CardWhite else type.dotColor)
                            )
                            Text(
                                text = type.label,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (isSelected) CardWhite else type.chipText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDateTitle,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
                Text(
                    text = "${selectedDayEvents.size} ${if (selectedDayEvents.size == 1) "item" else "items"}",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        if (selectedDayEvents.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No scheduled items for $selectedDateTitle.",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 14.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(selectedDayEvents, key = { it.id }) { event ->
                AgendaEventCard(
                    event = event,
                    onClick = {
                        event.taskId?.let { onToggleTask(it) }
                    }
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthCard(
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarAgendaItem>>,
    onSelectDate: (LocalDate) -> Unit
) {
    val weekHeaders = listOf(
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY
    )

    val daysInMonth = visibleMonth.lengthOfMonth()
    val firstDayOfWeek = visibleMonth.atDay(1).dayOfWeek
    val leadingBlanks = firstDayOfWeek.value % 7
    val totalCells = leadingBlanks + daysInMonth
    val rowCount = (totalCells + 6) / 7

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEach { dow ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dow.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            for (rowIndex in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (colIndex in 0 until 7) {
                        val cellIndex = rowIndex * 7 + colIndex
                        val dayNumber = cellIndex - leadingBlanks + 1

                        if (dayNumber !in 1..daysInMonth) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            )
                        } else {
                            val date = visibleMonth.atDay(dayNumber)
                            val isSelected = date == selectedDate
                            val dayEvents = eventsByDate[date].orEmpty()
                            val primaryDotColor = dayEvents.firstOrNull()?.type?.dotColor

                            DayCell(
                                dayNumber = dayNumber,
                                isSelected = isSelected,
                                dotColor = primaryDotColor,
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    dayNumber: Int,
    isSelected: Boolean,
    dotColor: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isSelected) SoftGreenAccent else Color.Transparent)
                .then(
                    if (!isSelected && dotColor != null) {
                        Modifier.border(1.dp, dotColor.copy(alpha = 0.25f), CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = dayNumber.toString(),
                fontFamily = FontFamily.SansSerif,
                fontWeight = if (isSelected || dotColor != null) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 14.sp,
                color = when {
                    isSelected -> CardWhite
                    dotColor != null -> dotColor
                    else -> TextPrimary
                }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> DarkGreen
                        dotColor != null -> dotColor
                        else -> Color.Transparent
                    }
                )
        )
    }
}

@Composable
private fun AgendaEventCard(
    event: CalendarAgendaItem,
    onClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = event.taskId != null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(event.type.dotColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = event.title,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (event.isCompleted) TextSecondary else TextPrimary,
                    textDecoration = if (event.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.subtitle,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (event.taskId != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (event.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Toggle task",
                    tint = if (event.isCompleted) PrimaryGreen else TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

fun sampleTeamEvents(): List<CalendarAgendaItem> = listOf(
    CalendarAgendaItem(
        id = "1",
        title = "Work on slides",
        subtitle = "Task · TeamMate deck",
        date = LocalDate.of(2026, Month.OCTOBER, 25),
        type = CalendarEventType.TASK_DEADLINE
    )
)

@Preview(showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun CalendarScreenPreview() {
    var previewState by remember { mutableStateOf(CalendarUiState(events = sampleTeamEvents())) }

    CalendarScreenContent(
        state = previewState,
        onPreviousMonth = {
            val next = previewState.visibleMonth.minusMonths(1)
            previewState = previewState.copy(
                visibleMonth = next,
                selectedDate = next.atDay(previewState.selectedDate.dayOfMonth.coerceAtMost(next.lengthOfMonth()))
            )
        },
        onNextMonth = {
            val next = previewState.visibleMonth.plusMonths(1)
            previewState = previewState.copy(
                visibleMonth = next,
                selectedDate = next.atDay(previewState.selectedDate.dayOfMonth.coerceAtMost(next.lengthOfMonth()))
            )
        },
        onSelectDate = { date ->
            previewState = previewState.copy(selectedDate = date, visibleMonth = YearMonth.from(date))
        },
        onToggleFilter = { type ->
            previewState = previewState.copy(
                activeFilter = if (previewState.activeFilter == type) null else type
            )
        }
    )
}