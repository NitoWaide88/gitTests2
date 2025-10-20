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
import com.example.vmusic.adapter.PlaylistAdapter;
import com.example.vmusic.model.Playlist;
import com.example.vmusic.repositorio.MusicRepository;

import java.util.ArrayList;
import java.util.List;

public class PlaylistsActivity extends AppCompatActivity implements PlaylistAdapter.OnPlaylistClickListener {

    private MusicRepository repositorio;
    private PlaylistAdapter adapter;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlists);

        Toolbar toolbar = findViewById(R.id.toolbar_playlists);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repositorio = new MusicRepository(this);
        recyclerView = findViewById(R.id.recycler_playlists);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new PlaylistAdapter(new ArrayList<>(), this);
        recyclerView.setAdapter(adapter);

        carregarPlaylists();
    }

    private void carregarPlaylists() {
        repositorio.obterTodasAsPlaylists(new MusicRepository.RepositoryCallback<List<Playlist>>() {
            @Override
            public void onComplete(List<Playlist> playlists) {
                if (playlists != null && !playlists.isEmpty()) {
                    adapter.updatePlaylists(playlists);
                } else {
                    Toast.makeText(PlaylistsActivity.this, "Nenhuma playlist encontrada.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(PlaylistsActivity.this, "Erro ao carregar playlists.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onPlaylistClick(Playlist playlist) {
        Intent resultIntent = new Intent();
        resultIntent.setAction("TOCAR_PLAYLIST");
        resultIntent.putExtra("PLAYLIST_ID", playlist.id);
        setResult(RESULT_OK, resultIntent);
        finish();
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