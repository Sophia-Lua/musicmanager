package com.musicflow.app.ui.main

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.musicflow.app.R
import com.musicflow.app.databinding.FragmentMusicListBinding
import com.musicflow.app.model.Music
import com.musicflow.app.ui.player.PlayerActivity
import com.musicflow.app.viewmodel.MainViewModel

class MusicListFragment : Fragment() {

    private lateinit var binding: FragmentMusicListBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: MusicAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentMusicListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        adapter = MusicAdapter { music ->
            val mainActivity = requireActivity() as MainActivity
            val service = mainActivity.getPlayerService()
            val list = viewModel.musicList.value ?: emptyList()
            val index = list.indexOf(music)
            service?.playQueue(list, if (index >= 0) index else 0)
            startActivity(Intent(requireContext(), PlayerActivity::class.java))
        }

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadMusicList()
            binding.swipeRefresh.isRefreshing = false
        }

        viewModel.musicList.observe(viewLifecycleOwner) { list: List<Music> ->
            adapter.submitList(list)
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading: Boolean ->
            binding.swipeRefresh.isRefreshing = loading
        }

        viewModel.loadMusicList()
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

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        class ViewHolder(view: View, private val onClick: (Music) -> Unit) : RecyclerView.ViewHolder(view) {
            private val titleText: TextView = view.findViewById(R.id.titleText)
            private val artistText: TextView = view.findViewById(R.id.artistText)
            private val albumText: TextView = view.findViewById(R.id.albumText)
            private val moreBtn: ImageView = view.findViewById(R.id.moreBtn)

            fun bind(music: Music) {
                titleText.text = music.title
                artistText.text = music.artist.ifEmpty { "Unknown Artist" }
                albumText.text = music.album.ifEmpty { music.genre }

                itemView.setOnClickListener { onClick(music) }

                moreBtn.setOnClickListener {
                    val popup = PopupMenu(itemView.context, moreBtn)
                    popup.menuInflater.inflate(R.menu.music_item_menu, popup.menu)
                    popup.setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            R.id.menu_add_to_playlist -> {
                                showPlaylistDialog(music)
                                true
                            }
                            else -> false
                        }
                    }
                    popup.show()
                }
            }

            private fun showPlaylistDialog(music: Music) {
                val mainActivity = itemView.context as? MainActivity
                if (mainActivity != null) {
                    val vm = ViewModelProvider(mainActivity)[MainViewModel::class.java]
                    val playlists = vm.playlists.value ?: emptyList()
                    if (playlists.isEmpty()) {
                        AlertDialog.Builder(itemView.context)
                            .setTitle("No Playlists")
                            .setMessage("Create a playlist first")
                            .setPositiveButton("OK", null)
                            .show()
                    } else {
                        val names = playlists.map { it.name }.toTypedArray()
                        AlertDialog.Builder(itemView.context)
                            .setTitle("Add to Playlist")
                            .setItems(names) { _, which: Int ->
                                vm.addMusicToPlaylist(playlists[which].id, music.id)
                            }
                            .show()
                    }
                }
            }
        }
    }
}