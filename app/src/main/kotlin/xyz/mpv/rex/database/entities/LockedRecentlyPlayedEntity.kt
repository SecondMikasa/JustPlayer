package xyz.mpv.rex.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "locked_recently_played")
data class LockedRecentlyPlayedEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val mediaId: Long,
  val vaultPath: String,
  val displayName: String,
  val isAudio: Boolean = false,
  val duration: Long = 0,
  val lastPosition: Long = 0,
  val timestamp: Long = System.currentTimeMillis(),
)
