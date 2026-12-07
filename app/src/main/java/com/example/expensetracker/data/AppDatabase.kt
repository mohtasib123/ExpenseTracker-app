package com.example.expensetracker.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.concurrent.Executors

@Database(entities = [Category::class, Expense::class, Budget::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        // Room entities cannot declare CHECK constraints, so the Check-in 2 CHECKs
        // (amount > 0, month 1..12, ...) are re-created as triggers. Room's schema
        // validation ignores triggers, so this does not break migrations/validation.
        private val INTEGRITY_SQL = listOf(
            """CREATE TRIGGER IF NOT EXISTS trg_expense_amount_ins BEFORE INSERT ON Expense
               WHEN NEW.amount <= 0 BEGIN SELECT RAISE(ABORT, 'amount must be > 0'); END""",
            """CREATE TRIGGER IF NOT EXISTS trg_expense_amount_upd BEFORE UPDATE ON Expense
               WHEN NEW.amount <= 0 BEGIN SELECT RAISE(ABORT, 'amount must be > 0'); END""",
            """CREATE TRIGGER IF NOT EXISTS trg_budget_ins BEFORE INSERT ON Budget
               WHEN NEW.budget_amount <= 0 OR NEW.month NOT BETWEEN 1 AND 12 OR NEW.year <= 0
               BEGIN SELECT RAISE(ABORT, 'invalid budget row'); END"""
        )

        val integrityTriggers = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                INTEGRITY_SQL.forEach { db.execSQL(it) }
            }
        }

        // Same sample data as Check-ins 1 and 2 so demo/test values stay consistent.
        private val demoSeed = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("INSERT INTO Category(category_id, category_name) VALUES (1,'Food'),(2,'Transportation'),(3,'Shopping'),(4,'Bills')")
                db.execSQL(
                    """INSERT INTO Expense(expense_id, category_id, amount, expense_date, description) VALUES
                       (1,1,15.50,'2026-10-01','Lunch'),(2,2,40.00,'2026-10-02','Gas'),
                       (3,3,75.00,'2026-10-03','Clothes'),(4,1,12.25,'2026-10-04','Coffee'),
                       (5,4,60.00,'2026-10-04','Internet')"""
                )
                db.execSQL(
                    """INSERT INTO Budget(budget_id, category_id, budget_amount, month, year) VALUES
                       (1,1,300,10,2026),(2,2,150,10,2026),(3,3,200,10,2026),(4,4,250,10,2026)"""
                )
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

        private fun build(context: Context): AppDatabase {
            val builder = Room.databaseBuilder(context, AppDatabase::class.java, "expense.db")
                .addCallback(integrityTriggers)
                .addCallback(demoSeed)
            // Debug builds only: log every SQL statement Room actually runs.
            if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
                builder.setQueryCallback({ sql, args -> Log.d("RoomSQL", "$sql | args=$args") },
                    Executors.newSingleThreadExecutor())
            }
            return builder.build()
        }
    }
}
