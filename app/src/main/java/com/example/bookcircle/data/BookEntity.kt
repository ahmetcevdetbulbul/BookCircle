package com.example.bookcircle.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val notes: String = "",
    val rating: Int = 0,
    val photoUri: String? = null,
    val isRead: Boolean = false   // <-- comma before this
)
