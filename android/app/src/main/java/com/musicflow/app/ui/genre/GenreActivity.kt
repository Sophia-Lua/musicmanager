package com.musicflow.app.ui.genre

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
import com.musicflow.app.databinding.ActivityGenreBinding
import com.musicflow.app.model.Music
import com.musicflow.app.ui.main.MainActivity
import com.musicflow.app.ui.player.PlayerActivity
import com.musicflow.app.viewmodel.GenreViewModel

class GenreActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGenreBinding
    private lateinit var viewModel: GenreViewModel
    private lateinit var adapter: MusicAdapter
    private var genre: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGenreBinding.inflate(layoutInflater)
        setContentView(binding.root)

        genre = intent.getStringExtra("genre") ?: ""

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = genre

        viewModel = ViewModelProvider(this)[GenreViewModel::class.java]

        adapter = MusicAdapter { music ->
            startActivity(Intent(this, PlayerActivity::class.java))
        }

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        viewModel.genreMusic.observe(this) { list: List<Music> ->
            adapter.submitList(list)
        }

        viewModel.loadByGenre(genre)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    class MusicAdapter(private val onClick: (Music) -> Unit) : RecyclerView.Adapter<MusicAdapter.ViewHolder>() {
        private var items: List<Music> = emptyList()

        fun submitList(list: List<Music>) {
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_music, parent, false)
            return ViewHolder(view, onClick)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        class ViewHolder(view: View, private val onClick: (Music) -> Unit) : RecyclerView.ViewHolder(view) {
            private val titleText: TextView = view.findViewById(R.id.titleText)
            private val artistText: TextView = view.findViewById(R.id.artistText)
            private val albumText: TextView = view.findViewById(R.id.albumText)

            fun bind(music: Music) {
                titleText.text = music.title
                artistText.text = music.artist.ifEmpty { "Unknown Artist" }
                albumText.text = music.album.ifEmpty { music.genre }
                itemView.setOnClickListener { onClick(music) }
            }
        }
    }
}