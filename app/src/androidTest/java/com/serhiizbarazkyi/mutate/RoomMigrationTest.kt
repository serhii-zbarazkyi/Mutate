package com.serhiizbarazkyi.mutate

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomMigrationTest {

    private val testDbName = "migration-test-database"
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(testDbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(testDbName)
    }

    @Test
    fun testAllMigrations_from1To24_dataPreserved() {
        // 1. Create a real database at initial version 1
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastContent` TEXT NOT NULL,
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        // 2. Insert a test site at version 1
        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastContent`, `lastChecked`, `hasChanges`) VALUES (1, 'https://example.com', 'Initial site', 'Text v1', 1000, 0)")

        // 3. Run migration 1->2, seed a snapshot at v2, then migrate 2->24
        AppDatabase.MIGRATION_1_2.migrate(db)
        db.execSQL(
            """
            INSERT INTO `page_snapshots` (`pageId`, `timestamp`, `addedCount`, `removedCount`, `addedText`, `removedText`)
            VALUES (1, 2000, 1, 0, 'Snapshot v2', '')
            """.trimIndent()
        )
        AppDatabase.ALL_MIGRATIONS.drop(1).forEach { migration ->
            migration.migrate(db)
        }

        // 4. Verify that web_pages survived table recreation and has all v24 columns with correct defaults
        val pageCursor = db.query("SELECT * FROM `web_pages` WHERE `id` = 1")
        assertTrue("Row must survive all 23 migrations", pageCursor.moveToFirst())

        val nameIndex = pageCursor.getColumnIndex("name")
        val isCustomScheduleIndex = pageCursor.getColumnIndex("isCustomSchedule")
        val scheduleDaysIndex = pageCursor.getColumnIndex("scheduleDays")
        val scheduleStartHourIndex = pageCursor.getColumnIndex("scheduleStartHour")
        val scheduleEndHourIndex = pageCursor.getColumnIndex("scheduleEndHour")
        val proxyTypeIndex = pageCursor.getColumnIndex("proxyType")
        val proxyHostIndex = pageCursor.getColumnIndex("proxyHost")
        val proxyPortIndex = pageCursor.getColumnIndex("proxyPort")
        val customHeadersIndex = pageCursor.getColumnIndex("customHeaders")
        val isAdaptivePollingIndex = pageCursor.getColumnIndex("isAdaptivePolling")
        val useJsRenderIndex = pageCursor.getColumnIndex("useJsRender")
        val triggerTypesIndex = pageCursor.getColumnIndex("triggerTypes")
        val numericThresholdIndex = pageCursor.getColumnIndex("numericThreshold")
        val keywordDisappearedIndex = pageCursor.getColumnIndex("keywordDisappeared")
        val numericGreaterThanIndex = pageCursor.getColumnIndex("numericGreaterThan")
        val jsRenderDelaySecondsIndex = pageCursor.getColumnIndex("jsRenderDelaySeconds")
        val minChangeWordsIndex = pageCursor.getColumnIndex("minChangeWords")
        val createdAtIndex = pageCursor.getColumnIndex("createdAt")
        val lastChangedAtIndex = pageCursor.getColumnIndex("lastChangedAt")
        val errorSinceIndex = pageCursor.getColumnIndex("errorSince")
        val hasUnreadErrorIndex = pageCursor.getColumnIndex("hasUnreadError")
        val totalChecksIdx = pageCursor.getColumnIndex("totalChecks")
        val successChecksIdx = pageCursor.getColumnIndex("successChecks")
        val notModifiedCountIdx = pageCursor.getColumnIndex("notModifiedCount")
        val totalResponseTimeMsIdx = pageCursor.getColumnIndex("totalResponseTimeMs")

        assertEquals("Initial site", pageCursor.getString(nameIndex))
        assertEquals(0, pageCursor.getInt(isCustomScheduleIndex))
        assertEquals(127, pageCursor.getInt(scheduleDaysIndex))
        assertEquals(9, pageCursor.getInt(scheduleStartHourIndex))
        assertEquals(18, pageCursor.getInt(scheduleEndHourIndex))
        assertEquals(0, pageCursor.getInt(proxyTypeIndex))
        assertEquals("", pageCursor.getString(proxyHostIndex))
        assertEquals(0, pageCursor.getInt(proxyPortIndex))
        assertEquals("", pageCursor.getString(customHeadersIndex))
        assertEquals(1, pageCursor.getInt(isAdaptivePollingIndex))
        assertEquals(1, pageCursor.getInt(useJsRenderIndex))
        assertEquals("", pageCursor.getString(triggerTypesIndex))
        assertEquals("", pageCursor.getString(numericThresholdIndex))
        assertEquals("", pageCursor.getString(keywordDisappearedIndex))
        assertEquals("", pageCursor.getString(numericGreaterThanIndex))
        assertEquals(0, pageCursor.getInt(jsRenderDelaySecondsIndex))
        assertEquals(0, pageCursor.getInt(minChangeWordsIndex))
        assertEquals(0L, pageCursor.getLong(createdAtIndex))
        assertEquals(2000L, pageCursor.getLong(lastChangedAtIndex))
        assertEquals(0L, pageCursor.getLong(errorSinceIndex))
        assertEquals(0, pageCursor.getInt(hasUnreadErrorIndex))
        assertEquals(0L, pageCursor.getLong(totalChecksIdx))
        assertEquals(0L, pageCursor.getLong(successChecksIdx))
        assertEquals(0L, pageCursor.getLong(notModifiedCountIdx))
        assertEquals(0L, pageCursor.getLong(totalResponseTimeMsIdx))

        // Ensure heavy content columns were removed from web_pages in migration 12->13
        assertEquals(-1, pageCursor.getColumnIndex("lastContent"))
        assertEquals(-1, pageCursor.getColumnIndex("oldContent"))
        pageCursor.close()

        // 5. Verify that 'lastContent' was successfully migrated to the dedicated 'web_page_contents' table
        val contentCursor = db.query("SELECT * FROM `web_page_contents` WHERE `pageId` = 1")
        assertTrue("Content must be preserved in web_page_contents table", contentCursor.moveToFirst())

        val contentLastIndex = contentCursor.getColumnIndex("lastContent")
        val contentOldIndex = contentCursor.getColumnIndex("oldContent")

        assertEquals("Text v1", contentCursor.getString(contentLastIndex))
        assertEquals("", contentCursor.getString(contentOldIndex))
        contentCursor.close()

        // 6. Verify page_snapshots survived MIGRATION_12_13 table recreation and later migrations
        val snapshotCursor = db.query("SELECT `timestamp`, `addedText`, `archiveUrl` FROM `page_snapshots` WHERE `pageId` = 1")
        assertTrue("Snapshot must survive all migrations including 12->13", snapshotCursor.moveToFirst())
        assertEquals(2000L, snapshotCursor.getLong(0))
        assertEquals("Snapshot v2", snapshotCursor.getString(1))
        assertEquals("", snapshotCursor.getString(2))
        snapshotCursor.close()

        // 7. Verify composite index replaced the old single-column index in migration 22->23
        val indexNames = mutableSetOf<String>()
        db.query("PRAGMA index_list('page_snapshots')").use { idxCursor ->
            val nameIdx = idxCursor.getColumnIndex("name")
            while (idxCursor.moveToNext()) {
                indexNames.add(idxCursor.getString(nameIdx))
            }
        }
        assertTrue("Composite index must exist", "index_page_snapshots_pageId_timestamp" in indexNames)
        assertTrue("Legacy single-column index must be dropped", "index_page_snapshots_pageId" !in indexNames)

        db.close()
    }

    @Test
    fun testMigration22To23_isolated_replacesPageIdIndexWithComposite() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(22) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `page_snapshots` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `pageId` INTEGER NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            `addedCount` INTEGER NOT NULL,
                            `removedCount` INTEGER NOT NULL,
                            `addedText` TEXT NOT NULL,
                            `removedText` TEXT NOT NULL,
                            `archiveUrl` TEXT NOT NULL DEFAULT ''
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_page_snapshots_pageId` ON `page_snapshots` (`pageId`)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        AppDatabase.MIGRATION_22_23.migrate(db)

        val indexNames = mutableSetOf<String>()
        db.query("PRAGMA index_list('page_snapshots')").use { idxCursor ->
            val nameIdx = idxCursor.getColumnIndex("name")
            while (idxCursor.moveToNext()) {
                indexNames.add(idxCursor.getString(nameIdx))
            }
        }
        assertTrue("index_page_snapshots_pageId_timestamp" in indexNames)
        assertTrue("index_page_snapshots_pageId" !in indexNames)

        val indexedColumns = mutableListOf<String>()
        db.query("PRAGMA index_info('index_page_snapshots_pageId_timestamp')").use { infoCursor ->
            val colNameIdx = infoCursor.getColumnIndex("name")
            while (infoCursor.moveToNext()) {
                indexedColumns.add(infoCursor.getString(colNameIdx))
            }
        }
        assertEquals(listOf("pageId", "timestamp"), indexedColumns)

        db.close()
    }

    @Test
    fun testMigration12To13_isolated_preservesPageSnapshotsAndMigratesContent() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastContent` TEXT NOT NULL,
                            `oldContent` TEXT NOT NULL DEFAULT '',
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL,
                            `checkIntervalMin` INTEGER NOT NULL DEFAULT 15,
                            `cssSelector` TEXT NOT NULL DEFAULT '',
                            `ignoreSelector` TEXT NOT NULL DEFAULT '',
                            `regexPattern` TEXT NOT NULL DEFAULT '',
                            `keywords` TEXT NOT NULL DEFAULT '',
                            `triggerType` INTEGER NOT NULL DEFAULT 0,
                            `category` TEXT NOT NULL DEFAULT 'General',
                            `notifyOnErrors` INTEGER NOT NULL DEFAULT 1,
                            `isActive` INTEGER NOT NULL DEFAULT 1,
                            `lastEtag` TEXT NOT NULL DEFAULT '',
                            `lastModifiedHeader` TEXT NOT NULL DEFAULT '',
                            `lastStatusCode` INTEGER NOT NULL DEFAULT 200,
                            `lastResponseTimeMs` INTEGER NOT NULL DEFAULT 0,
                            `lastContentLengthBytes` INTEGER NOT NULL DEFAULT 0,
                            `colorTag` INTEGER NOT NULL DEFAULT 0,
                            `autoArchive` INTEGER NOT NULL DEFAULT 0,
                            `isDesktopMode` INTEGER NOT NULL DEFAULT 0,
                            `isPinned` INTEGER NOT NULL DEFAULT 0,
                            `isCustomSchedule` INTEGER NOT NULL DEFAULT 0,
                            `scheduleDays` INTEGER NOT NULL DEFAULT 127,
                            `scheduleStartHour` INTEGER NOT NULL DEFAULT 9,
                            `scheduleEndHour` INTEGER NOT NULL DEFAULT 18
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `page_snapshots` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `pageId` INTEGER NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            `addedCount` INTEGER NOT NULL,
                            `removedCount` INTEGER NOT NULL,
                            `addedText` TEXT NOT NULL,
                            `removedText` TEXT NOT NULL,
                            `archiveUrl` TEXT NOT NULL DEFAULT '',
                            FOREIGN KEY(`pageId`) REFERENCES `web_pages`(`id`) ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        db.execSQL(
            """
            INSERT INTO `web_pages` (`id`, `url`, `name`, `lastContent`, `oldContent`, `lastChecked`, `hasChanges`)
            VALUES (7, 'https://example.com/v12', 'V12 Site', 'Latest body', 'Previous body', 5000, 1)
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `page_snapshots` (`pageId`, `timestamp`, `addedCount`, `removedCount`, `addedText`, `removedText`, `archiveUrl`)
            VALUES (7, 4500, 2, 1, 'Added line', 'Removed line', 'https://web.archive.org/web/2026/example')
            """.trimIndent()
        )

        AppDatabase.MIGRATION_12_13.migrate(db)

        val contentCursor = db.query("SELECT `lastContent`, `oldContent` FROM `web_page_contents` WHERE `pageId` = 7")
        assertTrue(contentCursor.moveToFirst())
        assertEquals("Latest body", contentCursor.getString(0))
        assertEquals("Previous body", contentCursor.getString(1))
        contentCursor.close()

        val snapCursor = db.query("SELECT `addedText`, `archiveUrl` FROM `page_snapshots` WHERE `pageId` = 7")
        assertTrue("Snapshots must survive MIGRATION_12_13", snapCursor.moveToFirst())
        assertEquals("Added line", snapCursor.getString(0))
        assertEquals("https://web.archive.org/web/2026/example", snapCursor.getString(1))
        snapCursor.close()

        db.close()
    }

    @Test
    fun testMigration18To19_isolated_addsDelayAndWordCountColumns() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`) VALUES (42, 'https://example.com/v18', 'V18 Site', 5000, 0)")

        // Apply only MIGRATION_18_19
        AppDatabase.MIGRATION_18_19.migrate(db)

        val cursor = db.query("SELECT `jsRenderDelaySeconds`, `minChangeWords` FROM `web_pages` WHERE `id` = 42")
        assertTrue("Row must exist after migration", cursor.moveToFirst())

        val delayIdx = cursor.getColumnIndex("jsRenderDelaySeconds")
        val minWordsIdx = cursor.getColumnIndex("minChangeWords")

        assertTrue("Column jsRenderDelaySeconds must exist", delayIdx != -1)
        assertTrue("Column minChangeWords must exist", minWordsIdx != -1)

        assertEquals(0, cursor.getInt(delayIdx))
        assertEquals(0, cursor.getInt(minWordsIdx))
        cursor.close()

        // Verify that custom values can be written and read back
        db.execSQL("UPDATE `web_pages` SET `jsRenderDelaySeconds` = 5, `minChangeWords` = 20 WHERE `id` = 42")
        val updatedCursor = db.query("SELECT `jsRenderDelaySeconds`, `minChangeWords` FROM `web_pages` WHERE `id` = 42")
        assertTrue(updatedCursor.moveToFirst())
        assertEquals(5, updatedCursor.getInt(0))
        assertEquals(20, updatedCursor.getInt(1))
        updatedCursor.close()

        db.close()
    }

    @Test
    fun testMigration19To20_isolated_addsCreatedAtColumn() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`) VALUES (99, 'https://example.com/v19', 'V19 Site', 6000, 0)")

        // Apply only MIGRATION_19_20
        AppDatabase.MIGRATION_19_20.migrate(db)

        val cursor = db.query("SELECT `createdAt` FROM `web_pages` WHERE `id` = 99")
        assertTrue("Row must exist after migration", cursor.moveToFirst())

        val createdIdx = cursor.getColumnIndex("createdAt")
        assertTrue("Column createdAt must exist", createdIdx != -1)
        assertEquals(0L, cursor.getLong(createdIdx))
        cursor.close()

        // Verify custom timestamp write and read
        val timestamp = System.currentTimeMillis()
        db.execSQL("UPDATE `web_pages` SET `createdAt` = $timestamp WHERE `id` = 99")
        val updatedCursor = db.query("SELECT `createdAt` FROM `web_pages` WHERE `id` = 99")
        assertTrue(updatedCursor.moveToFirst())
        assertEquals(timestamp, updatedCursor.getLong(0))
        updatedCursor.close()

        db.close()
    }

    @Test
    fun testMigration20To21_backfillsLastChangedAtAndErrorSince() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(20) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL,
                            `lastStatusCode` INTEGER NOT NULL DEFAULT 200,
                            `createdAt` INTEGER NOT NULL DEFAULT 0
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `page_snapshots` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `pageId` INTEGER NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            `addedCount` INTEGER NOT NULL,
                            `removedCount` INTEGER NOT NULL,
                            `addedText` TEXT NOT NULL,
                            `removedText` TEXT NOT NULL,
                            `archiveUrl` TEXT NOT NULL DEFAULT ''
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`, `lastStatusCode`) VALUES (1, 'https://example.com/ok', 'Changed Site', 5000, 1, 200)")
        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`, `lastStatusCode`) VALUES (2, 'https://example.com/err', 'Error Site', 7000, 0, 503)")
        db.execSQL("INSERT INTO `page_snapshots` (`pageId`, `timestamp`, `addedCount`, `removedCount`, `addedText`, `removedText`) VALUES (1, 3200, 1, 0, 'new', '')")
        db.execSQL("INSERT INTO `page_snapshots` (`pageId`, `timestamp`, `addedCount`, `removedCount`, `addedText`, `removedText`) VALUES (1, 4100, 2, 0, 'newer', '')")

        AppDatabase.MIGRATION_20_21.migrate(db)

        val changedCursor = db.query("SELECT `lastChangedAt`, `errorSince` FROM `web_pages` WHERE `id` = 1")
        assertTrue(changedCursor.moveToFirst())
        assertEquals(4100L, changedCursor.getLong(0))
        assertEquals(0L, changedCursor.getLong(1))
        changedCursor.close()

        val errorCursor = db.query("SELECT `lastChangedAt`, `errorSince` FROM `web_pages` WHERE `id` = 2")
        assertTrue(errorCursor.moveToFirst())
        assertEquals(0L, errorCursor.getLong(0))
        assertEquals(7000L, errorCursor.getLong(1))
        errorCursor.close()

        db.close()
    }

    @Test
    fun testMigration21To22_setsUnreadErrorOnlyForActiveFailingPages() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(21) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL,
                            `isActive` INTEGER NOT NULL DEFAULT 1,
                            `lastStatusCode` INTEGER NOT NULL DEFAULT 200
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`, `isActive`, `lastStatusCode`) VALUES (1, 'https://example.com/ok', 'Healthy', 5000, 0, 1, 200)")
        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`, `isActive`, `lastStatusCode`) VALUES (2, 'https://example.com/err-active', 'Active Error', 6000, 0, 1, 403)")
        db.execSQL("INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`, `isActive`, `lastStatusCode`) VALUES (3, 'https://example.com/err-paused', 'Paused Error', 7000, 0, 0, 403)")

        AppDatabase.MIGRATION_21_22.migrate(db)

        val c1 = db.query("SELECT `hasUnreadError` FROM `web_pages` WHERE `id` = 1")
        assertTrue(c1.moveToFirst())
        assertEquals(0, c1.getInt(0))
        c1.close()

        val c2 = db.query("SELECT `hasUnreadError` FROM `web_pages` WHERE `id` = 2")
        assertTrue(c2.moveToFirst())
        assertEquals(1, c2.getInt(0))
        c2.close()

        val c3 = db.query("SELECT `hasUnreadError` FROM `web_pages` WHERE `id` = 3")
        assertTrue(c3.moveToFirst())
        assertEquals(0, c3.getInt(0))
        c3.close()

        db.close()
    }

    @Test
    fun testMigration23To24_isolated_addsCheckStatsColumns() {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(23) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `web_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `url` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `lastChecked` INTEGER NOT NULL,
                            `hasChanges` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        db.execSQL(
            "INSERT INTO `web_pages` (`id`, `url`, `name`, `lastChecked`, `hasChanges`) " +
                    "VALUES (1, 'https://example.com', 'V23 Site', 5000, 0)"
        )

        AppDatabase.MIGRATION_23_24.migrate(db)

        val cursor = db.query(
            "SELECT `totalChecks`, `successChecks`, `notModifiedCount`, `totalResponseTimeMs` " +
                    "FROM `web_pages` WHERE `id` = 1"
        )
        assertTrue(cursor.moveToFirst())
        assertEquals(0L, cursor.getLong(0))
        assertEquals(0L, cursor.getLong(1))
        assertEquals(0L, cursor.getLong(2))
        assertEquals(0L, cursor.getLong(3))
        cursor.close()

        db.close()
    }
}