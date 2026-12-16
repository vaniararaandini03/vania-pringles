package com.example.vra_pringles.menu

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.vra_pringles.R
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.BahanBakuModel
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.databinding.ActivityCheckoutBinding
import com.example.vra_pringles.databinding.DialogReceiptBinding
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private var menuId: Long = 0L
    private var menuName: String = ""
    private var menuCategory: String = ""
    private var menuPrice: Int = 0
    private var menuStock: Int = 0
    private var quantity: Int = 1

    private val formatRupiah = NumberFormat.getNumberInstance(Locale("in", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Ambil data menu dari Intent
        menuId = intent.getLongExtra("MENU_ID", 0L)
        menuName = intent.getStringExtra("MENU_NAME") ?: "Menu Kafe Jambang"
        menuCategory = intent.getStringExtra("MENU_CATEGORY") ?: "Coffee"
        menuPrice = intent.getIntExtra("MENU_PRICE", 0)
        menuStock = intent.getIntExtra("MENU_STOCK", 0)

        // Toolbar Back
        binding.toolbarCheckout.setNavigationOnClickListener { finish() }

        // Tampilkan detail menu
        binding.tvCheckoutName.text = menuName
        binding.tvCheckoutCategory.text = menuCategory
        binding.tvCheckoutPrice.text = "Rp ${formatRupiah.format(menuPrice)}"
        binding.tvCheckoutStock.text = "Tersedia: $menuStock porsi"

        Glide.with(this)
            .load(getImageUrlByMenu(menuName, menuCategory))
            .centerCrop()
            .placeholder(R.drawable.logo_cafe_jambang)
            .error(R.drawable.logo_cafe_jambang)
            .into(binding.imgCheckoutMenu)

        updateTotalUI()

        // Tombol Kurangi Jumlah (-)
        binding.btnMinusQty.setOnClickListener {
            if (quantity > 1) {
                quantity--
                updateTotalUI()
            }
        }

        // Tombol Tambah Jumlah (+)
        binding.btnPlusQty.setOnClickListener {
            if (quantity < menuStock) {
                quantity++
                updateTotalUI()
            } else {
                Toast.makeText(this, "Maksimal sesuai stok ($menuStock)", Toast.LENGTH_SHORT).show()
            }
        }

        // Tombol Bayar Sekarang
        binding.btnPayNow.setOnClickListener {
            processPayment()
        }
    }

    private fun updateTotalUI() {
        val total = menuPrice * quantity
        val formattedTotal = "Rp ${formatRupiah.format(total)}"
        binding.tvCheckoutQty.text = quantity.toString()
        binding.tvSubtotal.text = formattedTotal
        binding.tvGrandTotal.text = formattedTotal
        binding.tvBottomTotal.text = formattedTotal
    }

    private fun processPayment() {
        if (menuStock <= 0 || quantity > menuStock) {
            Toast.makeText(this, "Stok tidak mencukupi!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnPayNow.isEnabled = false
        binding.btnPayNow.text = "Memproses..."

        val sisaStokBaru = menuStock - quantity
        val totalHarga = menuPrice * quantity
        val metodeBayar = when (binding.rgPaymentMethod.checkedRadioButtonId) {
            binding.rbCash.id -> "Tunai di Kasir"
            binding.rbTransfer.id -> "Transfer Bank"
            else -> "QRIS / E-Wallet"
        }
        val catatan = binding.etCheckoutNote.text.toString().trim().ifEmpty { "-" }

        val updatedMenu = MenuModel(
            id = menuId,
            nama_menu = menuName,
            kategori = menuCategory,
            harga = menuPrice,
            stok = sisaStokBaru
        )

        // Simpan perubahan stok ke cache lokal terlebih dahulu
        updateLocalCache(updatedMenu)

        lifecycleScope.launch {
            var infoBahan = ""
            try {
                val res = SupabaseApiClient.apiService.updateMenu("eq.$menuId", updatedMenu)
                if (res.isSuccessful) {
                    infoBahan = kurangiBahanBakuOtomatis(menuName, menuCategory, quantity)
                }
            } catch (_: Exception) {
                // Tetap lanjutkan struk jika mode offline
            }

            showReceiptDialog(totalHarga, metodeBayar, catatan, sisaStokBaru, infoBahan)
        }
    }

    private fun showReceiptDialog(
        totalHarga: Int,
        metodeBayar: String,
        catatan: String,
        sisaStok: Int,
        infoBahan: String
    ) {
        val waktu = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("in", "ID")).format(Date())
        val kodeOrder = "KJ-${System.currentTimeMillis().toString().takeLast(5)}"

        val receiptBinding = DialogReceiptBinding.inflate(layoutInflater)
        receiptBinding.tvReceiptTotal.text = "Rp ${formatRupiah.format(totalHarga)}"
        receiptBinding.tvReceiptOrderId.text = kodeOrder
        receiptBinding.tvReceiptDate.text = waktu
        receiptBinding.tvReceiptMethod.text = metodeBayar
        receiptBinding.tvReceiptMenu.text = "$menuName (x$quantity)"
        receiptBinding.tvReceiptNote.text = catatan
        receiptBinding.tvReceiptStock.text = "$sisaStok porsi"

        if (infoBahan.isNotEmpty()) {
            receiptBinding.tvReceiptIngredient.visibility = View.VISIBLE
            receiptBinding.tvReceiptIngredient.text = "Bahan terpakai: $infoBahan"
        } else {
            receiptBinding.tvReceiptIngredient.visibility = View.GONE
        }

        val dialog = AlertDialog.Builder(this)
            .setView(receiptBinding.root)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        receiptBinding.btnReceiptDone.setOnClickListener {
            dialog.dismiss()
            finish()
        }

        dialog.show()
    }

    private fun updateLocalCache(updatedMenu: MenuModel) {
        val sharedPref = getSharedPreferences("kafe_jambang_menu_cache", Context.MODE_PRIVATE)
        val json = sharedPref.getString("cached_menus", null) ?: return
        try {
            val type = object : TypeToken<MutableList<MenuModel>>() {}.type
            val list: MutableList<MenuModel> = Gson().fromJson(json, type) ?: return
            val idx = list.indexOfFirst { it.id == updatedMenu.id || it.nama_menu == updatedMenu.nama_menu }
            if (idx >= 0) {
                list[idx] = updatedMenu
                sharedPref.edit().putString("cached_menus", Gson().toJson(list)).apply()
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun kurangiBahanBakuOtomatis(namaMenu: String, kategori: String, qty: Int): String {
        return try {
            val listBahan = SupabaseApiClient.apiService.getBahanBaku()
            val namaMenuLower = namaMenu.lowercase()
            val kategoriLower = kategori.lowercase()

            val kataKunci = mutableListOf<String>()
            when {
                namaMenuLower.contains("matcha") -> kataKunci.addAll(listOf("matcha", "susu"))
                namaMenuLower.contains("caramel") -> kataKunci.addAll(listOf("kopi", "caramel", "susu"))
                namaMenuLower.contains("choco") || namaMenuLower.contains("coklat") ->
                    kataKunci.addAll(listOf("chocolate", "coklat", "susu"))
                namaMenuLower.contains("kentang") || namaMenuLower.contains("fries") -> kataKunci.add("kentang")
                namaMenuLower.contains("tea") || namaMenuLower.contains("thea") || namaMenuLower.contains("teh") ->
                    kataKunci.addAll(listOf("teh", "tea", "susu"))
                kategoriLower == "coffee" || namaMenuLower.contains("coffee") || namaMenuLower.contains("latte") ->
                    kataKunci.addAll(listOf("kopi", "susu"))
                else -> kataKunci.add(namaMenuLower)
            }

            val updatedNames = mutableListOf<String>()
            for (bahan in listBahan) {
                val namaBahanLower = bahan.nama_bahan.lowercase()
                val cocok = kataKunci.any { key -> namaBahanLower.contains(key) || namaMenuLower.contains(namaBahanLower) }
                if (cocok && bahan.id != null && bahan.jumlah > 0) {
                    val jumlahBaru = maxOf(0, bahan.jumlah - qty)
                    val res = SupabaseApiClient.apiService.updateBahanBaku(
                        "eq.${bahan.id}",
                        BahanBakuModel(nama_bahan = bahan.nama_bahan, jumlah = jumlahBaru, satuan = bahan.satuan)
                    )
                    if (res.isSuccessful) updatedNames.add(bahan.nama_bahan)
                }
            }
            updatedNames.joinToString(", ")
        } catch (_: Exception) {
            ""
        }
    }

    private fun getImageUrlByMenu(name: String, category: String): String {
        val namaLower = name.lowercase()
        val kategoriLower = category.lowercase()

        return when {
            namaLower.contains("matcha") || namaLower.contains("green") ->
                "https://images.unsplash.com/photo-1515823064-d6e0c04616a7?w=500"
            (namaLower.contains("coklat") || namaLower.contains("coklate") || namaLower.contains("choco") || namaLower.contains("dark")) &&
                    !namaLower.contains("coffee") && !namaLower.contains("kopi") && !namaLower.contains("latte") ->
                "https://images.unsplash.com/photo-1542990253-0d0f5be5f0ed?w=500"
            namaLower.contains("latte") || namaLower.contains("caramel") || namaLower.contains("cappuccino") || namaLower.contains("mocha") ->
                "https://images.unsplash.com/photo-1572442388796-11668a67e53d?w=500"
            namaLower.contains("americano") || namaLower.contains("espresso") || namaLower.contains("signature") ||
                    namaLower.contains("coffee") || namaLower.contains("kopi") || kategoriLower == "coffee" ->
                "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?w=500"
            namaLower.contains("tea") || namaLower.contains("thea") || namaLower.contains("teh") || namaLower.contains("milk") ->
                "https://images.unsplash.com/photo-1558857563-b371033873b8?w=500"
            namaLower.contains("kentang") || namaLower.contains("fries") ->
                "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=500"
            namaLower.contains("burger") ->
                "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500"
            namaLower.contains("nasi") || namaLower.contains("mie") ->
                "https://images.unsplash.com/photo-1512058564366-18510be2db19?w=500"
            kategoriLower == "makanan" ->
                "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=500"
            kategoriLower == "pastry" || namaLower.contains("croissant") || namaLower.contains("cake") || namaLower.contains("roti") ->
                "https://images.unsplash.com/photo-1555507036-ab1f4038808a?w=500"
            else ->
                "https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?w=500"
        }
    }
}