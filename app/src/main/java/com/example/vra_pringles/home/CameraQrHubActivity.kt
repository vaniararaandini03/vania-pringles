package com.example.vra_pringles.home

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.vra_pringles.databinding.ActivityCameraQrHubBinding
import com.google.android.material.tabs.TabLayoutMediator

class CameraQrHubActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraQrHubBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraQrHubBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val fragments = listOf(
            TabCaptureFragment(),
            TabQrcodeFragment(),
            TabScanFragment()
        )

        val adapter = CameraQrTabsAdapter(this, fragments)
        binding.viewPager.adapter = adapter

        val tabTitles = arrayOf("Capture Photo", "Generate QR", "Scan QR")
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()
    }
}
