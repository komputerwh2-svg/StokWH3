package com.komputerwh2.stokblok.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.komputerwh2.stokblok.data.JenisInputFisik

@Composable
fun PengaturanTab(
    masterCount: Int,
    lastSync: String,
    defaultJenis: JenisInputFisik,
    isBusy: Boolean,
    onDownloadMaster: () -> Unit,
    onUploadMasterPayload: (isCsv: Boolean, content: String) -> Unit,
    onChangeDefaultJenis: (JenisInputFisik) -> Unit,
    onClearCache: () -> Unit
) {
    var payloadInput by remember { mutableStateOf("") }
    var uploadAsCsv by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "PENGATURAN MASTER & APLIKASI",
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1F2937)
        )

        // 1. Download Master Stok
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Download Master Stok", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    text = "Cache lokal: $masterCount item • Terakhir sync: $lastSync",
                    fontSize = 12.sp,
                    color = Color(0xFF4B5563)
                )
                Button(
                    onClick = onDownloadMaster,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF36C00)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("DOWNLOAD MASTER STOK DARI FIREBASE", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Upload Master Stok ke Database Utama Firebase
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Upload Master Stok ke Firebase", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    text = "Tempel data CSV (KODE,NAMA) atau JSON master barang untuk diunggah ke /master_barang.",
                    fontSize = 12.sp,
                    color = Color(0xFF4B5563)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uploadAsCsv,
                        onClick = { uploadAsCsv = true },
                        label = { Text("Format CSV") }
                    )
                    FilterChip(
                        selected = !uploadAsCsv,
                        onClick = { uploadAsCsv = false },
                        label = { Text("Format JSON") }
                    )
                }

                OutlinedTextField(
                    value = payloadInput,
                    onValueChange = { payloadInput = it },
                    placeholder = {
                        Text(
                            if (uploadAsCsv) "Contoh:\nCRR4A01,NAMA BARANG A\nCRR4A02,NAMA BARANG B"
                            else """Contoh: {"CRR4A01":{"kode":"CRR4A01","nama":"BARANG A"}}""",
                            fontSize = 11.sp
                        )
                    },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onUploadMasterPayload(uploadAsCsv, payloadInput) },
                    enabled = !isBusy && payloadInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("UPLOAD MASTER STOK KE FIREBASE", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. Pengaturan Lainnya
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Pengaturan Lainnya", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Jenis Input Awal saat Tab Input dibuka:", fontSize = 12.sp, color = Color(0xFF4B5563))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JenisInputFisik.entries.forEach { jenis ->
                        FilterChip(
                            selected = defaultJenis == jenis,
                            onClick = { onChangeDefaultJenis(jenis) },
                            label = { Text(jenis.label) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onClearCache,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color(0xFFDC2626))
                    Spacer(Modifier.width(8.dp))
                    Text("BERSIHKAN CACHE MASTER LOKAL", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}