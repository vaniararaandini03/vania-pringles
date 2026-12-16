package com.example.vra_pringles

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.vra_pringles.databinding.ActivityCalendarBinding
import com.example.vra_pringles.databinding.DialogReceiptBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalendarBinding
    private var selectedDateStr: String = ""
    private var selectedTime: String = "16:00"
    private var selectedArea: String = "Indoor AC"
    private var guestCount: Int = 2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalendarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarCalendar.setNavigationOnClickListener { finish() }

        // Default tanggal hari ini
        val calendar = Calendar.getInstance()
        binding.calendarViewBooking.minDate = calendar.timeInMillis
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("in", "ID"))
        selectedDateStr = dateFormat.format(calendar.time)
        updateSummaryUI()

        // Listener pilih tanggal di CalendarView
        binding.calendarViewBooking.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
            selectedDateStr = dateFormat.format(cal.time)
            updateSummaryUI()
        }

        // Listener pilih jam
        binding.chipGroupTime.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedTime = when (checkedIds.firstOrNull()) {
                binding.chipTime10.id -> "10:00"
                binding.chipTime13.id -> "13:00"
                binding.chipTime19.id -> "19:00"
                binding.chipTime20.id -> "20:30"
                else -> "16:00"
            }
            updateSummaryUI()
        }

        // Listener pilih area meja
        binding.chipGroupTableArea.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedArea = when (checkedIds.firstOrNull()) {
                binding.chipOutdoor.id -> "Outdoor Garden"
                binding.chipVip.id -> "VIP Sofa"
                else -> "Indoor AC"
            }
            updateSummaryUI()
        }

        // Stepper jumlah tamu
        binding.btnMinusGuest.setOnClickListener {
            if (guestCount > 1) {
                guestCount--
                binding.tvGuestCount.text = guestCount.toString()
                updateSummaryUI()
            }
        }

        binding.btnPlusGuest.setOnClickListener {
            if (guestCount < 10) {
                guestCount++
                binding.tvGuestCount.text = guestCount.toString()
                updateSummaryUI()
            }
        }

        // Tombol Konfirmasi Booking Meja
        binding.btnConfirmBooking.setOnClickListener {
            val catatan = binding.etBookingNote.text.toString().trim().ifEmpty { "-" }
            val kodeBooking = "RSV-${System.currentTimeMillis().toString().takeLast(5)}"

            // Simpan status reservasi aktif ke SharedPreferences agar tampil di MenuFragment
            val sharedPref = getSharedPreferences("kafe_jambang_reservation", Context.MODE_PRIVATE)
            sharedPref.edit().apply {
                putBoolean("HAS_ACTIVE_BOOKING", true)
                putString("BOOKING_CODE", kodeBooking)
                putString("BOOKING_DATE", selectedDateStr)
                putString("BOOKING_TIME", selectedTime)
                putString("BOOKING_AREA", selectedArea)
                putInt("BOOKING_GUEST", guestCount)
                apply()
            }

            showBookingTicketDialog(kodeBooking, catatan)
        }
    }

    private fun updateSummaryUI() {
        binding.tvSummaryBooking.text = "$selectedDateStr • $selectedTime ($guestCount Org)"
    }

    private fun showBookingTicketDialog(kodeBooking: String, catatan: String) {
        val ticketBinding = DialogReceiptBinding.inflate(layoutInflater)
        ticketBinding.tvReceiptTotal.text = "$selectedArea ($guestCount Org)"
        ticketBinding.tvReceiptOrderId.text = kodeBooking
        ticketBinding.tvReceiptDate.text = "$selectedDateStr, $selectedTime"
        ticketBinding.tvReceiptMethod.text = "Reservasi Meja"
        ticketBinding.tvReceiptMenu.text = "Meja $selectedArea"
        ticketBinding.tvReceiptNote.text = catatan
        ticketBinding.tvReceiptStock.text = "Terkonfirmasi"
        ticketBinding.tvReceiptIngredient.visibility = View.VISIBLE
        ticketBinding.tvReceiptIngredient.text = "Tunjukkan kode $kodeBooking saat tiba di kasir"
        ticketBinding.btnReceiptDone.text = "Selesai & Kembali ke Menu"

        val dialog = AlertDialog.Builder(this)
            .setView(ticketBinding.root)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        ticketBinding.btnReceiptDone.setOnClickListener {
            dialog.dismiss()
            finish()
        }

        dialog.show()
    }
}