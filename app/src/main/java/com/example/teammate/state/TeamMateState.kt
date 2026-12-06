package com.example.teammate.state

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.example.teammate.model.Project
import com.example.teammate.model.TaskItem
import com.example.teammate.model.TeamMember
import com.example.teammate.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import org.json.JSONArray
import org.json.JSONObject

object TeamMateState {

    private const val PREFS_NAME = "teammate_user_cache"
    private const val KEY_UID = "uid"
    private const val KEY_NAME = "name"
    private const val KEY_ACADEMIC_ID = "academic_id"
    private const val KEY_EMAIL = "email"
    private const val KEY_ROLE = "role"
    private const val KEY_TEAM_MEMBERS = "persistent_team_members"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var appContext: Context? = null
    private var isListening = false
    private var projectsListener: ListenerRegistration? = null
    private var tasksListener: ListenerRegistration? = null
    private var teamMembersListener: ListenerRegistration? = null
    private var userListener: ListenerRegistration? = null

    val isProfileLoaded = mutableStateOf(false)

    val currentUser = mutableStateOf(
        UserProfile(
            id = "",
            name = "",
            academicId = "",
            email = "",
            role = ""
        )
    )

    val teamMembers = mutableStateListOf<TeamMember>()
    val projects = mutableStateListOf<Project>()
    val tasks = mutableStateListOf<TaskItem>()

    fun initCache(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return

        if (teamMembers.isEmpty()) {
            val savedMembers = loadTeamMembersCache(prefs)
            if (savedMembers.isNotEmpty()) {
                teamMembers.addAll(savedMembers)
            }
        }

        val activeUid = auth.currentUser?.uid ?: return
        if (prefs.getString(KEY_UID, "") != activeUid) return

        val cachedName = prefs.getString(KEY_NAME, "").orEmpty()
        if (cachedName.isNotBlank()) {
            currentUser.value = UserProfile(
                id = activeUid,
                name = cachedName,
                academicId = prefs.getString(KEY_ACADEMIC_ID, "").orEmpty(),
                email = prefs.getString(KEY_EMAIL, auth.currentUser?.email.orEmpty()).orEmpty(),
                role = prefs.getString(KEY_ROLE, "Member").orEmpty()
            )
            isProfileLoaded.value = true
        }
    }

    private fun saveUserCache(profile: UserProfile) {
        if (profile.id.isBlank()) return
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_UID, profile.id)
            ?.putString(KEY_NAME, profile.name)
            ?.putString(KEY_ACADEMIC_ID, profile.academicId)
            ?.putString(KEY_EMAIL, profile.email)
            ?.putString(KEY_ROLE, profile.role)
            ?.apply()
    }

    private fun clearUserCache() {
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.remove(KEY_UID)
            ?.remove(KEY_NAME)
            ?.remove(KEY_ACADEMIC_ID)
            ?.remove(KEY_EMAIL)
            ?.remove(KEY_ROLE)
            ?.apply()
    }

    @Suppress("ApplySharedPref")
    private fun saveTeamMembersCache(members: List<TeamMember>) {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val array = JSONArray()
        members.forEach { member ->
            val obj = JSONObject().apply {
                put("id", member.id)
                put("name", member.name)
                put("role", member.role)
                put("initials", member.initials)
                put("email", member.email)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_TEAM_MEMBERS, array.toString()).commit()
    }

    private fun loadTeamMembersCache(prefs: SharedPreferences): List<TeamMember> {
        val raw = prefs.getString(KEY_TEAM_MEMBERS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isNotEmpty()) {
                        add(
                            TeamMember(
                                id = obj.optString("id", "u_$i"),
                                name = name,
                                role = obj.optString("role", ""),
                                initials = obj.optString("initials", ""),
                                email = obj.optString("email", "")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun startFirestoreSync(context: Context? = null) {
        if (context != null) {
            initCache(context)
        }
        if (isListening) return
        isListening = true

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

        teamMembersListener = db.collection("teamMembers").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener

            val remoteMembers = snapshot.documents.mapNotNull { doc ->
                val name = doc.getString("name")?.trim().orEmpty()
                if (name.isEmpty()) null else {
                    TeamMember(
                        id = doc.id,
                        name = name,
                        role = doc.getString("role") ?: "",
                        initials = doc.getString("initials") ?: "",
                        email = doc.getString("email") ?: ""
                    )
                }
            }

            if (remoteMembers.isNotEmpty()) {
                val mergedById = linkedMapOf<String, TeamMember>()
                teamMembers.forEach { mergedById[it.id] = it }
                remoteMembers.forEach { mergedById[it.id] = it }

                teamMembers.clear()
                teamMembers.addAll(mergedById.values)
                saveTeamMembersCache(teamMembers)
            } else if (teamMembers.isNotEmpty()) {
                teamMembers.forEach { member ->
                    db.collection("teamMembers").document(member.id).set(
                        mapOf(
                            "name" to member.name,
                            "role" to member.role,
                            "initials" to member.initials,
                            "email" to member.email
                        )
                    )
                }
            }
        }

        val firebaseUser = auth.currentUser
        if (firebaseUser != null) {
            if (currentUser.value.id.isBlank()) {
                currentUser.value = currentUser.value.copy(
                    id = firebaseUser.uid,
                    email = firebaseUser.email ?: currentUser.value.email
                )
            }
            userListener = db.collection("users").document(firebaseUser.uid)
                .addSnapshotListener { doc, error ->
                    if (error != null) {
                        isProfileLoaded.value = true
                        return@addSnapshotListener
                    }
                    if (doc != null && doc.exists()) {
                        val profile = UserProfile(
                            id = firebaseUser.uid,
                            name = doc.getString("name") ?: "",
                            academicId = doc.getString("academicId") ?: "",
                            email = doc.getString("email") ?: firebaseUser.email ?: "",
                            role = doc.getString("role") ?: "Member"
                        )
                        currentUser.value = profile
                        saveUserCache(profile)
                    }
                    isProfileLoaded.value = true
                }
        } else {
            isProfileLoaded.value = true
        }
    }

    fun addTeamMember(name: String, role: String) {
        val cleanName = name.trim()
        val cleanRole = role.trim()
        if (cleanName.isEmpty() || cleanRole.isEmpty()) return

        val initials = cleanName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
        val newId = "u${System.currentTimeMillis()}"
        val emailSlug = cleanName.lowercase().replace("\\s+".toRegex(), "")

        val member = TeamMember(
            id = newId,
            name = cleanName,
            role = cleanRole,
            initials = initials,
            email = "$emailSlug@university.edu.eg"
        )

        teamMembers.add(member)
        saveTeamMembersCache(teamMembers)

        val data = mapOf(
            "name" to member.name,
            "role" to member.role,
            "initials" to member.initials,
            "email" to member.email
        )
        db.collection("teamMembers").document(newId).set(data)
    }

    fun removeTeamMember(memberId: String) {
        teamMembers.removeAll { it.id == memberId }
        saveTeamMembersCache(teamMembers)
        if (memberId.isNotBlank()) {
            db.collection("teamMembers").document(memberId).delete()
        }
    }

    fun logout() {
        projectsListener?.remove()
        tasksListener?.remove()
        teamMembersListener?.remove()
        userListener?.remove()
        projectsListener = null
        tasksListener = null
        teamMembersListener = null
        userListener = null
        isListening = false
        isProfileLoaded.value = false

        projects.clear()
        tasks.clear()
        clearUserCache()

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
        saveUserCache(updated)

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