package com.example.expensetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.data.DbResult
import com.example.expensetracker.data.ExpenseRepository
import com.example.expensetracker.domain.ExpenseValidator
import com.example.expensetracker.domain.Field
import com.example.expensetracker.domain.Validation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class FormState(
    val categoryId: Long? = null,
    val amount: String = "",
    val date: String = LocalDate.now().toString(),
    val description: String = "",
    val errors: Map<Field, String> = emptyMap(),
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel(private val repo: ExpenseRepository) : ViewModel() {
    private val _form = MutableStateFlow(FormState())
    val form: StateFlow<FormState> = _form.asStateFlow()

    private val _filter = MutableStateFlow<Long?>(null)
    val filter: StateFlow<Long?> = _filter.asStateFlow()

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    private val share = SharingStarted.WhileSubscribed(5_000)
    val categories = repo.categories.stateIn(viewModelScope, share, emptyList())
    val expenses = _filter.flatMapLatest { repo.expenses(it) }.stateIn(viewModelScope, share, emptyList())
    val budgets = _month.flatMapLatest { repo.budgetSummary(it) }.stateIn(viewModelScope, share, emptyList())

    fun onCategory(id: Long) = _form.update { it.copy(categoryId = id, errors = it.errors - Field.CATEGORY) }
    fun onAmount(s: String) = _form.update { it.copy(amount = s, errors = it.errors - Field.AMOUNT) }
    fun onDate(s: String) = _form.update { it.copy(date = s, errors = it.errors - Field.DATE) }
    fun onDescription(s: String) = _form.update { it.copy(description = s, errors = it.errors - Field.DESCRIPTION) }
    fun setFilter(categoryId: Long?) { _filter.value = categoryId }
    fun shiftMonth(delta: Long) = _month.update { it.plusMonths(delta) }

    fun addExpense() {
        val f = _form.value
        when (val result = ExpenseValidator.validate(f.categoryId, f.amount, f.date, f.description)) {
            is Validation.Invalid -> _form.update { it.copy(errors = result.errors, message = null) } // never reaches DB
            is Validation.Valid -> viewModelScope.launch {
                when (val r = repo.addExpense(result.value)) {
                    is DbResult.Ok -> _form.value = FormState(categoryId = f.categoryId, message = "Expense saved")
                    is DbResult.Failed -> _form.update { it.copy(errors = emptyMap(), message = r.message) }
                }
            }
        }
    }

    fun deleteExpense(id: Long) = viewModelScope.launch {
        val msg = when (val r = repo.deleteExpense(id)) {
            is DbResult.Ok -> "Expense deleted"
            is DbResult.Failed -> r.message
        }
        _form.update { it.copy(message = msg) }
    }
}
