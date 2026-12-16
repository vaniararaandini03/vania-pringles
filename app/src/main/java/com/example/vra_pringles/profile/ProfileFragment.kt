package com.example.vra_pringles.profile

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import com.example.vra_pringles.R
import com.example.vra_pringles.databinding.FragmentProfileBinding
import com.example.vra_pringles.menu.OrderHistoryActivity
import com.example.vra_pringles.menu.PromoGridActivity
import java.io.File

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("is_dark_mode", false)

        binding.switchDarkMode.isChecked = isDarkMode
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit { putBoolean("is_dark_mode", isChecked) }
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        val openEditListener = View.OnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }
        binding.btnEditProfile.setOnClickListener(openEditListener)
        binding.frameAvatarEdit.setOnClickListener(openEditListener)

        binding.btnOpenOrderHistory.setOnClickListener {
            startActivity(Intent(requireContext(), OrderHistoryActivity::class.java))
        }

        binding.btnOpenPromoGrid.setOnClickListener {
            startActivity(Intent(requireContext(), PromoGridActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadSavedProfile()
    }

    private fun loadSavedProfile() {
        if (!isAdded) return
        val profilePref = requireContext().getSharedPreferences("kafe_jambang_profile", Context.MODE_PRIVATE)

        binding.tvProfileName.text = profilePref.getString("PROFILE_NAME", "Vania Rara Andini")
        binding.tvProfileRole.text = profilePref.getString("PROFILE_ROLE", "Android Developer")
        binding.tvProfileSocial.text = profilePref.getString(
            "PROFILE_SOCIAL",
            "Instagram: @vaniandinii_\nGitHub: github.com/vaniararaandini03"
        )
        binding.tvProfileHobby.text = profilePref.getString(
            "PROFILE_HOBBY",
            "Nonton Film, Mendengarkan Musik, dan Jajan"
        )
        binding.tvProfileStrength.text = profilePref.getString(
            "PROFILE_STRENGTH",
            "Problem Solving, Pantang Menyerah, dan Kemampuan Adaptasi Cepat"
        )

        val avatarFile = File(requireContext().filesDir, "custom_profile_avatar.jpg")
        val savedPreset = profilePref.getInt("PROFILE_PRESET_RES", 0)
        when {
            avatarFile.exists() -> {
                BitmapFactory.decodeFile(avatarFile.absolutePath)?.let {
                    binding.imgProfileAvatar.setImageBitmap(it)
                }
            }
            savedPreset != 0 -> binding.imgProfileAvatar.setImageResource(savedPreset)
            else -> binding.imgProfileAvatar.setImageResource(R.drawable.vania)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}