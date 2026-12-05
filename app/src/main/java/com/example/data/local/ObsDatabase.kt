package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PaymentSmsEntity::class, DismissedSmsEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ObsDatabase : RoomDatabase() {
    abstract fun paymentSmsDao(): PaymentSmsDao

    companion object {
        private const val DB_NAME = "obs_payment_gateway.db"

        /**
         * Preserves all existing payment_sms records when upgrading from v1/v2 APK to v3 APK.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dismissed_sms` (
                        `fingerprint` TEXT NOT NULL,
                        `trxIdUpper` TEXT NOT NULL,
                        `dismissedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`fingerprint`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_dismissed_sms_trxIdUpper`
                    ON `dismissed_sms` (`trxIdUpper`)
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: ObsDatabase? = null

        fun getInstance(context: Context): ObsDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ObsDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
