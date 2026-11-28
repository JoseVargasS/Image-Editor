package com.tuapp.imageeditor.data.model

import java.time.LocalDateTime

data class ImageOperation(
    val id: Long = 0,
    val type: String = "",
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val status: String = "pending"
)