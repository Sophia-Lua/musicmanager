package com.musicflow.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.musicflow.app.model.*
import com.musicflow.app.repository.MusicRepository
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MusicRepository(app)

    private val _musicList = MutableLiveData<List<Music>>()
    val musicList: LiveData<List<Music>> = _musicList

    private val _genres = MutableLiveData<List<String>>()
    val genres: LiveData<List<String>> = _genres

    private val _playlists = MutableLiveData<List<Playlist>>()
    val playlists: LiveData<List<Playlist>> = _playlists

    private val _discoveredServers = MutableLiveData<List<DiscoveredService>>()
    val discoveredServers: LiveData<List<DiscoveredService>> = _discoveredServers

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _totalCount = MutableLiveData(0L)
    val totalCount: LiveData<Long> = _totalCount

    private var currentPage = 1

    fun loadMusicList(page: Int = 1) {
        currentPage = page
        _loading.value = true
        viewModelScope.launch {
            val result = repo.listMusic(page, 20)
            _loading.value = false
            if (result != null) {
                _totalCount.value = result.total
                _musicList.value = result.items
            } else {
                _error.value = "Failed to load music list"
            }
        }
    }

    fun loadGenres() {
        viewModelScope.launch {
            _genres.value = repo.listGenres()
        }
    }

    fun loadPlaylists() {
        _playlists.value = repo.getPlaylists()
    }

    fun discoverServers() {
        _loading.value = true
        viewModelScope.launch {
            val servers = repo.discoverServer()
            _loading.value = false
            _discoveredServers.value = servers
        }
    }

    fun connectToServer(address: String, port: Int) {
        val url = "http://$address:$port"
        repo.saveServerUrl(url)
        loadMusicList()
        loadGenres()
    }

    fun createPlaylist(name: String) {
        val playlist = Playlist(
            id = System.currentTimeMillis(),
            name = name
        )
        repo.savePlaylist(playlist)
        loadPlaylists()
    }

    fun deletePlaylist(id: Long) {
        repo.deletePlaylist(id)
        loadPlaylists()
    }

    fun addMusicToPlaylist(playlistId: Long, musicId: Long) {
        repo.addMusicToPlaylist(playlistId, musicId)
        loadPlaylists()
    }

    fun nextPage() {
        loadMusicList(currentPage + 1)
    }

    fun prevPage() {
        if (currentPage > 1) loadMusicList(currentPage - 1)
    }

    fun clearError() { _error.value = null }
}