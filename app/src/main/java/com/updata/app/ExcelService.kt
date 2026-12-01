package com.updata.app

import android.content.Context
import android.net.Uri
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.OutputStream

object ExcelService {
    fun export(context: Context, uri: Uri, rows: List<DataRow>, templateUri: Uri? = null) {
        val workbook = if (templateUri == null) {
            XSSFWorkbook()
        } else {
            context.contentResolver.openInputStream(templateUri)?.use { XSSFWorkbook(it) }
                ?: XSSFWorkbook()
        }

        val sheet = workbook.getSheet("Update Pemeriksaan")
            ?: workbook.getSheetAt(0)
            ?: workbook.createSheet("Update Pemeriksaan")

        if (sheet.getRow(0) == null) {
            val headerRow = sheet.createRow(0)
            ExcelHeaders.headers.forEachIndexed { i, header -> headerRow.createCell(i).setCellValue(header) }
        }

        val existing = mutableMapOf<String, Int>()
        val header = sheet.getRow(0)
        val headerIndex = mutableMapOf<String, Int>()
        for (i in 0 until header.lastCellNum) {
            header.getCell(i)?.stringCellValue?.let { headerIndex[it.trim()] = i }
        }

        for (r in 1..sheet.lastRowNum) {
            val row = sheet.getRow(r) ?: continue
            val idIndex = headerIndex["ID PELANGGAN"]
            val meterIndex = headerIndex["NO METER"]
            val id = idIndex?.let { row.getCell(it)?.toString()?.trim().orEmpty() }.orEmpty()
            val meter = meterIndex?.let { row.getCell(it)?.toString()?.trim().orEmpty() }.orEmpty()
            if (id.isNotBlank()) existing[id] = r
            if (meter.isNotBlank()) existing[meter] = r
        }

        rows.forEachIndexed { index, dataRow ->
            val rowIndex = existing[dataRow.fields["ID PELANGGAN"]]
                ?: existing[dataRow.fields["NO METER"]]
                ?: (sheet.lastRowNum + 1)
            val row = sheet.getRow(rowIndex) ?: sheet.createRow(rowIndex)
            ExcelHeaders.headers.forEach { headerName ->
                val column = headerIndex[headerName] ?: ExcelHeaders.headers.indexOf(headerName)
                if (headerIndex[headerName] == null) {
                    header.createCell(column).setCellValue(headerName)
                }
                val value = dataRow.fields[headerName].orEmpty()
                row.createCell(column).setCellValue(value)
            }
            existing[dataRow.id] = rowIndex
        }

        context.contentResolver.openOutputStream(uri)?.use { stream: OutputStream ->
            workbook.use { it.write(stream) }
        } ?: throw IllegalArgumentException("File Excel tidak dapat dibuat")
    }
}
