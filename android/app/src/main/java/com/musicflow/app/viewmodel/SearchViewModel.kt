package com.musicflow.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.musicflow.app.model.Music
import com.musicflow.app.repository.MusicRepository
import kotlinx.coroutines.launch

class SearchViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MusicRepository(app)

    private val _results = MutableLiveData<List<Music>>()
    val results: LiveData<List<Music>> = _results

    private val _totalCount = MutableLiveData(0L)
    val totalCount: LiveData<Long> = _totalCount

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    fun search(query: String, page: Int = 1) {
        if (query.isBlank()) return
        _loading.value = true
        viewModelScope.launch {
            val result = repo.searchMusic(query, page, 20)
            _loading.value = false
            if (result != null) {
                _totalCount.value = result.total
                _results.value = result.items
            } else {
                _results.value = emptyList()
            }
        }
    }
}