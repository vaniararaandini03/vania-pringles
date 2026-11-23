package com.example.vra_pringles.menu

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.BahanBakuModel
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.databinding.FragmentMenuBinding
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class MenuFragment : Fragment() {

    private var _binding: FragmentMenuBinding? = null
    private val binding get() = _binding!!
    private lateinit var menuAdapter: MenuSupabaseAdapter
    private var allMenuList: List<MenuModel> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup RecyclerView Grid 2 Kolom
        menuAdapter = MenuSupabaseAdapter(
            listMenu = emptyList(),
            onItemClick = { menu -> showBuyDialog(menu) },
            onEditClick = { menu -> showMenuFormDialog(menu) },
            onDeleteClick = { menu -> confirmDeleteMenu(menu) }
        )
        binding.rvMenuSupabase.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvMenuSupabase.adapter = menuAdapter

        // Aktifkan Kolom Pencarian (Search)
        setupSearchFilter(binding.root)

        // Tombol Tambah Menu (CREATE)
        binding.btnAddMenu.setOnClickListener {
            showMenuFormDialog(null)
        }

        // Event Listener Tombol/Card Kalender Reservasi
        val openCalendarListener = View.OnClickListener { showDatePicker() }
        binding.btnOpenCalendar.setOnClickListener(openCalendarListener)
        binding.cardCalendar.setOnClickListener(openCalendarListener)

        // Ambil Data Menu saat halaman dibuka (READ)
        loadMenus()
    }

    // ================= TRANSAKSI PEMBELIAN (MENGURANGI STOK MENU & BAHAN BAKU) =================
    private fun showBuyDialog(menu: MenuModel) {
        if (menu.stok <= 0) {
            Toast.makeText(requireContext(), "Stok ${menu.nama_menu} habis!", Toast.LENGTH_SHORT).show()
            return
        }

        val formatRupiah = NumberFormat.getNumberInstance(Locale("in", "ID"))

        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val tvInfo = TextView(requireContext()).apply {
            text = "Harga Satuan: Rp ${formatRupiah.format(menu.harga)}\nStok Tersedia: ${menu.stok}"
            textSize = 14f
            setPadding(0, 0, 0, 20)
        }

        val etQty = EditText(requireContext()).apply {
            hint = "Jumlah beli (maks: ${menu.stok})"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("1")
        }

        val tvTotalBayar = TextView(requireContext()).apply {
            text = "Total Bayar: Rp ${formatRupiah.format(menu.harga)}"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 24, 0, 8)
        }

        etQty.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val qty = s?.toString()?.toIntOrNull() ?: 0
                val total = qty * menu.harga
                tvTotalBayar.text = "Total Bayar: Rp ${formatRupiah.format(total)}"
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        layout.addView(tvInfo)
        layout.addView(etQty)
        layout.addView(tvTotalBayar)

        AlertDialog.Builder(requireContext())
            .setTitle("Pesanan: ${menu.nama_menu}")
            .setView(layout)
            .setPositiveButton("Bayar & Selesaikan") { _, _ ->
                val qty = etQty.text.toString().toIntOrNull() ?: 0
                if (qty <= 0) {
                    Toast.makeText(requireContext(), "Jumlah beli minimal 1!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (qty > menu.stok) {
                    Toast.makeText(requireContext(), "Stok tidak mencukupi (tersisa ${menu.stok})!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val menuId = menu.id ?: return@setPositiveButton
                val sisaStokBaru = menu.stok - qty
                val totalHarga = menu.harga * qty

                val updatedMenu = MenuModel(
                    nama_menu = menu.nama_menu,
                    kategori = menu.kategori,
                    harga = menu.harga,
                    stok = sisaStokBaru
                )

                lifecycleScope.launch {
                    try {
                        // 1. Kurangi stok di tabel menus
                        val res = SupabaseApiClient.apiService.updateMenu("eq.$menuId", updatedMenu)
                        if (res.isSuccessful) {
                            // 2. Kurangi juga stok bahan baku terkait di tabel bahan_baku
                            val bahanTerpakai = kurangiBahanBakuOtomatis(menu, qty)

                            val pesan = if (bahanTerpakai.isNotEmpty()) {
                                "Pembayaran Rp ${formatRupiah.format(totalHarga)} berhasil!\nStok menu & bahan baku ($bahanTerpakai) berkurang."
                            } else {
                                "Pembayaran Rp ${formatRupiah.format(totalHarga)} berhasil! Sisa stok: $sisaStokBaru"
                            }

                            Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                            loadMenus()
                        } else {
                            Toast.makeText(requireContext(), "Gagal memproses pesanan (${res.code()})", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ================= PENGURANGAN BAHAN BAKU BERDASARKAN MENU YANG DIBELI =================
    private suspend fun kurangiBahanBakuOtomatis(menu: MenuModel, qty: Int): String {
        return try {
            val listBahan = SupabaseApiClient.apiService.getBahanBaku()
            val namaMenuLower = menu.nama_menu.lowercase()
            val kategoriLower = menu.kategori.lowercase()

            // Tentukan kata kunci bahan baku yang terpakai oleh menu ini
            val kataKunciBahan = mutableListOf<String>()
            when {
                namaMenuLower.contains("matcha") -> {
                    kataKunciBahan.add("matcha")
                    kataKunciBahan.add("susu")
                }
                namaMenuLower.contains("caramel") -> {
                    kataKunciBahan.add("kopi")
                    kataKunciBahan.add("caramel")
                    kataKunciBahan.add("susu")
                }
                namaMenuLower.contains("choco") || namaMenuLower.contains("coklat") -> {
                    kataKunciBahan.add("chocolate")
                    kataKunciBahan.add("coklat")
                    kataKunciBahan.add("susu")
                }
                namaMenuLower.contains("kentang") || namaMenuLower.contains("fries") -> {
                    kataKunciBahan.add("kentang")
                }
                namaMenuLower.contains("tea") || namaMenuLower.contains("thea") || namaMenuLower.contains("teh") -> {
                    kataKunciBahan.add("teh")
                    kataKunciBahan.add("tea")
                    kataKunciBahan.add("susu")
                }
                kategoriLower == "coffee" || namaMenuLower.contains("coffee") || namaMenuLower.contains("latte") -> {
                    kataKunciBahan.add("kopi")
                    kataKunciBahan.add("susu")
                }
                else -> {
                    // Cocokkan langsung jika nama menu sama dengan item di bahan_baku
                    kataKunciBahan.add(namaMenuLower)
                }
            }

            val bahanUpdatedNames = mutableListOf<String>()
            for (bahan in listBahan) {
                val namaBahanLower = bahan.nama_bahan.lowercase()
                val cocok = kataKunciBahan.any { key ->
                    namaBahanLower.contains(key) || namaMenuLower.contains(namaBahanLower)
                }

                if (cocok && bahan.id != null && bahan.jumlah > 0) {
                    val jumlahBaru = maxOf(0, bahan.jumlah - qty)
                    val resBahan = SupabaseApiClient.apiService.updateBahanBaku(
                        "eq.${bahan.id}",
                        BahanBakuModel(
                            nama_bahan = bahan.nama_bahan,
                            jumlah = jumlahBaru,
                            satuan = bahan.satuan
                        )
                    )
                    if (resBahan.isSuccessful) {
                        bahanUpdatedNames.add(bahan.nama_bahan)
                    }
                }
            }
            bahanUpdatedNames.joinToString(", ")
        } catch (e: Exception) {
            ""
        }
    }

    // ================= SEARCH FILTER =================
    private fun setupSearchFilter(rootView: View) {
        val searchInput = findSearchView(rootView)
        when (searchInput) {
            is EditText -> {
                searchInput.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        filterMenus(s?.toString().orEmpty())
                    }
                    override fun afterTextChanged(s: Editable?) {}
                })
            }
            is SearchView -> {
                searchInput.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(query: String?): Boolean {
                        filterMenus(query.orEmpty())
                        return true
                    }
                    override fun onQueryTextChange(newText: String?): Boolean {
                        filterMenus(newText.orEmpty())
                        return true
                    }
                })
            }
        }
    }

    private fun findSearchView(view: View): View? {
        if (view is EditText || view is SearchView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findSearchView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun filterMenus(query: String) {
        val keyword = query.trim().lowercase()
        if (keyword.isEmpty()) {
            menuAdapter.updateData(allMenuList)
        } else {
            val filtered = allMenuList.filter { menu ->
                menu.nama_menu.lowercase().contains(keyword) ||
                        menu.kategori.lowercase().contains(keyword)
            }
            menuAdapter.updateData(filtered)
        }
    }

    // ================= READ =================
    private fun loadMenus() {
        lifecycleScope.launch {
            try {
                val data = SupabaseApiClient.apiService.getMenus()
                allMenuList = data
                menuAdapter.updateData(data)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat menu: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= CREATE & UPDATE DIALOG =================
    private fun showMenuFormDialog(existingMenu: MenuModel?) {
        val isEdit = existingMenu != null
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val etNama = EditText(requireContext()).apply {
            hint = "Nama Menu (misal: Nasi Goreng Jambang)"
            setText(existingMenu?.nama_menu ?: "")
        }

        val kategoriOptions = arrayOf("Coffee", "Non-Coffee", "Makanan", "Pastry")
        val spinnerKategori = Spinner(requireContext()).apply {
            val spinnerAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                kategoriOptions
            )
            adapter = spinnerAdapter

            if (existingMenu != null) {
                val index = kategoriOptions.indexOfFirst {
                    it.equals(existingMenu.kategori, ignoreCase = true)
                }
                if (index >= 0) setSelection(index)
            }
        }

        val etHarga = EditText(requireContext()).apply {
            hint = "Harga (angka, misal: 25000)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(existingMenu?.harga?.toString() ?: "")
        }

        val etStok = EditText(requireContext()).apply {
            hint = "Stok (angka, misal: 30)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(existingMenu?.stok?.toString() ?: "")
        }

        layout.addView(etNama)
        layout.addView(spinnerKategori)
        layout.addView(etHarga)
        layout.addView(etStok)

        AlertDialog.Builder(requireContext())
            .setTitle(if (isEdit) "Edit Menu" else "Tambah Menu Baru")
            .setView(layout)
            .setPositiveButton(if (isEdit) "Update" else "Simpan") { _, _ ->
                val nama = etNama.text.toString().trim()
                val kategori = spinnerKategori.selectedItem.toString()
                val harga = etHarga.text.toString().toIntOrNull() ?: 0
                val stok = etStok.text.toString().toIntOrNull() ?: 0

                if (nama.isEmpty()) {
                    Toast.makeText(requireContext(), "Nama menu wajib diisi!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val menuData = MenuModel(
                    nama_menu = nama,
                    kategori = kategori,
                    harga = harga,
                    stok = stok
                )

                if (isEdit && existingMenu?.id != null) {
                    updateMenu(existingMenu.id, menuData)
                } else {
                    createMenu(menuData)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ================= CREATE =================
    private fun createMenu(menu: MenuModel) {
        lifecycleScope.launch {
            try {
                val res = SupabaseApiClient.apiService.createMenu(menu)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Menu berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                    loadMenus()
                } else {
                    Toast.makeText(requireContext(), "Gagal tambah (${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= UPDATE =================
    private fun updateMenu(id: Long, menu: MenuModel) {
        lifecycleScope.launch {
            try {
                val res = SupabaseApiClient.apiService.updateMenu("eq.$id", menu)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Menu berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    loadMenus()
                } else {
                    Toast.makeText(requireContext(), "Gagal update (${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= DELETE =================
    private fun confirmDeleteMenu(menu: MenuModel) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Menu")
            .setMessage("Yakin ingin menghapus ${menu.nama_menu}?")
            .setPositiveButton("Hapus") { _, _ ->
                val id = menu.id ?: return@setPositiveButton
                lifecycleScope.launch {
                    try {
                        val res = SupabaseApiClient.apiService.deleteMenu("eq.$id")
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Menu dihapus!", Toast.LENGTH_SHORT).show()
                            loadMenus()
                        } else {
                            Toast.makeText(requireContext(), "Gagal hapus (${res.code()})", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, y, m, d ->
                Toast.makeText(requireContext(), "Tanggal Reservasi: $d/${m + 1}/$y", Toast.LENGTH_SHORT).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}