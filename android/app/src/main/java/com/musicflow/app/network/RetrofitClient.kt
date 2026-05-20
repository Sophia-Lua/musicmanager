package com.musicflow.app.network

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private var baseUrl: String = "http://192.168.64.126:8080/api/"
    private lateinit var retrofit: Retrofit
    private lateinit var musicApi: MusicApi

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    fun init(context: Context) {
        buildRetrofit()
    }

    fun setServerUrl(url: String) {
        baseUrl = if (url.endsWith("/api/")) url else "${url}/api/"
        buildRetrofit()
    }

    fun getServerUrl(): String = baseUrl

    private fun buildRetrofit() {
        retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        musicApi = retrofit.create(MusicApi::class.java)
    }

    fun getApi(): MusicApi = musicApi
}