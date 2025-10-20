package com.example.vmusic.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vmusic.R;
import com.example.vmusic.adapter.SongAdapter;
import com.example.vmusic.model.Song;
import com.example.vmusic.repositorio.MusicRepository;

import java.util.ArrayList;
import java.util.List;

public class PlaylistSongsActivity extends AppCompatActivity implements SongAdapter.OnSongInteractionListener {

    private MusicRepository repositorio;
    private SongAdapter songAdapter;
    private long playlistId;
    private List<Song> musicasDaPlaylist = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist_songs);

        playlistId = getIntent().getLongExtra("PLAYLIST_ID", -1);
        String playlistName = getIntent().getStringExtra("PLAYLIST_NAME");

        Toolbar toolbar = findViewById(R.id.toolbar_playlist_songs);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(playlistName != null ? playlistName : "Músicas");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repositorio = new MusicRepository(this);
        RecyclerView recyclerView = findViewById(R.id.recycler_playlist_songs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        songAdapter = new SongAdapter(new ArrayList<>(), this);
        recyclerView.setAdapter(songAdapter);

        if (playlistId == -1) {
            Toast.makeText(this, "Erro: ID da playlist inválido.", Toast.LENGTH_LONG).show();
            finish();
        } else {
            carregarMusicasDaPlaylist();
        }
    }

    private void carregarMusicasDaPlaylist() {
        repositorio.obterMusicasDaPlaylist(playlistId, new MusicRepository.RepositoryCallback<List<Song>>() {
            @Override
            public void onComplete(List<Song> songs) {
                if (songs != null && !songs.isEmpty()) {
                    musicasDaPlaylist = songs;
                    songAdapter.updateSongs(songs);
                } else {
                    Toast.makeText(PlaylistSongsActivity.this, "Esta playlist está vazia.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(PlaylistSongsActivity.this, "Erro ao carregar músicas.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onSongClicked(Song song, int position) {
        int realPosition = musicasDaPlaylist.indexOf(song);
        if (realPosition == -1) realPosition = position;

        Intent resultIntent = new Intent();
        resultIntent.setAction("TOCAR_PLAYLIST");
        resultIntent.putExtra("PLAYLIST_ID", playlistId);
        resultIntent.putExtra("SONG_POSITION", realPosition);

        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    public void onAddToPlaylistClicked(Song song) {
        Toast.makeText(this, "Ação não disponível aqui.", Toast.LENGTH_SHORT).show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}