package com.musicflow.app.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.musicflow.app.R
import com.musicflow.app.databinding.FragmentDiscoverBinding
import com.musicflow.app.model.DiscoveredService
import com.musicflow.app.viewmodel.MainViewModel

class DiscoverFragment : Fragment() {

    private lateinit var binding: FragmentDiscoverBinding
    private lateinit var viewModel: MainViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentDiscoverBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        val adapter = ServerAdapter { service ->
            viewModel.connectToServer(service.addr_v4, service.port)
            binding.progressBar.visibility = View.GONE
            binding.statusText.text = "Connected to ${service.name}"
        }

        binding.serverRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.serverRecyclerView.adapter = adapter

        binding.discoverBtn.setOnClickListener {
            binding.progressBar.visibility = View.VISIBLE
            binding.statusText.text = getString(R.string.discovering)
            viewModel.discoverServers()
        }

        viewModel.discoveredServers.observe(viewLifecycleOwner) { servers: List<DiscoveredService> ->
            binding.progressBar.visibility = View.GONE
            if (servers.isNotEmpty()) {
                binding.serverRecyclerView.visibility = View.VISIBLE
                binding.statusText.text = "${servers.size} server(s) found"
                adapter.submitList(servers)
            } else {
                binding.statusText.text = getString(R.string.no_server)
                binding.serverRecyclerView.visibility = View.GONE
            }
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading: Boolean ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }
    }

    class ServerAdapter(private val onConnect: (DiscoveredService) -> Unit) : RecyclerView.Adapter<ServerAdapter.ViewHolder>() {
        private var items: List<DiscoveredService> = emptyList()

        fun submitList(list: List<DiscoveredService>) {
            items = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_server, parent, false)
            return ViewHolder(view, onConnect)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        class ViewHolder(view: View, private val onConnect: (DiscoveredService) -> Unit) : RecyclerView.ViewHolder(view) {
            private val nameText: TextView = view.findViewById(R.id.serverNameText)
            private val addressText: TextView = view.findViewById(R.id.serverAddressText)
            private val infoText: TextView = view.findViewById(R.id.serverInfoText)
            private val connectBtn: Button = view.findViewById(R.id.connectBtn)

            fun bind(service: DiscoveredService) {
                nameText.text = service.name
                addressText.text = "${service.addr_v4}:${service.port}"
                infoText.text = service.info.joinToString(", ")
                connectBtn.setOnClickListener { onConnect(service) }
            }
        }
    }
}