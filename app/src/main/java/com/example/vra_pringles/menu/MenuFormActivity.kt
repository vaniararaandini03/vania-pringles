package com.example.vra_pringles.menu

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.databinding.ActivityMenuFormBinding
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class MenuFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMenuFormBinding
    private var isEditMode = false
    private var editMenuId: Long = 0L
    private var selectedCategory = "Coffee"
    private val formatRupiah = NumberFormat.getNumberInstance(Locale("in", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMenuFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isEditMode = intent.getBooleanExtra("IS_EDIT", false)
        editMenuId = intent.getLongExtra("MENU_ID", 0L)

        // Setup Toolbar & Tombol Kembali
        binding.toolbarMenuForm.title = if (isEditMode) "Edit Data Menu" else "Tambah Menu Baru"
        binding.btnFormSave.text = if (isEditMode) "Simpan Perubahan" else "Simpan Menu"
        binding.toolbarMenuForm.setNavigationOnClickListener { finish() }
        binding.btnFormCancel.setOnClickListener { finish() }

        // Jika mode Edit, isi data awal
        if (isEditMode) {
            val nama = intent.getStringExtra("MENU_NAME") ?: ""
            val kategori = intent.getStringExtra("MENU_CATEGORY") ?: "Coffee"
            val harga = intent.getIntExtra("MENU_PRICE", 0)
            val stok = intent.getIntExtra("MENU_STOCK", 10)

            binding.etFormMenuName.setText(nama)
            binding.etFormMenuPrice.setText(harga.toString())
            binding.etFormMenuStock.setText(stok.toString())
            selectedCategory = kategori

            when {
                kategori.equals("Non-Coffee", true) -> binding.chipNonCoffee.isChecked = true
                kategori.equals("Makanan", true) -> binding.chipMakanan.isChecked = true
                kategori.equals("Pastry", true) -> binding.chipPastry.isChecked = true
                else -> binding.chipCoffee.isChecked = true
            }
        }

        // Listener Kategori ChipGroup
        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedCategory = when (checkedIds.firstOrNull()) {
                binding.chipNonCoffee.id -> "Non-Coffee"
                binding.chipMakanan.id -> "Makanan"
                binding.chipPastry.id -> "Pastry"
                else -> "Coffee"
            }
            updateLivePreview()
        }

        // Stepper Stok (- / +)
        binding.btnFormMinusStock.setOnClickListener {
            val current = binding.etFormMenuStock.text.toString().toIntOrNull() ?: 0
            if (current > 0) {
                binding.etFormMenuStock.setText((current - 1).toString())
            }
        }

        binding.btnFormPlusStock.setOnClickListener {
            val current = binding.etFormMenuStock.text.toString().toIntOrNull() ?: 0
            binding.etFormMenuStock.setText((current + 1).toString())
        }

        // Live Preview Watcher
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateLivePreview()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.etFormMenuName.addTextChangedListener(watcher)
        binding.etFormMenuPrice.addTextChangedListener(watcher)
        binding.etFormMenuStock.addTextChangedListener(watcher)

        updateLivePreview()

        // Tombol Simpan
        binding.btnFormSave.setOnClickListener {
            saveMenuData()
        }
    }

    private fun updateLivePreview() {
        val nama = binding.etFormMenuName.text.toString().trim().ifEmpty { "Nama Menu Baru" }
        val harga = binding.etFormMenuPrice.text.toString().toIntOrNull() ?: 0
        val stok = binding.etFormMenuStock.text.toString().toIntOrNull() ?: 0

        binding.tvPreviewCategory.text = selectedCategory
        binding.tvPreviewName.text = nama
        binding.tvPreviewPriceStock.text = "Rp ${formatRupiah.format(harga)} • Stok: $stok"

        Glide.with(this)
            .load(getImageUrlByMenu(nama, selectedCategory))
            .into(binding.imgPreviewMenu)
    }

    private fun saveMenuData() {
        val nama = binding.etFormMenuName.text.toString().trim()
        val harga = binding.etFormMenuPrice.text.toString().toIntOrNull() ?: 0
        val stok = binding.etFormMenuStock.text.toString().toIntOrNull() ?: 0

        if (nama.isEmpty()) {
            binding.etFormMenuName.error = "Nama menu wajib diisi!"
            binding.etFormMenuName.requestFocus()
            return
        }
        if (harga <= 0) {
            binding.etFormMenuPrice.error = "Harga harus lebih dari 0!"
            binding.etFormMenuPrice.requestFocus()
            return
        }

        binding.btnFormSave.isEnabled = false
        binding.btnFormSave.text = "Menyimpan..."

        val menuId = if (isEditMode && editMenuId != 0L) editMenuId else System.currentTimeMillis()
        val menuData = MenuModel(
            id = menuId,
            nama_menu = nama,
            kategori = selectedCategory,
            harga = harga,
            stok = stok
        )

        // Simpan ke cache lokal dulu agar tetap tersimpan permanen
        saveToLocalCache(menuData, isEditMode)

        lifecycleScope.launch {
            try {
                if (isEditMode) {
                    val res = SupabaseApiClient.apiService.updateMenu("eq.$menuId", menuData)
                    if (res.isSuccessful) {
                        Toast.makeText(this@MenuFormActivity, "Menu berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MenuFormActivity, "Perubahan tersimpan di perangkat!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val res = SupabaseApiClient.apiService.createMenu(menuData)
                    if (res.isSuccessful) {
                        Toast.makeText(this@MenuFormActivity, "Menu baru berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MenuFormActivity, "Menu tersimpan di perangkat!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                Toast.makeText(this@MenuFormActivity, "Menu tersimpan di perangkat (offline)!", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }

    private fun saveToLocalCache(menu: MenuModel, isEdit: Boolean) {
        val sharedPref = getSharedPreferences("kafe_jambang_menu_cache", Context.MODE_PRIVATE)
        val json = sharedPref.getString("cached_menus", null)
        val type = object : TypeToken<MutableList<MenuModel>>() {}.type
        val list: MutableList<MenuModel> = if (!json.isNullOrEmpty()) {
            Gson().fromJson(json, type) ?: mutableListOf()
        } else {
            mutableListOf()
        }

        if (isEdit) {
            val idx = list.indexOfFirst { it.id == menu.id }
            if (idx >= 0) list[idx] = menu else list.add(menu)
        } else {
            list.add(menu)
        }

        sharedPref.edit().putString("cached_menus", Gson().toJson(list)).apply()
    }

    private fun getImageUrlByMenu(name: String, category: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("matcha") -> "https://images.unsplash.com/photo-1515823064-d6e0c04616a7?w=500"
            lower.contains("choco") || lower.contains("coklat") -> "https://images.unsplash.com/photo-1542990253-0d0f5be5f0ed?w=500"
            lower.contains("caramel") || lower.contains("latte") -> "https://images.unsplash.com/photo-1572442388796-11668a67e53d?w=500"
            category.equals("Makanan", true) || category.equals("Pastry", true) ->
                "https://images.unsplash.com/photo-1555507036-ab1f4038808a?w=500"
            else -> "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?w=500"
        }
    }
}