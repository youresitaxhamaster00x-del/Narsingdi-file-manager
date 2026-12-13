package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recycle_bin")
data class RecycleBinEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val originalName: String,
    val originalPath: String,
    val trashFilePath: String,
    val sizeBytes: Long,
    val mimeType: String,
    val isDirectory: Boolean,
    val deletedAt: Long = System.currentTimeMillis()
)
