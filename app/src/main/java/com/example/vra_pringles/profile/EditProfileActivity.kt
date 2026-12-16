package com.example.vra_pringles.profile

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.example.vra_pringles.R
import com.example.vra_pringles.databinding.ActivityEditProfileBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.io.File
import java.io.FileOutputStream

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private var selectedPhotoUri: Uri? = null
    private var selectedPresetResId: Int? = null
    private var activePickerSheet: BottomSheetDialog? = null

    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
            selectedPresetResId = null
            binding.imgEditAvatarPreview.setImageURI(uri)
            activePickerSheet?.dismiss()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarEditProfile.setNavigationOnClickListener { finish() }
        binding.btnCancelProfileEdit.setOnClickListener { finish() }

        val profilePref = getSharedPreferences("kafe_jambang_profile", Context.MODE_PRIVATE)

        // Isi biodata saat ini
        binding.etProfileNameInput.setText(
            profilePref.getString("PROFILE_NAME", "Vania Rara Andini")
        )
        binding.etProfileRoleInput.setText(
            profilePref.getString("PROFILE_ROLE", "Android Developer")
        )
        binding.etProfileSocialInput.setText(
            profilePref.getString("PROFILE_SOCIAL", "Instagram: @vaniandinii_\nGitHub: github.com/vaniararaandini03")
        )
        binding.etProfileHobbyInput.setText(
            profilePref.getString("PROFILE_HOBBY", "Nonton Film, Mendengarkan Musik, dan Jajan")
        )
        binding.etProfileStrengthInput.setText(
            profilePref.getString("PROFILE_STRENGTH", "Problem Solving, Pantang Menyerah, dan Kemampuan Adaptasi Cepat")
        )

        // Tampilkan foto saat ini
        val avatarFile = File(filesDir, "custom_profile_avatar.jpg")
        val savedPreset = profilePref.getInt("PROFILE_PRESET_RES", 0)
        when {
            avatarFile.exists() -> {
                BitmapFactory.decodeFile(avatarFile.absolutePath)?.let {
                    binding.imgEditAvatarPreview.setImageBitmap(it)
                }
            }
            savedPreset != 0 -> binding.imgEditAvatarPreview.setImageResource(savedPreset)
            else -> binding.imgEditAvatarPreview.setImageResource(R.drawable.vania)
        }

        // Klik tombol Ganti Foto Profil -> Buka Galeri In-App yang punya tombol Back jelas
        binding.btnOpenDeviceGallery.setOnClickListener {
            showInAppPhotoGallery()
        }
        binding.imgEditAvatarPreview.setOnClickListener {
            showInAppPhotoGallery()
        }

        // Simpan perubahan
        binding.btnSaveProfileEdit.setOnClickListener {
            val newName = binding.etProfileNameInput.text.toString().trim()
            val newRole = binding.etProfileRoleInput.text.toString().trim()
            val newSocial = binding.etProfileSocialInput.text.toString().trim()
            val newHobby = binding.etProfileHobbyInput.text.toString().trim()
            val newStrength = binding.etProfileStrengthInput.text.toString().trim()

            if (newName.isEmpty()) {
                Toast.makeText(this, "Nama tidak boleh kosong!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedPhotoUri != null) {
                saveImageToInternalStorage(selectedPhotoUri!!)
                profilePref.edit { remove("PROFILE_PRESET_RES") }
            } else if (selectedPresetResId != null) {
                if (avatarFile.exists()) avatarFile.delete()
                profilePref.edit { putInt("PROFILE_PRESET_RES", selectedPresetResId!!) }
            }

            profilePref.edit {
                putString("PROFILE_NAME", newName)
                putString("PROFILE_ROLE", newRole.ifEmpty { "Android Developer" })
                putString("PROFILE_SOCIAL", newSocial)
                putString("PROFILE_HOBBY", newHobby)
                putString("PROFILE_STRENGTH", newStrength)
            }

            Toast.makeText(this, "Profil berhasil disimpan!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun showInAppPhotoGallery() {
        val sheet = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_photo_picker, null)
        sheet.setContentView(view)

        sheet.setOnShowListener { d ->
            val bs = (d as BottomSheetDialog).findViewById<FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            bs?.setBackgroundColor(Color.TRANSPARENT)
        }

        // Tombol Back jelas di dalam galeri
        view.findViewById<ImageButton>(R.id.btnBackFromGallery).setOnClickListener {
            sheet.dismiss()
        }

        view.findViewById<LinearLayout>(R.id.optPhotoVania).setOnClickListener {
            selectedPresetResId = R.drawable.vania
            selectedPhotoUri = null
            binding.imgEditAvatarPreview.setImageResource(R.drawable.vania)
            sheet.dismiss()
        }

        view.findViewById<LinearLayout>(R.id.optPhotoCafe).setOnClickListener {
            selectedPresetResId = R.drawable.logo_cafe_jambang
            selectedPhotoUri = null
            binding.imgEditAvatarPreview.setImageResource(R.drawable.logo_cafe_jambang)
            sheet.dismiss()
        }

        view.findViewById<LinearLayout>(R.id.optPhotoStorage).setOnClickListener {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        activePickerSheet = sheet
        sheet.show()
    }

    private fun saveImageToInternalStorage(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return
            val destFile = File(filesDir, "custom_profile_avatar.jpg")
            FileOutputStream(destFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal menyimpan foto", Toast.LENGTH_SHORT).show()
        }
    }
}