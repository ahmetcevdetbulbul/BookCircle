package com.example.bookcircle.data

data class Book(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val author: String? = null,
    val isRead: Boolean = false,
    val rating: Int = 0,      // 0..5
    val notes: String = ""
)
