package com.example.vmusic.servico;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

import com.example.vmusic.App;
import com.example.vmusic.view.MainActivity;
import com.example.vmusic.R;
import com.example.vmusic.model.Song;

import java.util.ArrayList;
import java.util.List;

public class MusicService extends Service implements AudioManager.OnAudioFocusChangeListener {

    private final IBinder binder = new LocalBinder();
    private ExoPlayer player;
    private List<Song> currentPlaylist = new ArrayList<>();
    private MusicServiceCallback callback;
    private AudioManager audioManager;
    private final Handler seekBarHandler = new Handler(Looper.getMainLooper());
    private Runnable seekBarUpdateRunnable;
    private static final int NOTIFICATION_ID = 1;

    // Controles de estado
    private boolean isShuffleEnabled = false;
    private int repeatMode = 0; // 0: nenhum, 1: todas, 2: uma

    public interface MusicServiceCallback {
        void onMusicChanged(Song newSong);
        void onProgressUpdate(long currentPosition, long duration);
        void onPlaybackStateChanged(boolean isPlaying);
        void onShuffleModeChanged(boolean isEnabled);
        void onRepeatModeChanged(int repeatMode);
    }

    public class LocalBinder extends Binder {
        public MusicService getService() {
            return MusicService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        initializePlayer();
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        setupPlayerListener();
        Log.d("MusicService", "✅ Serviço criado e ExoPlayer inicializado.");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        Log.d("MusicService", "✅ Serviço vinculado à Activity");
        return binder;
    }

    // CORREÇÃO: Inicialização robusta do ExoPlayer
    private void initializePlayer() {
        try {
            // Configuração mais robusta do ExoPlayer para evitar "Invalid http content type"
            player = new ExoPlayer.Builder(this)
                    .setMediaSourceFactory(new DefaultMediaSourceFactory(this))
                    .build();

            // Configurar gerenciamento de áudio
            player.setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, true);
            player.setHandleAudioBecomingNoisy(true);

            Log.d("MusicService", "✅ ExoPlayer inicializado com sucesso");
        } catch (Exception e) {
            Log.e("MusicService", "❌ Erro ao inicializar ExoPlayer: " + e.getMessage());
            if (callback != null) {
                callback.onPlaybackStateChanged(false);
            }
        }
    }

    private void setupPlayerListener() {
        if (player == null) {
            Log.e("MusicService", "Player é null, não pode configurar listener");
            return;
        }

        player.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                Log.d("MusicService", "🎵 Estado de reprodução: " + (isPlaying ? "TOCANDO" : "PAUSADO"));
                if (callback != null) {
                    callback.onPlaybackStateChanged(isPlaying);
                }
                if (isPlaying) {
                    startSeekBarUpdate();
                } else {
                    stopSeekBarUpdate();
                }
                updateNotification();
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
                Song currentSong = getCurrentSong();
                Log.d("MusicService", "🔄 Transição de mídia para: " +
                        (currentSong != null ? currentSong.title : "null"));

                if (currentSong != null && callback != null) {
                    callback.onMusicChanged(currentSong);
                }
                updateNotification();
            }

            @Override
            public void onPlayerError(androidx.media3.common.PlaybackException error) {
                Log.e("MusicService", "❌ Erro no player: " + error.getMessage());
                if (callback != null) {
                    callback.onPlaybackStateChanged(false);
                }

                // Tentar próxima música em caso de erro
                if (player.hasNextMediaItem()) {
                    Log.d("MusicService", "Tentando próxima música devido ao erro");
                    player.seekToNextMediaItem();
                }
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                String state;
                switch (playbackState) {
                    case Player.STATE_IDLE: state = "IDLE"; break;
                    case Player.STATE_BUFFERING: state = "BUFFERING"; break;
                    case Player.STATE_READY: state = "READY"; break;
                    case Player.STATE_ENDED: state = "ENDED"; break;
                    default: state = "UNKNOWN";
                }
                Log.d("MusicService", "📊 Estado do player: " + state);

                // Se a música terminou, verificar modo repetir
                if (playbackState == Player.STATE_ENDED) {
                    handlePlaybackEnded();
                }
            }
        });
    }

    private void handlePlaybackEnded() {
        Log.d("MusicService", "🎵 Reprodução terminada, verificando modo repetir: " + repeatMode);

        if (repeatMode == 2) { // Repetir uma música
            player.seekTo(0);
            player.setPlayWhenReady(true);
        } else if (repeatMode == 1 || player.hasNextMediaItem()) { // Repetir todas ou próxima
            if (!player.hasNextMediaItem() && repeatMode == 1) {
                player.seekTo(0, 0); // Voltar ao início da playlist
            }
            player.setPlayWhenReady(true);
        }
    }

    public void setPlaylist(List<Song> songs) {
        Log.d("MusicService", "📝 Definindo playlist com " + (songs != null ? songs.size() : 0) + " músicas");

        if (songs == null || songs.isEmpty()) {
            Log.w("MusicService", "⚠️ Playlist vazia ou nula");
            return;
        }

        this.currentPlaylist = new ArrayList<>(songs);

        if (player == null) {
            Log.e("MusicService", "❌ Player não inicializado");
            return;
        }

        try {
            player.clearMediaItems();

            for (int i = 0; i < songs.size(); i++) {
                Song song = songs.get(i);
                if (song.uri != null && !song.uri.isEmpty()) {
                    MediaItem mediaItem = MediaItem.fromUri(Uri.parse(song.uri));
                    player.addMediaItem(mediaItem);
                    Log.d("MusicService", "➕ Adicionada música " + i + ": " + song.title);
                } else {
                    Log.w("MusicService", "⚠️ Música '" + song.title + "' tem URI inválida. Pulando.");
                }
            }

            player.prepare();
            Log.d("MusicService", "✅ Playlist configurada com sucesso");

        } catch (Exception e) {
            Log.e("MusicService", "❌ Erro ao configurar playlist: " + e.getMessage());
        }
    }

    public void playSongAtIndex(int index) {
        Log.d("MusicService", "🎯 Solicitado tocar índice: " + index);

        if (index < 0 || index >= currentPlaylist.size()) {
            Log.e("MusicService", "❌ Índice inválido: " + index + ", tamanho da playlist: " + currentPlaylist.size());
            return;
        }

        if (player == null) {
            Log.e("MusicService", "❌ Player não inicializado");
            return;
        }

        if (!requestAudioFocus()) {
            Log.e("MusicService", "❌ Foco de áudio não concedido");
            return;
        }

        try {
            Song song = currentPlaylist.get(index);
            Log.d("MusicService", "▶️ Tocando: " + song.title + " - " + song.artist);

            player.seekTo(index, 0);
            player.setPlayWhenReady(true);

            // Notificar mudança imediatamente
            if (callback != null) {
                callback.onMusicChanged(song);
            }

        } catch (Exception e) {
            Log.e("MusicService", "❌ Erro ao reproduzir música: " + e.getMessage());
        }
    }

    public void playOrPause() {
        if (player == null) {
            Log.e("MusicService", "❌ Player não inicializado para play/pause");
            return;
        }

        if (player.isPlaying()) {
            Log.d("MusicService", "⏸️ Pausando reprodução");
            player.pause();
        } else {
            Log.d("MusicService", "▶️ Retomando reprodução");
            if (requestAudioFocus()) {
                player.play();
            }
        }
    }

    public void nextSong() {
        if (player == null) {
            Log.e("MusicService", "❌ Player não inicializado para próxima música");
            return;
        }

        if (player.hasNextMediaItem()) {
            Log.d("MusicService", "⏭️ Próxima música");
            player.seekToNextMediaItem();
        } else if (repeatMode == 1) { // Repetir todas - voltar ao início
            Log.d("MusicService", "🔁 Voltando ao início da playlist (modo repetir)");
            player.seekTo(0, 0);
        } else {
            Log.d("MusicService", "ℹ️ Última música da playlist");
        }
    }

    public void prevSong() {
        if (player == null) {
            Log.e("MusicService", "❌ Player não inicializado para música anterior");
            return;
        }

        if (player.hasPreviousMediaItem()) {
            Log.d("MusicService", "⏮️ Música anterior");
            player.seekToPreviousMediaItem();
        } else {
            Log.d("MusicService", "ℹ️ Primeira música da playlist");
        }
    }

    public void seekTo(long position) {
        if (player != null) {
            player.seekTo(position);
            Log.d("MusicService", "🔍 Seek para: " + position + "ms");
        }
    }

    // NOVOS MÉTODOS PARA CONTROLES ADICIONAIS
    public void toggleShuffle() {
        isShuffleEnabled = !isShuffleEnabled;
        Log.d("MusicService", "🔀 Modo embaralhar: " + (isShuffleEnabled ? "ATIVADO" : "DESATIVADO"));

        if (player != null) {
            player.setShuffleModeEnabled(isShuffleEnabled);
        }

        if (callback != null) {
            callback.onShuffleModeChanged(isShuffleEnabled);
        }
    }

    public void toggleRepeat() {
        repeatMode = (repeatMode + 1) % 3; // Cicla entre 0, 1, 2
        String[] modes = {"NENHUM", "TODAS", "UMA"};
        Log.d("MusicService", "🔁 Modo repetir: " + modes[repeatMode]);

        if (player != null) {
            player.setRepeatMode(repeatMode == 2 ? Player.REPEAT_MODE_ONE :
                    repeatMode == 1 ? Player.REPEAT_MODE_ALL : Player.REPEAT_MODE_OFF);
        }

        if (callback != null) {
            callback.onRepeatModeChanged(repeatMode);
        }
    }

    public boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public Song getCurrentSong() {
        if (player == null) {
            return null;
        }

        int index = player.getCurrentMediaItemIndex();
        if (index >= 0 && index < currentPlaylist.size()) {
            return currentPlaylist.get(index);
        }
        return null;
    }

    public void iniciarModoForeground() {
        Song currentSong = getCurrentSong();
        if (currentSong != null) {
            Notification notification = createNotification(currentSong);
            startForeground(NOTIFICATION_ID, notification);
            Log.d("MusicService", "📱 Serviço iniciado em primeiro plano");
        } else {
            Log.w("MusicService", "⚠️ Nenhuma música atual para modo foreground");
        }
    }

    private void updateNotification() {
        Song currentSong = getCurrentSong();
        if (currentSong != null) {
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.notify(NOTIFICATION_ID, createNotification(currentSong));
            }
        }
    }

    public void setCallback(MusicServiceCallback callback) {
        this.callback = callback;
        Log.d("MusicService", "✅ Callback definido");
    }

    private boolean requestAudioFocus() {
        int result = audioManager.requestAudioFocus(
                this,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
        );
        boolean granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        Log.d("MusicService", "🎧 Foco de áudio: " + (granted ? "CONCEDIDO" : "NEGADO"));
        return granted;
    }

    private void abandonAudioFocus() {
        audioManager.abandonAudioFocus(this);
        Log.d("MusicService", "🎧 Foco de áudio abandonado");
    }

    @Override
    public void onAudioFocusChange(int focusChange) {
        String focusChangeStr;
        switch (focusChange) {
            case AudioManager.AUDIOFOCUS_GAIN: focusChangeStr = "GAIN"; break;
            case AudioManager.AUDIOFOCUS_LOSS: focusChangeStr = "LOSS"; break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT: focusChangeStr = "LOSS_TRANSIENT"; break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK: focusChangeStr = "LOSS_TRANSIENT_CAN_DUCK"; break;
            default: focusChangeStr = "UNKNOWN";
        }
        Log.d("MusicService", "🎧 Mudança de foco de áudio: " + focusChangeStr);

        if (player == null) return;

        switch (focusChange) {
            case AudioManager.AUDIOFOCUS_LOSS:
                if (player.isPlaying()) player.pause();
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                if (player.isPlaying()) player.pause();
                break;
            case AudioManager.AUDIOFOCUS_GAIN:
                player.setVolume(1.0f);
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                player.setVolume(0.2f);
                break;
        }
    }

    private void startSeekBarUpdate() {
        stopSeekBarUpdate();
        seekBarUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                if (player != null && player.isPlaying() && callback != null) {
                    long position = player.getCurrentPosition();
                    long duration = player.getDuration();
                    callback.onProgressUpdate(position, duration);
                    seekBarHandler.postDelayed(this, 500); // Atualizar a cada 500ms
                }
            }
        };
        seekBarHandler.post(seekBarUpdateRunnable);
    }

    private void stopSeekBarUpdate() {
        if (seekBarUpdateRunnable != null) {
            seekBarHandler.removeCallbacks(seekBarUpdateRunnable);
            seekBarUpdateRunnable = null;
        }
    }

    private Notification createNotification(Song song) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Ações da notificação - CORREÇÃO AQUI
        Intent playPauseIntent = new Intent(this, MusicService.class);
        playPauseIntent.setAction("TOGGLE_PLAYBACK");
        PendingIntent playPausePending = PendingIntent.getService(this, 1, playPauseIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent nextIntent = new Intent(this, MusicService.class);
        nextIntent.setAction("NEXT");
        PendingIntent nextPending = PendingIntent.getService(this, 2, nextIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent prevIntent = new Intent(this, MusicService.class);
        prevIntent.setAction("PREVIOUS");
        PendingIntent prevPending = PendingIntent.getService(this, 3, prevIntent, PendingIntent.FLAG_IMMUTABLE);

        // CORREÇÃO: Usar ícones que existem no seu projeto
        int playPauseIcon = player.isPlaying() ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play;
        int prevIcon = android.R.drawable.ic_media_previous;
        int nextIcon = android.R.drawable.ic_media_next;

        // CORREÇÃO: Usar MediaStyle do AndroidX core
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, App.CHANNEL_ID_PLAYER)
                .setContentTitle(song.title != null ? song.title : "Música Desconhecida")
                .setContentText(song.artist != null ? song.artist : "Artista Desconhecido")
                .setSmallIcon(R.drawable.ic_music_note)
                .setContentIntent(pendingIntent)
                .setOngoing(player.isPlaying())
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(prevIcon, "Anterior", prevPending)
                .addAction(playPauseIcon, player.isPlaying() ? "Pausar" : "Tocar", playPausePending)
                .addAction(nextIcon, "Próxima", nextPending);

        // CORREÇÃO: Usar MediaStyle corretamente
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            builder.setStyle(new androidx.media.app.NotificationCompat.MediaStyle()
                    .setShowActionsInCompactView(0, 1, 2));
        }

        return builder.build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            Log.d("MusicService", "Ação recebida: " + intent.getAction());
            switch (intent.getAction()) {
                case "TOGGLE_PLAYBACK":
                    playOrPause();
                    break;
                case "NEXT":
                    nextSong();
                    break;
                case "PREVIOUS":
                    prevSong();
                    break;
            }
        }
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        Log.d("MusicService", "🗑️ Task removida, parando serviço");
        stopSelf();
    }

    @Override
    public void onDestroy() {
        Log.d("MusicService", "🔚 Destruindo MusicService");

        stopSeekBarUpdate();
        abandonAudioFocus();

        if (player != null) {
            player.release();
            player = null;
        }

        stopForeground(true);
        super.onDestroy();
    }
}