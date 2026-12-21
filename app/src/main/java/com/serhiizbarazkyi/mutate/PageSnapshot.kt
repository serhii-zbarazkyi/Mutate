package com.serhiizbarazkyi.mutate

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "page_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = WebPage::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["pageId", "timestamp"])]
)
data class PageSnapshot(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pageId: Long,
    val timestamp: Long,
    val addedCount: Int,
    val removedCount: Int,
    val addedText: String,
    val removedText: String,
    val archiveUrl: String = "" // Link to the saved Wayback Machine copy
)
