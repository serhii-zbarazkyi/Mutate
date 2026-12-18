package com.serhiizbarazkyi.mutate

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "web_page_contents",
    foreignKeys = [
        ForeignKey(
            entity = WebPage::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class WebPageContent(
    @PrimaryKey
    val pageId: Long,
    val lastContent: String = "",
    val oldContent: String = ""
)