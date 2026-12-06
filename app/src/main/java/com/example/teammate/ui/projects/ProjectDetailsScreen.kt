package com.example.teammate.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.teammate.state.TeamMateState
import com.example.teammate.ui.theme.*

@Composable
fun ProjectDetailsScreen(
    projectId: String = "p1",
    onBackClick: () -> Unit = {},
    onEditClick: () -> Unit = {}
) {
    val project = TeamMateState.projects.find { it.id == projectId }
    val projectTasks = TeamMateState.tasks.filter { it.projectId == projectId }
    val teamNames = TeamMateState.teamMembers.map { it.name }.filter { it.isNotBlank() }

    var showEditProjectDialog by remember { mutableStateOf(false) }
    var editTitleInput by remember(project) { mutableStateOf(project?.title ?: "Project") }
    var editCodeInput by remember(project) { mutableStateOf(project?.code ?: "CS301") }
    var editDeadlineInput by remember(project) { mutableStateOf(project?.deadline ?: "25 April 2026") }
    var editErrorText by remember { mutableStateOf<String?>(null) }

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskTitleInput by remember { mutableStateOf("") }
    var selectedAssignee by remember { mutableStateOf(teamNames.firstOrNull() ?: "") }
    var taskDueDateInput by remember(project, editDeadlineInput) {
        mutableStateOf(editDeadlineInput)
    }

    LaunchedEffect(teamNames) {
        if (selectedAssignee !in teamNames) {
            selectedAssignee = teamNames.firstOrNull() ?: ""
        }
    }

    var showAddResourceDialog by remember { mutableStateOf(false) }
    var resourceTitleInput by remember { mutableStateOf("") }
    var resourceTypeInput by remember { mutableStateOf("Google Slides") }
    val resources = remember {
        mutableStateListOf(
            ProjectResourceUiItem(
                title = "Course Brief & Guidelines",
                typeLabel = "PDF"
            ),
            ProjectResourceUiItem(
                title = "Shared Presentation Slides",
                typeLabel = "Google Slides"
            )
        )
    }

    val avatarColors = listOf(DarkGreen, PrimaryGreen, StatusWarningText, StatusInfoText)
    val taskUiItems = projectTasks.mapIndexed { index, task ->
        val initials = task.assigneeName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "TM" }

        ProjectTaskUiItem(
            id = task.id,
            title = task.title,
            subtitle = if (task.isCompleted) "Done" else "In progress • ${task.dueDate}",
            isCompleted = task.isCompleted,
            showStatusBadge = task.isCompleted,
            assigneeInitials = initials,
            assigneeBgColor = avatarColors[index % avatarColors.size]
        )
    }

    val completedCount = projectTasks.count { it.isCompleted }
    val totalCount = projectTasks.size
    val progressFloat = TeamMateState.getProjectProgress(projectId).coerceIn(0f, 1f)
    val percentage = (progressFloat * 100).toInt()
    val statusText = when {
        percentage >= 80 -> "Needs Review"
        percentage >= 50 -> "In Progress"
        else -> "On Track"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundGray),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ProjectDetailsTopBar(
                onBackClick = onBackClick,
                onEditClick = {
                    editTitleInput = editTitleInput.ifBlank { project?.title ?: "Project" }
                    editCodeInput = editCodeInput.ifBlank { project?.code ?: "CS301" }
                    editDeadlineInput = editDeadlineInput.ifBlank { project?.deadline ?: "25 April 2026" }
                    editErrorText = null
                    showEditProjectDialog = true
                    onEditClick()
                }
            )
        }

        item {
            ProjectHeaderBanner(
                title = editTitleInput,
                code = editCodeInput,
                statusText = statusText,
                deadlineDate = editDeadlineInput,
                remainingText = "$totalCount tasks"
            )
        }

        item {
            ProjectProgressCard(
                percentage = percentage,
                progress = progressFloat,
                summaryText = "$completedCount of $totalCount tasks completed • updates automatically"
            )
        }

        item {
            ProjectTasksCard(
                tasks = taskUiItems,
                onTaskClick = { clickedTask ->
                    TeamMateState.toggleTaskCompletion(clickedTask.id)
                },
                onAddTaskClick = {
                    if (selectedAssignee !in teamNames) {
                        selectedAssignee = teamNames.firstOrNull() ?: ""
                    }
                    taskDueDateInput = editDeadlineInput
                    showAddTaskDialog = true
                }
            )
        }

        item {
            ProjectResourcesCard(
                resources = resources,
                onAddResourceClick = { showAddResourceDialog = true }
            )
        }
    }

    if (showEditProjectDialog) {
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = {
                editErrorText = null
                showEditProjectDialog = false
            },
            title = {
                Text(
                    text = "Edit Project",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitleInput,
                        onValueChange = {
                            editTitleInput = it
                            editErrorText = null
                        },
                        label = { Text("Project Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editCodeInput,
                        onValueChange = { editCodeInput = it },
                        label = { Text("Course / Project Code") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editDeadlineInput,
                        onValueChange = { editDeadlineInput = it },
                        label = { Text("Deadline") },
                        singleLine = true
                    )
                    if (editErrorText != null) {
                        Text(
                            text = editErrorText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanTitle = editTitleInput.trim()
                        if (cleanTitle.isEmpty()) {
                            editErrorText = "Project title cannot be empty"
                            return@TextButton
                        }
                        val cleanCode = editCodeInput.trim().ifEmpty { "CS301" }
                        val cleanDeadline = editDeadlineInput.trim().ifEmpty { "25 April 2026" }
                        editTitleInput = cleanTitle
                        editCodeInput = cleanCode
                        editDeadlineInput = cleanDeadline
                        TeamMateState.updateProject(
                            projectId = projectId,
                            title = cleanTitle,
                            code = cleanCode,
                            deadline = cleanDeadline
                        )
                        editErrorText = null
                        showEditProjectDialog = false
                    }
                ) {
                    Text("Save", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editErrorText = null
                        showEditProjectDialog = false
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showAddTaskDialog) {
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = {
                showAddTaskDialog = false
                taskTitleInput = ""
            },
            title = {
                Text(
                    text = "Add Task",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskTitleInput,
                        onValueChange = { taskTitleInput = it },
                        label = { Text("Task Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = taskDueDateInput,
                        onValueChange = { taskDueDateInput = it },
                        label = { Text("Due Date") },
                        singleLine = true
                    )
                    Text(
                        text = "Assign to:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    if (teamNames.isEmpty()) {
                        Text(
                            text = "No team members added yet. Add members from the Team screen first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        teamNames.forEach { memberName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAssignee = memberName }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedAssignee == memberName,
                                    onClick = { selectedAssignee = memberName },
                                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryGreen)
                                )
                                Text(
                                    text = memberName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = teamNames.isNotEmpty(),
                    onClick = {
                        val cleanTitle = taskTitleInput.trim()
                        val assigneeToSave = selectedAssignee.ifBlank { teamNames.firstOrNull().orEmpty() }
                        if (cleanTitle.isNotEmpty() && assigneeToSave.isNotEmpty()) {
                            TeamMateState.addTask(
                                projectId = projectId,
                                title = cleanTitle,
                                assigneeName = assigneeToSave,
                                dueDate = taskDueDateInput.trim().ifEmpty { editDeadlineInput }
                            )
                            taskTitleInput = ""
                            showAddTaskDialog = false
                        }
                    }
                ) {
                    Text("Add", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddTaskDialog = false
                        taskTitleInput = ""
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showAddResourceDialog) {
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = {
                showAddResourceDialog = false
                resourceTitleInput = ""
            },
            title = {
                Text(
                    text = "Add Link or Resource",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = resourceTitleInput,
                        onValueChange = { resourceTitleInput = it },
                        label = { Text("Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = resourceTypeInput,
                        onValueChange = { resourceTypeInput = it },
                        label = { Text("Type (PDF, Link, Slides...)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanTitle = resourceTitleInput.trim()
                        if (cleanTitle.isNotEmpty()) {
                            resources.add(
                                ProjectResourceUiItem(
                                    title = cleanTitle,
                                    typeLabel = resourceTypeInput.trim().ifEmpty { "Link" }
                                )
                            )
                            resourceTitleInput = ""
                            showAddResourceDialog = false
                        }
                    }
                ) {
                    Text("Add", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddResourceDialog = false
                        resourceTitleInput = ""
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}