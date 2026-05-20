package com.musicflow.app.repository

import android.content.Context
import android.content.SharedPreferences
import com.musicflow.app.model.*
import com.musicflow.app.mdns.MDNSDiscovery
import com.musicflow.app.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {
    private val api = RetrofitClient.getApi()
    private val prefs: SharedPreferences =
        context.getSharedPreferences("musicflow", Context.MODE_PRIVATE)

    suspend fun listMusic(page: Int = 1, pageSize: Int = 20): MusicListResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.listMusic(page, pageSize)
                if (resp.code == 0) resp.data else null
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun getMusic(id: Long): Music? {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.getMusic(id)
                if (resp.code == 0) resp.data else null
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun getStreamInfo(id: Long): StreamInfo? {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.getStreamInfo(id)
                if (resp.code == 0) resp.data else null
            } catch (e: Exception) {
                null
            }
        }
    }

    fun getStreamUrl(id: Long): String {
        return "${RetrofitClient.getServerUrl()}music/$id/file"
    }

    suspend fun searchMusic(query: String, page: Int = 1, pageSize: Int = 20): MusicListResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.searchMusic(query, page, pageSize)
                if (resp.code == 0) resp.data else null
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun listGenres(): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.listGenres()
                if (resp.code == 0) resp.data else emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun listByGenre(genre: String, page: Int = 1, pageSize: Int = 20): MusicListResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.listByGenre(genre, page, pageSize)
                if (resp.code == 0) resp.data else null
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun discoverServer(): List<DiscoveredService> {
        return MDNSDiscovery.discoverAsync(context, 5000)
    }

    suspend fun discoverServerViaApi(): List<DiscoveredService> {
        return withContext(Dispatchers.IO) {
            try {
                val resp = api.lookupMDNS("_musicflow._tcp", 3)
                if (resp.code == 0) resp.data else emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    fun saveServerUrl(url: String) {
        prefs.edit().putString("server_url", url).apply()
        RetrofitClient.setServerUrl(url)
    }

    fun getServerUrl(): String {
        return prefs.getString("server_url", RetrofitClient.getServerUrl()) ?: RetrofitClient.getServerUrl()
    }

    // Playlist management (local SharedPreferences)
    fun getPlaylists(): List<Playlist> {
        val json = prefs.getString("playlists", null)
        if (json == null) return emptyList()
        val playlists = mutableListOf<Playlist>()
        json.split(";").filter { it.isNotEmpty() }.forEach { entry ->
            val parts = entry.split("|")
            if (parts.size >= 3) {
                playlists.add(Playlist(
                    id = parts[0].toLong(),
                    name = parts[1],
                    coverMusicId = parts[2].toLongOrNull() ?: 0,
                    musicIds = if (parts.size > 3) parts[3].split(",").mapNotNull { it.toLongOrNull() } else emptyList(),
                    createdAt = if (parts.size > 4) parts[4].toLongOrNull() ?: 0 else 0
                ))
            }
        }
        return playlists
    }

    fun savePlaylist(playlist: Playlist) {
        val playlists = getPlaylists().toMutableList()
        val existing = playlists.indexOfFirst { it.id == playlist.id }
        if (existing >= 0) playlists[existing] = playlist else playlists.add(playlist)
        savePlaylistsToPrefs(playlists)
    }

    fun deletePlaylist(id: Long) {
        val playlists = getPlaylists().filter { it.id != id }
        savePlaylistsToPrefs(playlists)
    }

    fun addMusicToPlaylist(playlistId: Long, musicId: Long) {
        val playlists = getPlaylists().toMutableList()
        val idx = playlists.indexOfFirst { it.id == playlistId }
        if (idx >= 0) {
            val p = playlists[idx]
            if (!p.musicIds.contains(musicId)) {
                playlists[idx] = p.copy(musicIds = p.musicIds + musicId)
                savePlaylistsToPrefs(playlists)
            }
        }
    }

    fun removeMusicFromPlaylist(playlistId: Long, musicId: Long) {
        val playlists = getPlaylists().toMutableList()
        val idx = playlists.indexOfFirst { it.id == playlistId }
        if (idx >= 0) {
            val p = playlists[idx]
            playlists[idx] = p.copy(musicIds = p.musicIds.filter { it != musicId })
            savePlaylistsToPrefs(playlists)
        }
    }

    private fun savePlaylistsToPrefs(playlists: List<Playlist>) {
        val json = playlists.joinToString(";") { p ->
            "${p.id}|${p.name}|${p.coverMusicId}|${p.musicIds.joinToString(",")}|${p.createdAt}"
        }
        prefs.edit().putString("playlists", json).apply()
    }
}