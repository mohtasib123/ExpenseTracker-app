package com.example.expensetracker.data

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.expensetracker.domain.ValidExpense
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

sealed interface DbResult<out T> {
    data class Ok<T>(val value: T) : DbResult<T>
    data class Failed(val message: String) : DbResult<Nothing>
}

class ExpenseRepository(db: AppDatabase) {
    private val categoryDao = db.categoryDao()
    private val expenseDao = db.expenseDao()
    private val budgetDao = db.budgetDao()

    val categories: Flow<List<Category>> = categoryDao.observeAll()

    fun expenses(categoryId: Long?): Flow<List<ExpenseWithCategory>> =
        if (categoryId == null) expenseDao.observeAll() else expenseDao.observeByCategory(categoryId)

    fun budgetSummary(month: YearMonth): Flow<List<BudgetSummary>> = budgetDao.observeSummary(
        month.monthValue, month.year,
        month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()
    )

    // Takes ValidExpense (already validated), never raw strings.
    suspend fun addExpense(v: ValidExpense): DbResult<Long> = guard {
        expenseDao.insert(Expense(categoryId = v.categoryId, amount = v.amount,
            expenseDate = v.date.toString(), description = v.description))
    }

    suspend fun deleteExpense(id: Long): DbResult<Unit> = guard {
        check(expenseDao.deleteById(id) == 1) { "Expense $id no longer exists" }
    }

    // Last line of defense: the DB layer rejected something the UI validator let through.
    private suspend fun <T> guard(block: suspend () -> T): DbResult<T> = try {
        DbResult.Ok(block())
    } catch (e: SQLiteConstraintException) {
        Log.e("ExpenseRepo", "Constraint violated", e)
        DbResult.Failed("The database rejected this entry (constraint violated).")
    } catch (e: SQLiteException) {
        Log.e("ExpenseRepo", "SQLite error", e)
        DbResult.Failed("A database error occurred. Please try again.")
    } catch (e: IllegalStateException) {
        Log.w("ExpenseRepo", e)
        DbResult.Failed(e.message ?: "Operation failed.")
    }
}
