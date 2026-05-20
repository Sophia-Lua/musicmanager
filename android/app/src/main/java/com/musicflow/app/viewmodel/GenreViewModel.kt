package com.musicflow.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.musicflow.app.model.Music
import com.musicflow.app.model.MusicListResponse
import com.musicflow.app.repository.MusicRepository
import kotlinx.coroutines.launch

class GenreViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MusicRepository(app)

    private val _genreMusic = MutableLiveData<List<Music>>()
    val genreMusic: LiveData<List<Music>> = _genreMusic

    private val _totalCount = MutableLiveData(0L)
    val totalCount: LiveData<Long> = _totalCount

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    fun loadByGenre(genre: String, page: Int = 1) {
        _loading.value = true
        viewModelScope.launch {
            val result = repo.listByGenre(genre, page, 20)
            _loading.value = false
            if (result != null) {
                _totalCount.value = result.total
                _genreMusic.value = result.items
            }
        }
    }
}