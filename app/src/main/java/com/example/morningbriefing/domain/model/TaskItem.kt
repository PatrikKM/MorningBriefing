package com.example.morningbriefing.domain.model

import java.time.LocalDate

data class TaskItem(
    val id: Long,
    val title: String,
    val notes: String,
    val dueDate: LocalDate,
    val isCompleted: Boolean
)
