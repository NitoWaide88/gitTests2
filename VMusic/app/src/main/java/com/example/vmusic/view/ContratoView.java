package com.example.vmusic.view;

import com.example.vmusic.model.Song;
import java.util.List;

public interface ContratoView {
    void onServiceReady();
    void atualizarListaMusicas(List<Song> musicas);
    void musicaMudou(Song song);
    void atualizarProgresso(long pos, long dur);
    void estadoReproducaoMudou(boolean isPlaying);
    void modoEmbaralharMudou(boolean isEnabled);
    void modoRepetirMudou(int repeatMode);
    void mensagemErro(String message);
    void pedirPermissaoGravacaoAudio();
    void iniciarReconhecimentoACR();
    void mostrarResultadoReconhecimento(String title, String artist, String album);
    void mensagemInformativa(String message);
}