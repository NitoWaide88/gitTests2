package com.example.vmusic.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "songs")
public class Song {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public String artist;
    public String album;
    public String path;
    public long duration;
    public String uri;

    public Song() {} // Construtor vazio para o Room

    // Construtor para facilitar criação
    public Song(String title, String artist, String album, String path, long duration, String uri) {
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.path = path;
        this.duration = duration;
        this.uri = uri;
    }
}