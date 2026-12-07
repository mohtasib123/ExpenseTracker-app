package com.example.expensetracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.expensetracker.domain.Field
import java.util.Locale

private fun money(v: Double) = String.format(Locale.US, "$%.2f", v)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseScreen(vm: ExpenseViewModel) {
    val form by vm.form.collectAsState()
    val categories by vm.categories.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val filter by vm.filter.collectAsState()
    val budgets by vm.budgets.collectAsState()
    val month by vm.month.collectAsState()

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Text("Add expense", style = MaterialTheme.typography.titleLarge) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { c ->
                    FilterChip(
                        selected = form.categoryId == c.categoryId,
                        onClick = { vm.onCategory(c.categoryId) },
                        label = { Text(c.categoryName) }
                    )
                }
            }
            form.errors[Field.CATEGORY]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        item { FormField("Amount", form.amount, form.errors[Field.AMOUNT], KeyboardType.Decimal, vm::onAmount) }
        item { FormField("Date (YYYY-MM-DD)", form.date, form.errors[Field.DATE], KeyboardType.Text, vm::onDate) }
        item { FormField("Description (optional)", form.description, form.errors[Field.DESCRIPTION], KeyboardType.Text, vm::onDescription) }
        item { Button(onClick = vm::addExpense, modifier = Modifier.fillMaxWidth()) { Text("Save expense") } }
        form.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }

        item { HorizontalDivider() }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.shiftMonth(-1) }) { Text("<") }
                Text("Budgets: $month", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { vm.shiftMonth(1) }) { Text(">") }
            }
        }
        if (budgets.isEmpty()) item { Text("No budgets set for this month") }
        items(budgets) { b ->
            val over = if (b.spent > b.budgetAmount) "  OVER BUDGET" else ""
            Text("${b.categoryName}: ${money(b.spent)} of ${money(b.budgetAmount)}$over")
        }

        item { HorizontalDivider() }
        item { Text("History", style = MaterialTheme.typography.titleLarge) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = filter == null, onClick = { vm.setFilter(null) }, label = { Text("All") }) }
                items(categories) { c ->
                    FilterChip(selected = filter == c.categoryId, onClick = { vm.setFilter(c.categoryId) }, label = { Text(c.categoryName) })
                }
            }
        }
        if (expenses.isEmpty()) item { Text("No expenses to show") }
        items(expenses, key = { it.expenseId }) { e ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${money(e.amount)}  -  ${e.categoryName}", style = MaterialTheme.typography.bodyLarge)
                    Text("${e.expenseDate}  ${e.description.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { vm.deleteExpense(e.expenseId) }) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun FormField(
    label: String, value: String, error: String?, keyboard: KeyboardType, onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        isError = error != null, supportingText = { error?.let { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
}
