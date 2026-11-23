package com.example.vra_pringles.home

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.BahanBakuModel
import com.example.vra_pringles.databinding.FragmentTabCBinding
import kotlinx.coroutines.launch

class TabCFragment : Fragment() {

    private var _binding: FragmentTabCBinding? = null
    private val binding get() = _binding!!
    private lateinit var bahanAdapter: BahanBakuAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabCBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bahanAdapter = BahanBakuAdapter(
            listBahan = emptyList(),
            onEditClick = { bahan -> showBahanFormDialog(bahan) },
            onDeleteClick = { bahan -> confirmDeleteBahan(bahan) }
        )

        binding.rvProducts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = bahanAdapter
        }

        binding.btnAddBahan.setOnClickListener {
            showBahanFormDialog(null)
        }

        loadBahanBaku()
    }

    // ================= READ =================
    private fun loadBahanBaku() {
        lifecycleScope.launch {
            try {
                var data = SupabaseApiClient.apiService.getBahanBaku()

                // Jika tabel bahan_baku masih kosong, isi contoh bahan baku dapur kafe
                if (data.isEmpty()) {
                    val defaultBahan = listOf(
                        BahanBakuModel(nama_bahan = "Biji Kopi Arabika", jumlah = 15, satuan = "kg"),
                        BahanBakuModel(nama_bahan = "Bubuk Dark Chocolate", jumlah = 8, satuan = "kg"),
                        BahanBakuModel(nama_bahan = "Bubuk Matcha Jepang", jumlah = 5, satuan = "kg"),
                        BahanBakuModel(nama_bahan = "Susu UHT Full Cream", jumlah = 24, satuan = "liter"),
                        BahanBakuModel(nama_bahan = "Sirup Caramel", jumlah = 4, satuan = "botol"),
                        BahanBakuModel(nama_bahan = "Kentang Beku (French Fries)", jumlah = 10, satuan = "pcs")
                    )
                    for (item in defaultBahan) {
                        SupabaseApiClient.apiService.createBahanBaku(item)
                    }
                    data = SupabaseApiClient.apiService.getBahanBaku()
                }

                bahanAdapter.updateData(data)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat bahan baku: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= CREATE & UPDATE DIALOG =================
    private fun showBahanFormDialog(existingBahan: BahanBakuModel?) {
        val isEdit = existingBahan != null
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val etNamaBahan = EditText(requireContext()).apply {
            hint = "Nama Bahan Baku (misal: Biji Kopi Arabika)"
            setText(existingBahan?.nama_bahan ?: "")
        }

        val etJumlah = EditText(requireContext()).apply {
            hint = "Jumlah Stok (angka, misal: 15)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(existingBahan?.jumlah?.toString() ?: "")
        }

        val satuanOptions = arrayOf("kg", "gram", "liter", "ml", "botol", "pcs", "cup", "porsi")
        val spinnerSatuan = Spinner(requireContext()).apply {
            val spinnerAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                satuanOptions
            )
            adapter = spinnerAdapter

            if (existingBahan != null) {
                val index = satuanOptions.indexOfFirst {
                    it.equals(existingBahan.satuan.trim(), ignoreCase = true)
                }
                if (index >= 0) setSelection(index)
            }
        }

        layout.addView(etNamaBahan)
        layout.addView(etJumlah)
        layout.addView(spinnerSatuan)

        AlertDialog.Builder(requireContext())
            .setTitle(if (isEdit) "Edit Bahan Baku" else "Tambah Bahan Baku")
            .setView(layout)
            .setPositiveButton(if (isEdit) "Update" else "Simpan") { _, _ ->
                val namaBahan = etNamaBahan.text.toString().trim()
                val jumlah = etJumlah.text.toString().toIntOrNull() ?: 0
                val satuan = spinnerSatuan.selectedItem.toString()

                if (namaBahan.isEmpty()) {
                    Toast.makeText(requireContext(), "Nama bahan baku wajib diisi!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val bahanData = BahanBakuModel(
                    nama_bahan = namaBahan,
                    jumlah = jumlah,
                    satuan = satuan
                )

                if (isEdit && existingBahan?.id != null) {
                    updateBahan(existingBahan.id, bahanData)
                } else {
                    createBahan(bahanData)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ================= CREATE =================
    private fun createBahan(bahan: BahanBakuModel) {
        lifecycleScope.launch {
            try {
                val res = SupabaseApiClient.apiService.createBahanBaku(bahan)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Bahan baku berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                    loadBahanBaku()
                } else {
                    Toast.makeText(requireContext(), "Gagal tambah (${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= UPDATE =================
    private fun updateBahan(id: Long, bahan: BahanBakuModel) {
        lifecycleScope.launch {
            try {
                val res = SupabaseApiClient.apiService.updateBahanBaku("eq.$id", bahan)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Bahan baku diperbarui!", Toast.LENGTH_SHORT).show()
                    loadBahanBaku()
                } else {
                    Toast.makeText(requireContext(), "Gagal update (${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= DELETE =================
    private fun confirmDeleteBahan(bahan: BahanBakuModel) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Bahan Baku")
            .setMessage("Yakin ingin menghapus ${bahan.nama_bahan}?")
            .setPositiveButton("Hapus") { _, _ ->
                val id = bahan.id ?: return@setPositiveButton
                lifecycleScope.launch {
                    try {
                        val res = SupabaseApiClient.apiService.deleteBahanBaku("eq.$id")
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Bahan baku dihapus!", Toast.LENGTH_SHORT).show()
                            loadBahanBaku()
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}