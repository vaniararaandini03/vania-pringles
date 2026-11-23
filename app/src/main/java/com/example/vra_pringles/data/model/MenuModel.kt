package com.example.vra_pringles.data.model

data class MenuModel(
    val id: Long? = null,
    val nama_menu: String,
    val kategori: String,
    val harga: Int,
    val stok: Int
)