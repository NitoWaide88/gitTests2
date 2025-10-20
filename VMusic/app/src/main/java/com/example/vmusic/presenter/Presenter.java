package com.example.vmusic.presenter;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.util.Log;

import com.example.vmusic.model.Song;
import com.example.vmusic.repositorio.MusicRepository;
import com.example.vmusic.servico.MusicService;
import com.example.vmusic.view.ContratoView;

import java.util.ArrayList;
import java.util.List;

public class Presenter implements MusicService.MusicServiceCallback {

    private ContratoView view;
    private final Context context;
    private final MusicRepository repository;
    private MusicService musicService;
    private boolean isServiceBound = false;
    private List<Song> listaDeMusicasAtual = new ArrayList<>();
    private boolean toquePendente = false;
    private int posicaoPendente = -1;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @SuppressLint("UnsafeOptInUsageError")
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d("Presenter", "Serviço conectado com sucesso");
            MusicService.LocalBinder binder = (MusicService.LocalBinder) service;
            musicService = binder.getService();
            isServiceBound = true;
            musicService.setCallback(Presenter.this);

            if (view != null) {
                view.onServiceReady();
            }

            // Processar qualquer reprodução pendente
            if (toquePendente && posicaoPendente != -1) {
                tocarMusicaAgora(posicaoPendente);
                toquePendente = false;
                posicaoPendente = -1;
            }
        }

        @SuppressLint("UnsafeOptInUsageError")
        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.e("Presenter", "Serviço desconectado");
            isServiceBound = false;
            musicService = null;
        }
    };

    public Presenter(ContratoView view, Context context) {
        this.view = view;
        this.context = context.getApplicationContext();
        this.repository = new MusicRepository(this.context);
        ligarAoServico();
    }

    // NOVO MÉTODO: Inicializar serviço de forma mais robusta
    public void inicializarServico() {
        Log.d("Presenter", "Inicializando serviço de música");
        if (!isServiceBound) {
            ligarAoServico();
        } else {
            // Já está conectado, notificar a view
            if (view != null) {
                view.onServiceReady();
            }
        }
    }

    private void ligarAoServico() {
        try {
            Log.d("Presenter", "Tentando conectar ao MusicService");
            Intent intent = new Intent(context, MusicService.class);

            // Iniciar o serviço primeiro para garantir que exista
            context.startService(intent);

            // Depois fazer o bind
            boolean bindResult = context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
            Log.d("Presenter", "Resultado do bind: " + bindResult);

            if (!bindResult && view != null) {
                view.mensagemErro("Falha ao conectar com o serviço de música");
            }
        } catch (Exception e) {
            Log.e("Presenter", "Erro ao conectar com serviço: " + e.getMessage());
            if (view != null) {
                view.mensagemErro("Erro: " + e.getMessage());
            }
        }
    }

    public void carregarMusicasIniciais() {
        Log.d("Presenter", "Carregando músicas iniciais");

        if (!isServiceBound) {
            Log.w("Presenter", "Serviço não está conectado, tentando reconectar...");
            inicializarServico();
        }

        repository.escanearEsalvarMusicasDoDispositivo(new MusicRepository.RepositoryCallback<Void>() {
            @Override
            public void onComplete(Void result) {
                Log.d("Presenter", "Escanemento concluído, obtendo músicas do banco");
                repository.obterTodasAsMusicas(new MusicRepository.RepositoryCallback<List<Song>>() {
                    @Override
                    public void onComplete(List<Song> songs) {
                        listaDeMusicasAtual = songs != null ? songs : new ArrayList<>();
                        Log.d("Presenter", "Músicas carregadas: " + listaDeMusicasAtual.size());

                        if (view != null) {
                            view.atualizarListaMusicas(listaDeMusicasAtual);
                        }

                        // Verificar se há músicas disponíveis
                        if (listaDeMusicasAtual.isEmpty() && view != null) {
                            view.mensagemInformativa("Nenhuma música encontrada no dispositivo");
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        Log.e("Presenter", "Erro ao carregar músicas: " + e.getMessage());
                        if (view != null) {
                            view.mensagemErro("Erro ao carregar músicas: " + e.getMessage());
                        }
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                Log.e("Presenter", "Erro no escaneamento: " + e.getMessage());
                if (view != null) {
                    view.mensagemErro("Erro ao escanear músicas: " + e.getMessage());
                }
            }
        });
    }

    @SuppressLint("UnsafeOptInUsageError")
    public void tocarTodasAsMusicasNaPosicao(int posicao) {
        Log.d("Presenter", "Tentando tocar música na posição: " + posicao);

        if (listaDeMusicasAtual == null || listaDeMusicasAtual.isEmpty()) {
            Log.e("Presenter", "Lista de músicas vazia");
            if (view != null) view.mensagemErro("Nenhuma música disponível para reprodução");
            return;
        }

        if (posicao < 0 || posicao >= listaDeMusicasAtual.size()) {
            Log.e("Presenter", "Posição inválida: " + posicao);
            if (view != null) view.mensagemErro("Posição de música inválida");
            return;
        }

        if (isServiceBound && musicService != null) {
            tocarMusicaAgora(posicao);
        } else {
            Log.w("Presenter", "Serviço não disponível, marcando como pendente");
            toquePendente = true;
            posicaoPendente = posicao;
            // Tentar reconectar
            inicializarServico();
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void tocarMusicaAgora(int posicao) {
        try {
            Log.d("Presenter", "Reproduzindo música agora na posição: " + posicao);

            if (musicService != null) {
                musicService.setPlaylist(listaDeMusicasAtual);
                musicService.playSongAtIndex(posicao);

                // Notificar a view
                if (view != null && posicao < listaDeMusicasAtual.size()) {
                    view.musicaMudou(listaDeMusicasAtual.get(posicao));
                }
            } else {
                Log.e("Presenter", "MusicService é null");
                if (view != null) view.mensagemErro("Serviço de música não disponível");
            }
        } catch (Exception e) {
            Log.e("Presenter", "Erro ao reproduzir música: " + e.getMessage());
            if (view != null) view.mensagemErro("Erro ao reproduzir: " + e.getMessage());
        }
    }

    public void tocarPlaylistNaPosicao(long playlistId, int position) {
        Log.d("Presenter", "Carregando playlist ID: " + playlistId);

        repository.obterMusicasDaPlaylist(playlistId, new MusicRepository.RepositoryCallback<List<Song>>() {
            @Override
            public void onComplete(List<Song> songs) {
                if (songs != null && !songs.isEmpty()) {
                    listaDeMusicasAtual = songs;
                    Log.d("Presenter", "Playlist carregada com " + songs.size() + " músicas");

                    if (isServiceBound && musicService != null) {
                        musicService.setPlaylist(songs);
                        musicService.playSongAtIndex(position);
                    }

                    if (view != null) {
                        view.atualizarListaMusicas(songs);
                    }
                } else {
                    Log.w("Presenter", "Playlist vazia ou não encontrada");
                    if (view != null) view.mensagemInformativa("Playlist vazia");
                }
            }

            @Override
            public void onError(Exception e) {
                Log.e("Presenter", "Erro ao carregar playlist: " + e.getMessage());
                if (view != null) view.mensagemErro("Erro ao carregar playlist: " + e.getMessage());
            }
        });
    }

    // NOVOS MÉTODOS PARA CONTROLES ADICIONAIS
    public void alternarEmbaralhar() {
        if (isServiceBound && musicService != null) {
            musicService.toggleShuffle();
        } else {
            Log.w("Presenter", "Serviço não disponível para embaralhar");
        }
    }

    public void alternarRepetir() {
        if (isServiceBound && musicService != null) {
            musicService.toggleRepeat();
        } else {
            Log.w("Presenter", "Serviço não disponível para repetir");
        }
    }

    public boolean isPlaying() {
        return isServiceBound && musicService != null && musicService.isPlaying();
    }

    public void onActivityIsVisible() {
        Log.d("Presenter", "Activity visível");
        if (isServiceBound && musicService != null) {
            musicService.iniciarModoForeground();
        }
    }

    public void onActivityNotVisible() {
        Log.d("Presenter", "Activity não visível");
        // Não fazer nada ou ajustar conforme necessidade
    }

    public void tocarOuPausar() {
        if (isServiceBound && musicService != null) {
            musicService.playOrPause();
        } else {
            Log.w("Presenter", "Serviço não disponível para play/pause");
            if (view != null) view.mensagemErro("Serviço de música não disponível");
        }
    }

    public void proximaMusica() {
        if (isServiceBound && musicService != null) {
            musicService.nextSong();
        } else {
            Log.w("Presenter", "Serviço não disponível para próxima música");
        }
    }

    public void musicaAnterior() {
        if (isServiceBound && musicService != null) {
            musicService.prevSong();
        } else {
            Log.w("Presenter", "Serviço não disponível para música anterior");
        }
    }

    public void avancarPara(long position) {
        if (isServiceBound && musicService != null) {
            musicService.seekTo(position);
        } else {
            Log.w("Presenter", "Serviço não disponível para seek");
        }
    }

    public void iniciarReconhecimentoMusica() {
        if (view != null) {
            view.iniciarReconhecimentoACR();
        }
    }

    public void aoDestruir() {
        Log.d("Presenter", "Destruindo presenter");
        try {
            if (isServiceBound) {
                context.unbindService(serviceConnection);
                isServiceBound = false;
            }
        } catch (Exception e) {
            Log.e("Presenter", "Erro ao fazer unbind: " + e.getMessage());
        }
        view = null;
        musicService = null;
    }

    // Callbacks do MusicService
    @Override
    public void onMusicChanged(Song newSong) {
        Log.d("Presenter", "Música mudou: " + (newSong != null ? newSong.title : "null"));
        if (view != null) view.musicaMudou(newSong);
    }

    @Override
    public void onProgressUpdate(long pos, long dur) {
        if (view != null) view.atualizarProgresso(pos, dur);
    }

    @Override
    public void onPlaybackStateChanged(boolean isPlaying) {
        Log.d("Presenter", "Estado de reprodução: " + (isPlaying ? "playing" : "paused"));
        if (view != null) view.estadoReproducaoMudou(isPlaying);
    }

    @Override
    public void onShuffleModeChanged(boolean isEnabled) {
        Log.d("Presenter", "Modo embaralhar: " + isEnabled);
        if (view != null) view.modoEmbaralharMudou(isEnabled);
    }

    @Override
    public void onRepeatModeChanged(int repeatMode) {
        Log.d("Presenter", "Modo repetir: " + repeatMode);
        if (view != null) view.modoRepetirMudou(repeatMode);
    }

    // NOVO: Método para verificar estado do serviço
    public boolean isServiceConnected() {
        return isServiceBound && musicService != null;
    }

    // NOVO: Obter lista atual de músicas
    public List<Song> getListaAtual() {
        return listaDeMusicasAtual;
    }
}