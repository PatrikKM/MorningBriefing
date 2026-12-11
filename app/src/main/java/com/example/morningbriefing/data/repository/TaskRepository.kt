package com.example.morningbriefing.data.repository

import com.example.morningbriefing.data.local.db.TaskDao
import com.example.morningbriefing.data.local.db.TaskEntity
import com.example.morningbriefing.domain.model.TaskItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface TaskRepository {
    fun observeAllTasks(): Flow<List<TaskItem>>
    suspend fun getOpenTasksInRange(startDate: LocalDate, endDate: LocalDate): List<TaskItem>
    suspend fun addTask(title: String, notes: String, dueDate: LocalDate)
    suspend fun setTaskCompleted(id: Long, completed: Boolean)
    suspend fun deleteTask(id: Long)
    suspend fun deleteCompletedTasks()
}

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<TaskItem>> {
        return taskDao.observeAll().map { entities ->
            entities.mapNotNull { it.toDomainOrNull() }
        }
    }

    override suspend fun getOpenTasksInRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<TaskItem> {
        return taskDao.getOpenInRange(startDate.toString(), endDate.toString())
            .mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun addTask(title: String, notes: String, dueDate: LocalDate) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        taskDao.insert(
            TaskEntity(
                title = cleanTitle,
                notes = notes.trim(),
                dueDateIso = dueDate.toString(),
                isCompleted = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun setTaskCompleted(id: Long, completed: Boolean) {
        taskDao.setCompleted(id, completed)
    }

    override suspend fun deleteTask(id: Long) {
        taskDao.deleteById(id)
    }

    override suspend fun deleteCompletedTasks() {
        taskDao.deleteCompleted()
    }

    private fun TaskEntity.toDomainOrNull(): TaskItem? {
        val date = runCatching { LocalDate.parse(dueDateIso) }.getOrNull() ?: return null
        return TaskItem(
            id = id,
            title = title,
            notes = notes,
            dueDate = date,
            isCompleted = isCompleted
        )
    }
}
