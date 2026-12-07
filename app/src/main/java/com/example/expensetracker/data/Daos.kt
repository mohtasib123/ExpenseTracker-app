package com.example.expensetracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM Category ORDER BY category_name")
    fun observeAll(): Flow<List<Category>>

    @Insert
    suspend fun insert(category: Category): Long
}

@Dao
interface ExpenseDao {
    @Insert
    suspend fun insert(expense: Expense): Long

    // Returns number of rows deleted (0 = id did not exist)
    @Query("DELETE FROM Expense WHERE expense_id = :id")
    suspend fun deleteById(id: Long): Int

    // Relational algebra: pi(expense_id, category_name, amount, ...)(Category JOIN Expense)
    @Query(
        """SELECT e.expense_id, c.category_name, e.amount, e.expense_date, e.description
           FROM Expense e JOIN Category c ON c.category_id = e.category_id
           ORDER BY e.expense_date DESC, e.expense_id DESC"""
    )
    fun observeAll(): Flow<List<ExpenseWithCategory>>

    // Relational algebra: sigma(category_id = :categoryId)(Expense) JOIN Category
    @Query(
        """SELECT e.expense_id, c.category_name, e.amount, e.expense_date, e.description
           FROM Expense e JOIN Category c ON c.category_id = e.category_id
           WHERE e.category_id = :categoryId
           ORDER BY e.expense_date DESC, e.expense_id DESC"""
    )
    fun observeByCategory(categoryId: Long): Flow<List<ExpenseWithCategory>>
}

@Dao
interface BudgetDao {
    @Insert
    suspend fun insert(budget: Budget): Long

    // start inclusive, end exclusive (ISO dates compare correctly as text)
    @Query(
        """SELECT c.category_name, b.budget_amount,
                  COALESCE((SELECT SUM(e.amount) FROM Expense e
                            WHERE e.category_id = b.category_id
                              AND e.expense_date >= :start AND e.expense_date < :end), 0) AS spent
           FROM Budget b JOIN Category c ON c.category_id = b.category_id
           WHERE b.month = :month AND b.year = :year
           ORDER BY c.category_name"""
    )
    fun observeSummary(month: Int, year: Int, start: String, end: String): Flow<List<BudgetSummary>>
}
