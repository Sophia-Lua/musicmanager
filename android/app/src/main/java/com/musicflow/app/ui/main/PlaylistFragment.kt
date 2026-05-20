package com.musicflow.app.ui.main

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.musicflow.app.R
import com.musicflow.app.databinding.FragmentPlaylistBinding
import com.musicflow.app.model.Playlist
import com.musicflow.app.ui.playlist.PlaylistDetailActivity
import com.musicflow.app.viewmodel.MainViewModel

class PlaylistFragment : Fragment() {

    private lateinit var binding: FragmentPlaylistBinding
    private lateinit var viewModel: MainViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentPlaylistBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        val adapter = PlaylistAdapter(
            onClick = { playlist ->
                val intent = Intent(requireContext(), PlaylistDetailActivity::class.java)
                intent.putExtra("playlist_id", playlist.id)
                intent.putExtra("playlist_name", playlist.name)
                intent.putExtra("playlist_music_ids", playlist.musicIds.toLongArray())
                startActivity(intent)
            },
            onDelete = { playlist ->
                AlertDialog.Builder(requireContext())
                    .setTitle("Delete Playlist")
                    .setMessage("Delete \"${playlist.name}\"?")
                    .setPositiveButton("Delete") { _, _ -> viewModel.deletePlaylist(playlist.id) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )

        binding.playlistRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.playlistRecyclerView.adapter = adapter

        binding.addPlaylistBtn.setOnClickListener {
            val input = EditText(requireContext())
            input.hint = "Playlist name"
            AlertDialog.Builder(requireContext())
                .setTitle("Create Playlist")
                .setView(input)
                .setPositiveButton("Create") { _, _ ->
                    if (input.text.isNotBlank()) {
                        viewModel.createPlaylist(input.text.toString())
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        viewModel.playlists.observe(viewLifecycleOwner) { playlists: List<Playlist> ->
            adapter.submitList(playlists)
        }

        viewModel.loadPlaylists()
    }

    class PlaylistAdapter(
        private val onClick: (Playlist) -> Unit,
        private val onDelete: (Playlist) -> Unit
    ) : RecyclerView.Adapter<PlaylistAdapter.ViewHolder>() {
        private var items: List<Playlist> = emptyList()

        fun submitList(list: List<Playlist>) {
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_playlist, parent, false)
            return ViewHolder(view, onClick, onDelete)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        class ViewHolder(
            view: View,
            private val onClick: (Playlist) -> Unit,
            private val onDelete: (Playlist) -> Unit
        ) : RecyclerView.ViewHolder(view) {
            private val nameText: TextView = view.findViewById(R.id.playlistNameText)
            private val countText: TextView = view.findViewById(R.id.playlistCountText)
            private val deleteBtn: ImageButton = view.findViewById(R.id.deleteBtn)

            fun bind(playlist: Playlist) {
                nameText.text = playlist.name
                countText.text = "${playlist.musicIds.size} songs"
                itemView.setOnClickListener { onClick(playlist) }
                deleteBtn.setOnClickListener { onDelete(playlist) }
            }
        }
    }
}