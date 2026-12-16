package com.example.vra_pringles.menu

import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.vra_pringles.R
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.databinding.ActivityPromoGridBinding
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class PromoGridActivity : AppCompatActivity() {

    data class PromoItem(
        val title: String,
        val originalPrice: Int,
        val promoPrice: Int,
        val badgeText: String
    )

    private lateinit var binding: ActivityPromoGridBinding
    private val promoList = mutableListOf<PromoItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPromoGridBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarPromoGrid.setNavigationOnClickListener { finish() }

        val gridAdapter = object : BaseAdapter() {
            override fun getCount(): Int = promoList.size
            override fun getItem(position: Int): Any = promoList[position]
            override fun getItemId(position: Int): Long = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val view = convertView ?: layoutInflater.inflate(
                    R.layout.item_promo_grid, parent, false
                )
                val item = promoList[position]

                view.findViewById<TextView>(R.id.tvPromoDiscountBadge).text = item.badgeText
                view.findViewById<TextView>(R.id.tvPromoTitle).text = item.title

                val tvOriginal = view.findViewById<TextView>(R.id.tvPromoOriginalPrice)
                tvOriginal.text = formatRupiah(item.originalPrice)
                tvOriginal.paintFlags = tvOriginal.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

                view.findViewById<TextView>(R.id.tvPromoFinalPrice).text = formatRupiah(item.promoPrice)

                val imgIcon = view.findViewById<ImageView>(R.id.imgPromoIcon)
                imgIcon.setImageResource(R.drawable.logo_cafe_jambang)

                return view
            }
        }

        binding.gvPromoCatalog.adapter = gridAdapter

        lifecycleScope.launch {
            try {
                val menus = SupabaseApiClient.apiService.getMenus()
                promoList.clear()
                menus.forEachIndexed { index, m ->
                    val discount = if (index % 2 == 0) "HEMAT 15%" else "BEST DEAL"
                    promoList.add(
                        PromoItem(
                            title = "Paket ${m.nama_menu}",
                            originalPrice = m.harga + 5000,
                            promoPrice = m.harga,
                            badgeText = discount
                        )
                    )
                }
            } catch (_: Exception) {
                promoList.addAll(
                    listOf(
                        PromoItem("Paket Signature Coffee", 27000, 22000, "HEMAT 18%"),
                        PromoItem("Paket Dark Choco", 30000, 25000, "BEST DEAL"),
                        PromoItem("Paket Caramel Latte", 32000, 27000, "HEMAT 15%"),
                        PromoItem("Paket Matcha Choco", 31000, 26000, "FAVORIT")
                    )
                )
            }
            gridAdapter.notifyDataSetChanged()
        }

        binding.gvPromoCatalog.setOnItemClickListener { _, _, position, _ ->
            val item = promoList[position]
            Toast.makeText(
                this,
                "Promo ${item.title} (${formatRupiah(item.promoPrice)}) berhasil diklaim!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun formatRupiah(number: Int): String {
        val format = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
        format.maximumFractionDigits = 0
        return format.format(number).replace("Rp", "Rp ")
    }
}