package com.example.vra_pringles.menu

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.vra_pringles.R
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.databinding.ItemMenuSupabaseBinding

class MenuSupabaseAdapter(
    private var listMenu: List<MenuModel>,
    private val onItemClick: (MenuModel) -> Unit,
    private val onEditClick: (MenuModel) -> Unit,
    private val onDeleteClick: (MenuModel) -> Unit
) : RecyclerView.Adapter<MenuSupabaseAdapter.MenuViewHolder>() {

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
        holder.binding.tvHargaMenu.text = "Rp ${item.harga}"

        val namaLower = item.nama_menu.lowercase()

        val imageUrl = when {
            namaLower.contains("signature") || namaLower.contains("americano") || namaLower.contains("espresso") ->
                "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?w=500"
            namaLower.contains("matcha") || namaLower.contains("green") ->
                "https://images.unsplash.com/photo-1515823064-d6e0c04616a7?w=500"
            namaLower.contains("dark") ->
                "https://images.unsplash.com/photo-1542990253-0d0f5be5f0ed?w=500"
            namaLower.contains("coklat") || namaLower.contains("choco") || namaLower.contains("mocha") ->
                "https://images.unsplash.com/photo-1578314675249-a6910f80cc4e?w=500"
            namaLower.contains("tea") || namaLower.contains("thea") || namaLower.contains("teh") || namaLower.contains("milk") ->
                "https://images.unsplash.com/photo-1558857563-b371033873b8?w=500"
            namaLower.contains("caramel") || namaLower.contains("latte") || namaLower.contains("cappuccino") ->
                "https://images.unsplash.com/photo-1572442388796-11668a67e53d?w=500"
            namaLower.contains("kentang") || namaLower.contains("fries") ->
                "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=500"
            namaLower.contains("burger") ->
                "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500"
            namaLower.contains("nasi") || namaLower.contains("mie") ->
                "https://images.unsplash.com/photo-1512058564366-18510be2db19?w=500"
            item.kategori.equals("Makanan", ignoreCase = true) ->
                "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=500"
            item.kategori.equals("Pastry", ignoreCase = true) || namaLower.contains("croissant") || namaLower.contains("cake") || namaLower.contains("roti") ->
                "https://images.unsplash.com/photo-1555507036-ab1f4038808a?w=500"
            item.kategori.equals("Coffee", ignoreCase = true) ->
                "https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?w=500"
            else ->
                "https://images.unsplash.com/photo-1579888944880-d98341245702?w=500"
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.logo_cafe_jambang)
            .error(R.drawable.logo_cafe_jambang)
            .into(holder.binding.imgMenu)

        holder.itemView.setOnClickListener { onItemClick(item) }
        holder.binding.btnEditMenu.setOnClickListener { onEditClick(item) }
        holder.binding.btnDeleteMenu.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount(): Int = listMenu.size

    fun updateData(newList: List<MenuModel>) {
        listMenu = newList
        notifyDataSetChanged()
    }
}