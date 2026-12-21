package com.imsuvajit.tael.data

import android.content.Context
import com.imsuvajit.tael.TransactionItem

enum class ImportFormat(val label: String, val mimeTypes: Array<String>) {
    TAEL_JSON("Tael Backup (.json)", arrayOf("application/json", "text/plain", "*/*")),
    CASHEW_CSV("Cashew (.csv)", arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")),
    EXPENSE_MANAGER_CSV("My Expenses / Expense Manager (.csv)", arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
}

object BackupImporter {

    fun exportTransactionsCsv(
        transactions: List<TransactionItem>,
        currencySymbol: String
    ): String = CsvBackupCodec.exportTransactionsCsv(transactions, currencySymbol)

    internal fun csvEscape(value: String, neutralizeFormula: Boolean = true): String =
        CsvBackupCodec.csvEscape(value, neutralizeFormula)

    suspend fun exportJson(context: Context): String =
        JsonBackupCodec.exportJson(context)

    suspend fun importJson(
        context: Context,
        jsonText: String,
        replaceExisting: Boolean = false
    ): Result<String> = JsonBackupCodec.importJson(context, jsonText, replaceExisting)

    suspend fun importCsv(
        context: Context,
        csvText: String,
        format: ImportFormat
    ): Result<String> = CsvBackupCodec.importCsv(context, csvText, format)

    internal fun parseCsvRows(text: String, delimiter: Char): List<List<String>> =
        CsvBackupCodec.parseCsvRows(text, delimiter)
}
