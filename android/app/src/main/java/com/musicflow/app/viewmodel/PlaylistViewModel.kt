package com.musicflow.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.musicflow.app.model.Music
import com.musicflow.app.model.Playlist
import com.musicflow.app.model.PlaylistWithMusic
import com.musicflow.app.repository.MusicRepository
import kotlinx.coroutines.launch

class PlaylistViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MusicRepository(app)

    private val _playlistDetail = MutableLiveData<PlaylistWithMusic>()
    val playlistDetail: LiveData<PlaylistWithMusic> = _playlistDetail

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    fun loadPlaylistDetail(playlist: Playlist) {
        _loading.value = true
        viewModelScope.launch {
            val musics = mutableListOf<Music>()
            for (id in playlist.musicIds) {
                val m = repo.getMusic(id)
                if (m != null) musics.add(m)
            }
            _loading.value = false
            _playlistDetail.value = PlaylistWithMusic(playlist, musics)
        }
    }

    fun removeMusicFromPlaylist(playlistId: Long, musicId: Long) {
        repo.removeMusicFromPlaylist(playlistId, musicId)
        val current = _playlistDetail.value
        if (current != null) {
            loadPlaylistDetail(current.playlist.copy(
                musicIds = current.playlist.musicIds.filter { it != musicId }
            ))
        }
    }

    fun createPlaylist(name: String) {
        repo.savePlaylist(Playlist(id = System.currentTimeMillis(), name = name))
    }
}