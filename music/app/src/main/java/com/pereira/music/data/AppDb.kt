package com.pereira.music.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(indices = [Index("trackKey"), Index("playedAt")])
data class PlayEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackKey: String,
    val mediaId: String,
    val title: String,
    val artist: String,
    val playedAt: Long,
)

@Entity
data class Favorite(@PrimaryKey val trackKey: String, val addedAt: Long)

@Entity
data class Playlist(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val createdAt: Long)

@Entity(primaryKeys = ["playlistId", "position"])
data class PlaylistItem(
    val playlistId: Long,
    /** A ordem e um campo, nunca derivada da insercao: ordem e parte da playlist. */
    val position: Int,
    val trackKey: String,
    val title: String,
    val artist: String,
)

/** Scrobble feito sem rede: fica aqui ate conseguir enviar. */
@Entity
data class PendingScrobble(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val artist: String,
    val title: String,
    val album: String,
    val durationSec: Int,
    val timestampSec: Long,
)

@Entity
data class DownloadRecord(
    @PrimaryKey val id: String,
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnail: String,
    val status: String,
    val path: String?,
    val error: String?,
    val createdAt: Long,
)

data class PlayCount(val trackKey: String, val plays: Int, val lastPlayed: Long)

@Dao
interface MusicDao {
    @Insert suspend fun insertPlay(e: PlayEvent)

    @Query("SELECT trackKey, COUNT(*) AS plays, MAX(playedAt) AS lastPlayed FROM PlayEvent GROUP BY trackKey")
    fun playCounts(): Flow<List<PlayCount>>

    @Query("SELECT * FROM PlayEvent ORDER BY playedAt DESC LIMIT :limit")
    fun history(limit: Int): Flow<List<PlayEvent>>

    @Query("UPDATE PlayEvent SET trackKey = :newKey WHERE trackKey = :oldKey")
    suspend fun rekeyPlays(oldKey: String, newKey: String)

    @Query("SELECT * FROM Favorite") fun favorites(): Flow<List<Favorite>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addFavorite(f: Favorite)
    @Query("DELETE FROM Favorite WHERE trackKey = :key") suspend fun removeFavorite(key: String)
    @Query("UPDATE OR IGNORE Favorite SET trackKey = :newKey WHERE trackKey = :oldKey")
    suspend fun rekeyFavorite(oldKey: String, newKey: String)

    @Query("SELECT * FROM Playlist ORDER BY name") fun playlists(): Flow<List<Playlist>>
    @Insert suspend fun insertPlaylist(p: Playlist): Long
    @Query("DELETE FROM Playlist WHERE id = :id") suspend fun deletePlaylist(id: Long)
    @Query("DELETE FROM PlaylistItem WHERE playlistId = :id") suspend fun clearPlaylist(id: Long)
    @Query("SELECT * FROM PlaylistItem WHERE playlistId = :id ORDER BY position") fun playlistItems(id: Long): Flow<List<PlaylistItem>>
    @Query("SELECT * FROM PlaylistItem ORDER BY playlistId, position") fun allPlaylistItems(): Flow<List<PlaylistItem>>
    @Query("SELECT COALESCE(MAX(position), -1) FROM PlaylistItem WHERE playlistId = :id") suspend fun lastPosition(id: Long): Int
    @Insert suspend fun insertItems(items: List<PlaylistItem>)

    @Transaction
    suspend fun replacePlaylist(id: Long, items: List<PlaylistItem>) {
        // numa transacao: app fechado no meio nao pode deixar a playlist vazia
        clearPlaylist(id); insertItems(items)
    }

    @Insert suspend fun addPending(s: PendingScrobble)
    @Query("SELECT * FROM PendingScrobble ORDER BY timestampSec LIMIT 50") suspend fun pending(): List<PendingScrobble>
    @Query("DELETE FROM PendingScrobble WHERE id IN (:ids)") suspend fun deletePending(ids: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertDownload(d: DownloadRecord)
    @Query("SELECT * FROM DownloadRecord ORDER BY createdAt DESC LIMIT 200") fun downloads(): Flow<List<DownloadRecord>>
    @Query("DELETE FROM DownloadRecord WHERE status != 'running' AND status != 'queued'") suspend fun clearFinishedDownloads()
}

@Database(
    entities = [PlayEvent::class, Favorite::class, Playlist::class, PlaylistItem::class, PendingScrobble::class, DownloadRecord::class],
    version = 1,
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): MusicDao

    companion object {
        // sem migracao destrutiva: historico, favorito e playlist o usuario criou
        fun build(context: Context): AppDb =
            Room.databaseBuilder(context, AppDb::class.java, "music.db").build()
    }
}
