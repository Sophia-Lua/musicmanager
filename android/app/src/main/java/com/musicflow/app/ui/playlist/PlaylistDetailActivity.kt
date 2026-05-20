package com.musicflow.app.ui.playlist

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.musicflow.app.R
import com.musicflow.app.databinding.ActivityPlaylistDetailBinding
import com.musicflow.app.model.Music
import com.musicflow.app.model.Playlist
import com.musicflow.app.ui.player.PlayerActivity
import com.musicflow.app.viewmodel.PlaylistViewModel
import com.musicflow.app.model.PlaylistWithMusic

class PlaylistDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlaylistDetailBinding
    private lateinit var viewModel: PlaylistViewModel
    private lateinit var adapter: MusicAdapter
    private lateinit var playlist: Playlist

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlaylistDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        playlist = Playlist(
            id = intent.getLongExtra("playlist_id", 0),
            name = intent.getStringExtra("playlist_name") ?: "",
            musicIds = intent.getLongArrayExtra("playlist_music_ids")?.toList() ?: emptyList()
        )

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = playlist.name

        viewModel = ViewModelProvider(this)[PlaylistViewModel::class.java]

        adapter = MusicAdapter(
            onClick = { music ->
                startActivity(Intent(this, PlayerActivity::class.java))
            },
            onRemove = { music ->
                AlertDialog.Builder(this)
                    .setTitle("Remove Song")
                    .setMessage("Remove \"${music.title}\" from playlist?")
                    .setPositiveButton("Remove") { _, _ ->
                        viewModel.removeMusicFromPlaylist(playlist.id, music.id)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        viewModel.playlistDetail.observe(this) { detail: PlaylistWithMusic ->
            adapter.submitList(detail.musics)
        }

        viewModel.loadPlaylistDetail(playlist)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    class MusicAdapter(
        private val onClick: (Music) -> Unit,
        private val onRemove: (Music) -> Unit
    ) : RecyclerView.Adapter<MusicAdapter.ViewHolder>() {
        private var items: List<Music> = emptyList()

        fun submitList(list: List<Music>) {
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_music, parent, false)
            return ViewHolder(view, onClick, onRemove)
        }
        override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        class ViewHolder(
            view: View,
            private val onClick: (Music) -> Unit,
            private val onRemove: (Music) -> Unit
        ) : RecyclerView.ViewHolder(view) {
            private val titleText: TextView = view.findViewById(R.id.titleText)
            private val artistText: TextView = view.findViewById(R.id.artistText)
            private val albumText: TextView = view.findViewById(R.id.albumText)

            fun bind(music: Music) {
                titleText.text = music.title
                artistText.text = music.artist.ifEmpty { "Unknown Artist" }
                albumText.text = music.album.ifEmpty { music.genre }
                itemView.setOnClickListener { onClick(music) }
                itemView.setOnLongClickListener {
                    onRemove(music)
                    true
                }
            }
        }
    }
}