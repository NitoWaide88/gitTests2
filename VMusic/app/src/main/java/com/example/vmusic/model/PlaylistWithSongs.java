package com.example.vmusic.model;

import androidx.room.Embedded;
import androidx.room.Junction;
import androidx.room.Relation;

import java.util.List;

public class PlaylistWithSongs {
    @Embedded
    public Playlist playlist;

    @Relation(
            parentColumn = "id",
            entity = Song.class,
            entityColumn = "id",
            associateBy = @Junction(
                    value = PlaylistSong.class,
                    parentColumn = "playlistId",
                    entityColumn = "songId"
            )
    )
    public List<Song> songs;

    // Construtor vazio
    public PlaylistWithSongs() {}

    // Construtor com parâmetros
    public PlaylistWithSongs(Playlist playlist, List<Song> songs) {
        this.playlist = playlist;
        this.songs = songs;
    }

    // Getters e Setters
    public Playlist getPlaylist() {
        return playlist;
    }

    public void setPlaylist(Playlist playlist) {
        this.playlist = playlist;
    }

    public List<Song> getSongs() {
        return songs;
    }

    public void setSongs(List<Song> songs) {
        this.songs = songs;
    }

    // Método útil para obter a quantidade de músicas
    public int getSongCount() {
        return songs != null ? songs.size() : 0;
    }

    // Método para verificar se a playlist está vazia
    public boolean isEmpty() {
        return songs == null || songs.isEmpty();
    }

    @Override
    public String toString() {
        return "PlaylistWithSongs{" +
                "playlist=" + playlist +
                ", songs=" + (songs != null ? songs.size() : 0) +
                '}';
    }
}