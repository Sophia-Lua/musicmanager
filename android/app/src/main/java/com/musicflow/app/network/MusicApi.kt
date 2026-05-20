package com.musicflow.app.network

import com.musicflow.app.model.*
import retrofit2.http.*

interface MusicApi {
    @GET("music")
    suspend fun listMusic(@Query("page") page: Int, @Query("page_size") pageSize: Int): ApiResponse<MusicListResponse>

    @GET("music/{id}")
    suspend fun getMusic(@Path("id") id: Long): ApiResponse<Music>

    @GET("music/{id}/stream")
    suspend fun getStreamInfo(@Path("id") id: Long): ApiResponse<StreamInfo>

    @GET("music/search")
    suspend fun searchMusic(@Query("q") query: String, @Query("page") page: Int, @Query("page_size") pageSize: Int): ApiResponse<MusicListResponse>

    @GET("genres")
    suspend fun listGenres(): ApiResponse<List<String>>

    @GET("genres/{genre}")
    suspend fun listByGenre(@Path("genre") genre: String, @Query("page") page: Int, @Query("page_size") pageSize: Int): ApiResponse<MusicListResponse>

    @GET("mdns/status")
    suspend fun getMDNSStatus(): ApiResponse<MDNSStatus>

    @GET("mdns/lookup")
    suspend fun lookupMDNS(@Query("service") service: String, @Query("timeout") timeout: Int): ApiResponse<List<DiscoveredService>>

    @GET("mdns/interfaces")
    suspend fun listInterfaces(): ApiResponse<List<InterfaceInfo>>
}

data class InterfaceInfo(
    val name: String,
    val index: Int,
    val mtu: Int,
    val flags: String,
    val addrs: List<String>
)