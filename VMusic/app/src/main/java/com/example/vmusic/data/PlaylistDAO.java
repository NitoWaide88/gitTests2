package com.example.vmusic.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Delete;
import androidx.room.Update;

import com.example.vmusic.model.Playlist;
import com.example.vmusic.model.PlaylistSong;
import com.example.vmusic.model.PlaylistWithSongs;
import com.example.vmusic.model.Song;

import java.util.List;

@Dao
public interface PlaylistDAO {

    // Operações com Playlists
    @Insert
    long insertPlaylist(Playlist playlist);

    @Update
    void updatePlaylist(Playlist playlist);

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    int deletePlaylist(long playlistId);

    @Query("SELECT * FROM playlists ORDER BY name ASC")
    List<Playlist> getAllPlaylists();

    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    Playlist getPlaylistById(long playlistId);

    @Query("SELECT * FROM playlists WHERE name = :name")
    Playlist getPlaylistByName(String name);

    // Operações com PlaylistSongs (relação entre playlists e músicas)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertSongIntoPlaylist(PlaylistSong playlistSong);

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    int removeSongFromPlaylist(long playlistId, long songId);

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    void removeAllSongsFromPlaylist(long playlistId);

    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    int isSongInPlaylist(long playlistId, long songId);

    // NOVO: Contagem de músicas na playlist
    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId")
    int getSongCountInPlaylist(long playlistId);

    // Consultas com Transactions para relações complexas
    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    PlaylistWithSongs getPlaylistWithSongs(long playlistId);

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY name ASC")
    List<PlaylistWithSongs> getAllPlaylistsWithSongs();

    @Query("SELECT s.* FROM songs s INNER JOIN playlist_songs ps ON s.id = ps.songId WHERE ps.playlistId = :playlistId ORDER BY s.title ASC")
    List<Song> getSongsInPlaylist(long playlistId);

    // Consultas para estatísticas
    @Query("SELECT COUNT(*) FROM playlists")
    int getPlaylistCount();

    @Query("SELECT COUNT(*) FROM playlist_songs")
    int getTotalPlaylistSongs();

    // Consulta para verificar se uma playlist existe
    @Query("SELECT COUNT(*) FROM playlists WHERE id = :playlistId")
    int playlistExists(long playlistId);

    // Consulta para obter playlists vazias
    @Query("SELECT p.* FROM playlists p LEFT JOIN playlist_songs ps ON p.id = ps.playlistId WHERE ps.playlistId IS NULL")
    List<Playlist> getEmptyPlaylists();

    // Consulta para obter playlists com mais músicas
    @Query("SELECT p.*, COUNT(ps.songId) as songCount FROM playlists p LEFT JOIN playlist_songs ps ON p.id = ps.playlistId GROUP BY p.id ORDER BY songCount DESC")
    List<Playlist> getPlaylistsBySongCount();

    // Busca de playlists por nome
    @Query("SELECT * FROM playlists WHERE name LIKE :query ORDER BY name ASC")
    List<Playlist> searchPlaylistsByName(String query);
}