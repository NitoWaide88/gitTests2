package com.example.vmusic.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.vmusic.model.Song;

import java.util.List;

@Dao
public interface SongDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Song song);

    @Query("SELECT * FROM songs ORDER BY title ASC")
    List<Song> getAllSongs();

    @Query("SELECT * FROM songs WHERE path = :path")
    Song getSongByPath(String path);

    @Query("SELECT * FROM songs WHERE id = :songId")
    Song getSongById(long songId);

    @Query("SELECT * FROM songs WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%'")
    List<Song> searchSongs(String query);

    @Query("DELETE FROM songs")
    void deleteAllSongs();
}