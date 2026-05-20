package com.musicflow.app.ui.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.musicflow.app.R
import com.musicflow.app.model.Music
import com.musicflow.app.service.MusicPlayerService

class PlayerActivity : AppCompatActivity() {

    private lateinit var titleText: TextView
    private lateinit var artistText: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var currentTimeText: TextView
    private lateinit var durationText: TextView
    private lateinit var prevBtn: ImageButton
    private lateinit var playPauseBtn: ImageButton
    private lateinit var nextBtn: ImageButton
    private lateinit var coverArt: ImageView

    private var playerService: MusicPlayerService? = null
    private var serviceBound = false
    private val handler = Handler(Looper.getMainLooper())

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            val binder = service as MusicPlayerService.PlayerBinder
            playerService = binder.getService()
            serviceBound = true
            setupListeners()
            updateUI()
        }
        override fun onServiceDisconnected(name: ComponentName) {
            serviceBound = false
            playerService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        titleText = findViewById(R.id.titleText)
        artistText = findViewById(R.id.artistText)
        seekBar = findViewById(R.id.seekBar)
        currentTimeText = findViewById(R.id.currentTimeText)
        durationText = findViewById(R.id.durationText)
        prevBtn = findViewById(R.id.prevBtn)
        playPauseBtn = findViewById(R.id.playPauseBtn)
        nextBtn = findViewById(R.id.nextBtn)
        coverArt = findViewById(R.id.coverArt)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Now Playing"

        prevBtn.setOnClickListener { playerService?.playPrev() }
        nextBtn.setOnClickListener { playerService?.playNext() }
        playPauseBtn.setOnClickListener {
            if (playerService?.isPlaying() == true) playerService?.pause()
            else playerService?.play()
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) playerService?.seekTo(progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        val intent = Intent(this, MusicPlayerService::class.java)
        bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    private fun setupListeners() {
        playerService?.setStateListener { playing ->
            playPauseBtn.setImageResource(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
        }
        playerService?.setTrackListener { music -> updateTrackInfo(music) }
    }

    private fun updateUI() {
        val music = playerService?.getCurrentMusic()
        if (music != null) updateTrackInfo(music)
        playPauseBtn.setImageResource(
            if (playerService?.isPlaying() == true) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
    }

    private fun updateTrackInfo(music: Music) {
        titleText.text = music.title
        artistText.text = music.artist.ifEmpty { "Unknown Artist" }
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            if (serviceBound && playerService != null) {
                val pos = playerService?.getCurrentPosition() ?: 0
                val dur = playerService?.getDuration() ?: 0
                seekBar.max = dur
                seekBar.progress = pos
                currentTimeText.text = formatTime(pos)
                durationText.text = formatTime(dur)
            }
            handler.postDelayed(this, 200)
        }
    }

    private fun formatTime(ms: Int): String {
        val s = ms / 1000
        val m = s / 60
        val sec = s % 60
        return "$m:${if (sec < 10) "0" else ""}$sec"
    }

    override fun onResume() {
        super.onResume()
        handler.post(progressRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(progressRunnable)
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)
        if (serviceBound) unbindService(connection)
        super.onDestroy()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}