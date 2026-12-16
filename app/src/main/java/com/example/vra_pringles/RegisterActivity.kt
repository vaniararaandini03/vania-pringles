package com.example.vra_pringles

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.UserModel
import com.example.vra_pringles.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch
import java.util.Calendar

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private var selectedDob: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Tombol Kembali ke Login
        binding.btnBackToLogin.setOnClickListener {
            finish()
        }

        // Setup DatePicker
        binding.etDob.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePickerDialog = DatePickerDialog(this, { _, y, m, d ->
                selectedDob = "$d/${m + 1}/$y"
                binding.etDob.setText(selectedDob)
            }, year, month, day)

            datePickerDialog.show()
        }

        // Tombol Selanjutnya
        binding.btnNext.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val dob = binding.etDob.text.toString().trim().ifEmpty { selectedDob }
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()

            val selectedRadioId = binding.rgGender.checkedRadioButtonId
            val gender = if (selectedRadioId != -1) {
                findViewById<RadioButton>(selectedRadioId).text.toString()
            } else ""

            // Validasi seluruh input wajib diisi
            if (name.isEmpty() || email.isEmpty() || dob.isEmpty() ||
                gender.isEmpty() || username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()
            ) {
                Toast.makeText(this, "Semua data registrasi wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "Password dan Konfirmasi Password tidak sama!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Simpan ke SharedPreferences
            val sharedPref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            sharedPref.edit().apply {
                putString("NAME", name)
                putString("EMAIL", email)
                putString("DOB", dob)
                putString("GENDER", gender)
                putString("USERNAME", username)
                putString("PASSWORD", password)
                putString("CONFIRM_PASSWORD", confirmPassword)
                apply()
            }

            // Ubah status tombol saat memproses
            binding.btnNext.isEnabled = false
            binding.btnNext.text = "Memproses..."

            lifecycleScope.launch {
                try {
                    val userBaru = UserModel(
                        nama = name,
                        email = email,
                        password = password,
                        role = "customer"
                    )
                    val response = SupabaseApiClient.apiService.registerUser(userBaru)
                    if (response.isSuccessful) {
                        Toast.makeText(this@RegisterActivity, "Data tersimpan ke Supabase!", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    // Tetap lanjutkan ke halaman verifikasi meskipun mode offline / koneksi lambat
                } finally {
                    binding.btnNext.isEnabled = true
                    binding.btnNext.text = "Selanjutnya"
                    startActivity(Intent(this@RegisterActivity, VerificationActivity::class.java))
                }
            }
        }
    }
}