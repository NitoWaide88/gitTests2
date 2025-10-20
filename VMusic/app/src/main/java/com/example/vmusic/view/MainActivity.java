package com.example.vmusic.view;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vmusic.R;
import com.example.vmusic.adapter.SongAdapter;
import com.example.vmusic.model.Song;
import com.example.vmusic.presenter.Presenter;
import com.example.vmusic.utils.ACRCloudHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements ContratoView, SongAdapter.OnSongInteractionListener, ACRCloudHelper.RecognitionListener {

    private Presenter presenter;
    private SongAdapter songAdapter;
    private List<Song> todasAsMusicas = new ArrayList<>();

    private ImageView albumArt;
    private TextView songTitle, textArtist, tvCurrentTime, tvTotalTime;
    private SeekBar seekBar;
    private ImageButton btnPlay, btnShuffle, btnRepeat, btnNext, btnPrevious;
    private RecyclerView recyclerSongs;
    private Toolbar toolbar;

    private static final int REQUEST_CODE_PERMISSIONS = 100;
    private static final int REQUEST_CODE_BIBLIOTECA = 101;
    private static final int REQUEST_CODE_PLAYLISTS = 102;
    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 103;

    // Variáveis para controle da animação
    private RotateAnimation rotateAnimation;
    private boolean isRotating = false;

    // Variáveis para controle da busca
    private SearchView searchView;
    private boolean isSearchActive = false;

    // Variáveis para ACRCloud
    private ACRCloudHelper acrCloudHelper;
    private MenuItem recognizeMenuItem;
    private boolean isRecognizing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inicializarViews();
        configurarToolbar();
        configurarAnimacao();
        configurarRecyclerView();
        configurarClickListeners();
        configurarSeekBar();

        // Inicializar ACRCloudHelper
        acrCloudHelper = new ACRCloudHelper(this, this);

        presenter = new Presenter(this, this);
        verificarPermissoes();
    }

    private void inicializarViews() {
        toolbar = findViewById(R.id.toolbar);
        albumArt = findViewById(R.id.album_art);
        songTitle = findViewById(R.id.song_title);
        textArtist = findViewById(R.id.textArtist);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalTime = findViewById(R.id.tv_total_time);
        seekBar = findViewById(R.id.seekBar);
        btnPlay = findViewById(R.id.btnPlay);
        btnShuffle = findViewById(R.id.btnShuffle);
        btnRepeat = findViewById(R.id.btnRepeat);
        btnNext = findViewById(R.id.btnNext);
        btnPrevious = findViewById(R.id.btnPrev);
        recyclerSongs = findViewById(R.id.recyclerSongs);
    }

    private void configurarToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("VMusic");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        // Configurar a busca
        MenuItem searchItem = menu.findItem(R.id.action_search);
        searchView = (SearchView) searchItem.getActionView();

        // Configurar o item de reconhecimento
        recognizeMenuItem = menu.findItem(R.id.action_recognize);

        if (searchView != null) {
            searchView.setQueryHint("Buscar músicas...");
            searchView.setMaxWidth(Integer.MAX_VALUE);

            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    if (newText.isEmpty()) {
                        isSearchActive = false;
                        if (songAdapter != null) {
                            songAdapter.restoreFullList();
                        }
                    } else {
                        isSearchActive = true;
                        if (songAdapter != null) {
                            songAdapter.getFilter().filter(newText);
                        }
                    }
                    return true;
                }
            });
        }

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_biblioteca) {
            Intent intent = new Intent(this, BibliotecaActivity.class);
            startActivityForResult(intent, REQUEST_CODE_BIBLIOTECA);
            return true;
        } else if (id == R.id.action_playlists) {
            try {
                Intent intent = new Intent(this, Class.forName("com.example.vmusic.view.PlaylistsActivity"));
                startActivityForResult(intent, REQUEST_CODE_PLAYLISTS);
            } catch (ClassNotFoundException e) {
                Toast.makeText(this, "PlaylistsActivity não encontrada", Toast.LENGTH_SHORT).show();
            }
            return true;
        } else if (id == R.id.action_recognize) {
            verificarPermissaoAudioEIniciarReconhecimento();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void verificarPermissaoAudioEIniciarReconhecimento() {
        if (isRecognizing) {
            Toast.makeText(this, "Já está reconhecendo música...", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_RECORD_AUDIO_PERMISSION);
        } else {
            iniciarReconhecimentoACR();
        }
    }

    private void configurarAnimacao() {
        rotateAnimation = new RotateAnimation(
                0, 360,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
        );
        rotateAnimation.setDuration(3000);
        rotateAnimation.setRepeatCount(Animation.INFINITE);
        rotateAnimation.setInterpolator(new LinearInterpolator());
        rotateAnimation.setRepeatMode(Animation.RESTART);
    }

    private void iniciarRotacao() {
        if (!isRotating) {
            albumArt.startAnimation(rotateAnimation);
            isRotating = true;
        }
    }

    private void pararRotacao() {
        if (isRotating) {
            albumArt.clearAnimation();
            isRotating = false;
        }
    }

    private void configurarRecyclerView() {
        recyclerSongs.setLayoutManager(new LinearLayoutManager(this));
        songAdapter = new SongAdapter(new ArrayList<>(), this, this);
        recyclerSongs.setAdapter(songAdapter);
    }

    private void configurarClickListeners() {
        btnPlay.setOnClickListener(v -> presenter.tocarOuPausar());
        btnNext.setOnClickListener(v -> presenter.proximaMusica());
        btnPrevious.setOnClickListener(v -> presenter.musicaAnterior());

        btnShuffle.setOnClickListener(v ->
                Toast.makeText(this, "🔀 Embaralhar - Em breve!", Toast.LENGTH_SHORT).show());

        btnRepeat.setOnClickListener(v ->
                Toast.makeText(this, "🔁 Repetir - Em breve!", Toast.LENGTH_SHORT).show());
    }

    private void configurarSeekBar() {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    tvCurrentTime.setText(formatarTempo(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                presenter.avancarPara(seekBar.getProgress());
            }
        });
    }

    private void verificarPermissoes() {
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ?
                Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, REQUEST_CODE_PERMISSIONS);
        } else {
            presenter.carregarMusicasIniciais();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        switch (requestCode) {
            case REQUEST_CODE_PERMISSIONS:
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    presenter.carregarMusicasIniciais();
                } else {
                    Toast.makeText(this, "Permissão de armazenamento negada", Toast.LENGTH_SHORT).show();
                }
                break;

            case REQUEST_RECORD_AUDIO_PERMISSION:
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    iniciarReconhecimentoACR();
                } else {
                    Toast.makeText(this, "Permissão de microfone negada", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }

    // Métodos para controle do reconhecimento ACRCloud
    private void iniciarProcessoReconhecimento() {
        isRecognizing = true;

        runOnUiThread(() -> {
            if (recognizeMenuItem != null) {
                recognizeMenuItem.setEnabled(false);
            }

            Toast.makeText(this, "🎵 Ouvindo... Mantenha o ambiente silencioso", Toast.LENGTH_LONG).show();
        });

        if (acrCloudHelper != null) {
            acrCloudHelper.startRecognition();
        }
    }

    private void resetarEstadoReconhecimento() {
        isRecognizing = false;
        runOnUiThread(() -> {
            if (recognizeMenuItem != null) {
                recognizeMenuItem.setEnabled(true);
            }
        });
    }

    // Implementação ACRCloudHelper.RecognitionListener
    @Override
    public void onRecognitionSuccess(String title, String artist, String album, String coverUrl) {
        Log.d("ACRCloud", "Música reconhecida: " + title + " - " + artist);

        runOnUiThread(() -> {
            resetarEstadoReconhecimento();
            atualizarUIComMusicaReconhecida(title, artist, album, coverUrl);

            String message = "✅ Identificado: " + title + " - " + artist;
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        });
    }

    @Override
    public void onRecognitionError(String error) {
        Log.e("ACRCloud", "Erro no reconhecimento: " + error);

        runOnUiThread(() -> {
            resetarEstadoReconhecimento();
            Toast.makeText(this, "❌ Erro: " + error, Toast.LENGTH_LONG).show();
        });
    }

    @Override
    public void onRecognitionNoResult() {
        Log.d("ACRCloud", "Nenhuma música identificada");

        runOnUiThread(() -> {
            resetarEstadoReconhecimento();
            Toast.makeText(this, "🔍 Nenhuma música identificada", Toast.LENGTH_LONG).show();
        });
    }

    private void atualizarUIComMusicaReconhecida(String title, String artist, String album, String coverUrl) {
        if (songTitle != null) {
            songTitle.setText(title);
        }
        if (textArtist != null) {
            textArtist.setText(artist);
        }

        adicionarMusicaReconhecidaALista(title, artist, album);
    }

    private void adicionarMusicaReconhecidaALista(String title, String artist, String album) {
        Song musicaReconhecida = new Song();
        musicaReconhecida.title = title;
        musicaReconhecida.artist = artist;
        musicaReconhecida.album = album;
        musicaReconhecida.duration = 0;

        todasAsMusicas.add(0, musicaReconhecida);

        runOnUiThread(() -> {
            if (songAdapter != null) {
                songAdapter.updateSongs(todasAsMusicas);
            }
        });
    }

    //region Implementação ContratoView
    @Override
    public void onServiceReady() {
        if (presenter != null) presenter.carregarMusicasIniciais();
    }

    @Override
    public void atualizarListaMusicas(List<Song> musicas) {
        this.todasAsMusicas = musicas;
        runOnUiThread(() -> {
            if (!isSearchActive) {
                songAdapter.updateSongs(musicas);
            }
        });
    }

    @Override
    public void musicaMudou(Song song) {
        runOnUiThread(() -> {
            if (song != null) {
                songTitle.setText(song.title);
                textArtist.setText(song.artist);
                if (isRotating) {
                    pararRotacao();
                    iniciarRotacao();
                }
            }
        });
    }

    @Override
    public void atualizarProgresso(long pos, long dur) {
        runOnUiThread(() -> {
            if (dur > 0) {
                seekBar.setMax((int) dur);
                seekBar.setProgress((int) pos);
                tvCurrentTime.setText(formatarTempo(pos));
                tvTotalTime.setText(formatarTempo(dur));
            }
        });
    }

    @Override
    public void estadoReproducaoMudou(boolean isPlaying) {
        runOnUiThread(() -> {
            btnPlay.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
            if (isPlaying) {
                iniciarRotacao();
            } else {
                pararRotacao();
            }
        });
    }

    @Override
    public void modoEmbaralharMudou(boolean isEnabled) {
        runOnUiThread(() -> btnShuffle.setAlpha(isEnabled ? 1.0f : 0.5f));
    }

    @Override
    public void modoRepetirMudou(int repeatMode) {
        runOnUiThread(() -> btnRepeat.setAlpha(repeatMode == 0 ? 0.5f : 1.0f));
    }

    @Override
    public void mensagemErro(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
    }

    @Override
    public void pedirPermissaoGravacaoAudio() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                REQUEST_RECORD_AUDIO_PERMISSION);
    }

    @Override
    public void iniciarReconhecimentoACR() {
        iniciarProcessoReconhecimento();
    }

    @Override
    public void mostrarResultadoReconhecimento(String title, String artist, String album) {
        runOnUiThread(() -> {
            Toast.makeText(this, "Reconhecido: " + title + " - " + artist, Toast.LENGTH_LONG).show();
            if (songTitle != null) songTitle.setText(title);
            if (textArtist != null) textArtist.setText(artist);
        });
    }

    @Override
    public void mensagemInformativa(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }
    //endregion

    @Override
    public void onSongClicked(Song song, int position) {
        if (presenter != null) {
            int realPosition = todasAsMusicas.indexOf(song);
            if (realPosition == -1) realPosition = position;
            presenter.tocarTodasAsMusicasNaPosicao(realPosition);
        }
    }

    @Override
    public void onAddToPlaylistClicked(Song song) {
        Intent intent = new Intent(this, BibliotecaActivity.class);
        startActivity(intent);
    }

    private String formatarTempo(long ms) {
        long min = (ms / 1000) / 60;
        long sec = (ms / 1000) % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", min, sec);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (presenter != null) {
            presenter.onActivityIsVisible();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && presenter != null) {
            if (requestCode == REQUEST_CODE_BIBLIOTECA) {
                int pos = data.getIntExtra("POSICAO_MUSICA_TOCAR", -1);
                if (pos != -1) presenter.tocarTodasAsMusicasNaPosicao(pos);
            } else if (requestCode == REQUEST_CODE_PLAYLISTS) {
                if ("TOCAR_PLAYLIST".equals(data.getAction())) {
                    long pId = data.getLongExtra("PLAYLIST_ID", -1);
                    if (pId != -1) presenter.tocarPlaylistNaPosicao(pId, 0);
                }
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pararRotacao();
        if (acrCloudHelper != null) {
            acrCloudHelper.stopRecognition();
        }
        if (presenter != null) {
            presenter.aoDestruir();
        }
    }
}