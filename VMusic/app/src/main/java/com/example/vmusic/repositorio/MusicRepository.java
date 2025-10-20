package com.example.vmusic.repositorio;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;

import com.example.vmusic.data.AppDatabase;
import com.example.vmusic.model.Playlist;
import com.example.vmusic.model.PlaylistSong;
import com.example.vmusic.model.Song;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MusicRepository {
    private final AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Context context;

    public interface RepositoryCallback<T> {
        void onComplete(T result);
        void onError(Exception e);
    }

    public MusicRepository(Context context) {
        this.db = AppDatabase.getInstance(context.getApplicationContext());
        this.context = context;
    }

    public void obterTodasAsMusicas(RepositoryCallback<List<Song>> callback) {
        executor.execute(() -> {
            try {
                List<Song> songs = db.songDAO().getAllSongs();
                Log.d("MusicRepository", "Músicas carregadas: " + songs.size());
                mainHandler.post(() -> callback.onComplete(songs));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao carregar músicas", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void obterTodasAsPlaylists(RepositoryCallback<List<Playlist>> callback) {
        executor.execute(() -> {
            try {
                List<Playlist> playlists = db.playlistDAO().getAllPlaylists();

                // CORREÇÃO: Para cada playlist, carregar a contagem real de músicas
                for (Playlist playlist : playlists) {
                    int songCount = db.playlistDAO().getSongCountInPlaylist(playlist.id);
                    playlist.songCount = songCount;

                    // Log para debug
                    Log.d("MusicRepository", "Playlist: " + playlist.name +
                            " - ID: " + playlist.id + " - Músicas: " + songCount);
                }

                Log.d("MusicRepository", "Playlists carregadas: " + playlists.size());
                mainHandler.post(() -> callback.onComplete(playlists));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao carregar playlists", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void obterMusicasDaPlaylist(long playlistId, RepositoryCallback<List<Song>> callback) {
        executor.execute(() -> {
            try {
                List<Song> songs = db.playlistDAO().getSongsInPlaylist(playlistId);
                Log.d("MusicRepository", "Músicas da playlist " + playlistId + ": " + songs.size());
                mainHandler.post(() -> callback.onComplete(songs));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao carregar músicas da playlist", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void obterQuantidadeMusicasNaPlaylist(long playlistId, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            try {
                int count = db.playlistDAO().getSongCountInPlaylist(playlistId);
                Log.d("MusicRepository", "Contagem de músicas na playlist " + playlistId + ": " + count);
                mainHandler.post(() -> callback.onComplete(count));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao obter contagem de músicas", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void criarPlaylist(String name, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            try {
                Playlist playlist = new Playlist(name);
                long newId = db.playlistDAO().insertPlaylist(playlist);
                Log.d("MusicRepository", "Playlist criada: " + name + " - ID: " + newId);
                mainHandler.post(() -> callback.onComplete(newId));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao criar playlist", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void adicionarMusicaAPlaylist(long songId, long playlistId, RepositoryCallback<Boolean> callback) {
        executor.execute(() -> {
            try {
                // Verificar se a música já está na playlist
                if (db.playlistDAO().isSongInPlaylist(playlistId, songId) > 0) {
                    Log.d("MusicRepository", "Música " + songId + " já está na playlist " + playlistId);
                    mainHandler.post(() -> callback.onComplete(false)); // Já existe
                } else {
                    PlaylistSong playlistSong = new PlaylistSong(playlistId, songId);
                    db.playlistDAO().insertSongIntoPlaylist(playlistSong);
                    Log.d("MusicRepository", "Música " + songId + " adicionada à playlist " + playlistId);
                    mainHandler.post(() -> callback.onComplete(true)); // Adicionada com sucesso
                }
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao adicionar música à playlist", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void removerMusicaDaPlaylist(long songId, long playlistId, RepositoryCallback<Boolean> callback) {
        executor.execute(() -> {
            try {
                int deleted = db.playlistDAO().removeSongFromPlaylist(playlistId, songId);
                boolean success = deleted > 0;
                Log.d("MusicRepository", "Música " + songId + " removida da playlist " + playlistId + ": " + success);
                mainHandler.post(() -> callback.onComplete(success));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao remover música da playlist", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void excluirPlaylist(long playlistId, RepositoryCallback<Boolean> callback) {
        executor.execute(() -> {
            try {
                // Primeiro remover todas as músicas da playlist
                db.playlistDAO().removeAllSongsFromPlaylist(playlistId);
                // Depois excluir a playlist
                int deleted = db.playlistDAO().deletePlaylist(playlistId);
                boolean success = deleted > 0;
                Log.d("MusicRepository", "Playlist " + playlistId + " excluída: " + success);
                mainHandler.post(() -> callback.onComplete(success));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao excluir playlist", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void obterPlaylistPorId(long playlistId, RepositoryCallback<Playlist> callback) {
        executor.execute(() -> {
            try {
                Playlist playlist = db.playlistDAO().getPlaylistById(playlistId);
                if (playlist != null) {
                    // Carregar a contagem de músicas
                    playlist.songCount = db.playlistDAO().getSongCountInPlaylist(playlistId);
                }
                mainHandler.post(() -> callback.onComplete(playlist));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao obter playlist por ID", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void escanearEsalvarMusicasDoDispositivo(RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            try {
                ContentResolver contentResolver = context.getContentResolver();
                Uri collection;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
                } else {
                    collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                }

                String[] projection = new String[]{
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.TITLE,
                        MediaStore.Audio.Media.ARTIST,
                        MediaStore.Audio.Media.ALBUM,
                        MediaStore.Audio.Media.DURATION,
                        MediaStore.Audio.Media.DATA
                };
                String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
                String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

                int songsAdded = 0;
                try (Cursor cursor = contentResolver.query(collection, projection, selection, null, sortOrder)) {
                    if (cursor != null) {
                        int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                        int titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                        int artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                        int albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM);
                        int durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                        int dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);

                        while (cursor.moveToNext()) {
                            String path = cursor.getString(dataColumn);
                            if (db.songDAO().getSongByPath(path) == null) {
                                long id = cursor.getLong(idColumn);
                                String title = cursor.getString(titleColumn);
                                String artist = cursor.getString(artistColumn);

                                Uri contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);

                                Song song = new Song();
                                song.title = (title != null && !title.isEmpty()) ? title : "Título Desconhecido";
                                song.artist = (artist != null && !artist.isEmpty()) ? artist : "Artista Desconhecido";
                                song.album = cursor.getString(albumColumn);
                                song.duration = cursor.getLong(durationColumn);
                                song.path = path;
                                song.uri = contentUri.toString();

                                db.songDAO().insert(song);
                                songsAdded++;
                            }
                        }
                        Log.d("MusicRepository", "Escaneamento concluído. " + songsAdded + " músicas adicionadas.");
                    }
                }
                mainHandler.post(() -> callback.onComplete(null));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao escanear músicas", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void buscarMusicasPorTitulo(String query, RepositoryCallback<List<Song>> callback) {
        executor.execute(() -> {
            try {
                // CORREÇÃO: Implementação alternativa para busca
                List<Song> allSongs = db.songDAO().getAllSongs();
                List<Song> filteredSongs = new ArrayList<>();

                String searchQuery = query.toLowerCase().trim();

                for (Song song : allSongs) {
                    if (song.title != null && song.title.toLowerCase().contains(searchQuery) ||
                            song.artist != null && song.artist.toLowerCase().contains(searchQuery) ||
                            song.album != null && song.album.toLowerCase().contains(searchQuery)) {
                        filteredSongs.add(song);
                    }
                }

                Log.d("MusicRepository", "Busca por '" + query + "' encontrou " + filteredSongs.size() + " músicas");
                mainHandler.post(() -> callback.onComplete(filteredSongs));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao buscar músicas", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    // Método alternativo se você quiser adicionar o método searchSongsByTitle no SongDAO
    public void buscarMusicasPorTituloSQL(String query, RepositoryCallback<List<Song>> callback) {
        executor.execute(() -> {
            try {
                // Se você adicionar o método no SongDAO, use esta implementação:
                // List<Song> songs = db.songDAO().searchSongsByTitle("%" + query + "%");

                // Implementação temporária - retorna todas as músicas
                List<Song> songs = db.songDAO().getAllSongs();
                Log.d("MusicRepository", "Busca SQL por '" + query + "' - retornando todas as " + songs.size() + " músicas");
                mainHandler.post(() -> callback.onComplete(songs));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao buscar músicas por SQL", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    // Método para buscar playlists por nome
    public void buscarPlaylistsPorNome(String query, RepositoryCallback<List<Playlist>> callback) {
        executor.execute(() -> {
            try {
                List<Playlist> playlists = db.playlistDAO().searchPlaylistsByName("%" + query + "%");

                // Atualizar contagem de músicas para cada playlist
                for (Playlist playlist : playlists) {
                    playlist.songCount = db.playlistDAO().getSongCountInPlaylist(playlist.id);
                }

                Log.d("MusicRepository", "Busca de playlists por '" + query + "' encontrou " + playlists.size() + " playlists");
                mainHandler.post(() -> callback.onComplete(playlists));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao buscar playlists", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    // Método para obter estatísticas
    public void obterEstatisticas(RepositoryCallback<String> callback) {
        executor.execute(() -> {
            try {
                int totalMusicas = db.songDAO().getAllSongs().size();
                int totalPlaylists = db.playlistDAO().getPlaylistCount();
                int totalMusicasEmPlaylists = db.playlistDAO().getTotalPlaylistSongs();

                String estatisticas = "Músicas: " + totalMusicas +
                        "\nPlaylists: " + totalPlaylists +
                        "\nMúsicas em playlists: " + totalMusicasEmPlaylists;

                mainHandler.post(() -> callback.onComplete(estatisticas));
            } catch (Exception e) {
                Log.e("MusicRepository", "Erro ao obter estatísticas", e);
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    // Método para fechar o executor quando não for mais necessário
    public void close() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}