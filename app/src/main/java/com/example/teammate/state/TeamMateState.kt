package com.example.teammate.state

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.example.teammate.model.Project
import com.example.teammate.model.TaskItem
import com.example.teammate.model.TeamMember
import com.example.teammate.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

object TeamMateState {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var isListening = false
    private var projectsListener: ListenerRegistration? = null
    private var tasksListener: ListenerRegistration? = null

    val currentUser = mutableStateOf(
        UserProfile(
            id = "u1",
            name = "Abdelrahman Mohamed",
            academicId = "20230145",
            email = "abdelrahman@university.edu.eg",
            role = "Team Leader"
        )
    )

    val teamMembers = mutableStateListOf(
        TeamMember("u1", "Abdelrahman Mohamed", "Team Leader", "AM", "abdelrahman@university.edu.eg"),
        TeamMember("u2", "Asmaa Attia", "Mobile Developer", "AA", "asmaa@university.edu.eg"),
        TeamMember("u3", "Norhan Khaled", "Android Developer", "NK", "nourhan@university.edu.eg"),
        TeamMember("u4", "Ahmed Reda", "UI & UX Designer", "AR", "ahmed@university.edu.eg"),
        TeamMember("u5", "Kholoud Rashed", "UI & UX Designer", "KR", "kholoud@university.edu.eg"),
        TeamMember("u6", "Asmaa Elappasy", "Backend", "AE", "asmaaelappasy@university.edu.eg")
    )

    val projects = mutableStateListOf<Project>()
    val tasks = mutableStateListOf<TaskItem>()

    fun startFirestoreSync() {
        if (isListening) return
        isListening = true

        // 1. الاستماع اللحظي للمشاريع من Firestore بدون أي بيانات تلقائية
        projectsListener = db.collection("projects").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener

            projects.clear()
            for (doc in snapshot.documents) {
                val project = Project(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    code = doc.getString("code") ?: "",
                    description = doc.getString("description") ?: "",
                    deadline = doc.getString("deadline") ?: "",
                    memberIds = (doc.get("memberIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                )
                projects.add(project)
            }
        }

        // 2. الاستماع اللحظي للتاسكات من Firestore
        tasksListener = db.collection("tasks").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener

            tasks.clear()
            for (doc in snapshot.documents) {
                val task = TaskItem(
                    id = doc.id,
                    projectId = doc.getString("projectId") ?: "",
                    title = doc.getString("title") ?: "",
                    assigneeName = doc.getString("assigneeName") ?: "",
                    dueDate = doc.getString("dueDate") ?: "",
                    isCompleted = doc.getBoolean("isCompleted") ?: false
                )
                tasks.add(task)
            }
        }

        // 3. تحديث بيانات اليوزر الحالي لو مسجل دخول في Firebase Auth
        auth.currentUser?.let { firebaseUser ->
            db.collection("users").document(firebaseUser.uid).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        currentUser.value = UserProfile(
                            id = firebaseUser.uid,
                            name = doc.getString("name") ?: currentUser.value.name,
                            academicId = doc.getString("academicId") ?: currentUser.value.academicId,
                            email = firebaseUser.email ?: currentUser.value.email,
                            role = doc.getString("role") ?: "Member"
                        )
                    }
                }
        }
    }

    // تسجيل الخروج: نقفل الـ listeners، نمسح الداتا، ونطلّع اليوزر من Firebase
    fun logout() {
        projectsListener?.remove()
        tasksListener?.remove()
        projectsListener = null
        tasksListener = null
        isListening = false

        projects.clear()
        tasks.clear()

        auth.signOut()

        currentUser.value = UserProfile(
            id = "",
            name = "",
            academicId = "",
            email = "",
            role = ""
        )
    }

    fun updateUserProfile(newName: String, newAcademicId: String, newRole: String) {
        val current = currentUser.value
        val updated = current.copy(
            name = newName,
            academicId = newAcademicId,
            role = newRole
        )
        currentUser.value = updated

        if (current.id.isNotBlank()) {
            db.collection("users").document(current.id).update(
                mapOf(
                    "name" to newName,
                    "academicId" to newAcademicId,
                    "role" to newRole
                )
            )
        }
    }

    fun toggleTaskCompletion(taskId: String) {
        val current = tasks.find { it.id == taskId } ?: return
        db.collection("tasks").document(taskId)
            .update("isCompleted", !current.isCompleted)
    }

    fun addProject(title: String, code: String, description: String, deadline: String) {
        val data = mapOf(
            "title" to title,
            "code" to code,
            "description" to description,
            "deadline" to deadline,
            "memberIds" to listOf(currentUser.value.id)
        )
        db.collection("projects").add(data)
    }

    fun updateProject(projectId: String, title: String, code: String, deadline: String) {
        if (projectId.isBlank()) return
        db.collection("projects").document(projectId).update(
            mapOf(
                "title" to title,
                "code" to code,
                "deadline" to deadline
            )
        )
    }

    fun deleteProject(projectId: String) {
        db.collection("projects").document(projectId).delete()
        tasks.filter { it.projectId == projectId }.forEach { task ->
            db.collection("tasks").document(task.id).delete()
        }
    }

    fun addTask(projectId: String, title: String, assigneeName: String, dueDate: String) {
        val data = mapOf(
            "projectId" to projectId,
            "title" to title,
            "assigneeName" to assigneeName,
            "dueDate" to dueDate,
            "isCompleted" to false
        )
        db.collection("tasks").add(data)
    }

    fun getProjectProgress(projectId: String): Float {
        val projectTasks = tasks.filter { it.projectId == projectId }
        if (projectTasks.isEmpty()) return 0f
        val completedCount = projectTasks.count { it.isCompleted }
        return completedCount.toFloat() / projectTasks.size.toFloat()
    }
}