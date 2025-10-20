package com.example.vmusic.adapter;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vmusic.R;
import com.example.vmusic.model.Song;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SongAdapter extends RecyclerView.Adapter<SongAdapter.SongViewHolder> implements Filterable {
    private List<Song> songList = new ArrayList<>();
    private List<Song> songListFull = new ArrayList<>();
    private final OnSongInteractionListener listener;
    private final Context context;

    public interface OnSongInteractionListener {
        void onSongClicked(Song song, int position);
        void onAddToPlaylistClicked(Song song);
    }

    // Construtor atualizado para receber o contexto
    public SongAdapter(List<Song> songList, OnSongInteractionListener listener, Context context) {
        this.songList = new ArrayList<>(songList);
        this.songListFull = new ArrayList<>(songList);
        this.listener = listener;
        this.context = context;
    }

    // Construtor alternativo para compatibilidade
    public SongAdapter(List<Song> songList, OnSongInteractionListener listener) {
        this(songList, listener, null);
    }

    @NonNull
    @Override
    public SongViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_song, parent, false);
        return new SongViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongViewHolder holder, int position) {
        if (position < songList.size()) {
            holder.bind(songList.get(position), listener, position);
        }
    }

    @Override
    public int getItemCount() {
        return songList.size();
    }

    public void updateSongs(List<Song> newSongs) {
        this.songListFull = new ArrayList<>(newSongs);
        this.songList.clear();
        this.songList.addAll(newSongs);
        notifyDataSetChanged();
        Log.d("SongAdapter", "Lista atualizada: " + newSongs.size() + " músicas");
    }

    private final Filter filter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<Song> filteredList = new ArrayList<>();

            if (constraint == null || constraint.length() == 0) {
                // Sem filtro - retorna todas as músicas
                filteredList.addAll(songListFull);
            } else {
                String filterPattern = constraint.toString().toLowerCase().trim();

                for (Song song : songListFull) {
                    // Verificação segura para evitar NullPointerException
                    boolean titleMatch = song.title != null &&
                            song.title.toLowerCase().contains(filterPattern);
                    boolean artistMatch = song.artist != null &&
                            song.artist.toLowerCase().contains(filterPattern);
                    boolean albumMatch = song.album != null &&
                            song.album.toLowerCase().contains(filterPattern);

                    if (titleMatch || artistMatch || albumMatch) {
                        filteredList.add(song);
                    }
                }
            }

            FilterResults results = new FilterResults();
            results.values = filteredList;
            results.count = filteredList.size();
            return results;
        }

        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence constraint, FilterResults results) {
            songList.clear();
            List<Song> filteredList = (List<Song>) results.values;

            if (filteredList != null) {
                songList.addAll(filteredList);
            }

            notifyDataSetChanged();

            // Mostra mensagem se não encontrou resultados (apenas se há contexto)
            if (context != null && constraint != null && constraint.length() > 0 && songList.isEmpty()) {
                Toast.makeText(context, "Nenhuma música encontrada para: " + constraint,
                        Toast.LENGTH_SHORT).show();
            }

            Log.d("SongAdapter", "Busca por '" + constraint + "' - " +
                    songList.size() + " resultados");
        }
    };

    @Override
    public Filter getFilter() {
        return filter;
    }

    // Método para obter a lista filtrada atual
    public List<Song> getCurrentList() {
        return new ArrayList<>(songList);
    }

    // Método para restaurar a lista completa
    public void restoreFullList() {
        songList.clear();
        songList.addAll(songListFull);
        notifyDataSetChanged();
        Log.d("SongAdapter", "Lista completa restaurada: " + songList.size() + " músicas");
    }

    static class SongViewHolder extends RecyclerView.ViewHolder {
        TextView textTitle, textArtist, textDuration;
        ImageButton btnAddToPlaylist;

        SongViewHolder(@NonNull View itemView) {
            super(itemView);
            textTitle = itemView.findViewById(R.id.text_song_title);
            textArtist = itemView.findViewById(R.id.text_song_artist);
            textDuration = itemView.findViewById(R.id.text_song_duration);
            btnAddToPlaylist = itemView.findViewById(R.id.btn_add_to_playlist);
        }

        void bind(final Song song, final OnSongInteractionListener listener, final int position) {
            // Definição segura dos textos
            textTitle.setText(song.title != null ? song.title : "Título desconhecido");
            textArtist.setText(song.artist != null ? song.artist : "Artista desconhecido");
            textDuration.setText(formatTime(song.duration));

            // Clique na música
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSongClicked(song, position);
                }
            });

            // Botão adicionar à playlist
            btnAddToPlaylist.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddToPlaylistClicked(song);
                }
            });
        }

        private String formatTime(long millis) {
            try {
                if (millis <= 0) {
                    return "--:--";
                }
                long minutes = (millis / 1000) / 60;
                long seconds = (millis / 1000) % 60;
                return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
            } catch (Exception e) {
                return "--:--";
            }
        }
    }
}