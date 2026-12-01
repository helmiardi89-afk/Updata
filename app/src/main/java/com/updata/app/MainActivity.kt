package com.updata.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.UUID

@Composable
fun AppScreen() {
    val context = LocalContext.current
    val store = remember { PrefsStore(context) }
    var rows by remember { mutableStateOf(store.load()) }
    var status by remember { mutableStateOf("Siap") }
    var showTemplatePicker by remember { mutableStateOf(false) }

    fun persist() { store.save(rows) }

    val pdfPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val processor = PdfOcrProcessor(context)
        androidx.lifecycle.viewmodel.compose.viewModel()
        status = "Membaca ${uris.size} PDF..."
        val job = androidx.compose.runtime.LaunchedEffect(Unit) {}
    }

    val pdfPickerFixed = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val processor = PdfOcrProcessor(context)
            status = "Memproses PDF: ${uris.size} file"
            val scope = kotlinx.coroutines.MainScope()
            scope.launch {
                val added = mutableListOf<DataRow>()
                uris.forEach { uri ->
                    try {
                        val name = context.contentResolver.getFileName(uri)
                        val text = processor.readPdf(uri)
                        val row = processor.rowFromOcr(name, text)
                        val index = rows.indexOfFirst {
                            it.id == row.id || it.fields["NO METER"] == row.fields["NO METER"]
                        }
                        if (index >= 0) rows[index] = row else rows = (rows + row).toMutableList()
                        added += row
                    } catch (e: Exception) { status = "Gagal: ${e.message}" }
                }
                persist()
                status = "Selesai. ${added.size} PDF diproses."
            }
        }
    }

    val excelExport = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        uri?.let {
            try {
                ExcelService.export(context, it, rows)
                status = "Excel berhasil disimpan"
            } catch (e: Exception) { status = "Gagal ekspor: ${e.message}" }
        }
    }

    val templateImport = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val headerNames = context.contentResolver.openInputStream(uri)?.use { stream ->
                    org.apache.poi.xssf.usermodel.XSSFWorkbook(stream).use { wb ->
                        val sheet = wb.getSheetAt(0)
                        val header = sheet.getRow(0)
                        (0 until header.lastCellNum).mapNotNull { header.getCell(it)?.stringCellValue }
                    }
                }.orEmpty()
                status = if (headerNames.isNotEmpty()) "Template terdeteksi: ${headerNames.size} kolom" else "Template tidak memiliki header"
            } catch (e: Exception) { status = "Template gagal dibaca: ${e.message}" }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Update Pemeriksaan") }) }
    ) { padding ->
        Column(Modifier.padding(padding).padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { templateImport.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }) { Text("Excel") }
                Button(onClick = { pdfPickerFixed.launch(arrayOf("application/pdf")) }) { Text("Pindai PDF") }
                Button(onClick = { excelExport.launch("hasil_update_pemeriksaan.xlsx") }) { Text("Unduh") }
            }
            Text(status, modifier = Modifier.padding(vertical = 8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.id }) { row ->
                    Card(Modifier.fillWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("ID: ${row.fields["ID PELANGGAN"].orEmpty().ifBlank { row.id }}", style = MaterialTheme.typography.titleMedium)
                            Text("Meter: ${row.fields["NO METER"].orEmpty()}")
                            Text("Sumber: ${row.source}", style = MaterialTheme.typography.bodySmall)
                            Text("Hasil: ${row.fields["HASIL PERIKSA"].orEmpty().ifBlank { "Belum diperiksa" }}")
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextButton(onClick = {
                                rows = rows.filterNot { it.id == row.id }.toMutableList()
                                persist()
                            }) { Text("Hapus") }
                        }
                    }
                }
            }
        }
    }
}

fun android.content.ContentResolver.getFileName(uri: android.net.Uri): String {
    var name = "PDF"
    query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        val i = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (it.moveToFirst() && i >= 0) name = it.getString(i)
    }
    return name
}
