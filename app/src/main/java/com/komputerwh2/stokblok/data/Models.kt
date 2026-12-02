package com.komputerwh2.stokblok.data

enum class JenisInputFisik(val label: String) {
    BECERAN("BECERAN"),
    UTUHAN("UTUHAN")
}

data class MasterBarang(
    val kode: String,
    val nama: String = ""
)

data class InputFisikItem(
    val id: String,
    val jenis: JenisInputFisik,
    val kodeBarang: String,
    val qtyBeceran: Int = 0,
    val rak: String = "",
    val qtyUtuhanOtomatis: Int = 0,
    val stokBlokTersedia: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

data class RekapStokRow(
    val blok: String,
    val kode: String,
    val namaBarang: String,
    val tanggalLabel: String,
    val krt: Int,
    val plt: Int
)