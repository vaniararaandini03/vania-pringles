package com.example.vra_pringles.menu

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.vra_pringles.R
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.databinding.ActivityOrderHistoryBinding
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class OrderHistoryActivity : AppCompatActivity() {

    data class OrderItem(
        val code: String,
        val menuName: String,
        val category: String,
        val price: Int
    )

    private lateinit var binding: ActivityOrderHistoryBinding
    private val orders = mutableListOf<OrderItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarHistory.setNavigationOnClickListener { finish() }

        val customAdapter = object : BaseAdapter() {
            override fun getCount(): Int = orders.size
            override fun getItem(position: Int): Any = orders[position]
            override fun getItemId(position: Int): Long = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val view = convertView ?: layoutInflater.inflate(
                    R.layout.item_order_history, parent, false
                )
                val item = orders[position]
                view.findViewById<TextView>(R.id.tvTrxCode).text = "${item.code} • ${item.category}"
                view.findViewById<TextView>(R.id.tvTrxMenuName).text = item.menuName
                view.findViewById<TextView>(R.id.tvTrxPrice).text = formatRupiah(item.price)
                return view
            }
        }

        binding.lvOrderHistory.adapter = customAdapter

        lifecycleScope.launch {
            try {
                val menus = SupabaseApiClient.apiService.getMenus()
                orders.clear()
                menus.forEachIndexed { idx, m ->
                    orders.add(
                        OrderItem(
                            code = String.format("TRX-%03d", idx + 1),
                            menuName = m.nama_menu,
                            category = m.kategori,
                            price = m.harga
                        )
                    )
                }
            } catch (_: Exception) {
                orders.addAll(
                    listOf(
                        OrderItem("TRX-001", "Signature Coffee", "Coffee", 22000),
                        OrderItem("TRX-002", "Dark Choco", "Non-Coffee", 25000),
                        OrderItem("TRX-003", "Caramel Latte", "Coffee", 27000),
                        OrderItem("TRX-004", "Matcha Choco", "Non-Coffee", 26000)
                    )
                )
            }
            customAdapter.notifyDataSetChanged()
        }

        binding.lvOrderHistory.setOnItemClickListener { _, _, position, _ ->
            val selected = orders[position]
            AlertDialog.Builder(this)
                .setTitle("Struk ${selected.code}")
                .setMessage(
                    "Menu: ${selected.menuName}\n" +
                            "Kategori: ${selected.category}\n" +
                            "Total Bayar: ${formatRupiah(selected.price)}\n" +
                            "Metode: QRIS / E-Wallet\n" +
                            "Status: Pembayaran Lunas ✓"
                )
                .setPositiveButton("Tutup", null)
                .show()
        }
    }

    private fun formatRupiah(number: Int): String {
        val format = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
        format.maximumFractionDigits = 0
        return format.format(number).replace("Rp", "Rp ")
    }
}