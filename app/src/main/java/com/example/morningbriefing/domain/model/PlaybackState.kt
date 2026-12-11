package com.example.morningbriefing.domain.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PlaybackStatus {
    data object Idle : PlaybackStatus
    data object Preparing : PlaybackStatus
    data class Speaking(
        val currentSegmentIndex: Int,
        val totalSegments: Int,
        val currentText: String
    ) : PlaybackStatus

    data class Error(val message: String) : PlaybackStatus
}

@Singleton
class PlaybackStateHolder @Inject constructor() {
    private val _status = MutableStateFlow<PlaybackStatus>(PlaybackStatus.Idle)
    val status: StateFlow<PlaybackStatus> = _status.asStateFlow()

    fun update(newStatus: PlaybackStatus) {
        _status.value = newStatus
    }
}
