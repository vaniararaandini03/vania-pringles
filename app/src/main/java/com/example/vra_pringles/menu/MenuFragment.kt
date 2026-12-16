package com.example.vra_pringles.menu

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.vra_pringles.CalendarActivity
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.databinding.FragmentMenuBinding
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch

class MenuFragment : Fragment() {

    private var _binding: FragmentMenuBinding? = null
    private val binding get() = _binding!!
    private lateinit var menuAdapter: MenuSupabaseAdapter
    private var allMenuList: MutableList<MenuModel> = mutableListOf()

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
            onItemClick = { menu ->
                if (menu.stok <= 0) {
                    Toast.makeText(requireContext(), "Stok ${menu.nama_menu} habis!", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(requireContext(), CheckoutActivity::class.java).apply {
                        putExtra("MENU_ID", menu.id ?: 0L)
                        putExtra("MENU_NAME", menu.nama_menu)
                        putExtra("MENU_CATEGORY", menu.kategori)
                        putExtra("MENU_PRICE", menu.harga)
                        putExtra("MENU_STOCK", menu.stok)
                    }
                    startActivity(intent)
                }
            },
            onEditClick = { menu ->
                val intent = Intent(requireContext(), MenuFormActivity::class.java).apply {
                    putExtra("IS_EDIT", true)
                    putExtra("MENU_ID", menu.id ?: 0L)
                    putExtra("MENU_NAME", menu.nama_menu)
                    putExtra("MENU_CATEGORY", menu.kategori)
                    putExtra("MENU_PRICE", menu.harga)
                    putExtra("MENU_STOCK", menu.stok)
                }
                startActivity(intent)
            },
            onDeleteClick = { menu -> confirmDeleteMenu(menu) }
        )
        binding.rvMenuSupabase.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvMenuSupabase.adapter = menuAdapter

        // Tampilkan data tersimpan terlebih dahulu agar layar tidak pernah kosong
        allMenuList = loadMenuCache()
        menuAdapter.updateData(allMenuList)

        // Aktifkan Kolom Pencarian (Search)
        setupSearchFilter(binding.root)

        // Tombol Tambah Menu (CREATE) -> Buka MenuFormActivity
        binding.btnAddMenu.setOnClickListener {
            val intent = Intent(requireContext(), MenuFormActivity::class.java).apply {
                putExtra("IS_EDIT", false)
            }
            startActivity(intent)
        }

        // Event Listener Tombol/Card Kalender Reservasi -> Buka CalendarActivity
        val openCalendarListener = View.OnClickListener {
            startActivity(Intent(requireContext(), CalendarActivity::class.java))
        }
        binding.btnOpenCalendar.setOnClickListener(openCalendarListener)
        binding.cardCalendar.setOnClickListener(openCalendarListener)

        // Sinkronisasi dengan Supabase (READ)
        loadMenus()
    }

    override fun onResume() {
        super.onResume()
        allMenuList = loadMenuCache()
        menuAdapter.updateData(allMenuList)
        updateReservationBanner()
        loadMenus()
    }

    private fun updateReservationBanner() {
        if (!isAdded) return
        val resPref = requireContext().getSharedPreferences("kafe_jambang_reservation", Context.MODE_PRIVATE)
        if (resPref.getBoolean("HAS_ACTIVE_BOOKING", false)) {
            val tgl = resPref.getString("BOOKING_DATE", "")
            val jam = resPref.getString("BOOKING_TIME", "")
            val area = resPref.getString("BOOKING_AREA", "")
            val org = resPref.getInt("BOOKING_GUEST", 2)
            binding.btnOpenCalendar.text = "Terjadwal: $tgl • $jam ($area, $org Org)"
        }
    }

    // ================= PENYIMPANAN LOKAL PERMANEN (CACHE) =================
    private fun saveMenuCache(list: List<MenuModel>) {
        if (!isAdded) return
        val sharedPref = requireContext().getSharedPreferences("kafe_jambang_menu_cache", Context.MODE_PRIVATE)
        val json = Gson().toJson(list)
        sharedPref.edit().putString("cached_menus", json).apply()
    }

    private fun loadMenuCache(): MutableList<MenuModel> {
        val sharedPref = requireContext().getSharedPreferences("kafe_jambang_menu_cache", Context.MODE_PRIVATE)
        val json = sharedPref.getString("cached_menus", null)
        return if (!json.isNullOrEmpty()) {
            try {
                val type = object : TypeToken<MutableList<MenuModel>>() {}.type
                Gson().fromJson(json, type) ?: getDefaultMenus()
            } catch (_: Exception) {
                getDefaultMenus()
            }
        } else {
            val defaults = getDefaultMenus()
            saveMenuCache(defaults)
            defaults
        }
    }

    private fun getDefaultMenus(): MutableList<MenuModel> {
        return mutableListOf(
            MenuModel(id = 1L, nama_menu = "Iced Coffee Choco Hazelnut", kategori = "Coffee", harga = 24000, stok = 25),
            MenuModel(id = 2L, nama_menu = "Signature Dark Chocolate", kategori = "Non-Coffee", harga = 25000, stok = 20),
            MenuModel(id = 3L, nama_menu = "Caramel Latte Jambang", kategori = "Coffee", harga = 27000, stok = 18),
            MenuModel(id = 4L, nama_menu = "Matcha Choco Fusion", kategori = "Non-Coffee", harga = 26000, stok = 15)
        )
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
                if (data.isNotEmpty()) {
                    allMenuList = data.toMutableList()
                    saveMenuCache(allMenuList)
                    menuAdapter.updateData(allMenuList)
                }
            } catch (_: Exception) {
                // Tetap gunakan cache lokal jika offline / Supabase paused
            }
        }
    }

    // ================= DELETE =================
    private fun confirmDeleteMenu(menu: MenuModel) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Menu")
            .setMessage("Yakin ingin menghapus ${menu.nama_menu}?")
            .setPositiveButton("Hapus") { _, _ ->
                allMenuList.removeAll { it.id == menu.id || it.nama_menu == menu.nama_menu }
                saveMenuCache(allMenuList)
                menuAdapter.updateData(allMenuList)

                val id = menu.id ?: return@setPositiveButton
                lifecycleScope.launch {
                    try {
                        val res = SupabaseApiClient.apiService.deleteMenu("eq.$id")
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Menu dihapus!", Toast.LENGTH_SHORT).show()
                            loadMenus()
                        } else {
                            Toast.makeText(requireContext(), "Menu dihapus dari perangkat!", Toast.LENGTH_SHORT).show()
                        }
                    } catch (_: Exception) {
                        Toast.makeText(requireContext(), "Menu dihapus dari perangkat!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}