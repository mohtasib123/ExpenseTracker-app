package com.example.expensetracker

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.Budget
import com.example.expensetracker.data.Category
import com.example.expensetracker.data.Expense
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Bypasses the UI validator on purpose: proves the DB layer enforces integrity on its own. */
@RunWith(AndroidJUnit4::class)
class ExpenseDaoTest {
    private lateinit var db: AppDatabase
    private var food = 0L
    private var bills = 0L

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .addCallback(AppDatabase.integrityTriggers).build()
        runBlocking {
            food = db.categoryDao().insert(Category(categoryName = "Food"))
            bills = db.categoryDao().insert(Category(categoryName = "Bills"))
        }
    }

    @After fun tearDown() = db.close()

    private fun exp(cat: Long, amt: Double = 10.0, date: String = "2026-10-01") =
        Expense(categoryId = cat, amount = amt, expenseDate = date, description = "t")

    @Test fun joinReturnsCategoryName() {
        runBlocking {
            db.expenseDao().insert(exp(food, 15.5))
            val rows = db.expenseDao().observeAll().first()
            assertEquals(1, rows.size)
            assertEquals("Food", rows[0].categoryName)
            assertEquals(15.5, rows[0].amount, 0.0)
        }
    }

    @Test fun filterByCategory() {
        runBlocking {
            db.expenseDao().insert(exp(food)); db.expenseDao().insert(exp(food)); db.expenseDao().insert(exp(bills))
            assertEquals(2, db.expenseDao().observeByCategory(food).first().size)
            assertEquals(3, db.expenseDao().observeAll().first().size)
        }
    }

    @Test fun deleteReturnsRowCount() {
        runBlocking {
            val id = db.expenseDao().insert(exp(food))
            assertEquals(1, db.expenseDao().deleteById(id))
            assertEquals(0, db.expenseDao().deleteById(id)) // already gone
            assertEquals(0, db.expenseDao().observeAll().first().size)
        }
    }

    @Test(expected = SQLiteConstraintException::class) fun foreignKeyViolationRejected() {
        runBlocking { db.expenseDao().insert(exp(cat = 999)) }
    }

    @Test(expected = SQLiteConstraintException::class) fun zeroAmountRejectedByTrigger() {
        runBlocking { db.expenseDao().insert(exp(food, 0.0)) }
    }

    @Test(expected = SQLiteConstraintException::class) fun duplicateCategoryNameRejected() {
        runBlocking { db.categoryDao().insert(Category(categoryName = "Food")) }
    }

    @Test(expected = SQLiteConstraintException::class) fun duplicateMonthlyBudgetRejected() {
        runBlocking {
            db.budgetDao().insert(Budget(categoryId = food, budgetAmount = 300.0, month = 10, year = 2026))
            db.budgetDao().insert(Budget(categoryId = food, budgetAmount = 200.0, month = 10, year = 2026))
        }
    }

    @Test(expected = SQLiteConstraintException::class) fun invalidMonthRejectedByTrigger() {
        runBlocking { db.budgetDao().insert(Budget(categoryId = food, budgetAmount = 100.0, month = 13, year = 2026)) }
    }

    @Test fun budgetSummarySumsOnlyThatMonth() {
        runBlocking {
            db.budgetDao().insert(Budget(categoryId = food, budgetAmount = 300.0, month = 10, year = 2026))
            db.expenseDao().insert(exp(food, 15.5, "2026-10-01"))
            db.expenseDao().insert(exp(food, 12.25, "2026-10-31"))
            db.expenseDao().insert(exp(food, 99.0, "2026-11-01")) // next month: excluded
            val s = db.budgetDao().observeSummary(10, 2026, "2026-10-01", "2026-11-01").first().single()
            assertEquals(27.75, s.spent, 0.001)
        }
    }
}
