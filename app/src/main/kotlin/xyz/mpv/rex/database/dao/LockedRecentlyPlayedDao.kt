package xyz.mpv.rex.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import xyz.mpv.rex.database.entities.LockedRecentlyPlayedEntity

@Dao
interface LockedRecentlyPlayedDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: LockedRecentlyPlayedEntity)

  @Query("SELECT * FROM locked_recently_played ORDER BY timestamp DESC")
  fun observeAll(): Flow<List<LockedRecentlyPlayedEntity>>

  @Query("SELECT * FROM locked_recently_played ORDER BY timestamp DESC LIMIT :limit")
  suspend fun getRecent(limit: Int = 50): List<LockedRecentlyPlayedEntity>

  @Query("DELETE FROM locked_recently_played WHERE vaultPath = :vaultPath")
  suspend fun deleteByVaultPath(vaultPath: String)

  @Query("DELETE FROM locked_recently_played")
  suspend fun clearAll()
}
