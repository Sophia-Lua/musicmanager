package com.musicflow.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.musicflow.app.model.Music
import com.musicflow.app.network.RetrofitClient
import com.musicflow.app.ui.player.PlayerActivity
import java.io.IOException

class MusicPlayerService : Service() {
    companion object {
        private const val TAG = "MusicPlayerService"
        private const val CHANNEL_ID = "musicflow_player"
        private const val NOTIFICATION_ID = 1
    }

    private var mediaPlayer: MediaPlayer? = null
    private var currentMusic: Music? = null
    private var playQueue: List<Music> = emptyList()
    private var playIndex: Int = -1
    private var isPrepared = false

    val binder = PlayerBinder()

    inner class PlayerBinder : Binder() {
        fun getService(): MusicPlayerService = this@MusicPlayerService
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initMediaPlayer()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "PLAY" -> play()
            "PAUSE" -> pause()
            "STOP" -> stopSelf()
            "NEXT" -> playNext()
            "PREV" -> playPrev()
        }
        return START_STICKY
    }

    private fun initMediaPlayer() {
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener {
                isPrepared = true
                start()
                showNotification()
                notifyStateChanged(true)
            }
            setOnCompletionListener {
                playNext()
            }
            setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                notifyError("Playback error")
                true
            }
        }
    }

    fun playMusic(music: Music) {
        currentMusic = music
        isPrepared = false
        mediaPlayer?.reset()
        val url = RetrofitClient.getServerUrl().let { base ->
            val apiBase = if (base.endsWith("/api/")) base else "$base/api/"
            "${apiBase}music/${music.id}/file"
        }
        try {
            mediaPlayer?.setDataSource(url)
            mediaPlayer?.prepareAsync()
            notifyTrackChanged(music)
        } catch (e: IOException) {
            Log.e(TAG, "setDataSource error: ${e.message}")
            notifyError("Cannot play this track")
        }
    }

    fun playQueue(queue: List<Music>, startIndex: Int = 0) {
        playQueue = queue
        playIndex = startIndex
        if (queue.isNotEmpty() && startIndex < queue.size) {
            playMusic(queue[startIndex])
        }
    }

    fun play() {
        if (isPrepared) {
            mediaPlayer?.start()
            notifyStateChanged(true)
            showNotification()
        }
    }

    fun pause() {
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.pause()
            notifyStateChanged(false)
            showNotification()
        }
    }

    fun playNext() {
        if (playQueue.isEmpty()) return
        playIndex = (playIndex + 1) % playQueue.size
        playMusic(playQueue[playIndex])
    }

    fun playPrev() {
        if (playQueue.isEmpty()) return
        playIndex = (playIndex - 1 + playQueue.size) % playQueue.size
        playMusic(playQueue[playIndex])
    }

    fun seekTo(position: Int) {
        if (isPrepared) mediaPlayer?.seekTo(position)
    }

    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0
    fun getDuration(): Int = mediaPlayer?.duration ?: 0
    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true
    fun getCurrentMusic(): Music? = currentMusic
    fun getPlayQueue(): List<Music> = playQueue
    fun getPlayIndex(): Int = playIndex

    override fun onDestroy() {
        mediaPlayer?.release()
        mediaPlayer = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Music Player",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Music playback notification"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun showNotification() {
        val music = currentMusic ?: return
        val intent = Intent(this, PlayerActivity::class.java)
        val pi = PendingIntent.getActivity(this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(music.title)
            .setContentText(music.artist)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private var stateListener: ((Boolean) -> Unit)? = null
    private var trackListener: ((Music) -> Unit)? = null
    private var errorListener: ((String) -> Unit)? = null

    fun setStateListener(l: (Boolean) -> Unit) { stateListener = l }
    fun setTrackListener(l: (Music) -> Unit) { trackListener = l }
    fun setErrorListener(l: (String) -> Unit) { errorListener = l }

    private fun notifyStateChanged(playing: Boolean) { stateListener?.invoke(playing) }
    private fun notifyTrackChanged(music: Music) { trackListener?.invoke(music) }
    private fun notifyError(msg: String) { errorListener?.invoke(msg) }
}