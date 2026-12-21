package com.imsuvajit.tael.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object JsonBackupCodec {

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
}
