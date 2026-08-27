package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val photo: String? = null,
    val iconName: String = "coffee",
    val colorHex: String = "#0078D7", // Metro UI Tile Color
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)
