package com.example.vra_pringles.menu

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.vra_pringles.R
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.databinding.ItemMenuSupabaseBinding
import java.text.NumberFormat
import java.util.Locale

class MenuSupabaseAdapter(
    private var listMenu: List<MenuModel>,
    private val onItemClick: (MenuModel) -> Unit,
    private val onEditClick: (MenuModel) -> Unit,
    private val onDeleteClick: (MenuModel) -> Unit
) : RecyclerView.Adapter<MenuSupabaseAdapter.MenuViewHolder>() {

    private val formatRupiah = NumberFormat.getNumberInstance(Locale("in", "ID"))

    inner class MenuViewHolder(val binding: ItemMenuSupabaseBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuViewHolder {
        val binding = ItemMenuSupabaseBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return MenuViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MenuViewHolder, position: Int) {
        val item = listMenu[position]
        holder.binding.tvNamaMenu.text = item.nama_menu
        holder.binding.tvKategoriStok.text = "${item.kategori} • Stok: ${item.stok}"
        holder.binding.tvHargaMenu.text = "Rp ${formatRupiah.format(item.harga)}"

        val imageUrl = getMenuImageUrl(item.nama_menu, item.kategori)

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .centerCrop()
            .placeholder(R.drawable.logo_cafe_jambang)
            .error(R.drawable.logo_cafe_jambang)
            .into(holder.binding.imgMenu)

        holder.itemView.setOnClickListener { onItemClick(item) }
        holder.binding.btnEditMenu.setOnClickListener { onEditClick(item) }
        holder.binding.btnDeleteMenu.setOnClickListener { onDeleteClick(item) }
    }

    private fun getMenuImageUrl(namaMenu: String, kategori: String): String {
        val namaLower = namaMenu.lowercase()
        val kategoriLower = kategori.lowercase()

        return when {
            // 1. Matcha / Green Tea
            namaLower.contains("matcha") || namaLower.contains("green") ->
                "https://images.unsplash.com/photo-1515823064-d6e0c04616a7?w=500"

            // 2. Minuman Cokelat Murni (Coklate / Coklat / Dark Choco — bukan kopi/latte)
            (namaLower.contains("coklat") || namaLower.contains("coklate") || namaLower.contains("choco") || namaLower.contains("dark")) &&
                    !namaLower.contains("coffee") && !namaLower.contains("kopi") && !namaLower.contains("latte") ->
                "https://images.unsplash.com/photo-1542990253-0d0f5be5f0ed?w=500"

            // 3. Kopi Susu / Latte / Caramel / Cappuccino / Hazelnut Choco Latte
            namaLower.contains("latte") || namaLower.contains("caramel") || namaLower.contains("cappuccino") || namaLower.contains("mocha") ->
                "https://images.unsplash.com/photo-1572442388796-11668a67e53d?w=500"

            // 4. Kopi Hitam / Americano / Espresso / Signature Coffee
            namaLower.contains("americano") || namaLower.contains("espresso") || namaLower.contains("signature") ||
                    namaLower.contains("coffee") || namaLower.contains("kopi") || kategoriLower == "coffee" ->
                "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?w=500"

            // 5. Milk Tea / Teh
            namaLower.contains("tea") || namaLower.contains("thea") || namaLower.contains("teh") || namaLower.contains("milk") ->
                "https://images.unsplash.com/photo-1558857563-b371033873b8?w=500"

            // 6. Kentang Goreng / French Fries
            namaLower.contains("kentang") || namaLower.contains("fries") ->
                "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=500"

            // 7. Burger
            namaLower.contains("burger") ->
                "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500"

            // 8. Nasi Goreng / Mie Goreng
            namaLower.contains("nasi") || namaLower.contains("mie") ->
                "https://images.unsplash.com/photo-1512058564366-18510be2db19?w=500"

            // 9. Kategori Makanan Umum
            kategoriLower == "makanan" ->
                "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=500"

            // 10. Pastry / Cake / Roti
            kategoriLower == "pastry" || namaLower.contains("croissant") || namaLower.contains("cake") || namaLower.contains("roti") ->
                "https://images.unsplash.com/photo-1555507036-ab1f4038808a?w=500"

            // 11. Default Minuman Kafe
            else ->
                "https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?w=500"
        }
    }

    override fun getItemCount(): Int = listMenu.size

    fun updateData(newList: List<MenuModel>) {
        listMenu = newList
        notifyDataSetChanged()
    }
}