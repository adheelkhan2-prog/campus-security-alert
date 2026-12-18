package com.safecampus.dut.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        AlertEntity::class,
        IncidentEntity::class,
        IncidentUpdateEntity::class,
        MessageEntity::class,
        PanicEventEntity::class,
        EmergencyContactEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SafeCampusDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun alerts(): AlertDao
    abstract fun incidents(): IncidentDao
    abstract fun messages(): MessageDao
    abstract fun panic(): PanicDao
    abstract fun contacts(): ContactDao

    companion object {
        fun build(context: Context): SafeCampusDatabase =
            Room.databaseBuilder(context, SafeCampusDatabase::class.java, "safecampus.db").build()
    }
}
