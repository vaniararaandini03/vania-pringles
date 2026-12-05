package com.example.vra_pringles.home

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.vra_pringles.databinding.ActivityThirteenthBinding
import com.google.android.material.tabs.TabLayoutMediator

class ThirteenthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityThirteenthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityThirteenthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val fragments = listOf(
            TabCaptureFragment(),
            TabQrcodeFragment(),
            TabScanFragment()
        )

        val adapter = ThirteenthTabsAdapter(this, fragments)
        binding.viewPager.adapter = adapter

        val tabTitles = arrayOf("Capture Photo", "Generate QR", "Scan QR")
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()
    }
}
