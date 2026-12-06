package com.example.teammate.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.teammate.state.TeamMateState
import com.example.teammate.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    onSeeAllDeadlinesClick: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        TeamMateState.startFirestoreSync()
    }

    val currentUser = TeamMateState.currentUser.value
    val firstName = currentUser.name.substringBefore(" ").ifBlank { "there" }

    val projects = TeamMateState.projects
    val projectIds = projects.map { it.id }.toSet()

    // عرض التاسكات المرتبطة ببروجيكت موجود فقط حتى لا تظهر بيانات قديمة بعد حذف البروجيكتس
    val visibleTasks = TeamMateState.tasks.filter { task ->
        task.projectId in projectIds
    }

    val completedTasksCount = visibleTasks.count { it.isCompleted }
    val totalTasksCount = visibleTasks.size
    val completionProgress = if (totalTasksCount > 0) {
        completedTasksCount.toFloat() / totalTasksCount.toFloat()
    } else {
        0f
    }
    val completionPercentage = (completionProgress * 100).toInt()

    val pendingTasks = visibleTasks.filter { !it.isCompleted }

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var hasUnreadNotifications by remember { mutableStateOf(true) }

    val dynamicDeadlines = pendingTasks.mapIndexed { index, task ->
        val project = projects.find { it.id == task.projectId }
        val subtitle = if (project != null) {
            "${project.title} ${project.code}"
        } else {
            "Team Task • ${task.assigneeName}"
        }

        val (indicatorColor, badgeTextColor, badgeBgColor) = when (index % 3) {
            0 -> Triple(StatusWarningText, StatusWarningText, StatusWarningBg)
            1 -> Triple(PrimaryGreen, StatusSuccessText, StatusSuccessBg)
            else -> Triple(StatusInfoText, StatusInfoText, StatusInfoBg)
        }

        DeadlineUiItem(
            title = task.title,
            subtitle = subtitle,
            badgeText = task.dueDate,
            indicatorColor = indicatorColor,
            badgeTextColor = badgeTextColor,
            badgeBgColor = badgeBgColor
        )
    }

    val todayText = SimpleDateFormat("EEEE, dd MMM", Locale.ENGLISH).format(Date())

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
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            DashboardHeader(
                dateText = todayText,
                userName = firstName,
                hasUnreadNotifications = hasUnreadNotifications,
                onNotificationClick = {
                    hasUnreadNotifications = false
                    showNotificationsDialog = true
                }
            )
        }

        item {
            OverallCompletionCard(
                percentage = completionPercentage,
                progress = completionProgress,
                summaryText = "$completedTasksCount of $totalTasksCount tasks completed across all projects"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DashboardStatCard(
                    icon = Icons.Rounded.Folder,
                    iconTint = PrimaryGreen,
                    iconBgColor = LightGreenBg,
                    count = projects.size.toString(),
                    label = "Active projects",
                    modifier = Modifier.weight(1f)
                )
                DashboardStatCard(
                    icon = Icons.Rounded.AccessTime,
                    iconTint = StatusWarningText,
                    iconBgColor = StatusWarningBg,
                    count = pendingTasks.size.toString(),
                    label = "Pending tasks",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming deadlines",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = PrimaryGreen,
                    modifier = Modifier.clickable { onSeeAllDeadlinesClick() }
                )
            }
        }

        items(dynamicDeadlines) { item ->
            DeadlineItemCard(item = item)
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            containerColor = CardWhite,
            onDismissRequest = { showNotificationsDialog = false },
            title = {
                Text(
                    text = "Notifications",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pendingTasks.isEmpty()) {
                        Text(
                            text = "You have no pending task reminders right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        pendingTasks.take(4).forEach { task ->
                            Text(
                                text = "• ${task.title} (${task.dueDate})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Done", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}