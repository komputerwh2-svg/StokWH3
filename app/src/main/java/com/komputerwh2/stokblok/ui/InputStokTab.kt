package com.komputerwh2.stokblok.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.komputerwh2.stokblok.data.InputFisikItem
import com.komputerwh2.stokblok.data.JenisInputFisik
import com.komputerwh2.stokblok.data.MasterBarang

private val OrangeAccent = Color(0xFFF36C00)
private val DarkHeaderBg = Color(0xFF2F2F2F)
private val AmberCardBg = Color(0xFFFFF7ED)
private val AmberBorder = Color(0xFFFDBA74)

@Composable
fun InputStokTab(
    defaultJenis: JenisInputFisik,
    masterList: List<MasterBarang>,
    agregatBlokMap: Map<String, Int>,
    lastInputItem: InputFisikItem?,
    isSaving: Boolean,
    onSimpan: (
        jenis: JenisInputFisik,
        kodeBarang: String,
        qtyBeceran: Int,
        rak: String
    ) -> Unit,
    onScanQr: (onResult: (String) -> Unit) -> Unit
) {
    var jenisInput by remember(defaultJenis) { mutableStateOf(defaultJenis) }
    var kodeBarang by remember { mutableStateOf("") }
    var qtyBeceranText by remember { mutableStateOf("") }
    var rakText by remember { mutableStateOf("") }
    var showCalcDialog by remember { mutableStateOf(false) }

    val kodeClean = kodeBarang.trim().uppercase()
    val stokBlokRef = agregatBlokMap[kodeClean] ?: 0
    val saranMaster = remember(kodeClean, masterList) {
        if (kodeClean.isEmpty()) emptyList()
        else masterList.filter {
            it.kode.contains(kodeClean, ignoreCase = true) ||
                it.nama.contains(kodeClean, ignoreCase = true)
        }.take(5)
    }

    fun resetForm() {
        kodeBarang = ""
        qtyBeceranText = ""
        rakText = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Kartu TERAKHIR INPUT
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberCardBg,
            border = BorderStroke(1.dp, AmberBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = OrangeAccent
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TERAKHIR INPUT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OrangeAccent
                    )
                    if (lastInputItem == null) {
                        Text(
                            text = "Belum ada riwayat input terakhir",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280)
                        )
                    } else {
                        val ringkasan = if (lastInputItem.jenis == JenisInputFisik.BECERAN) {
                            "BECERAN • ${lastInputItem.kodeBarang} • Qty ${lastInputItem.qtyBeceran} • Rak ${lastInputItem.rak}"
                        } else {
                            "UTUHAN • ${lastInputItem.kodeBarang} • Rak ${lastInputItem.rak} (Auto: ${lastInputItem.qtyUtuhanOtomatis})"
                        }
                        Text(
                            text = ringkasan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1F2937)
                        )
                    }
                }
            }
        }

        // Card Utama INPUT FISIK GUDANG
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkHeaderBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "INPUT FISIK GUDANG (MOBILE)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "PILIH JENIS INPUT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF374151)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JenisInputFisik.entries.forEach { jenis ->
                            val selected = jenisInput == jenis
                            Button(
                                onClick = { jenisInput = jenis },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) OrangeAccent else Color.White,
                                    contentColor = if (selected) Color.White else Color(0xFF374151)
                                ),
                                border = if (!selected) BorderStroke(1.dp, Color(0xFFD1D5DB)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = jenis.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Text(
                        text = "KODE BARANG",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF374151)
                    )
                    OutlinedTextField(
                        value = kodeBarang,
                        onValueChange = { kodeBarang = it.uppercase() },
                        placeholder = { Text("KETIK KODE (MISAL: CRR...)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (saranMaster.isNotEmpty() && saranMaster.none { it.kode == kodeClean }) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF9FAFB),
                            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                saranMaster.forEach { m ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { kodeBarang = m.kode }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(m.kode, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        if (m.nama.isNotBlank()) {
                                            Text(m.nama, fontSize = 11.sp, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (kodeClean.isNotEmpty()) {
                        Text(
                            text = "Acuan stok blok tersimpan: $stokBlokRef karton",
                            fontSize = 11.sp,
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (jenisInput == JenisInputFisik.BECERAN) {
                        Text(
                            text = "QTY BECERAN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF374151)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = qtyBeceranText,
                                onValueChange = { qtyBeceranText = it.filter { ch -> ch.isDigit() } },
                                placeholder = { Text("QTY BECERAN...", fontSize = 12.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OrangeAccent,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable { showCalcDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = "Kalkulator",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = "RAK BECERAN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF374151)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = rakText,
                                onValueChange = { rakText = it.uppercase() },
                                placeholder = { Text("RAK BECERAN (MISAL: 2A03...)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OrangeAccent,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable { onScanQr { hasil -> rakText = hasil.trim().uppercase() } }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Scan QR Rak",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Qty utuhan akan dihitung otomatis. Cukup isi rak saja.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF1E40AF)
                                )
                            }
                        }

                        Text(
                            text = "RAK UTUHAN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF374151)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = rakText,
                                onValueChange = { rakText = it.uppercase() },
                                placeholder = { Text("RAK UTUHAN (MISAL: 2B03...)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OrangeAccent,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable { onScanQr { hasil -> rakText = hasil.trim().uppercase() } }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Scan QR Rak",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { resetForm() },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("BATAL", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val qtyInt = qtyBeceranText.toIntOrNull() ?: 0
                                onSimpan(jenisInput, kodeBarang, qtyInt, rakText)
                                resetForm()
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                            modifier = Modifier
                                .weight(2f)
                                .height(46.dp)
                        ) {
                            Text(
                                text = if (isSaving) "MENYIMPAN..." else "SIMPAN",
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCalcDialog) {
        var isiPerKarton by remember { mutableStateOf("1") }
        var jumlahKarton by remember { mutableStateOf("1") }
        var sisaPcs by remember { mutableStateOf(qtyBeceranText.ifBlank { "0" }) }

        AlertDialog(
            onDismissRequest = { showCalcDialog = false },
            title = { Text("Hitung Qty Beceran", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jumlahKarton,
                        onValueChange = { jumlahKarton = it.filter { c -> c.isDigit() } },
                        label = { Text("Jumlah Karton/Pak") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = isiPerKarton,
                        onValueChange = { isiPerKarton = it.filter { c -> c.isDigit() } },
                        label = { Text("Isi per Karton/Pak") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sisaPcs,
                        onValueChange = { sisaPcs = it.filter { c -> c.isDigit() } },
                        label = { Text("Tambah Pcs/Satuan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val total = ((jumlahKarton.toIntOrNull() ?: 0) * (isiPerKarton.toIntOrNull() ?: 0)) +
                            (sisaPcs.toIntOrNull() ?: 0)
                        qtyBeceranText = total.toString()
                        showCalcDialog = false
                    }
                ) {
                    Text("TERAPKAN", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalcDialog = false }) {
                    Text("BATAL")
                }
            }
        )
    }
}