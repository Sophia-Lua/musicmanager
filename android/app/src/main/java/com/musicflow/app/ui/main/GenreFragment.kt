package com.musicflow.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.musicflow.app.R
import com.musicflow.app.databinding.FragmentGenreBinding
import com.musicflow.app.ui.genre.GenreActivity
import com.musicflow.app.viewmodel.MainViewModel

class GenreFragment : Fragment() {

    private lateinit var binding: FragmentGenreBinding
    private lateinit var viewModel: MainViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentGenreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        val adapter = GenreAdapter { genre ->
            val intent = Intent(requireContext(), GenreActivity::class.java)
            intent.putExtra("genre", genre)
            startActivity(intent)
        }

        binding.genreRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.genreRecyclerView.adapter = adapter

        viewModel.genres.observe(viewLifecycleOwner) { genres: List<String> ->
            adapter.submitList(genres)
        }

        viewModel.loadGenres()
    }

    class GenreAdapter(private val onClick: (String) -> Unit) : RecyclerView.Adapter<GenreAdapter.ViewHolder>() {
        private var items: List<String> = emptyList()

        fun submitList(list: List<String>) {
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_genre, parent, false)
            return ViewHolder(view, onClick)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        class ViewHolder(view: View, private val onClick: (String) -> Unit) : RecyclerView.ViewHolder(view) {
            private val genreText: TextView = view.findViewById(R.id.genreText)

            fun bind(genre: String) {
                genreText.text = genre
                itemView.setOnClickListener { onClick(genre) }
            }
        }
    }
}