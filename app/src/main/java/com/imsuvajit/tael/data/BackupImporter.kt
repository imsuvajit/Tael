package com.imsuvajit.tael.data

import android.content.Context
import androidx.room.withTransaction
import com.imsuvajit.tael.TransactionItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale
import java.util.UUID

enum class ImportFormat(val label: String, val mimeTypes: Array<String>) {
    TAEL_JSON("Tael Backup (.json)", arrayOf("application/json", "text/plain", "*/*")),
    CASHEW_CSV("Cashew (.csv)", arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")),
    EXPENSE_MANAGER_CSV("My Expenses / Expense Manager (.csv)", arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
}

object BackupImporter {

    private val CSV_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)
    private val PLAIN_NUMBER_REGEX = Regex("""^[-+]?\d+(\.\d+)?$""")
    private val DAY_MONTH_INFER_REGEX = Regex("""^(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{2,4})""")
    private val BASIC_ISO_8_REGEX = Regex("""^\d{8}$""")
    private val NON_NUMERIC_AMOUNT_REGEX = Regex("[^0-9.,]")
    private val LEADING_MINUS_REGEX = Regex("""^[^0-9]*-\s*[0-9]""")

    private val ISO_FLEX_LOCAL_DT_SPACE: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendPattern("yyyy-MM-dd HH:mm:ss")
        .optionalStart()
        .appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true)
        .optionalEnd()
        .toFormatter(Locale.US)

    private val ISO_FLEX_LOCAL_DT_T: DateTimeFormatter = DateTimeFormatterBuilder()
        .appendPattern("yyyy-MM-dd'T'HH:mm:ss")
        .optionalStart()
        .appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true)
        .optionalEnd()
        .toFormatter(Locale.US)

    private val DATE_TIME_FMTS_DAY_FIRST: List<DateTimeFormatter> = listOf(
        ISO_FLEX_LOCAL_DT_SPACE,
        ISO_FLEX_LOCAL_DT_T,
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd h:mm:ss a", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd h:mm a", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy h:mm:ss a", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy h:mm a", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("d-M-yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("d-M-yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy h:mm:ss a", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy h:mm a", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yy HH:mm", Locale.US)
    )

    private val DATE_TIME_FMTS_MONTH_FIRST: List<DateTimeFormatter> = listOf(
        ISO_FLEX_LOCAL_DT_SPACE,
        ISO_FLEX_LOCAL_DT_T,
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd h:mm:ss a", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd h:mm a", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy h:mm:ss a", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy h:mm a", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy h:mm:ss a", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy h:mm a", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yyyy HH:mm", Locale.US)
    )

    private val DATE_FMTS_DAY_FIRST: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yy", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yy", Locale.US),
        DateTimeFormatter.ofPattern("d-M-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d-M-yy", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yy", Locale.US),
        DateTimeFormatter.ofPattern("M-d-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US),
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    )

    private val DATE_FMTS_MONTH_FIRST: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("M/d/yy", Locale.US),
        DateTimeFormatter.ofPattern("M-d-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("M-d-yy", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yy", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d.M.yy", Locale.US),
        DateTimeFormatter.ofPattern("d-M-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US),
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    )

    fun exportTransactionsCsv(
        transactions: List<TransactionItem>,
        currencySymbol: String
    ): String {
        val zone = ZoneId.systemDefault()
        val sb = StringBuilder(transactions.size * 80 + 96)
        sb.append("Date,Type,Category,Subcategory,Amount,Currency,Note,Tags\n")
        transactions.forEach { item ->
            val dateStr = Instant.ofEpochMilli(item.entity.timestamp).atZone(zone).format(CSV_DATE_FMT)
            val catName = item.parentCategory?.name ?: item.category?.name ?: "Uncategorized"
            val subName = if (item.parentCategory != null) item.category?.name.orEmpty() else ""
            val amountStr = BigDecimal.valueOf(item.entity.amountMinor, 2).toPlainString()
            val tagsStr = item.tags.joinToString("; ") { it.name }

            sb.append(csvEscape(dateStr)).append(',')
                .append(csvEscape(item.entity.type)).append(',')
                .append(csvEscape(catName)).append(',')
                .append(csvEscape(subName)).append(',')
                .append(csvEscape(amountStr, neutralizeFormula = false)).append(',')
                .append(csvEscape(currencySymbol)).append(',')
                .append(csvEscape(item.entity.note.orEmpty())).append(',')
                .append(csvEscape(tagsStr)).append('\n')
        }
        return sb.toString()
    }

    private fun isFormulaTriggerChar(c: Char): Boolean = when (c) {
        '=', '+', '-', '@', '\t', '\r', '\n' -> true
        else -> false
    }

    internal fun csvEscape(value: String, neutralizeFormula: Boolean = true): String {
        val trimmedLeading = value.trimStart(' ')
        val startsLikeFormula = value.isNotEmpty() && (
            isFormulaTriggerChar(value[0]) ||
                (trimmedLeading.isNotEmpty() && when (trimmedLeading[0]) {
                    '=', '+', '-', '@' -> true
                    else -> false
                })
            )
        val safe = if (
            neutralizeFormula &&
            startsLikeFormula &&
            !PLAIN_NUMBER_REGEX.matches(value.trim())
        ) {
            "'$value"
        } else {
            value
        }
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }

    private fun sanitizeMediaFilename(raw: String?): String? {
        val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (clean.contains('/') || clean.contains('\\') || clean.contains("..")) return null
        return clean
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key, "").trim().takeIf { it.isNotEmpty() }

    private fun normalizeTxType(raw: String): String =
        if (raw == TransactionTypes.INCOME) TransactionTypes.INCOME else TransactionTypes.EXPENSE

    private fun normalizeLoanDirection(raw: String): String =
        if (raw == LoanDirection.BORROWED) LoanDirection.BORROWED else LoanDirection.LENT

    private fun normalizeFrequency(raw: String): String = when (raw) {
        RecurringFrequency.WEEKLY, RecurringFrequency.MONTHLY, RecurringFrequency.YEARLY -> raw
        else -> RecurringFrequency.MONTHLY
    }

    private data class ExportDbSnapshot(
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionEntity>,
        val tags: List<TagEntity>,
        val refs: List<TransactionTagCrossRef>,
        val budgets: List<BudgetEntity>,
        val rules: List<RecurringRuleEntity>,
        val loans: List<LoanEntity>,
        val loanPayments: List<LoanPaymentEntity>
    )

    suspend fun exportJson(context: Context): String = withContext(Dispatchers.IO) {
        val db = MoneyDatabase.getInstance(context)
        val dao = db.moneyDao()
        val snap = db.withTransaction {
            ExportDbSnapshot(
                categories = dao.getAllCategories(),
                transactions = dao.getAllTransactions(),
                tags = dao.getAllTags(),
                refs = dao.getAllTransactionTags(),
                budgets = dao.getAllBudgets(),
                rules = dao.getAllRecurringRules(),
                loans = dao.getAllLoans(),
                loanPayments = dao.getAllLoanPayments()
            )
        }

        val root = JSONObject()
        root.put("schemaVersion", 4)
        root.put("exportedAt", System.currentTimeMillis())

        val catArr = JSONArray()
        snap.categories.forEach { c ->
            catArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("parentId", c.parentId ?: JSONObject.NULL)
                put("iconType", c.iconType)
                put("iconValue", c.iconValue)
                put("colorArgb", c.colorArgb ?: JSONObject.NULL)
                put("sortOrder", c.sortOrder)
                put("updatedAt", c.updatedAt)
                put("isDeleted", c.isDeleted)
            })
        }
        root.put("categories", catArr)

        val txArr = JSONArray()
        snap.transactions.forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id)
                put("amountMinor", t.amountMinor)
                put("type", t.type)
                put("categoryId", t.categoryId)
                put("note", t.note ?: JSONObject.NULL)
                put("receiptFilename", t.receiptFilename ?: JSONObject.NULL)
                put("timestamp", t.timestamp)
                put("updatedAt", t.updatedAt)
                put("isDeleted", t.isDeleted)
            })
        }
        root.put("transactions", txArr)

        val tagArr = JSONArray()
        snap.tags.forEach { g ->
            tagArr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("updatedAt", g.updatedAt)
                put("isDeleted", g.isDeleted)
            })
        }
        root.put("tags", tagArr)

        val refArr = JSONArray()
        snap.refs.forEach { r ->
            refArr.put(JSONObject().apply {
                put("transactionId", r.transactionId)
                put("tagId", r.tagId)
                put("updatedAt", r.updatedAt)
                put("isDeleted", r.isDeleted)
            })
        }
        root.put("transactionTags", refArr)

        val budgetArr = JSONArray()
        snap.budgets.forEach { b ->
            budgetArr.put(JSONObject().apply {
                put("id", b.id)
                put("categoryId", b.categoryId ?: JSONObject.NULL)
                put("limitMinor", b.limitMinor)
                put("updatedAt", b.updatedAt)
                put("isDeleted", b.isDeleted)
            })
        }
        root.put("budgets", budgetArr)

        val recArr = JSONArray()
        snap.rules.forEach { r ->
            recArr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("amountMinor", r.amountMinor)
                put("type", r.type)
                put("categoryId", r.categoryId)
                put("note", r.note ?: JSONObject.NULL)
                put("frequency", r.frequency)
                put("nextDueDate", r.nextDueDate)
                put("autoPost", r.autoPost)
                put("updatedAt", r.updatedAt)
                put("isDeleted", r.isDeleted)
            })
        }
        root.put("recurringRules", recArr)

        val loanArr = JSONArray()
        snap.loans.forEach { l ->
            loanArr.put(JSONObject().apply {
                put("id", l.id)
                put("personName", l.personName)
                put("direction", l.direction)
                put("principalMinor", l.principalMinor)
                put("timestamp", l.timestamp)
                put("dueDate", l.dueDate ?: JSONObject.NULL)
                put("note", l.note ?: JSONObject.NULL)
                put("updatedAt", l.updatedAt)
                put("isDeleted", l.isDeleted)
            })
        }
        root.put("loans", loanArr)

        val loanPayArr = JSONArray()
        snap.loanPayments.forEach { p ->
            loanPayArr.put(JSONObject().apply {
                put("id", p.id)
                put("loanId", p.loanId)
                put("amountMinor", p.amountMinor)
                put("timestamp", p.timestamp)
                put("note", p.note ?: JSONObject.NULL)
                put("updatedAt", p.updatedAt)
                put("isDeleted", p.isDeleted)
            })
        }
        root.put("loanPayments", loanPayArr)

        root.toString()
    }

    suspend fun importJson(
        context: Context,
        jsonText: String,
        replaceExisting: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val db = MoneyDatabase.getInstance(context)
            val dao = db.moneyDao()
            val cleanedJson = jsonText.removePrefix("\uFEFF").trim()
            val root = JSONObject(cleanedJson)

            val catArr = root.optJSONArray("categories")
            val txArr = root.optJSONArray("transactions")
            if (catArr == null && txArr == null) {
                throw IllegalArgumentException("Invalid Tael backup file.")
            }

            val now = System.currentTimeMillis()
            fun resolveUpdatedAt(o: JSONObject): Long =
                if (replaceExisting) now else o.optLong("updatedAt", now)

            val importedCats = mutableListOf<CategoryEntity>()
            val safeCatArr = catArr ?: JSONArray()
            for (i in 0 until safeCatArr.length()) {
                val o = safeCatArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val name = o.optString("name", "").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                val rawIconType = o.optString("iconType", IconTypes.EMOJI)
                val rawIconValue = o.optString("iconValue", "💰")
                val (safeIconType, safeIconValue) = if (rawIconType == IconTypes.CUSTOM_IMAGE) {
                    val safeFile = sanitizeMediaFilename(rawIconValue)
                    if (safeFile != null) IconTypes.CUSTOM_IMAGE to safeFile else IconTypes.EMOJI to "💰"
                } else {
                    rawIconType to rawIconValue.ifBlank { "💰" }
                }
                val parentId = o.optNullableString("parentId")?.takeIf { it != id }
                importedCats.add(
                    CategoryEntity(
                        id = id,
                        name = name,
                        parentId = parentId,
                        iconType = safeIconType,
                        iconValue = safeIconValue,
                        colorArgb = if (o.isNull("colorArgb")) null else o.optLong("colorArgb"),
                        sortOrder = o.optInt("sortOrder", i),
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedTx = mutableListOf<TransactionEntity>()
            val safeTxArr = txArr ?: JSONArray()
            for (i in 0 until safeTxArr.length()) {
                val o = safeTxArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                if (id.isEmpty()) continue
                val amountMinor = o.optLong("amountMinor", 0L).coerceAtLeast(0L)
                importedTx.add(
                    TransactionEntity(
                        id = id,
                        amountMinor = amountMinor,
                        type = normalizeTxType(o.optString("type", TransactionTypes.EXPENSE)),
                        categoryId = o.optString("categoryId", ""),
                        note = o.optNullableString("note"),
                        receiptFilename = sanitizeMediaFilename(o.optNullableString("receiptFilename")),
                        timestamp = o.optLong("timestamp", now),
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedTags = mutableListOf<TagEntity>()
            val tagArr = root.optJSONArray("tags") ?: JSONArray()
            for (i in 0 until tagArr.length()) {
                val o = tagArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val name = o.optString("name", "").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                importedTags.add(
                    TagEntity(
                        id = id,
                        name = name,
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedRefs = mutableListOf<TransactionTagCrossRef>()
            val refArr = root.optJSONArray("transactionTags") ?: JSONArray()
            for (i in 0 until refArr.length()) {
                val o = refArr.optJSONObject(i) ?: continue
                val txId = o.optString("transactionId", "").trim()
                val tagId = o.optString("tagId", "").trim()
                if (txId.isEmpty() || tagId.isEmpty()) continue
                importedRefs.add(
                    TransactionTagCrossRef(
                        transactionId = txId,
                        tagId = tagId,
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedBudgets = mutableListOf<BudgetEntity>()
            val budgetArr = root.optJSONArray("budgets") ?: JSONArray()
            for (i in 0 until budgetArr.length()) {
                val o = budgetArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                if (id.isEmpty()) continue
                importedBudgets.add(
                    BudgetEntity(
                        id = id,
                        categoryId = o.optNullableString("categoryId"),
                        limitMinor = o.optLong("limitMinor", 0L).coerceAtLeast(0L),
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedRules = mutableListOf<RecurringRuleEntity>()
            val recArr = root.optJSONArray("recurringRules") ?: JSONArray()
            for (i in 0 until recArr.length()) {
                val o = recArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val title = o.optString("title", "").trim()
                if (id.isEmpty() || title.isEmpty()) continue
                importedRules.add(
                    RecurringRuleEntity(
                        id = id,
                        title = title,
                        amountMinor = o.optLong("amountMinor", 0L).coerceAtLeast(0L),
                        type = normalizeTxType(o.optString("type", TransactionTypes.EXPENSE)),
                        categoryId = o.optString("categoryId", ""),
                        note = o.optNullableString("note"),
                        frequency = normalizeFrequency(o.optString("frequency", RecurringFrequency.MONTHLY)),
                        nextDueDate = o.optLong("nextDueDate", now),
                        autoPost = o.optBoolean("autoPost", false),
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedLoans = mutableListOf<LoanEntity>()
            val loanArr = root.optJSONArray("loans") ?: JSONArray()
            for (i in 0 until loanArr.length()) {
                val o = loanArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val personName = o.optString("personName", "").trim()
                if (id.isEmpty() || personName.isEmpty()) continue
                importedLoans.add(
                    LoanEntity(
                        id = id,
                        personName = personName,
                        direction = normalizeLoanDirection(o.optString("direction", LoanDirection.LENT)),
                        principalMinor = o.optLong("principalMinor", 0L).coerceAtLeast(0L),
                        timestamp = o.optLong("timestamp", now),
                        dueDate = if (o.isNull("dueDate")) null else o.optLong("dueDate"),
                        note = o.optNullableString("note"),
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            val importedLoanPayments = mutableListOf<LoanPaymentEntity>()
            val loanPayArr = root.optJSONArray("loanPayments") ?: JSONArray()
            for (i in 0 until loanPayArr.length()) {
                val o = loanPayArr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val loanId = o.optString("loanId", "").trim()
                if (id.isEmpty() || loanId.isEmpty()) continue
                importedLoanPayments.add(
                    LoanPaymentEntity(
                        id = id,
                        loanId = loanId,
                        amountMinor = o.optLong("amountMinor", 0L).coerceAtLeast(0L),
                        timestamp = o.optLong("timestamp", now),
                        note = o.optNullableString("note"),
                        updatedAt = resolveUpdatedAt(o),
                        isDeleted = o.optBoolean("isDeleted", false)
                    )
                )
            }

            db.withTransaction {
                if (replaceExisting) {
                    dao.softDeleteAllCategories(now)
                    dao.softDeleteAllTransactions(now)
                    dao.softDeleteAllTags(now)
                    dao.softDeleteAllTransactionTags(now)
                    dao.softDeleteAllBudgets(now)
                    dao.softDeleteAllRecurringRules(now)
                    dao.softDeleteAllLoans(now)
                    dao.softDeleteAllLoanPayments(now)
                }
                if (importedCats.isNotEmpty()) dao.upsertCategories(importedCats)
                if (importedTx.isNotEmpty()) dao.upsertTransactions(importedTx)
                if (importedTags.isNotEmpty()) dao.upsertTags(importedTags)
                if (importedRefs.isNotEmpty()) dao.upsertTransactionTags(importedRefs)
                if (importedBudgets.isNotEmpty()) dao.upsertBudgets(importedBudgets)
                if (importedRules.isNotEmpty()) dao.upsertRecurringRules(importedRules)
                if (importedLoans.isNotEmpty()) dao.upsertLoans(importedLoans)
                if (importedLoanPayments.isNotEmpty()) dao.upsertLoanPayments(importedLoanPayments)
            }

            val verb = if (replaceExisting) "Rolled back to" else "Restored"
            Result.success(
                "$verb ${importedTx.count { !it.isDeleted }} transactions and ${importedCats.count { !it.isDeleted }} categories."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importCsv(context: Context, csvText: String, format: ImportFormat): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanedText = csvText.removePrefix("\uFEFF")
            val (delimiter, bodyText) = detectDelimiterAndBody(cleanedText)
            val rows = parseCsvRows(bodyText, delimiter)
            if (rows.size < 2) throw IllegalArgumentException("CSV file is empty or has no data rows.")

            val headerRowIdx = findHeaderRowIndex(rows)
            if (headerRowIdx >= rows.lastIndex) {
                throw IllegalArgumentException("CSV file has no data rows after header.")
            }

            val headers = rows[headerRowIdx].map { it.trim().lowercase(Locale.US).replace("\uFEFF", "") }
            fun idxOf(
                vararg candidates: String,
                exactOnly: List<String> = emptyList(),
                exclude: Set<Int> = emptySet()
            ): Int {
                for (c in candidates) {
                    val exact = headers.indices.firstOrNull { it !in exclude && headers[it] == c }
                    if (exact != null) return exact
                }
                for (c in exactOnly) {
                    val exact = headers.indices.firstOrNull { it !in exclude && headers[it] == c }
                    if (exact != null) return exact
                }
                for (c in candidates) {
                    val partial = headers.indices.firstOrNull { it !in exclude && headers[it].contains(c) }
                    if (partial != null) return partial
                }
                return -1
            }

            val claimed = mutableSetOf<Int>()
            fun claim(idx: Int): Int {
                if (idx >= 0) claimed.add(idx)
                return idx
            }

            val amountIdx = claim(idxOf("amount", "value", "price", "cost"))
            val incomeColIdx = claim(idxOf("income", "credit", "deposit", exclude = claimed))
            val expenseColIdx = claim(idxOf("expense", "debit", "withdrawal", exclude = claimed))
            val splitTxIdx = claim(idxOf("split transaction", "split", exclude = claimed))
            val dateIdx = claim(idxOf("date", "time", "timestamp", exclude = claimed))
            val subCategoryIdx = claim(idxOf("subcategory name", "subcategory", "sub-category", "sub category", exclude = claimed))
            val categoryIdx = claim(idxOf("category name", "main category", "parent category", "category", "cat", exclude = claimed))
            val noteIdx = claim(idxOf("notes", "note", "comment", "comments", "description", "memo", "remark", "details", exclude = claimed))
            val typeIdx = claim(idxOf("transaction type", "type", exclude = claimed))
            val accountIdx = claim(idxOf("account", "payment method", "payment", "wallet", "mode", exclude = claimed))
            val tagIdx = claim(idxOf("tags", "tag", "labels", "label", exclude = claimed))
            val titleIdx = claim(
                idxOf(
                    "title", "counterparty", "payee", "merchant",
                    exactOnly = listOf("name"),
                    exclude = claimed
                )
            )

            val useSplitAmountCols = amountIdx < 0 && (incomeColIdx >= 0 || expenseColIdx >= 0)
            if (amountIdx < 0 && !useSplitAmountCols) {
                throw IllegalArgumentException("Could not find an 'Amount' or 'Income'/'Expense' column in this CSV.")
            }

            val dayFirstDate = inferDayFirstOrder(rows, headerRowIdx + 1, dateIdx)
            val hasNegativeAmounts = if (!useSplitAmountCols) {
                (headerRowIdx + 1 until rows.size).any { r ->
                    val rawAmt = rows[r].getOrNull(amountIdx)?.trim().orEmpty()
                    val bd = parseSignedDecimal(rawAmt)
                    bd != null && bd < BigDecimal.ZERO
                }
            } else {
                false
            }

            val db = MoneyDatabase.getInstance(context)
            val dao = db.moneyDao()
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()

            var importedCount = 0
            var skipped = 0

            db.withTransaction {
                val existingCats = dao.getActiveCategories().toMutableList()
                val existingTags = dao.getActiveTags().toMutableList()
                val newCats = mutableListOf<CategoryEntity>()
                val newTags = mutableListOf<TagEntity>()
                val newTxs = mutableListOf<TransactionEntity>()
                val newRefs = mutableListOf<TransactionTagCrossRef>()

                var nextParentOrder = (existingCats.filter { it.parentId == null }.maxOfOrNull { it.sortOrder } ?: -1) + 1

                fun getOrCreateCategory(parentNameRaw: String, subNameRaw: String?): String {
                    val parentName = parentNameRaw.trim().ifEmpty { "Imported" }
                    val parent = existingCats.firstOrNull {
                        it.parentId == null && it.name.equals(parentName, ignoreCase = true)
                    } ?: CategoryEntity(
                        id = UUID.randomUUID().toString(),
                        name = parentName,
                        parentId = null,
                        iconType = IconTypes.EMOJI,
                        iconValue = "📁",
                        sortOrder = nextParentOrder++,
                        updatedAt = now
                    ).also {
                        existingCats.add(it)
                        newCats.add(it)
                    }

                    val subName = subNameRaw?.trim().orEmpty()
                    if (subName.isEmpty()) return parent.id

                    val sub = existingCats.firstOrNull {
                        it.parentId == parent.id && it.name.equals(subName, ignoreCase = true)
                    } ?: CategoryEntity(
                        id = UUID.randomUUID().toString(),
                        name = subName,
                        parentId = parent.id,
                        iconType = IconTypes.EMOJI,
                        iconValue = "🏷️",
                        sortOrder = (existingCats.filter { it.parentId == parent.id }.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                        updatedAt = now
                    ).also {
                        existingCats.add(it)
                        newCats.add(it)
                    }
                    return sub.id
                }

                fun getOrCreateTag(rawName: String): String? {
                    val clean = rawName.trim().trimStart('#').trim()
                    if (clean.isEmpty()) return null
                    val found = existingTags.firstOrNull { it.name.equals(clean, ignoreCase = true) }
                    if (found != null) return found.id
                    val created = TagEntity(
                        id = UUID.randomUUID().toString(),
                        name = clean,
                        updatedAt = now
                    )
                    existingTags.add(created)
                    newTags.add(created)
                    return created.id
                }

                fun toMinorExact(bd: BigDecimal): Long? = runCatching {
                    bd.abs().multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
                }.getOrNull()?.takeIf { it > 0L }

                for (r in (headerRowIdx + 1) until rows.size) {
                    val row = rows[r]
                    if (row.all { it.isBlank() }) continue

                    // Skip My Expenses parent summary rows for split transactions so splits aren't double-counted
                    if (splitTxIdx >= 0 && row.getOrNull(splitTxIdx)?.trim() == "*") {
                        continue
                    }

                    val entries = mutableListOf<Pair<Boolean, Long>>()

                    if (useSplitAmountCols) {
                        val incBd = if (incomeColIdx >= 0) parseSignedDecimal(row.getOrNull(incomeColIdx).orEmpty()) else null
                        val expBd = if (expenseColIdx >= 0) parseSignedDecimal(row.getOrNull(expenseColIdx).orEmpty()) else null
                        val hasInc = incBd != null && incBd.compareTo(BigDecimal.ZERO) != 0
                        val hasExp = expBd != null && expBd.compareTo(BigDecimal.ZERO) != 0

                        if (!hasInc && !hasExp) {
                            skipped++
                            continue
                        }
                        if (hasInc && incBd != null) {
                            toMinorExact(incBd)?.let { entries.add(true to it) }
                        }
                        if (hasExp && expBd != null) {
                            toMinorExact(expBd)?.let { entries.add(false to it) }
                        }
                        if (entries.isEmpty()) {
                            skipped++
                            continue
                        }
                    } else {
                        val rawAmount = row.getOrNull(amountIdx)?.trim().orEmpty()
                        val signedBd = parseSignedDecimal(rawAmount)
                        if (signedBd == null || signedBd.compareTo(BigDecimal.ZERO) == 0) {
                            skipped++
                            continue
                        }
                        val absMinor = toMinorExact(signedBd)
                        if (absMinor == null) {
                            skipped++
                            continue
                        }

                        val incomeFlag = if (incomeColIdx >= 0) row.getOrNull(incomeColIdx)?.trim()?.lowercase(Locale.US) else null
                        val typeStr = if (typeIdx >= 0) row.getOrNull(typeIdx)?.trim()?.lowercase(Locale.US) else null

                        val isIncome = when {
                            incomeFlag == "true" || incomeFlag == "1" || incomeFlag == "yes" -> true
                            incomeFlag == "false" || incomeFlag == "0" || incomeFlag == "no" -> false
                            typeStr != null && (typeStr.contains("income") || typeStr.contains("credit") || typeStr.contains("deposit")) -> true
                            typeStr != null && (typeStr.contains("expense") || typeStr.contains("debit")) -> false
                            format == ImportFormat.CASHEW_CSV || hasNegativeAmounts -> signedBd > BigDecimal.ZERO
                            else -> signedBd > BigDecimal.ZERO && rawAmount.startsWith("+")
                        }
                        entries.add(isIncome to absMinor)
                    }

                    val rawDate = row.getOrNull(dateIdx)?.trim().orEmpty()
                    val timestamp = parseFlexibleDateMillis(rawDate, dayFirstDate, zone) ?: now

                    val rawCat = row.getOrNull(categoryIdx)?.trim().orEmpty()
                    val rawSub = row.getOrNull(subCategoryIdx)?.trim().orEmpty()
                    val (catName, subName) = splitHierarchicalCategory(rawCat, rawSub)
                    val categoryId = getOrCreateCategory(catName, subName)

                    val title = row.getOrNull(titleIdx)?.trim().orEmpty()
                    val note = row.getOrNull(noteIdx)?.trim().orEmpty()
                    val combinedNote = listOf(title, note).filter { it.isNotEmpty() }.distinct().joinToString(" — ").ifEmpty { null }

                    val tagNames = mutableListOf<String>()
                    row.getOrNull(accountIdx)?.trim()?.takeIf { it.isNotEmpty() }?.let { tagNames.add(it) }
                    row.getOrNull(tagIdx)?.split(",", ";", "|")?.forEach { part ->
                        part.trim().takeIf { it.isNotEmpty() }?.let { tagNames.add(it) }
                    }
                    val resolvedTagIds = tagNames
                        .distinctBy { it.lowercase(Locale.ROOT) }
                        .mapNotNull { getOrCreateTag(it) }

                    entries.forEach { (isIncome, absMinor) ->
                        val txId = UUID.randomUUID().toString()
                        newTxs.add(
                            TransactionEntity(
                                id = txId,
                                amountMinor = absMinor,
                                type = if (isIncome) TransactionTypes.INCOME else TransactionTypes.EXPENSE,
                                categoryId = categoryId,
                                note = combinedNote,
                                timestamp = timestamp,
                                updatedAt = now
                            )
                        )
                        resolvedTagIds.forEach { tagId ->
                            newRefs.add(TransactionTagCrossRef(txId, tagId, updatedAt = now))
                        }
                    }
                }

                if (newCats.isNotEmpty()) dao.upsertCategories(newCats)
                if (newTags.isNotEmpty()) dao.upsertTags(newTags)
                if (newTxs.isNotEmpty()) dao.upsertTransactions(newTxs)
                if (newRefs.isNotEmpty()) dao.upsertTransactionTags(newRefs)
                importedCount = newTxs.size
            }

            val skipSuffix = if (skipped > 0) " ($skipped skipped)" else ""
            Result.success("Imported $importedCount transactions from ${format.label}$skipSuffix.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun splitHierarchicalCategory(rawCat: String, rawSub: String): Pair<String, String?> {
        if (rawSub.isNotEmpty()) return rawCat to rawSub
        if (rawCat.contains(">")) {
            val parts = rawCat.split(">").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                return parts.first() to parts.drop(1).joinToString(" / ")
            }
        }
        if (rawCat.contains(":")) {
            val parts = rawCat.split(":").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                return parts.first() to parts.drop(1).joinToString(" / ")
            }
        }
        return rawCat to null
    }

    private fun detectDelimiterAndBody(text: String): Pair<Char, String> {
        val firstLf = text.indexOf('\n')
        val firstCr = text.indexOf('\r')
        val firstLineEnd = when {
            firstLf >= 0 && firstCr >= 0 -> minOf(firstLf, firstCr)
            firstLf >= 0 -> firstLf
            firstCr >= 0 -> firstCr
            else -> -1
        }
        val firstLineRaw = if (firstLineEnd >= 0) text.substring(0, firstLineEnd) else text
        val trimmedLeft = firstLineRaw.trimStart(' ')
        if (trimmedLeft.startsWith("sep=", ignoreCase = true) && trimmedLeft.length == 5) {
            val sep = trimmedLeft[4]
            val restStart = when {
                firstLineEnd < 0 -> text.length
                text[firstLineEnd] == '\r' && firstLineEnd + 1 < text.length && text[firstLineEnd + 1] == '\n' -> firstLineEnd + 2
                else -> firstLineEnd + 1
            }
            return sep to text.substring(restStart)
        }

        val sampleLines = text.lineSequence().filter { it.isNotBlank() }.take(5).toList()
        var commaCount = 0
        var semiCount = 0
        var tabCount = 0
        sampleLines.forEach { line ->
            var inQuotes = false
            for (ch in line) {
                when {
                    ch == '"' -> inQuotes = !inQuotes
                    !inQuotes && ch == ',' -> commaCount++
                    !inQuotes && ch == ';' -> semiCount++
                    !inQuotes && ch == '\t' -> tabCount++
                }
            }
        }
        val delimiter = when {
            semiCount > commaCount && semiCount >= tabCount -> ';'
            tabCount > commaCount && tabCount > semiCount -> '\t'
            else -> ','
        }
        return delimiter to text
    }

    private fun findHeaderRowIndex(rows: List<List<String>>): Int {
        val known = setOf(
            "amount", "value", "price", "income", "expense", "credit", "debit",
            "date", "time", "timestamp", "type", "transaction type",
            "category", "category name", "subcategory", "subcategory name",
            "notes", "note", "description", "title", "payee", "account", "tags", "tag"
        )
        val limit = minOf(rows.size, 6)
        for (i in 0 until limit) {
            val normalized = rows[i].map { it.trim().lowercase(Locale.US).replace("\uFEFF", "") }
            if (normalized.count { it in known } >= 2) return i
        }
        return 0
    }

    private fun inferDayFirstOrder(rows: List<List<String>>, startIdx: Int, dateIdx: Int): Boolean {
        if (dateIdx < 0) return true
        var dayFirstEvidence = 0
        var monthFirstEvidence = 0
        val endIdx = minOf(rows.size, startIdx + 200)
        for (i in startIdx until endIdx) {
            val raw = rows[i].getOrNull(dateIdx)?.trim().orEmpty()
            val match = DAY_MONTH_INFER_REGEX.find(raw) ?: continue
            val first = match.groupValues[1].toIntOrNull() ?: continue
            val second = match.groupValues[2].toIntOrNull() ?: continue
            if (first > 12 && second in 1..12) dayFirstEvidence++
            else if (second > 12 && first in 1..12) monthFirstEvidence++
        }
        return dayFirstEvidence >= monthFirstEvidence
    }

    private fun parseSignedDecimal(raw: String): BigDecimal? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val isAccountingNegative = trimmed.startsWith("(") && trimmed.endsWith(")")
        val normalized = trimmed
            .removePrefix("(")
            .removeSuffix(")")
            .replace('\u2212', '-')
            .replace('\u2013', '-')
            .replace('\u2014', '-')
            .trim()

        val hasMinus = isAccountingNegative || normalized.startsWith("-") || normalized.endsWith("-") ||
            LEADING_MINUS_REGEX.containsMatchIn(normalized)

        var digits = normalized.replace(NON_NUMERIC_AMOUNT_REGEX, "")
        if (digits.isEmpty()) return null

        val lastComma = digits.lastIndexOf(',')
        val lastDot = digits.lastIndexOf('.')
        digits = when {
            lastComma >= 0 && lastDot >= 0 -> {
                if (lastComma > lastDot) {
                    digits.replace(".", "").replace(",", ".")
                } else {
                    digits.replace(",", "")
                }
            }
            lastComma >= 0 -> {
                val digitsAfter = digits.length - lastComma - 1
                if (digits.count { it == ',' } == 1 && digitsAfter in 1..2) {
                    digits.replace(",", ".")
                } else {
                    digits.replace(",", "")
                }
            }
            lastDot >= 0 && digits.count { it == '.' } > 1 -> {
                digits.replace(".", "")
            }
            else -> digits
        }

        val unsigned = runCatching { BigDecimal(digits) }.getOrNull() ?: return null
        return if (hasMinus) unsigned.negate() else unsigned
    }

    private fun parseFlexibleDateMillis(
        raw: String,
        dayFirst: Boolean = true,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (raw.isBlank()) return null

        if (BASIC_ISO_8_REGEX.matches(raw)) {
            runCatching {
                val ld = LocalDate.parse(raw, DateTimeFormatter.BASIC_ISO_DATE)
                return ld.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            }
        }

        raw.toLongOrNull()?.let { num ->
            return when {
                num in 100_000_000_000L..9_999_999_999_999L -> num
                num in 100_000_000L..9_999_999_999L -> num * 1000L
                else -> null
            }
        }

        runCatching { return Instant.parse(raw).toEpochMilli() }
        runCatching { return OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
        runCatching { return ZonedDateTime.parse(raw).toInstant().toEpochMilli() }

        val dateTimeFormatters = if (dayFirst) DATE_TIME_FMTS_DAY_FIRST else DATE_TIME_FMTS_MONTH_FIRST
        for (fmt in dateTimeFormatters) {
            runCatching {
                val ldt = LocalDateTime.parse(raw, fmt)
                return ldt.atZone(zone).toInstant().toEpochMilli()
            }
        }

        val dateFormatters = if (dayFirst) DATE_FMTS_DAY_FIRST else DATE_FMTS_MONTH_FIRST
        for (fmt in dateFormatters) {
            runCatching {
                val ld = LocalDate.parse(raw, fmt)
                return ld.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            }
        }
        return null
    }

    internal fun parseCsvRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' && field.isEmpty() -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(field.toString())
                    field.clear()
                }
                ch == '\r' -> {
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(field.toString())
                    field.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow.add(field.toString())
                    field.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
