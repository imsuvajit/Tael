package com.imsuvajit.tael.data

import androidx.room.withTransaction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

object RecurringProcessor {

    suspend fun logRuleNow(db: MoneyDatabase, ruleId: String): Boolean {
        val dao = db.moneyDao()
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        var logged = false
        db.withTransaction {
            val rule = dao.getAllRecurringRules().firstOrNull { it.id == ruleId && !it.isDeleted }
                ?: return@withTransaction
            val dueLocalDate = Instant.ofEpochMilli(rule.nextDueDate).atZone(zone).toLocalDate()
            val txId = deterministicRecurringTxId(rule.id, dueLocalDate)
            val txNote = listOfNotNull(rule.title, rule.note).distinct().joinToString(" — ")
            dao.upsertTransaction(
                TransactionEntity(
                    id = txId,
                    amountMinor = rule.amountMinor,
                    type = rule.type,
                    categoryId = rule.categoryId,
                    note = txNote,
                    timestamp = rule.nextDueDate.coerceAtMost(now),
                    updatedAt = now
                )
            )
            dao.upsertRecurringRule(
                rule.copy(
                    nextDueDate = advanceDueDate(rule.nextDueDate, rule.frequency, zone),
                    updatedAt = now
                )
            )
            logged = true
        }
        return logged
    }

    suspend fun skipRuleOnce(db: MoneyDatabase, ruleId: String): Boolean {
        val dao = db.moneyDao()
        val zone = ZoneId.systemDefault()
        var skipped = false
        db.withTransaction {
            val rule = dao.getAllRecurringRules().firstOrNull { it.id == ruleId && !it.isDeleted }
                ?: return@withTransaction
            dao.upsertRecurringRule(
                rule.copy(
                    nextDueDate = advanceDueDate(rule.nextDueDate, rule.frequency, zone),
                    updatedAt = System.currentTimeMillis()
                )
            )
            skipped = true
        }
        return skipped
    }

    suspend fun processDueAutoPostRules(db: MoneyDatabase): Boolean {
        val dao = db.moneyDao()
        val zone = ZoneId.systemDefault()
        val endOfToday = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        var postedAny = false
        db.withTransaction {
            val dueRules = dao.getAllRecurringRules().filter { !it.isDeleted && it.autoPost && it.nextDueDate <= endOfToday }
            if (dueRules.isEmpty()) return@withTransaction

            val now = System.currentTimeMillis()
            val createdTxs = mutableListOf<TransactionEntity>()
            val updatedRules = mutableListOf<RecurringRuleEntity>()

            dueRules.forEach { rule ->
                var due = rule.nextDueDate
                var guard = 0
                while (due <= endOfToday && guard < 12) {
                    val dueLocalDate = Instant.ofEpochMilli(due).atZone(zone).toLocalDate()
                    val txId = deterministicRecurringTxId(rule.id, dueLocalDate)
                    val txNote = listOfNotNull(rule.title, rule.note).distinct().joinToString(" — ")
                    createdTxs.add(
                        TransactionEntity(
                            id = txId,
                            amountMinor = rule.amountMinor,
                            type = rule.type,
                            categoryId = rule.categoryId,
                            note = txNote,
                            timestamp = due.coerceAtMost(now),
                            updatedAt = now
                        )
                    )
                    due = advanceDueDate(due, rule.frequency, zone)
                    guard++
                }
                updatedRules.add(rule.copy(nextDueDate = due, updatedAt = now))
            }

            if (createdTxs.isNotEmpty()) {
                dao.upsertTransactions(createdTxs)
                dao.upsertRecurringRules(updatedRules)
                postedAny = true
            }
        }
        return postedAny
    }

    fun deterministicRecurringTxId(ruleId: String, dueDate: LocalDate): String {
        return UUID.nameUUIDFromBytes("tael_recurring:$ruleId:$dueDate".toByteArray(Charsets.UTF_8)).toString()
    }

    fun advanceDueDate(currentMillis: Long, frequency: String, zone: ZoneId): Long {
        val date = Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalDate()
        val next = when (frequency) {
            RecurringFrequency.WEEKLY -> date.plusWeeks(1)
            RecurringFrequency.YEARLY -> date.plusYears(1)
            else -> date.plusMonths(1)
        }
        return next.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    }
}
