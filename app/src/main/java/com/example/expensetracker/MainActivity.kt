package com.example.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.ExpenseRepository
import com.example.expensetracker.ui.ExpenseScreen
import com.example.expensetracker.ui.ExpenseViewModel

class MainActivity : ComponentActivity() {
    private val vm: ExpenseViewModel by viewModels {
        viewModelFactory {
            initializer { ExpenseViewModel(ExpenseRepository(AppDatabase.get(applicationContext))) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme { Surface { ExpenseScreen(vm) } } }
    }
}
