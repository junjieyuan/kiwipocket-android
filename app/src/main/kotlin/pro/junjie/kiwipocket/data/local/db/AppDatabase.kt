package pro.junjie.kiwipocket.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [InstanceEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun instanceDao(): InstanceDao
}