package xyz.mpv.rex.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import xyz.mpv.rex.database.entities.LockedMediaEntity

@Dao
interface LockedMediaDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(item: LockedMediaEntity): Long

  @Query("SELECT * FROM locked_media WHERE mediaType = 'video' ORDER BY dateLocked DESC")
  fun observeVideos(): Flow<List<LockedMediaEntity>>

  @Query("SELECT * FROM locked_media WHERE mediaType = 'audio' ORDER BY dateLocked DESC")
  fun observeAudio(): Flow<List<LockedMediaEntity>>

  @Query("SELECT * FROM locked_media ORDER BY dateLocked DESC")
  suspend fun getAll(): List<LockedMediaEntity>

  @Query("SELECT * FROM locked_media WHERE vaultPath = :vaultPath LIMIT 1")
  suspend fun getByVaultPath(vaultPath: String): LockedMediaEntity?

  @Query("SELECT * FROM locked_media WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): LockedMediaEntity?

  @Query("SELECT COUNT(*) FROM locked_media WHERE mediaType = 'video'")
  fun observeVideoCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM locked_media WHERE mediaType = 'audio'")
  fun observeAudioCount(): Flow<Int>

  @Query("DELETE FROM locked_media WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM locked_media WHERE vaultPath = :vaultPath")
  suspend fun deleteByVaultPath(vaultPath: String)

  @Query("DELETE FROM locked_media")
  suspend fun clearAll()
}
