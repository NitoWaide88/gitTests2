package com.example.vmusic.view;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vmusic.R;
import com.example.vmusic.adapter.SongAdapter;
import com.example.vmusic.model.Playlist;
import com.example.vmusic.model.Song;
import com.example.vmusic.repositorio.MusicRepository;

import java.util.ArrayList;
import java.util.List;

public class BibliotecaActivity extends AppCompatActivity implements SongAdapter.OnSongInteractionListener {

    private RecyclerView recyclerMusicas;
    private SongAdapter songAdapter;
    private MusicRepository repositorio;
    private List<Song> todasAsMusicas = new ArrayList<>();

    private static final int REQUEST_CODE_RECORD_AUDIO_LIB = 201;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_biblioteca);

        inicializarViews();
        configurarRecyclerView();
        carregarTodasAsMusicas();

        findViewById(R.id.fab_create_playlist).setOnClickListener(v -> mostrarDialogoCriarPlaylist());
    }

    private void inicializarViews() {
        recyclerMusicas = findViewById(R.id.recycler_songs);
    }

    private void configurarRecyclerView() {
        recyclerMusicas.setLayoutManager(new LinearLayoutManager(this));
        songAdapter = new SongAdapter(new ArrayList<>(), this);
        recyclerMusicas.setAdapter(songAdapter);
    }

    private void carregarTodasAsMusicas() {
        repositorio = new MusicRepository(this);
        repositorio.obterTodasAsMusicas(new MusicRepository.RepositoryCallback<List<Song>>() {
            @Override
            public void onComplete(List<Song> songs) {
                todasAsMusicas = songs;
                songAdapter.updateSongs(songs);
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(BibliotecaActivity.this, "Erro ao carregar músicas.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onSongClicked(Song song, int position) {
        int realPos = todasAsMusicas.indexOf(song);
        if (realPos != -1) {
            Intent result = new Intent();
            result.putExtra("POSICAO_MUSICA_TOCAR", realPos);
            setResult(RESULT_OK, result);
            finish();
        } else {
            Toast.makeText(this, "Erro ao encontrar a música.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onAddToPlaylistClicked(Song song) {
        mostrarDialogoAdicionarNaPlaylist(song);
    }

    private void mostrarDialogoCriarPlaylist() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Nova Playlist");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("Nome da Playlist");
        builder.setView(input);

        builder.setPositiveButton("Criar", (dialog, which) -> {
            String nome = input.getText().toString().trim();
            if (!nome.isEmpty()) {
                repositorio.criarPlaylist(nome, new MusicRepository.RepositoryCallback<Long>() {
                    @Override
                    public void onComplete(Long result) {
                        if (result > 0) {
                            Toast.makeText(BibliotecaActivity.this, "Playlist '" + nome + "' criada!", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        Toast.makeText(BibliotecaActivity.this, "Erro ao criar playlist.", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void mostrarDialogoAdicionarNaPlaylist(Song song) {
        repositorio.obterTodasAsPlaylists(new MusicRepository.RepositoryCallback<List<Playlist>>() {
            @Override
            public void onComplete(List<Playlist> playlists) {
                if (playlists == null || playlists.isEmpty()) {
                    Toast.makeText(BibliotecaActivity.this, "Nenhuma playlist encontrada. Crie uma primeiro.", Toast.LENGTH_LONG).show();
                    return;
                }
                String[] nomes = new String[playlists.size()];
                for (int i = 0; i < playlists.size(); i++) {
                    nomes[i] = playlists.get(i).name;
                }
                new AlertDialog.Builder(BibliotecaActivity.this)
                        .setTitle("Adicionar '" + song.title + "' à...")
                        .setItems(nomes, (dialog, which) -> {
                            Playlist playlistSelecionada = playlists.get(which);
                            repositorio.adicionarMusicaAPlaylist(song.id, playlistSelecionada.id, new MusicRepository.RepositoryCallback<Boolean>() {
                                @Override
                                public void onComplete(Boolean success) {
                                    String message = success ? "Adicionada a '" + playlistSelecionada.name + "'!" : "Música já existe nessa playlist.";
                                    Toast.makeText(BibliotecaActivity.this, message, Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onError(Exception e) {
                                    Toast.makeText(BibliotecaActivity.this, "Erro ao adicionar música.", Toast.LENGTH_SHORT).show();
                                }
                            });
                        })
                        .show();
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(BibliotecaActivity.this, "Erro ao carregar playlists.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_RECORD_AUDIO_LIB) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permissão concedida para reconhecimento
            } else {
                Toast.makeText(this, "Permissão de áudio é necessária para o reconhecimento.", Toast.LENGTH_LONG).show();
            }
        }
    }
}