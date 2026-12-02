package com.komputerwh2.stokblok

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.komputerwh2.stokblok.data.FirebaseRepository
import com.komputerwh2.stokblok.data.InputFisikItem
import com.komputerwh2.stokblok.data.JenisInputFisik
import com.komputerwh2.stokblok.data.MasterBarang
import com.komputerwh2.stokblok.data.RekapStokRow
import com.komputerwh2.stokblok.ui.HasilInputTab
import com.komputerwh2.stokblok.ui.InputStokTab
import com.komputerwh2.stokblok.ui.PengaturanTab
import com.komputerwh2.stokblok.ui.SemuaStokTab
import kotlinx.coroutines.launch

private enum class NavTab(val label: String, val icon: ImageVector) {
    INPUT_STOK("Input Stok", Icons.Default.EditNote),
    HASIL_INPUT("Hasil Input", Icons.Default.ListAlt),
    SEMUA_STOK("Semua Stok", Icons.Default.Inventory2),
    PENGATURAN("Pengaturan", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = FirebaseRepository(applicationContext)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFFF36C00),
                    background = Color(0xFFF4F4F4),
                    surface = Color.White
                )
            ) {
                StokBlokApp(repo = repo)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StokBlokApp(repo: FirebaseRepository) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(NavTab.INPUT_STOK) }
    var masterList by remember { mutableStateOf<List<MasterBarang>>(repo.getCachedMasterBarang()) }
    var lastSync by remember { mutableStateOf<String>(repo.getLastSyncTime()) }
    var defaultJenis by remember { mutableStateOf<JenisInputFisik>(repo.getDefaultJenis()) }

    var agregatBlokMap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var rekapStokRows by remember { mutableStateOf<List<RekapStokRow>>(emptyList()) }
    var hasilInputList by remember { mutableStateOf<List<InputFisikItem>>(emptyList()) }
    var lastInputItem by remember { mutableStateOf<InputFisikItem?>(null) }

    var isSaving by remember { mutableStateOf<Boolean>(false) }
    var isLoadingHasil by remember { mutableStateOf<Boolean>(false) }
    var isLoadingStok by remember { mutableStateOf<Boolean>(false) }
    var isBusyPengaturan by remember { mutableStateOf<Boolean>(false) }

    var qrDialogCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var qrManualInput by remember { mutableStateOf<String>("") }

    fun showMsg(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun muatStokBlok() {
        scope.launch {
            isLoadingStok = true
            repo.fetchStokBlokData()
                .onSuccess { pair ->
                    agregatBlokMap = pair.first
                    rekapStokRows = pair.second
                }
                .onFailure { err ->
                    showMsg("Gagal ambil stok blok: ${err.message}")
                }
            isLoadingStok = false
        }
    }

    fun muatHasilInput() {
        scope.launch {
            isLoadingHasil = true
            repo.fetchSemuaInputFisik()
                .onSuccess { list ->
                    hasilInputList = list
                    if (lastInputItem == null && list.isNotEmpty()) {
                        lastInputItem = list.first()
                    }
                }
                .onFailure { err ->
                    showMsg("Gagal ambil hasil input: ${err.message}")
                }
            isLoadingHasil = false
        }
    }

    LaunchedEffect(Unit) {
        muatStokBlok()
        muatHasilInput()
        if (masterList.isEmpty()) {
            repo.downloadMasterBarang().onSuccess { list ->
                masterList = list
                lastSync = repo.getLastSyncTime()
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF4F4F4),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "STOK FISIK GUDANG",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2B2B2B)
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = {
                            selectedTab = tab
                            when (tab) {
                                NavTab.HASIL_INPUT -> muatHasilInput()
                                NavTab.SEMUA_STOK -> muatStokBlok()
                                else -> {}
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFF36C00),
                            selectedTextColor = Color(0xFFF36C00),
                            indicatorColor = Color(0xFFFFEDD5)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                NavTab.INPUT_STOK -> InputStokTab(
                    defaultJenis = defaultJenis,
                    masterList = masterList,
                    agregatBlokMap = agregatBlokMap,
                    lastInputItem = lastInputItem,
                    isSaving = isSaving,
                    onSimpan = { jenis, kode, qtyBeceran, rak ->
                        scope.launch {
                            isSaving = true
                            val newItem = InputFisikItem(
                                id = "TRX_${System.currentTimeMillis()}",
                                jenis = jenis,
                                kodeBarang = kode,
                                qtyBeceran = qtyBeceran,
                                rak = rak,
                                updatedAt = System.currentTimeMillis()
                            )
                            repo.simpanInputFisik(newItem)
                                .onSuccess { saved ->
                                    lastInputItem = saved
                                    hasilInputList = listOf(saved) + hasilInputList
                                    showMsg("Tersimpan: ${saved.kodeBarang} (${saved.jenis.label})")
                                }
                                .onFailure { err ->
                                    showMsg("Gagal simpan: ${err.message}")
                                }
                            isSaving = false
                        }
                    },
                    onScanQr = { callback ->
                        qrManualInput = ""
                        qrDialogCallback = callback
                    }
                )

                NavTab.HASIL_INPUT -> HasilInputTab(
                    items = hasilInputList,
                    isLoading = isLoadingHasil,
                    onRefresh = { muatHasilInput() },
                    onHapus = { target ->
                        scope.launch {
                            repo.hapusInputFisik(target.id)
                                .onSuccess {
                                    hasilInputList = hasilInputList.filterNot { it.id == target.id }
                                    showMsg("Dihapus: ${target.kodeBarang}")
                                }
                                .onFailure { err ->
                                    showMsg("Gagal hapus: ${err.message}")
                                }
                        }
                    }
                )

                NavTab.SEMUA_STOK -> SemuaStokTab(
                    rows = rekapStokRows,
                    isLoading = isLoadingStok,
                    onRefresh = { muatStokBlok() }
                )

                NavTab.PENGATURAN -> PengaturanTab(
                    masterCount = masterList.size,
                    lastSync = lastSync,
                    defaultJenis = defaultJenis,
                    isBusy = isBusyPengaturan,
                    onDownloadMaster = {
                        scope.launch {
                            isBusyPengaturan = true
                            repo.downloadMasterBarang()
                                .onSuccess { list ->
                                    masterList = list
                                    lastSync = repo.getLastSyncTime()
                                    showMsg("Master stok diunduh (${list.size} item)")
                                }
                                .onFailure { err ->
                                    showMsg("Gagal download master: ${err.message}")
                                }
                            isBusyPengaturan = false
                        }
                    },
                    onUploadMasterPayload = { isCsv, content ->
                        scope.launch {
                            isBusyPengaturan = true
                            val res = if (isCsv) {
                                repo.uploadMasterBarangCsv(content)
                            } else {
                                repo.uploadMasterBarangJson(content)
                            }
                            res.onSuccess { count ->
                                masterList = repo.getCachedMasterBarang()
                                lastSync = repo.getLastSyncTime()
                                showMsg("Master stok terunggah ($count item)")
                            }.onFailure { err ->
                                showMsg("Gagal upload master: ${err.message}")
                            }
                            isBusyPengaturan = false
                        }
                    },
                    onChangeDefaultJenis = { jenis ->
                        repo.setDefaultJenis(jenis)
                        defaultJenis = jenis
                        showMsg("Jenis input awal: ${jenis.label}")
                    },
                    onClearCache = {
                        repo.clearLocalCache()
                        masterList = emptyList()
                        lastSync = repo.getLastSyncTime()
                        showMsg("Cache master lokal dibersihkan")
                    }
                )
            }
        }
    }

    if (qrDialogCallback != null) {
        AlertDialog(
            onDismissRequest = { qrDialogCallback = null },
            title = { Text("Input / Scan Kode Rak", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = qrManualInput,
                    onValueChange = { qrManualInput = it.uppercase() },
                    placeholder = { Text("Masukkan kode rak (misal: 2A03)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        qrDialogCallback?.invoke(qrManualInput)
                        qrDialogCallback = null
                    }
                ) {
                    Text("GUNAKAN", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { qrDialogCallback = null }) {
                    Text("BATAL")
                }
            }
        )
    }
}
