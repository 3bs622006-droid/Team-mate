package com.example.teammate.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.teammate.state.TeamMateState
import com.example.teammate.ui.theme.*

@Composable
fun ProjectsScreen() {
    LaunchedEffect(Unit) {
        TeamMateState.startFirestoreSync()
    }

    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var projectToDelete by remember { mutableStateOf<ProjectUiItem?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddProjectDialog by remember { mutableStateOf(false) }

    var titleInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var descriptionInput by remember { mutableStateOf("") }
    var deadlineInput by remember { mutableStateOf("") }

    if (selectedProjectId != null) {
        ProjectDetailsScreen(
            projectId = selectedProjectId!!,
            onBackClick = { selectedProjectId = null }
        )
        return
    }

    val allTasks = TeamMateState.tasks
    val memberInitialsList = TeamMateState.teamMembers.map { member ->
        member.name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
    }.ifEmpty { listOf("AM", "AA", "NK") }

    val liveProjects = TeamMateState.projects.mapIndexed { index, project ->
        val progressFloat = TeamMateState.getProjectProgress(project.id).coerceIn(0f, 1f)
        val percent = (progressFloat * 100).toInt()

        val (statusText, statusTextColor, statusBgColor) = when {
            percent >= 80 -> Triple("Needs Review", StatusErrorText, StatusErrorBg)
            percent >= 50 -> Triple("In Progress", StatusWarningText, StatusWarningBg)
            else -> Triple("On Track", StatusSuccessText, StatusSuccessBg)
        }

        val projectTasks = allTasks.filter { it.projectId == project.id }
        val assignedInitials = projectTasks
            .map { task ->
                task.assigneeName.split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
            }
            .distinct()
            .ifEmpty {
                project.memberIds.mapNotNull { mId ->
                    TeamMateState.teamMembers.find { it.id == mId }?.initials
                }.ifEmpty { memberInitialsList.take(3) }
            }

        ProjectUiItem(
            id = project.id,
            title = project.title,
            code = project.code.ifBlank { "CS${300 + index}" },
            statusText = statusText,
            statusTextColor = statusTextColor,
            statusBgColor = statusBgColor,
            progress = progressFloat,
            percentage = percent,
            deadlineText = project.deadline.ifBlank { "15 May 2026" },
            memberInitials = assignedInitials
        )
    }

    val filteredProjects = liveProjects.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
                it.code.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundGray),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ProjectsHeader(onAddProjectClick = { showAddProjectDialog = true })
        }

        item {
            ProjectsSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it }
            )
        }

        items(filteredProjects, key = { it.id }) { project ->
            ProjectListCard(
                project = project,
                onClick = { selectedProjectId = project.id },
                onLongClick = { projectToDelete = project }
            )
        }
    }

    projectToDelete?.let { project ->
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = { projectToDelete = null },
            title = {
                Text(
                    text = "Delete Project",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete \"${project.title}\" and all its tasks?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        TeamMateState.deleteProject(project.id)
                        projectToDelete = null
                    }
                ) {
                    Text("Delete", color = StatusErrorText, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showAddProjectDialog) {
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = {
                showAddProjectDialog = false
                titleInput = ""
                codeInput = ""
                descriptionInput = ""
                deadlineInput = ""
            },
            title = {
                Text(
                    text = "New Project",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Project Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Course Code (e.g. CS301)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Description") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = deadlineInput,
                        onValueChange = { deadlineInput = it },
                        label = { Text("Deadline (e.g. 20 May 2026)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanTitle = titleInput.trim()
                        val cleanCode = codeInput.trim().ifEmpty { "CS301" }
                        val cleanDesc = descriptionInput.trim().ifEmpty { "Team workspace project" }
                        val cleanDeadline = deadlineInput.trim().ifEmpty { "20 May 2026" }
                        if (cleanTitle.isNotEmpty()) {
                            TeamMateState.addProject(
                                title = cleanTitle,
                                code = cleanCode,
                                description = cleanDesc,
                                deadline = cleanDeadline
                            )
                            titleInput = ""
                            codeInput = ""
                            descriptionInput = ""
                            deadlineInput = ""
                            showAddProjectDialog = false
                        }
                    }
                ) {
                    Text("Create", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddProjectDialog = false
                        titleInput = ""
                        codeInput = ""
                        descriptionInput = ""
                        deadlineInput = ""
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}