package xyz.mpv.rex.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "locked_media")
data class LockedMediaEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val vaultPath: String,
  val originalPath: String,
  val displayName: String,
  val mediaType: String, // "video" or "audio"
  val duration: Long = 0,
  val fileSize: Long = 0,
  val width: Int = 0,
  val height: Int = 0,
  val mimeType: String = "",
  val artist: String = "",
  val album: String = "",
  val dateAdded: Long = System.currentTimeMillis(),
  val dateLocked: Long = System.currentTimeMillis(),
)
