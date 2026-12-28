package com.serhiizbarazkyi.mutate

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PageSnapshotTimestamp(
    val pageId: Long,
    val timestamp: Long
)

@Dao
interface WebPageDao {

    @Query("SELECT * FROM web_pages ORDER BY id DESC")
    fun getAllWebPagesFlow(): Flow<List<WebPage>>

    @Query("SELECT * FROM web_pages")
    suspend fun getAllWebPages(): List<WebPage>

    @Query("SELECT * FROM web_pages ORDER BY id DESC")
    suspend fun getAllWebPagesOrdered(): List<WebPage>

    @Query("SELECT * FROM web_pages WHERE isActive = 1")
    suspend fun getActiveWebPages(): List<WebPage>

    @Query("SELECT * FROM web_pages WHERE id = :pageId")
    suspend fun getPageById(pageId: Long): WebPage?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWebPage(webPage: WebPage): Long

    @Update
    suspend fun updateWebPage(webPage: WebPage)

    @Delete
    suspend fun deleteWebPage(webPage: WebPage)

    // --- TARGETED COLUMN UPDATES ---
    @Query("UPDATE web_pages SET hasChanges = :hasChanges WHERE id = :pageId")
    suspend fun updatePageHasChanges(pageId: Long, hasChanges: Boolean)

    @Query("UPDATE web_pages SET hasChanges = 0, hasUnreadError = 0 WHERE id = :pageId")
    suspend fun markPageAsRead(pageId: Long)

    @Query("UPDATE web_pages SET lastChangedAt = :lastChangedAt WHERE id = :pageId")
    suspend fun updatePageLastChangedAt(pageId: Long, lastChangedAt: Long)

    @Query(
        """
        UPDATE web_pages
        SET isActive = :isActive,
            hasUnreadError = CASE WHEN :isActive = 0 THEN 0 ELSE hasUnreadError END
        WHERE id = :pageId
        """
    )
    suspend fun updatePageActiveStatus(pageId: Long, isActive: Boolean)

    @Query("UPDATE web_pages SET isPinned = :isPinned WHERE id = :pageId")
    suspend fun updatePagePinnedStatus(pageId: Long, isPinned: Boolean)

    @Query("UPDATE web_pages SET ignoreSelector = :newIgnoreSelector WHERE id = :pageId")
    suspend fun updatePageIgnoreSelector(pageId: Long, newIgnoreSelector: String)

    @Query(
        """
        UPDATE web_pages
        SET errorSince = CASE
                WHEN errorSince = 0 OR lastStatusCode = 0 OR (lastStatusCode BETWEEN 200 AND 304) OR lastStatusCode != :statusCode
                THEN :lastChecked
                ELSE errorSince
            END,
            hasUnreadError = CASE
                WHEN :forceUnread = 1 OR errorSince = 0 OR lastStatusCode = 0 OR (lastStatusCode BETWEEN 200 AND 304) OR lastStatusCode != :statusCode
                THEN 1
                ELSE hasUnreadError
            END,
            totalChecks = totalChecks + :incrementTotalChecks,
            lastChecked = :lastChecked,
            lastStatusCode = :statusCode,
            lastResponseTimeMs = :responseTimeMs
        WHERE id = :pageId
        """
    )
    suspend fun updateCheckFailureStatus(
        pageId: Long,
        lastChecked: Long,
        statusCode: Int,
        responseTimeMs: Long,
        forceUnread: Boolean = false,
        incrementTotalChecks: Int = 1
    )

    // --- ATOMIC BATCH OPERATIONS ---
    @Query("DELETE FROM web_pages WHERE id IN (:ids)")
    suspend fun deletePagesByIds(ids: Collection<Long>): Int

    @Query(
        """
        UPDATE web_pages
        SET isActive = :targetActive,
            hasUnreadError = CASE WHEN :targetActive = 0 THEN 0 ELSE hasUnreadError END
        WHERE id IN (:ids)
        """
    )
    suspend fun updatePagesActiveStatus(ids: Collection<Long>, targetActive: Boolean): Int

    @Query("""
        UPDATE web_pages 
        SET category = COALESCE(:newCategory, category),
            checkIntervalMin = COALESCE(:newIntervalMin, checkIntervalMin),
            colorTag = COALESCE(:newColorTag, colorTag),
            isActive = COALESCE(:newActive, isActive),
            hasUnreadError = CASE WHEN :newActive = 0 THEN 0 ELSE hasUnreadError END
        WHERE id IN (:ids)
    """)
    suspend fun updatePagesCategoryAndInterval(
        ids: Collection<Long>,
        newCategory: String?,
        newIntervalMin: Long?,
        newColorTag: Int? = null,
        newActive: Boolean? = null
    ): Int

    // --- SEPARATE HEAVY CONTENT (ISOLATED B-TREE) ---
    @Query("SELECT * FROM web_page_contents WHERE pageId = :pageId")
    suspend fun getContentForPage(pageId: Long): WebPageContent?

    @Query("SELECT * FROM web_page_contents WHERE pageId = :pageId")
    fun getContentFlowForPage(pageId: Long): Flow<WebPageContent?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateContent(content: WebPageContent)

    // --- CHANGE HISTORY (SNAPSHOTS) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: PageSnapshot): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshots(snapshots: List<PageSnapshot>)

    @Query("SELECT * FROM page_snapshots WHERE id > :lastId ORDER BY id ASC LIMIT :limit")
    suspend fun getSnapshotsBatch(lastId: Long, limit: Int): List<PageSnapshot>

    @Query("SELECT * FROM page_snapshots WHERE pageId = :pageId ORDER BY timestamp DESC")
    fun getSnapshotsForPage(pageId: Long): Flow<List<PageSnapshot>>

    @Query("SELECT timestamp FROM page_snapshots WHERE pageId = :pageId")
    suspend fun getSnapshotTimestampsForPage(pageId: Long): List<Long>

    @Query("DELETE FROM page_snapshots WHERE pageId = :pageId")
    suspend fun deleteSnapshotsForPage(pageId: Long)

    @Query("DELETE FROM page_snapshots WHERE timestamp < :cutoffTimestamp")
    suspend fun deleteSnapshotsOlderThan(cutoffTimestamp: Long)

    @Query("DELETE FROM page_snapshots WHERE pageId = :pageId AND timestamp < :cutoffTimestamp")
    suspend fun deleteSnapshotsForPageOlderThan(pageId: Long, cutoffTimestamp: Long)

    @Query("DELETE FROM page_snapshots WHERE pageId = :pageId AND id NOT IN (SELECT id FROM page_snapshots WHERE pageId = :pageId ORDER BY timestamp DESC LIMIT :limit)")
    suspend fun keepLastNSnapshotsForPage(pageId: Long, limit: Int)

    @Query("UPDATE page_snapshots SET archiveUrl = :archiveUrl WHERE id = :id")
    suspend fun updateSnapshotArchiveUrl(id: Long, archiveUrl: String)

    @Query("SELECT pageId, MAX(timestamp) AS timestamp FROM page_snapshots GROUP BY pageId")
    suspend fun getLatestSnapshotTimestamps(): List<PageSnapshotTimestamp>
}