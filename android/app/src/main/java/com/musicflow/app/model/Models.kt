package com.musicflow.app.model

data class ApiResponse<T>(
    val code: Int,
    val message: String,
    val data: T
)

data class Music(
    val id: Long,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val duration: Int = 0,
    val file_name: String = "",
    val file_size: Long = 0,
    val file_type: String = "",
    val cover_url: String = "",
    val created_at: String = "",
    val updated_at: String = ""
)

data class MusicListResponse(
    val total: Long,
    val items: List<Music>
)

data class StreamInfo(
    val id: Long,
    val title: String,
    val artist: String,
    val duration: Int,
    val url: String,
    val cover_url: String = ""
)

data class MDNSStatus(
    val enabled: Boolean,
    val service_name: String,
    val service_type: String
)

data class DiscoveredService(
    val name: String,
    val host: String,
    val addr_v4: String = "",
    val addr_v6: String = "",
    val port: Int,
    val info: List<String> = emptyList()
)

data class Playlist(
    val id: Long,
    val name: String,
    val coverMusicId: Long = 0,
    val musicIds: List<Long> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class PlaylistWithMusic(
    val playlist: Playlist,
    val musics: List<Music> = emptyList()
)