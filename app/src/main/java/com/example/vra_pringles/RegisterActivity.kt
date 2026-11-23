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
            finish() // Menutup RegisterActivity dan kembali ke LoginActivity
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

        // Tombol Selanjutnya (Simpan ke SharedPreferences & Insert ke Supabase)
        binding.btnNext.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()

            val selectedRadioId = binding.rgGender.checkedRadioButtonId
            val gender = if (selectedRadioId != -1) {
                findViewById<RadioButton>(selectedRadioId).text.toString()
            } else ""

            // Validasi input dasar sebelum kirim ke Supabase
            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Nama, Email, dan Password wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "Password dan Konfirmasi Password tidak sama!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Simpan ke SharedPreferences seperti alur sebelumnya
            val sharedPref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            val editor = sharedPref.edit()
            editor.putString("NAME", name)
            editor.putString("EMAIL", email)
            editor.putString("DOB", selectedDob)
            editor.putString("GENDER", gender)
            editor.putString("USERNAME", username)
            editor.putString("PASSWORD", password)
            editor.putString("CONFIRM_PASSWORD", confirmPassword)
            editor.apply()

            // Kirim data Register ke tabel users di Supabase
            binding.btnNext.isEnabled = false
            lifecycleScope.launch {
                try {
                    val userBaru = UserModel(
                        nama = name,
                        email = email,
                        password = password,
                        role = "customer"
                    )

                    val response = SupabaseApiClient.apiService.registerUser(userBaru)
                    binding.btnNext.isEnabled = true

                    if (response.isSuccessful) {
                        Toast.makeText(this@RegisterActivity, "Register berhasil tersimpan ke Supabase!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@RegisterActivity, VerificationActivity::class.java)
                        startActivity(intent)
                    } else {
                        val errorMsg = response.errorBody()?.string() ?: "Kode ${response.code()}"
                        Toast.makeText(this@RegisterActivity, "Gagal register: $errorMsg", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    binding.btnNext.isEnabled = true
                    Toast.makeText(this@RegisterActivity, "Error koneksi: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}