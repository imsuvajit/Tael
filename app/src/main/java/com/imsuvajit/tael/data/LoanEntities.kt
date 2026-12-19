package com.imsuvajit.tael.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object LoanDirection {
    const val LENT = "LENT"         // You gave money -> they owe you
    const val BORROWED = "BORROWED" // You took money -> you owe them
}

@Immutable
@Entity(
    tableName = "loans",
    indices = [
        Index(value = ["direction"]),
        Index(value = ["timestamp"])
    ]
)
data class LoanEntity(
    @PrimaryKey val id: String,
    val personName: String,
    val direction: String, // LoanDirection.LENT or LoanDirection.BORROWED
    val principalMinor: Long,
    val timestamp: Long,
    val dueDate: Long? = null,
    val note: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Immutable
@Entity(
    tableName = "loan_payments",
    indices = [
        Index(value = ["loanId"]),
        Index(value = ["timestamp"])
    ]
)
data class LoanPaymentEntity(
    @PrimaryKey val id: String,
    val loanId: String,
    val amountMinor: Long,
    val timestamp: Long,
    val note: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Immutable
data class LoanItem(
    val entity: LoanEntity,
    val payments: List<LoanPaymentEntity>,
    val paidMinor: Long,
    val remainingMinor: Long,
    val isSettled: Boolean
)
