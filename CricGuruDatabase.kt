package com.cricguru.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Player::class,
        PracticeSession::class,
        Match::class,
        PracticePlan::class,
        WishlistItem::class,
        Academy::class
    ],
    version = 10,
    exportSchema = false
)
abstract class CricGuruDatabase : RoomDatabase() {

    abstract fun playerDao(): PlayerDao
    abstract fun practiceSessionDao(): PracticeSessionDao
    abstract fun matchDao(): MatchDao
    abstract fun practicePlanDao(): PracticePlanDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun academyDao(): AcademyDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS practice_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        activity TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        date INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS matches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        opponent TEXT NOT NULL,
                        date INTEGER NOT NULL,
                        runs INTEGER NOT NULL,
                        ballsFaced INTEGER NOT NULL,
                        wickets INTEGER NOT NULL,
                        oversBowled REAL NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE matches ADD COLUMN matchFormat TEXT NOT NULL DEFAULT 'T20'"
                )

                database.execSQL(
                    "ALTER TABLE matches ADD COLUMN wasOut INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE matches ADD COLUMN runsConceded INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS practice_plans (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                activity TEXT NOT NULL,
                plannedDate INTEGER NOT NULL,
                durationMinutes INTEGER NOT NULL,
                isCompleted INTEGER NOT NULL,
                notes TEXT NOT NULL
            )
            """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS wishlist (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                productName TEXT NOT NULL,
                category TEXT NOT NULL,
                price INTEGER NOT NULL,
                retailer TEXT NOT NULL,
                retailerUrl TEXT NOT NULL,
                imageRes INTEGER NOT NULL
            )
            """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS academies (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                location TEXT NOT NULL,
                fees INTEGER NOT NULL,
                coachingLevel TEXT NOT NULL,
                facilities TEXT NOT NULL,
                contact TEXT NOT NULL,
                description TEXT NOT NULL
            )
            """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN address TEXT"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN area TEXT"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN website TEXT"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN ageGroups TEXT"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN latitude REAL"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN longitude REAL"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN verificationStatus TEXT DEFAULT 'Unverified'"
                )

                database.execSQL(
                    "ALTER TABLE academies ADD COLUMN source TEXT"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE players ADD COLUMN academy TEXT NOT NULL DEFAULT ''"
                )
            }
        }
    }
}