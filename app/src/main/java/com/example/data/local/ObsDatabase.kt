package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PaymentSmsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ObsDatabase : RoomDatabase() {
    abstract fun paymentSmsDao(): PaymentSmsDao

    companion object {
        private const val DB_NAME = "obs_payment_gateway.db"

        @Volatile
        private var instance: ObsDatabase? = null

        fun getInstance(context: Context): ObsDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ObsDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
