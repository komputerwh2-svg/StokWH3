package com.komputerwh2.stokblok.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirebaseRepository(private val context: Context) {

    companion object {
        const val BASE_URL =
            "https://bank-data-cbd97-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val PREFS_NAME = "stok_blok_mobile_prefs"
        private const val KEY_MASTER_JSON = "cached_master_barang"
        private const val KEY_LAST_SYNC = "last_master_sync"
        private const val KEY_DEFAULT_JENIS = "default_jenis_input"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastSyncTime(): String = prefs.getString(KEY_LAST_SYNC, "Belum pernah") ?: "Belum pernah"

    fun getDefaultJenis(): JenisInputFisik {
        val raw = prefs.getString(KEY_DEFAULT_JENIS, JenisInputFisik.BECERAN.name)
        return runCatching { JenisInputFisik.valueOf(raw ?: "") }.getOrDefault(JenisInputFisik.BECERAN)
    }

    fun setDefaultJenis(jenis: JenisInputFisik) {
        prefs.edit().putString(KEY_DEFAULT_JENIS, jenis.name).apply()
    }

    fun clearLocalCache() {
        prefs.edit().remove(KEY_MASTER_JSON).remove(KEY_LAST_SYNC).apply()
    }

    fun getCachedMasterBarang(): List<MasterBarang> {
        val raw = prefs.getString(KEY_MASTER_JSON, null) ?: return emptyList()
        return parseMasterJson(raw)
    }

    private fun saveMasterCache(rawJson: String) {
        val now = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
        prefs.edit()
            .putString(KEY_MASTER_JSON, rawJson)
            .putString(KEY_LAST_SYNC, now)
            .apply()
    }

    private fun parseMasterJson(raw: String): List<MasterBarang> {
        val result = mutableListOf<MasterBarang>()
        try {
            val trimmed = raw.trim()
            if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val kode = keys.next().trim().uppercase()
                    val valObj = obj.opt(kode)
                    val nama = when (valObj) {
                        is JSONObject -> valObj.optString("nama", valObj.optString("nama_barang", ""))
                        is String -> valObj
                        else -> ""
                    }
                    if (kode.isNotEmpty()) {
                        result.add(MasterBarang(kode = kode, nama = nama))
                    }
                }
            } else if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    if (item is JSONObject) {
                        val kode = item.optString("kode", item.optString("kode_barang", ""))
                            .trim().uppercase()
                        val nama = item.optString("nama", item.optString("nama_barang", ""))
                        if (kode.isNotEmpty()) result.add(MasterBarang(kode = kode, nama = nama))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result.sortedBy { it.kode }
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")

    private suspend fun httpGet(urlStr: String): String = withContext(Dispatchers.IO) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
        }
        try {
            if (conn.responseCode !in 200..299) throw Exception("HTTP ${conn.responseCode}")
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun httpPut(urlStr: String, jsonBody: String): String = withContext(Dispatchers.IO) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            doOutput = true
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        try {
            OutputStreamWriter(conn.outputStream, "UTF-8").use {
                it.write(jsonBody)
                it.flush()
            }
            if (conn.responseCode !in 200..299) throw Exception("HTTP ${conn.responseCode}")
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun httpDelete(urlStr: String) = withContext(Dispatchers.IO) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "DELETE"
            connectTimeout = 15000
            readTimeout = 15000
        }
        try {
            if (conn.responseCode !in 200..299) throw Exception("HTTP ${conn.responseCode}")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadMasterBarang(): Result<List<MasterBarang>> = runCatching {
        val raw = httpGet("$BASE_URL/master_barang.json")
        saveMasterCache(raw)
        parseMasterJson(raw)
    }

    suspend fun uploadMasterBarangJson(rawJson: String): Result<Int> = runCatching {
        val items = parseMasterJson(rawJson)
        if (items.isEmpty()) throw Exception("Format JSON master kosong atau tidak valid")
        val root = JSONObject()
        items.forEach { m ->
            root.put(m.kode, JSONObject().apply {
                put("kode", m.kode)
                put("nama", m.nama)
            })
        }
        val payload = root.toString()
        httpPut("$BASE_URL/master_barang.json", payload)
        saveMasterCache(payload)
        items.size
    }

    suspend fun uploadMasterBarangCsv(csvText: String): Result<Int> = runCatching {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val root = JSONObject()
        var count = 0
        lines.forEachIndexed { idx, line ->
            val cols = line.split(";", ",").map { it.trim().removeSurrounding("\"") }
            val kode = cols.getOrNull(0)?.uppercase().orEmpty()
            val nama = cols.getOrNull(1).orEmpty()
            if (idx == 0 && (kode == "KODE" || kode == "KODE_BARANG")) return@forEachIndexed
            if (kode.isNotEmpty()) {
                root.put(kode, JSONObject().apply {
                    put("kode", kode)
                    put("nama", nama)
                })
                count++
            }
        }
        if (count == 0) throw Exception("CSV kosong atau format salah (gunakan KODE,NAMA)")
        val payload = root.toString()
        httpPut("$BASE_URL/master_barang.json", payload)
        saveMasterCache(payload)
        count
    }

    /**
     * Mengambil data `stok_blok` dari Firebase untuk:
     * 1) agregat karton per kode barang (acuan utuhan & ringkasan)
     * 2) daftar baris rekap semua stok blok
     */
    suspend fun fetchStokBlokData(): Result<Pair, List<RekapStokRow>>> = runCatching {
        val raw = httpGet("$BASE_URL/stok_blok.json")
        if (raw.isBlank() || raw.trim() == "null") return@runCatching Pair(emptyMap(), emptyList())

        val masterMap = getCachedMasterBarang().associateBy { it.kode }
        val agregat = mutableMapOf<String, Int>()
        val rows = mutableListOf<RekapStokRow>()

        val blokObj = JSONObject(raw)
        val blokKeys = blokObj.keys()
        while (blokKeys.hasNext()) {
            val blokName = blokKeys.next().trim().uppercase()
            val kodeObj = blokObj.optJSONObject(blokName) ?: continue
            val kodeKeys = kodeObj.keys()
            while (kodeKeys.hasNext()) {
                val kodeName = kodeKeys.next().trim().uppercase()
                val tglObj = kodeObj.optJSONObject(kodeName) ?: continue
                val tglKeys = tglObj.keys()
                while (tglKeys.hasNext()) {
                    val tglName = tglKeys.next().trim().uppercase()
                    val detail = tglObj.optJSONObject(tglName) ?: continue
                    val krt = detail.optInt("krt", 0)
                    val plt = detail.optInt("plt", 0)

                    agregat[kodeName] = (agregat[kodeName] ?: 0) + krt
                    rows.add(
                        RekapStokRow(
                            blok = blokName,
                            kode = kodeName,
                            namaBarang = masterMap[kodeName]?.nama.orEmpty(),
                            tanggalLabel = tglName,
                            krt = krt,
                            plt = plt
                        )
                    )
                }
            }
        }
        Pair(agregat, rows.sortedWith(compareBy({ it.blok }, { it.kode }, { it.tanggalLabel })))
    }

    suspend fun simpanInputFisik(item: InputFisikItem): Result<InputFisikItem> = runCatching {
        val kode = item.kodeBarang.trim().uppercase()
        require(kode.isNotEmpty()) { "Kode barang wajib diisi" }
        require(item.rak.trim().isNotEmpty()) { "Rak wajib diisi" }

        val (agregatMap, _) = fetchStokBlokData().getOrDefault(Pair(emptyMap(), emptyList()))
        val stokBlok = agregatMap[kode] ?: 0

        val finalItem = when (item.jenis) {
            JenisInputFisik.BECERAN -> item.copy(
                kodeBarang = kode,
                rak = item.rak.trim().uppercase(),
                qtyUtuhanOtomatis = 0,
                stokBlokTersedia = stokBlok
            )
            JenisInputFisik.UTUHAN -> item.copy(
                kodeBarang = kode,
                qtyBeceran = 0,
                rak = item.rak.trim().uppercase(),
                qtyUtuhanOtomatis = stokBlok,
                stokBlokTersedia = stokBlok
            )
        }

        val json = JSONObject().apply {
            put("jenis", finalItem.jenis.name)
            put("kode_barang", finalItem.kodeBarang)
            put("qty_beceran", finalItem.qtyBeceran)
            put("rak", finalItem.rak)
            put("qty_utuhan_otomatis", finalItem.qtyUtuhanOtomatis)
            put("stok_blok_tersedia", finalItem.stokBlokTersedia)
            put("updated_at", finalItem.updatedAt)
        }.toString()

        httpPut("$BASE_URL/input_fisik_mobile/${enc(finalItem.id)}.json", json)
        finalItem
    }

    suspend fun hapusInputFisik(id: String): Result<Unit> = runCatching {
        httpDelete("$BASE_URL/input_fisik_mobile/${enc(id)}.json")
    }

    suspend fun fetchSemuaInputFisik(): Result<List<InputFisikItem>> = runCatching {
        val raw = httpGet("$BASE_URL/input_fisik_mobile.json")
        if (raw.isBlank() || raw.trim() == "null") return@runCatching emptyList()

        val list = mutableListOf<InputFisikItem>()
        val root = JSONObject(raw)
        val keys = root.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val obj = root.optJSONObject(id) ?: continue
            val jenis = runCatching {
                JenisInputFisik.valueOf(obj.optString("jenis", JenisInputFisik.BECERAN.name))
            }.getOrDefault(JenisInputFisik.BECERAN)

            list.add(
                InputFisikItem(
                    id = id,
                    jenis = jenis,
                    kodeBarang = obj.optString("kode_barang", "").uppercase(),
                    qtyBeceran = obj.optInt("qty_beceran", 0),
                    rak = obj.optString("rak", "").uppercase(),
                    qtyUtuhanOtomatis = obj.optInt("qty_utuhan_otomatis", 0),
                    stokBlokTersedia = obj.optInt("stok_blok_tersedia", 0),
                    updatedAt = obj.optLong("updated_at", 0L)
                )
            )
        }
        list.sortedByDescending { it.updatedAt }
    }
}