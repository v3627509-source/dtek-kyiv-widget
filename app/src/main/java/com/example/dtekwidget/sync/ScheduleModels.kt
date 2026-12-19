package com.example.dtekwidget.sync

import kotlinx.serialization.Serializable

@Serializable
data class SlotDto(
    val start: String,
    val end: String,
    val state: String
)

@Serializable
data class ScheduleResponse(
    val queue: String,
    val updated_at: String,
    val slots: List<SlotDto>,
    val version: Int = 1
)
