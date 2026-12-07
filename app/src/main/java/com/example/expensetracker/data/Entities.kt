package com.example.expensetracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Table/column names are pinned with tableName/@ColumnInfo so the generated schema
// matches the Check-in 2 SQL exactly (Category, Expense, Budget).

@Entity(tableName = "Category", indices = [Index(value = ["category_name"], unique = true)])
data class Category(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "category_id") val categoryId: Long = 0,
    @ColumnInfo(name = "category_name") val categoryName: String
)

@Entity(
    tableName = "Expense",
    foreignKeys = [ForeignKey(
        entity = Category::class,
        parentColumns = ["category_id"],
        childColumns = ["category_id"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("category_id"), Index("expense_date")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "expense_id") val expenseId: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val amount: Double,
    @ColumnInfo(name = "expense_date") val expenseDate: String, // ISO yyyy-MM-dd
    val description: String? = null
)

@Entity(
    tableName = "Budget",
    foreignKeys = [ForeignKey(
        entity = Category::class,
        parentColumns = ["category_id"],
        childColumns = ["category_id"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index(value = ["category_id", "month", "year"], unique = true)]
)
data class Budget(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "budget_id") val budgetId: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "budget_amount") val budgetAmount: Double,
    val month: Int,
    val year: Int
)

// Query projections (not tables)
data class ExpenseWithCategory(
    @ColumnInfo(name = "expense_id") val expenseId: Long,
    @ColumnInfo(name = "category_name") val categoryName: String,
    val amount: Double,
    @ColumnInfo(name = "expense_date") val expenseDate: String,
    val description: String?
)

data class BudgetSummary(
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "budget_amount") val budgetAmount: Double,
    val spent: Double
)
