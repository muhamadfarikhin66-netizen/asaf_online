package com.example.ujianonlinesekolah3

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color
import android.view.View
import android.text.InputType
import androidx.appcompat.app.AlertDialog

class MainActivity : AppCompatActivity() {

    // ===== DURASI UJIAN =====
    private val DURASI_2_JAM = 120 * 60 * 1000L
    private val DURASI_90_MENIT = 90 * 60 * 1000L
    private val PASSWORD_GURUU = "21233234"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val spinnerKelas = findViewById<Spinner>(R.id.spinnerKelas)
        val spinnerMapel = findViewById<Spinner>(R.id.spinnerMapel)
        val btnMulai = findViewById<Button>(R.id.btnMulai)
        val btnUnlock = findViewById<Button>(R.id.btnUnlock)
        val txtStatus = findViewById<TextView>(R.id.txtStatus)

        // ===== DATA SPINNER =====
        val kelas = arrayOf("Pilih Kelas", "IX")
        val mapel = arrayOf(
            "Pilih Mapel",
            "Bahasa Indonesia",
            "Bahasa Inggris",
            "Bahasa Sunda",
            "Informatika",
            "IPA",
            "IPS",
            "Matematika",
            "PAI & BP",
            "PP",
            "PJOK",
            "Seni Budaya dan Prakarya"
        )

        spinnerKelas.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, kelas)

        spinnerMapel.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, mapel)

        // 🔥 CEK STATUS LOCK + WARNA + BUTTON
        checkLockStatus(btnMulai, btnUnlock, txtStatus)

        // ===== TOMBOL MULAI =====
        btnMulai.setOnClickListener {

            val kelasDipilih = spinnerKelas.selectedItem.toString()
            val mapelDipilih = spinnerMapel.selectedItem.toString()

            if (kelasDipilih == "Pilih Kelas") {
                Toast.makeText(this, "Silakan pilih kelas", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (mapelDipilih == "Pilih Mapel") {
                Toast.makeText(this, "Silakan pilih mata pelajaran", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val urlForm = getUrlForm(kelasDipilih, mapelDipilih)
            val durasiUjian = getDurasiUjian(mapelDipilih)

            if (urlForm.isEmpty()) {
                Toast.makeText(
                    this,
                    "Form belum tersedia untuk $mapelDipilih kelas $kelasDipilih",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val intent = Intent(this, UjianActivity::class.java)
            intent.putExtra("kelas", kelasDipilih)
            intent.putExtra("mapel", mapelDipilih)
            intent.putExtra("url", urlForm)
            intent.putExtra("durasi", durasiUjian)
            startActivity(intent)
        }

        // 🔑 BUTTON UNLOCK (PANITIA)
        btnUnlock.setOnClickListener {

            val input = EditText(this)
            input.inputType =
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD

            AlertDialog.Builder(this)
                .setTitle("Aktivasi Ulang")
                .setMessage("Masukkan password panitia")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("OK") { _, _ ->

                    if (input.text.toString() == PASSWORD_GURUU) {

                        val prefs = getSharedPreferences("exam", MODE_PRIVATE)
                        prefs.edit().remove("locked_until").apply()

                        checkLockStatus(btnMulai, btnUnlock, txtStatus)

                        Toast.makeText(this, "Berhasil diaktifkan", Toast.LENGTH_SHORT).show()

                    } else {
                        Toast.makeText(this, "Password salah", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    // 🔥 CEK LOCK + UPDATE UI
    private fun checkLockStatus(
        btnMulai: Button,
        btnUnlock: Button,
        txtStatus: TextView
    ) {
        val prefs = getSharedPreferences("exam", MODE_PRIVATE)
        val lockedUntil = prefs.getLong("locked_until", 0)
        val now = System.currentTimeMillis()

        if (now < lockedUntil) {
            updateButtonState(btnMulai, false)
            txtStatus.text = "ANDA TERDETEKSI TIDAK JUJUR\nSilakan hubungi panitia"
            txtStatus.setTextColor(Color.RED)
            btnUnlock.visibility = View.VISIBLE
        } else {
            updateButtonState(btnMulai, true)
            txtStatus.text = "Silakan mulai ujian"
            txtStatus.setTextColor(Color.parseColor("#2E7D32"))
            btnUnlock.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()

        val btnMulai = findViewById<Button>(R.id.btnMulai)
        val btnUnlock = findViewById<Button>(R.id.btnUnlock)
        val txtStatus = findViewById<TextView>(R.id.txtStatus)

        checkLockStatus(btnMulai, btnUnlock, txtStatus)
    }

    // 🎨 WARNA BUTTON
    private fun updateButtonState(btn: Button, isEnabled: Boolean) {
        btn.isEnabled = isEnabled
        btn.alpha = if (isEnabled) 1f else 0.8f

        if (isEnabled) {
            btn.setBackgroundColor(Color.parseColor("#4CAF50")) // hijau
            btn.setTextColor(Color.WHITE)
            btn.text = "Mulai Ujian"
        } else {
            btn.setBackgroundColor(Color.parseColor("#D32F2F")) // merah
            btn.setTextColor(Color.BLACK) // 🔥 teks hitam
            btn.text = "Terkunci"
        }
    }

    // ===== URL =====
    private fun getUrlForm(kelas: String, mapel: String): String {
        return when {

            kelas == "IX" && mapel == "Bahasa Indonesia" -> "https://forms.gle/eM4LKavaaDusd4TT7"
            kelas == "IX" && mapel == "Bahasa Inggris" -> "https://forms.gle/5gT2J36yMqSdjBdEA"
            kelas == "IX" && mapel == "Bahasa Sunda" -> "https://forms.gle/A7y4KqnzFRCdNgSZ9"
            kelas == "IX" && mapel == "Informatika" -> "https://forms.gle/SRbhU2qWf1njAcdp6"
            kelas == "IX" && mapel == "IPA" -> "https://forms.gle/rtUuu8GU8ZbP2nvz7"
            kelas == "IX" && mapel == "IPS" -> "https://forms.gle/75Ub54M2vnHbs7j7A"
            kelas == "IX" && mapel == "Matematika" -> "https://forms.gle/9gjkhv6HYMLLtpbz7"
            kelas == "IX" && mapel == "PAI & BP" -> "https://forms.gle/qxyFZJL4sGQzB3VT7"
            kelas == "IX" && mapel == "PP" -> "https://forms.gle/66GJxnQV5477kguY7"
            kelas == "IX" && mapel == "PJOK" -> "https://forms.gle/ohDvHHD4oW35J6EM6"
            kelas == "IX" && mapel == "Seni Budaya dan Prakarya" -> "https://forms.gle/SKgjjxH8SLremrDQ7"

            else -> ""
        }
    }

    // ===== DURASI =====
    private fun getDurasiUjian(mapel: String): Long {
        return when (mapel) {
            "Bahasa Indonesia",
            "Bahasa Inggris",
            "Matematika",
            "IPA",
            "IPS" -> DURASI_2_JAM
            else -> DURASI_90_MENIT
        }
    }
}