package pro.junjie.kiwipocket.data.local.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InstanceDao {

    @Query("SELECT * FROM instances ORDER BY created_at ASC")
    fun observeAll(): Flow<List<InstanceEntity>>

    @Query("SELECT * FROM instances WHERE id = :id")
    suspend fun getById(id: Long): InstanceEntity?

    @Query("SELECT * FROM instances WHERE veid = :veid LIMIT 1")
    suspend fun getByVeid(veid: String): InstanceEntity?

    @Insert
    suspend fun insert(entity: InstanceEntity): Long

    @Update
    suspend fun update(entity: InstanceEntity)

    @Delete
    suspend fun delete(entity: InstanceEntity)
}