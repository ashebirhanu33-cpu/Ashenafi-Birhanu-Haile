package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ViolationEntity::class,
        TicketPadEntity::class,
        ReceiptBookEntity::class,
        DispatchLogEntity::class,
        TrashEntryEntity::class,
        SnapshotEntity::class,
        AuditLogEntity::class,
        TrainingCreditEntity::class,
        AppSettingsEntity::class,
        SecurityConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TrafficDatabase : RoomDatabase() {
    abstract fun trafficDao(): TrafficDao

    companion object {
        @Volatile
        private var INSTANCE: TrafficDatabase? = null

        fun getInstance(context: Context): TrafficDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrafficDatabase::class.java,
                    "bench_sheko_traffic.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
