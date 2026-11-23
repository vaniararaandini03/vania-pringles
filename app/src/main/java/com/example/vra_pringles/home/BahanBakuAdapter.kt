package com.example.vra_pringles.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.vra_pringles.data.model.BahanBakuModel
import com.example.vra_pringles.databinding.ItemBahanBakuBinding

class BahanBakuAdapter(
    private var listBahan: List<BahanBakuModel>,
    private val onEditClick: (BahanBakuModel) -> Unit,
    private val onDeleteClick: (BahanBakuModel) -> Unit
) : RecyclerView.Adapter<BahanBakuAdapter.BahanViewHolder>() {

    inner class BahanViewHolder(val binding: ItemBahanBakuBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BahanViewHolder {
        val binding = ItemBahanBakuBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return BahanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BahanViewHolder, position: Int) {
        val item = listBahan[position]
        holder.binding.tvNamaBahan.text = item.nama_bahan
        holder.binding.tvJumlahSatuan.text = "Stok Tersedia: ${item.jumlah} ${item.satuan}"

        holder.binding.btnEditBahan.setOnClickListener { onEditClick(item) }
        holder.binding.btnDeleteBahan.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount(): Int = listBahan.size

    fun updateData(newList: List<BahanBakuModel>) {
        listBahan = newList
        notifyDataSetChanged()
    }
}