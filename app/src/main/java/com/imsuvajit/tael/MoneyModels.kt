package com.imsuvajit.tael

import androidx.compose.runtime.Immutable
import com.imsuvajit.tael.data.BudgetEntity
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.LoanEntity
import com.imsuvajit.tael.data.LoanItem
import com.imsuvajit.tael.data.LoanPaymentEntity
import com.imsuvajit.tael.data.RecurringRuleEntity
import com.imsuvajit.tael.data.TagEntity
import com.imsuvajit.tael.data.TransactionEntity
import com.imsuvajit.tael.data.TransactionTagCrossRef
import com.imsuvajit.tael.data.TransactionTypes
import com.imsuvajit.tael.ui.ThemeSettings
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

enum class TransactionFormField(val label: String, val isRequired: Boolean) {
    TYPE("Type (Expense / Income)", true),
    AMOUNT("Amount & Calculator", true),
    NOTE("Note", false),
    CATEGORY("Category", true),
    DATE_TIME("Date & Time", false),
    SCREENSHOT("Screenshot / Receipt", false),
    TAGS("Tags", false)
}

@Immutable
data class TransactionFormConfig(
    val order: List<TransactionFormField> = TransactionFormField.entries,
    val hidden: Set<TransactionFormField> = emptySet()
) {
    fun isVisible(field: TransactionFormField): Boolean = field.isRequired || field !in hidden
}

@Immutable
data class FrequentNoteSuggestion(
    val text: String,
    val count: Int
)

@Immutable
data class TransactionItem(
    val entity: TransactionEntity,
    val category: CategoryEntity?,
    val parentCategory: CategoryEntity?,
    val tags: List<TagEntity>
)

@Immutable
data class BudgetProgressItem(
    val entity: BudgetEntity,
    val category: CategoryEntity?,
    val spentMinor: Long
)

@Immutable
data class RecurringRuleItem(
    val entity: RecurringRuleEntity,
    val category: CategoryEntity?,
    val parentCategory: CategoryEntity?,
    val isDueNow: Boolean
)

@Immutable
data class MoneyUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val budgets: List<BudgetProgressItem> = emptyList(),
    val recurringRules: List<RecurringRuleItem> = emptyList(),
    val loans: List<LoanItem> = emptyList(),
    val recentCategoryIds: List<String> = emptyList(),
    val frequentCategoryIds: List<String> = emptyList(),
    val frequentTagIds: List<String> = emptyList(),
    val frequentNotes: List<FrequentNoteSuggestion> = emptyList(),
    val currencySymbol: String = "₹",
    val currencyCode: String = "INR",
    val privacyMode: Boolean = false,
    val appLockEnabled: Boolean = false,
    val themeSettings: ThemeSettings = ThemeSettings(),
    val formConfig: TransactionFormConfig = TransactionFormConfig(),
    val currentDate: LocalDate = LocalDate.now()
) {
    val parentCategories: List<CategoryEntity>
        get() = categories.filter { it.parentId == null }

    fun subcategoriesOf(parentId: String): List<CategoryEntity> =
        categories.filter { it.parentId == parentId }
}

internal data class CoreDbSnapshot(
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val tags: List<TagEntity>,
    val crossRefs: List<TransactionTagCrossRef>,
    val budgets: List<BudgetEntity>
)

internal data class LoansDbSnapshot(
    val loans: List<LoanEntity>,
    val payments: List<LoanPaymentEntity>
)

internal data class DisplayPrefsSnapshot(
    val currencySymbol: String,
    val currencyCode: String,
    val privacyMode: Boolean,
    val appLockEnabled: Boolean,
    val themeSettings: ThemeSettings
)

internal data class DateZoneContext(
    val today: LocalDate,
    val zone: ZoneId
)

internal data class HydratedLedgerSnapshot(
    val categories: List<CategoryEntity>,
    val tags: List<TagEntity>,
    val transactions: List<TransactionItem>,
    val budgets: List<BudgetProgressItem>,
    val recurringRules: List<RecurringRuleItem>,
    val loans: List<LoanItem>,
    val recentCategoryIds: List<String>,
    val frequentCategoryIds: List<String>,
    val frequentTagIds: List<String>,
    val frequentNotes: List<FrequentNoteSuggestion>,
    val currentDate: LocalDate
)

internal fun hydrateLedgerSnapshot(
    core: CoreDbSnapshot,
    dateZone: DateZoneContext,
    recurringRules: List<RecurringRuleEntity>,
    loansDb: LoansDbSnapshot
): HydratedLedgerSnapshot {
    val today = dateZone.today
    val zone = dateZone.zone

    val categoryMap = core.categories.associateBy { it.id }
    val tagMap = core.tags.associateBy { it.id }
    val tagsByTx = core.crossRefs.groupBy { it.transactionId }

    val hydrated = core.transactions.map { tx ->
        val cat = categoryMap[tx.categoryId]
        val parent = cat?.parentId?.takeIf { it != cat.id }?.let { categoryMap[it] }
        val txTags = tagsByTx[tx.id].orEmpty().mapNotNull { tagMap[it.tagId] }
        TransactionItem(
            entity = tx,
            category = cat,
            parentCategory = parent,
            tags = txTags
        )
    }

    val currentMonth = YearMonth.from(today)
    val monthStartMillis = currentMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val nextMonthStartMillis = currentMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

    var totalMonthExpense = 0L
    val monthExpenseByCatId = HashMap<String, Long>()
    for (item in hydrated) {
        val tx = item.entity
        if (tx.type == TransactionTypes.EXPENSE && tx.timestamp in monthStartMillis until nextMonthStartMillis) {
            totalMonthExpense += tx.amountMinor
            val catId = item.category?.id
            if (catId != null) {
                monthExpenseByCatId[catId] = (monthExpenseByCatId[catId] ?: 0L) + tx.amountMinor
            }
            val parentId = item.parentCategory?.id
            if (parentId != null && parentId != catId) {
                monthExpenseByCatId[parentId] = (monthExpenseByCatId[parentId] ?: 0L) + tx.amountMinor
            }
        }
    }

    val budgetItems = core.budgets
        .filter { it.categoryId == null || it.categoryId in categoryMap }
        .map { budget ->
            val spent = if (budget.categoryId == null) {
                totalMonthExpense
            } else {
                monthExpenseByCatId[budget.categoryId] ?: 0L
            }
            BudgetProgressItem(
                entity = budget,
                category = budget.categoryId?.let { categoryMap[it] },
                spentMinor = spent
            )
        }

    val endOfToday = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    val ruleItems = recurringRules.map { rule ->
        val cat = categoryMap[rule.categoryId]
        val parent = cat?.parentId?.takeIf { it != cat.id }?.let { categoryMap[it] }
        RecurringRuleItem(
            entity = rule,
            category = cat,
            parentCategory = parent,
            isDueNow = rule.nextDueDate <= endOfToday
        )
    }

    val paymentsByLoan = loansDb.payments.groupBy { it.loanId }
    val loanItems = loansDb.loans
        .map { loan ->
            val payments = paymentsByLoan[loan.id].orEmpty()
            val paidMinor = payments.sumOf { it.amountMinor.coerceAtLeast(0L) }
            val remainingMinor = (loan.principalMinor - paidMinor).coerceAtLeast(0L)
            LoanItem(
                entity = loan,
                payments = payments,
                paidMinor = paidMinor,
                remainingMinor = remainingMinor,
                isSettled = remainingMinor == 0L
            )
        }
        .sortedWith(
            compareBy<LoanItem> { it.isSettled }
                .thenByDescending { it.entity.timestamp }
        )

    val recentIds = core.transactions
        .asSequence()
        .map { it.categoryId }
        .filter { it in categoryMap }
        .distinct()
        .take(6)
        .toList()

    val catCounts = HashMap<String, Int>()
    val catLatest = HashMap<String, Long>()
    val tagCounts = HashMap<String, Int>()
    val noteStats = LinkedHashMap<String, Pair<String, Int>>()

    hydrated.forEach { item ->
        val tx = item.entity
        if (tx.categoryId.isNotBlank() && tx.categoryId in categoryMap) {
            catCounts[tx.categoryId] = (catCounts[tx.categoryId] ?: 0) + 1
            val prevTs = catLatest[tx.categoryId] ?: Long.MIN_VALUE
            if (tx.timestamp > prevTs) catLatest[tx.categoryId] = tx.timestamp
        }
        item.tags.forEach { tag ->
            tagCounts[tag.id] = (tagCounts[tag.id] ?: 0) + 1
        }
        val clean = tx.note?.trim().orEmpty()
        if (clean.length >= 2) {
            val normKey = clean.lowercase(Locale.ROOT)
            val prev = noteStats[normKey]
            noteStats[normKey] = if (prev == null) clean to 1 else prev.first to (prev.second + 1)
        }
    }

    val frequentCategoryIds = catCounts.keys.sortedWith(
        compareByDescending<String> { catCounts[it] ?: 0 }
            .thenByDescending { catLatest[it] ?: Long.MIN_VALUE }
    )
    val frequentTagIds = tagCounts.entries
        .sortedByDescending { it.value }
        .map { it.key }
    val frequentNotes = noteStats.values
        .asSequence()
        .filter { it.second >= 3 }
        .sortedByDescending { it.second }
        .map { FrequentNoteSuggestion(text = it.first, count = it.second) }
        .toList()

    return HydratedLedgerSnapshot(
        categories = core.categories,
        tags = core.tags,
        transactions = hydrated,
        budgets = budgetItems,
        recurringRules = ruleItems,
        loans = loanItems,
        recentCategoryIds = recentIds,
        frequentCategoryIds = frequentCategoryIds,
        frequentTagIds = frequentTagIds,
        frequentNotes = frequentNotes,
        currentDate = today
    )
}
