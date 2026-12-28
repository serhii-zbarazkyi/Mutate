package com.serhiizbarazkyi.mutate

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WebPage::class, PageSnapshot::class, WebPageContent::class],
    version = 24,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun webPageDao(): WebPageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN oldContent TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN checkIntervalMin INTEGER NOT NULL DEFAULT 15")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN cssSelector TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN keywords TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN triggerType INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN category TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN notifyOnErrors INTEGER NOT NULL DEFAULT 1")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS page_snapshots (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        pageId INTEGER NOT NULL,
                        timestamp INTEGER NOT NULL,
                        addedCount INTEGER NOT NULL,
                        removedCount INTEGER NOT NULL,
                        addedText TEXT NOT NULL,
                        removedText TEXT NOT NULL,
                        FOREIGN KEY(pageId) REFERENCES web_pages(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_page_snapshots_pageId ON page_snapshots(pageId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN lastEtag TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN lastModifiedHeader TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN ignoreSelector TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN lastStatusCode INTEGER NOT NULL DEFAULT 200")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN lastResponseTimeMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN lastContentLengthBytes INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN colorTag INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN autoArchive INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE page_snapshots ADD COLUMN archiveUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN regexPattern TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN isDesktopMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN isCustomSchedule INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN scheduleDays INTEGER NOT NULL DEFAULT 127")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN scheduleStartHour INTEGER NOT NULL DEFAULT 9")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN scheduleEndHour INTEGER NOT NULL DEFAULT 18")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Create dedicated table for heavy page contents
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `web_page_contents` (
                        `pageId` INTEGER NOT NULL,
                        `lastContent` TEXT NOT NULL,
                        `oldContent` TEXT NOT NULL,
                        PRIMARY KEY(`pageId`),
                        FOREIGN KEY(`pageId`) REFERENCES `web_pages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                // 2. Transfer existing contents into web_page_contents
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO `web_page_contents` (`pageId`, `lastContent`, `oldContent`)
                    SELECT `id`, `lastContent`, `oldContent` FROM `web_pages`
                    """.trimIndent()
                )

                // 3. Recreate web_pages without lastContent and oldContent
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `web_pages_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `url` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `lastChecked` INTEGER NOT NULL,
                        `hasChanges` INTEGER NOT NULL,
                        `checkIntervalMin` INTEGER NOT NULL,
                        `cssSelector` TEXT NOT NULL,
                        `ignoreSelector` TEXT NOT NULL,
                        `regexPattern` TEXT NOT NULL,
                        `keywords` TEXT NOT NULL,
                        `triggerType` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `notifyOnErrors` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `lastEtag` TEXT NOT NULL,
                        `lastModifiedHeader` TEXT NOT NULL,
                        `lastStatusCode` INTEGER NOT NULL,
                        `lastResponseTimeMs` INTEGER NOT NULL,
                        `lastContentLengthBytes` INTEGER NOT NULL,
                        `colorTag` INTEGER NOT NULL,
                        `autoArchive` INTEGER NOT NULL,
                        `isDesktopMode` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `isCustomSchedule` INTEGER NOT NULL,
                        `scheduleDays` INTEGER NOT NULL,
                        `scheduleStartHour` INTEGER NOT NULL,
                        `scheduleEndHour` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO `web_pages_new` (
                        `id`, `url`, `name`, `lastChecked`, `hasChanges`,
                        `checkIntervalMin`, `cssSelector`, `ignoreSelector`, `regexPattern`,
                        `keywords`, `triggerType`, `category`, `notifyOnErrors`, `isActive`,
                        `lastEtag`, `lastModifiedHeader`, `lastStatusCode`, `lastResponseTimeMs`,
                        `lastContentLengthBytes`, `colorTag`, `autoArchive`, `isDesktopMode`,
                        `isPinned`, `isCustomSchedule`, `scheduleDays`, `scheduleStartHour`, `scheduleEndHour`
                    )
                    SELECT
                        `id`, `url`, `name`, `lastChecked`, `hasChanges`,
                        `checkIntervalMin`, `cssSelector`, `ignoreSelector`, `regexPattern`,
                        `keywords`, `triggerType`, `category`, `notifyOnErrors`, `isActive`,
                        `lastEtag`, `lastModifiedHeader`, `lastStatusCode`, `lastResponseTimeMs`,
                        `lastContentLengthBytes`, `colorTag`, `autoArchive`, `isDesktopMode`,
                        `isPinned`, `isCustomSchedule`, `scheduleDays`, `scheduleStartHour`, `scheduleEndHour`
                    FROM `web_pages`
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE `web_pages`")
                db.execSQL("ALTER TABLE `web_pages_new` RENAME TO `web_pages`")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN proxyType INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN proxyHost TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN proxyPort INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN proxyUsername TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN proxyPassword TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN customHeaders TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN isAdaptivePolling INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN useJsRender INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN triggerTypes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN numericThreshold TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN keywordDisappeared TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN numericGreaterThan TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN jsRenderDelaySeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN minChangeWords INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN lastChangedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN errorSince INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE web_pages
                    SET lastChangedAt = COALESCE(
                        (SELECT MAX(timestamp) FROM page_snapshots WHERE page_snapshots.pageId = web_pages.id),
                        0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE web_pages
                    SET errorSince = lastChecked
                    WHERE lastChecked > 0
                      AND lastStatusCode != 0
                      AND (lastStatusCode < 200 OR lastStatusCode > 304)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN hasUnreadError INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE web_pages
                    SET hasUnreadError = 1
                    WHERE isActive = 1
                      AND lastChecked > 0
                      AND lastStatusCode != 0
                      AND (lastStatusCode < 200 OR lastStatusCode > 304)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_page_snapshots_pageId`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_page_snapshots_pageId_timestamp` ON `page_snapshots` (`pageId`, `timestamp`)"
                )
            }
        }

        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_pages ADD COLUMN totalChecks INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN successChecks INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN notModifiedCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_pages ADD COLUMN totalResponseTimeMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
            MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
            MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
            MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17,
            MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
            MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24
        )

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "page_monitor_database"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            // Enforce SQLite foreign key constraints to ensure ON DELETE CASCADE
                            // properly purges associated rows in web_page_contents and page_snapshots.
                            db.execSQL("PRAGMA foreign_keys = ON;")
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}