package com.localbeats.player.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** Reserved id of the permanent, undeletable "Liked Songs" playlist. */
const val LIKED_PLAYLIST_ID = -1L
const val LIKED_PLAYLIST_NAME = "Liked Songs"

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val isSystemDefault: Boolean = false,
    val customCoverPath: String? = null
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("playlistId")]
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: Long,
    val orderIndex: Int
)

@Dao
abstract class PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    abstract fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, orderIndex")
    abstract fun observeEntries(): Flow<List<PlaylistSongEntity>>

    @Insert
    abstract suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPlaylistIgnore(playlist: PlaylistEntity): Long

    // The system playlist can never be renamed, deleted or get a cover (guarded in SQL too).
    @Query("UPDATE playlists SET name = :name WHERE id = :id AND isSystemDefault = 0")
    abstract suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id AND isSystemDefault = 0")
    abstract suspend fun deletePlaylist(id: Long)

    @Query("UPDATE playlists SET customCoverPath = :path WHERE id = :id AND isSystemDefault = 0")
    abstract suspend fun setCover(id: Long, path: String?)

    @Query("SELECT customCoverPath FROM playlists WHERE id = :id")
    abstract suspend fun getCover(id: Long): String?

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId")
    abstract suspend fun existingSongIds(playlistId: Long): List<Long>

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    abstract suspend fun maxIndex(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntry(entry: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    abstract suspend fun removeEntry(playlistId: Long, songId: Long)

    @Query("UPDATE playlist_songs SET orderIndex = :orderIndex WHERE playlistId = :playlistId AND songId = :songId")
    abstract suspend fun setOrder(playlistId: Long, songId: Long, orderIndex: Int)

    @Transaction
    open suspend fun addSong(playlistId: Long, songId: Long) {
        insertEntry(PlaylistSongEntity(playlistId, songId, maxIndex(playlistId) + 1))
    }

    /** Adds many songs in ONE transaction, skipping duplicates, with sequential orderIndex. Returns how many were added. */
    @Transaction
    open suspend fun addSongs(playlistId: Long, songIds: List<Long>): Int {
        val existing = existingSongIds(playlistId).toHashSet()
        var next = maxIndex(playlistId) + 1
        var added = 0
        for (id in songIds.distinct()) {
            if (id in existing) continue
            insertEntry(PlaylistSongEntity(playlistId, id, next++))
            added++
        }
        return added
    }

    /** Persists the exact new order of a playlist. */
    @Transaction
    open suspend fun reorder(playlistId: Long, orderedSongIds: List<Long>) {
        orderedSongIds.forEachIndexed { index, songId -> setOrder(playlistId, songId, index) }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE playlists ADD COLUMN isSystemDefault INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE playlists ADD COLUMN customCoverPath TEXT")
    }
}

@Database(
    entities = [PlaylistEntity::class, PlaylistSongEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): PlaylistDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "localbeats.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
