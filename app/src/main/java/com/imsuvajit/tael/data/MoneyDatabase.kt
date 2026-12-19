package com.imsuvajit.tael.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.util.UUID

object IconTypes {
    const val MATERIAL = "MATERIAL"
    const val EMOJI = "EMOJI"
    const val CUSTOM_IMAGE = "CUSTOM_IMAGE"
}

object TransactionTypes {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
}

object RecurringFrequency {
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
}

@Entity(
    tableName = "categories",
    indices = [Index("parentId")]
)
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val parentId: String? = null,
    val iconType: String = IconTypes.EMOJI,
    val iconValue: String = "💰",
    val colorArgb: Long? = null,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "transactions",
    indices = [Index("categoryId"), Index("timestamp")]
)
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val amountMinor: Long,
    val type: String,
    val categoryId: String,
    val note: String? = null,
    val receiptFilename: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "transaction_tags",
    primaryKeys = ["transactionId", "tagId"],
    indices = [Index("tagId")]
)
data class TransactionTagCrossRef(
    val transactionId: String,
    val tagId: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "budgets",
    indices = [Index("categoryId")]
)
data class BudgetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val categoryId: String? = null,
    val limitMinor: Long,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "recurring_rules",
    indices = [Index("categoryId"), Index("nextDueDate")]
)
data class RecurringRuleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amountMinor: Long,
    val type: String,
    val categoryId: String,
    val note: String? = null,
    val frequency: String = RecurringFrequency.MONTHLY,
    val nextDueDate: Long,
    val autoPost: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Dao
interface MoneyDao {
    @Query("SELECT * FROM categories WHERE isDeleted = 0 ORDER BY (parentId IS NOT NULL), sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeActiveCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY timestamp DESC, updatedAt DESC")
    fun observeActiveTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM tags WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeActiveTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM transaction_tags WHERE isDeleted = 0")
    fun observeActiveTransactionTags(): Flow<List<TransactionTagCrossRef>>

    @Query("SELECT * FROM budgets WHERE isDeleted = 0 ORDER BY (categoryId IS NOT NULL), limitMinor DESC")
    fun observeActiveBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM recurring_rules WHERE isDeleted = 0 ORDER BY nextDueDate ASC")
    fun observeActiveRecurringRules(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM loans WHERE isDeleted = 0 ORDER BY timestamp DESC, updatedAt DESC")
    fun observeActiveLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loan_payments WHERE isDeleted = 0 ORDER BY timestamp DESC, updatedAt DESC")
    fun observeActiveLoanPayments(): Flow<List<LoanPaymentEntity>>

    @Query("SELECT * FROM categories WHERE isDeleted = 0 ORDER BY (parentId IS NOT NULL), sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getActiveCategories(): List<CategoryEntity>

    @Query("SELECT * FROM tags WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    suspend fun getActiveTags(): List<TagEntity>

    @Query("SELECT * FROM budgets WHERE isDeleted = 0")
    suspend fun getActiveBudgets(): List<BudgetEntity>

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM transactions WHERE isDeleted = 0 AND type = :type AND timestamp >= :fromMillis AND timestamp <= :toMillis")
    suspend fun sumAmountInRange(type: String, fromMillis: Long, toMillis: Long): Long

    @Query("SELECT COUNT(*) FROM transactions WHERE isDeleted = 0")
    suspend fun countActiveTransactions(): Int

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND id IN (:ids)")
    suspend fun getActiveTransactionsByIds(ids: List<String>): List<TransactionEntity>

    @Query("SELECT * FROM transaction_tags WHERE isDeleted = 0 AND transactionId IN (:txIds) AND tagId IN (:tagIds)")
    suspend fun getActiveTransactionTagsFor(
        txIds: List<String>,
        tagIds: List<String>
    ): List<TransactionTagCrossRef>

    @Query("SELECT tagId FROM transaction_tags WHERE transactionId = :transactionId AND isDeleted = 0")
    suspend fun getActiveTagIdsForTransaction(transactionId: String): List<String>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM transaction_tags")
    suspend fun getAllTransactionTags(): List<TransactionTagCrossRef>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Query("SELECT * FROM recurring_rules")
    suspend fun getAllRecurringRules(): List<RecurringRuleEntity>

    @Query("SELECT * FROM loans")
    suspend fun getAllLoans(): List<LoanEntity>

    @Query("SELECT * FROM loan_payments")
    suspend fun getAllLoanPayments(): List<LoanPaymentEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countAllCategories(): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAllTransactions(): Int

    @Query("UPDATE categories SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllCategories(now: Long)

    @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllTransactions(now: Long)

    @Query("UPDATE tags SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllTags(now: Long)

    @Query("UPDATE transaction_tags SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllTransactionTags(now: Long)

    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllBudgets(now: Long)

    @Query("UPDATE recurring_rules SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllRecurringRules(now: Long)

    @Query("UPDATE loans SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllLoans(now: Long)

    @Query("UPDATE loan_payments SET isDeleted = 1, updatedAt = :now")
    suspend fun softDeleteAllLoanPayments(now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :now WHERE isDeleted = 0 AND (categoryId = :id OR categoryId IN (SELECT id FROM categories WHERE parentId = :id))")
    suspend fun softDeleteBudgetsForCategoryTree(id: String, now: Long)

    @Query("UPDATE categories SET isDeleted = 1, updatedAt = :now WHERE (id = :id OR parentId = :id) AND isDeleted = 0")
    suspend fun softDeleteCategoryTreeRows(id: String, now: Long)

    @Transaction
    suspend fun softDeleteCategoryTree(id: String, now: Long) {
        softDeleteBudgetsForCategoryTree(id, now)
        softDeleteCategoryTreeRows(id, now)
    }

    @Query("UPDATE categories SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteSingleCategory(id: String, now: Long)

    @Query("UPDATE transactions SET categoryId = :targetCategoryId, updatedAt = :now WHERE categoryId = :sourceCategoryId AND isDeleted = 0")
    suspend fun reassignTransactionsCategory(sourceCategoryId: String, targetCategoryId: String, now: Long)

    @Query("UPDATE recurring_rules SET categoryId = :targetCategoryId, updatedAt = :now WHERE categoryId = :sourceCategoryId AND isDeleted = 0")
    suspend fun reassignRecurringCategory(sourceCategoryId: String, targetCategoryId: String, now: Long)

    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :now WHERE categoryId = :sourceCategoryId AND isDeleted = 0 AND EXISTS (SELECT 1 FROM budgets WHERE categoryId = :targetCategoryId AND isDeleted = 0)")
    suspend fun deleteConflictingSourceBudget(sourceCategoryId: String, targetCategoryId: String, now: Long)

    @Query("UPDATE budgets SET categoryId = :targetCategoryId, updatedAt = :now WHERE categoryId = :sourceCategoryId AND isDeleted = 0")
    suspend fun reassignBudgetsCategory(sourceCategoryId: String, targetCategoryId: String, now: Long)

    @Query("UPDATE categories SET parentId = :newParentId, updatedAt = :now WHERE parentId = :oldParentId AND id != :newParentId AND isDeleted = 0")
    suspend fun reparentSubcategories(oldParentId: String, newParentId: String, now: Long)

    @Transaction
    suspend fun mergeCategoryInto(
        sourceId: String,
        targetId: String,
        reparentTargetId: String,
        now: Long
    ) {
        if (sourceId == targetId || sourceId == reparentTargetId) return
        reassignTransactionsCategory(sourceId, targetId, now)
        reassignRecurringCategory(sourceId, targetId, now)
        deleteConflictingSourceBudget(sourceId, targetId, now)
        reassignBudgetsCategory(sourceId, targetId, now)
        reparentSubcategories(sourceId, reparentTargetId, now)
        softDeleteSingleCategory(sourceId, now)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteTransaction(id: String, now: Long)

    @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :now WHERE id IN (:ids) AND isDeleted = 0")
    suspend fun softDeleteTransactionsByIds(ids: List<String>, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTags(tags: List<TagEntity>)

    @Query("UPDATE tags SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteTag(id: String, now: Long)

    @Query("UPDATE transaction_tags SET isDeleted = 1, updatedAt = :now WHERE tagId = :tagId AND isDeleted = 0")
    suspend fun softDeleteRefsByTag(tagId: String, now: Long)

    @Query("UPDATE transaction_tags SET isDeleted = 1, updatedAt = :now WHERE transactionId = :transactionId AND isDeleted = 0")
    suspend fun softDeleteRefsByTransaction(transactionId: String, now: Long)

    @Query("UPDATE transaction_tags SET isDeleted = 1, updatedAt = :now WHERE transactionId IN (:txIds) AND isDeleted = 0")
    suspend fun softDeleteRefsByTransactions(txIds: List<String>, now: Long)

    @Query("UPDATE transaction_tags SET isDeleted = 1, updatedAt = :now WHERE transactionId = :transactionId AND tagId IN (:tagIds) AND isDeleted = 0")
    suspend fun softDeleteSpecificTransactionTags(transactionId: String, tagIds: List<String>, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactionTags(refs: List<TransactionTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgets(budgets: List<BudgetEntity>)

    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteBudget(id: String, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRule(rule: RecurringRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRules(rules: List<RecurringRuleEntity>)

    @Query("UPDATE recurring_rules SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteRecurringRule(id: String, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoan(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoans(loans: List<LoanEntity>)

    @Query("UPDATE loans SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteLoan(id: String, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoanPayment(payment: LoanPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoanPayments(payments: List<LoanPaymentEntity>)

    @Query("UPDATE loan_payments SET isDeleted = 1, updatedAt = :now WHERE id = :id AND isDeleted = 0")
    suspend fun softDeleteLoanPayment(id: String, now: Long)

    @Query("UPDATE loan_payments SET isDeleted = 1, updatedAt = :now WHERE loanId = :loanId AND isDeleted = 0")
    suspend fun softDeleteLoanPaymentsByLoan(loanId: String, now: Long)

    @Transaction
    suspend fun softDeleteLoanWithPayments(loanId: String, now: Long) {
        softDeleteLoan(loanId, now)
        softDeleteLoanPaymentsByLoan(loanId, now)
    }

    @Transaction
    suspend fun replaceTransactionTags(transactionId: String, tagIds: List<String>, now: Long) {
        val desired = tagIds.filter { it.isNotBlank() }.distinct()
        if (desired.isEmpty()) {
            softDeleteRefsByTransaction(transactionId, now)
            return
        }
        val desiredSet = desired.toHashSet()
        val currentActive = getActiveTagIdsForTransaction(transactionId).toHashSet()

        val toRemove = currentActive.filter { it !in desiredSet }
        if (toRemove.isNotEmpty()) {
            toRemove.chunked(400).forEach { chunk ->
                softDeleteSpecificTransactionTags(transactionId, chunk, now)
            }
        }

        val toAdd = desired.filter { it !in currentActive }
        if (toAdd.isNotEmpty()) {
            upsertTransactionTags(
                toAdd.map { tagId ->
                    TransactionTagCrossRef(
                        transactionId = transactionId,
                        tagId = tagId,
                        updatedAt = now,
                        isDeleted = false
                    )
                }
            )
        }
    }
}

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        TagEntity::class,
        TransactionTagCrossRef::class,
        BudgetEntity::class,
        RecurringRuleEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MoneyDatabase : RoomDatabase() {
    abstract fun moneyDao(): MoneyDao

    suspend fun seedDefaultsIfEmpty() = withTransaction {
        val dao = moneyDao()
        if (dao.countAllCategories() > 0 || dao.countAllTransactions() > 0) return@withTransaction

        val now = 1_700_000_000_000L
        val foodId = "default-cat-food"
        val transportId = "default-cat-transport"
        val billsId = "default-cat-bills"
        val shoppingId = "default-cat-shopping"
        val incomeId = "default-cat-income"

        dao.upsertCategories(
            listOf(
                CategoryEntity(foodId, "Food & Dining", null, IconTypes.EMOJI, "🍽️", 0xFFE65100, 0, now),
                CategoryEntity("default-sub-groceries", "Groceries", foodId, IconTypes.EMOJI, "🛒", 0xFFEF6C00, 0, now),
                CategoryEntity("default-sub-cafes", "Cafes & Snacks", foodId, IconTypes.EMOJI, "☕", 0xFFF57C00, 1, now),

                CategoryEntity(transportId, "Transport", null, IconTypes.EMOJI, "🚗", 0xFF1565C0, 1, now),
                CategoryEntity("default-sub-fuel", "Fuel", transportId, IconTypes.EMOJI, "⛽", 0xFF1976D2, 0, now),
                CategoryEntity("default-sub-maintenance", "Maintenance", transportId, IconTypes.EMOJI, "🔧", 0xFF1E88E5, 1, now),

                CategoryEntity(billsId, "Bills & Home", null, IconTypes.EMOJI, "🏠", 0xFF6A1B9A, 2, now),
                CategoryEntity("default-sub-utilities", "Electricity & Internet", billsId, IconTypes.EMOJI, "⚡", 0xFF7B1FA2, 0, now),

                CategoryEntity(shoppingId, "Shopping", null, IconTypes.EMOJI, "🛍️", 0xFFC2185B, 3, now),

                CategoryEntity(incomeId, "Income", null, IconTypes.EMOJI, "💰", 0xFF2E7D32, 4, now),
                CategoryEntity("default-sub-salary", "Salary & Business", incomeId, IconTypes.EMOJI, "💼", 0xFF388E3C, 0, now),
                CategoryEntity("default-sub-other-income", "Other Income", incomeId, IconTypes.EMOJI, "✨", 0xFF43A047, 1, now)
            )
        )

        dao.upsertTags(
            listOf(
                TagEntity("default-tag-upi", "UPI", now),
                TagEntity("default-tag-card", "Card", now),
                TagEntity("default-tag-cash", "Cash", now),
                TagEntity("default-tag-recurring", "Recurring", now)
            )
        )
    }

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `budgets` (
                        `id` TEXT NOT NULL,
                        `categoryId` TEXT,
                        `limitMinor` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_categoryId` ON `budgets` (`categoryId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_rules` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `note` TEXT,
                        `frequency` TEXT NOT NULL,
                        `nextDueDate` INTEGER NOT NULL,
                        `autoPost` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_categoryId` ON `recurring_rules` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_nextDueDate` ON `recurring_rules` (`nextDueDate`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `loans` (
                        `id` TEXT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `direction` TEXT NOT NULL,
                        `principalMinor` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `dueDate` INTEGER,
                        `note` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_loans_direction` ON `loans` (`direction`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_loans_timestamp` ON `loans` (`timestamp`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `loan_payments` (
                        `id` TEXT NOT NULL,
                        `loanId` TEXT NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `note` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_loan_payments_loanId` ON `loan_payments` (`loanId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_loan_payments_timestamp` ON `loan_payments` (`timestamp`)")
            }
        }

        @Volatile
        private var instance: MoneyDatabase? = null

        fun getInstance(context: Context): MoneyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoneyDatabase::class.java,
                    "tael.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
