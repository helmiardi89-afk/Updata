package com.updata.app

import android.net.Uri

object ExcelHeaders {
    val headers = listOf(
        "ID PELANGGAN", "NAME", "ADDRESS", "LOCATION TYPE ID", "LOCATION TYPE NAME",
        "TARIFF", "DAYA", "STATUS", "UNITUPI", "UNITUPI NAME", "UNITAP", "UNITAP NAME",
        "UNITUP", "UNITUP NAME", "NO METER", "TAHUN METER", "MERK METER", "TYPE METER",
        "NO COMM DEVICE", "MERK COMM DEVICE", "TYPE COMM DEVICE", "PORT", "NO SIM",
        "PROVIDER", "IP ADDRESS", "BILL REFF KWH", "BILL REFF KVARH", "RATE 1",
        "RATE 2", "RATE 3", "T / G", "MCCB STATUS", "JENIS PENGUKURAN",
        "ERROR CT (Rata-Rata Error CT)", "Kelas CT", "Kategori Umur CT",
        "Error Terhadap Kelas CT", "Umur CT", "TANGGAL PERIKSA", "HASIL PERIKSA", "no"
    )
}

data class DataRow(val id: String, val source: String, val fields: MutableMap<String, String>)
