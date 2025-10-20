package com.example.vmusic.adapter;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vmusic.R;
import com.example.vmusic.model.Playlist;

import java.util.List;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.PlaylistViewHolder> {

    private List<Playlist> playlists;
    private final OnPlaylistClickListener listener;

    public interface OnPlaylistClickListener {
        void onPlaylistClick(Playlist playlist);
    }

    public PlaylistAdapter(List<Playlist> playlists, OnPlaylistClickListener listener) {
        this.playlists = playlists;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PlaylistViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_playlist, parent, false);
        return new PlaylistViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaylistViewHolder holder, int position) {
        Playlist playlist = playlists.get(position);
        holder.bind(playlist, listener);
    }

    @Override
    public int getItemCount() {
        return playlists != null ? playlists.size() : 0;
    }

    public void updatePlaylists(List<Playlist> newPlaylists) {
        this.playlists = newPlaylists != null ? newPlaylists : java.util.Collections.emptyList();
        notifyDataSetChanged();
    }

    static class PlaylistViewHolder extends RecyclerView.ViewHolder {
        TextView textName;
        TextView textCount;

        PlaylistViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.text_playlist_name);
            textCount = itemView.findViewById(R.id.text_song_count);
        }

        void bind(final Playlist playlist, final OnPlaylistClickListener listener) {
            if (playlist == null) {
                return;
            }

            textName.setText(playlist.name != null ? playlist.name : "Playlist Sem Nome");

            // CORREÇÃO: Usar apenas o songCount - NÃO usar a lista songs
            int songCount = playlist.songCount;
            String countText = songCount + (songCount == 1 ? " música" : " músicas");
            textCount.setText(countText);

            // Log para debug
            Log.d("PlaylistAdapter", "Playlist: " + playlist.name + " - Músicas: " + songCount + " - ID: " + playlist.id);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPlaylistClick(playlist);
                }
            });
        }
    }
}