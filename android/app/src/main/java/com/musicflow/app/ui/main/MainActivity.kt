package com.musicflow.app.ui.main

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.musicflow.app.R
import com.musicflow.app.databinding.ActivityMainBinding
import com.musicflow.app.service.MusicPlayerService
import com.musicflow.app.ui.search.SearchActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var playerService: MusicPlayerService? = null
    private var serviceBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            val binder = service as MusicPlayerService.PlayerBinder
            playerService = binder.getService()
            serviceBound = true
        }
        override fun onServiceDisconnected(name: ComponentName) {
            serviceBound = false
            playerService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val pagerAdapter = MainPagerAdapter(this)
        binding.viewPager.adapter = pagerAdapter

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                binding.bottomNav.menu.getItem(position).isChecked = true
            }
        })

        binding.bottomNav.setOnItemSelectedListener { item ->
            binding.viewPager.currentItem = when (item.itemId) {
                R.id.nav_all -> 0
                R.id.nav_genre -> 1
                R.id.nav_playlist -> 2
                R.id.nav_discover -> 3
                else -> 0
            }
            true
        }

        binding.searchBtn.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        val intent = Intent(this, MusicPlayerService::class.java)
        bindService(intent, connection, Context.BIND_AUTO_CREATE)
        startService(intent)
    }

    fun getPlayerService(): MusicPlayerService? = playerService

    private class MainPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = 4
        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> MusicListFragment()
                1 -> GenreFragment()
                2 -> PlaylistFragment()
                3 -> DiscoverFragment()
                else -> MusicListFragment()
            }
        }
    }

    override fun onDestroy() {
        if (serviceBound) unbindService(connection)
        super.onDestroy()
    }
}