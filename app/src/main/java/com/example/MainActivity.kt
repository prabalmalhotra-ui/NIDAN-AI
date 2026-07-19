package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.HealthRepository
import com.example.ui.HealthViewModel
import com.example.ui.HealthViewModelFactory
import com.example.ui.NidanAppNavigation
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Room Database, DAOs & Repository
                val database = AppDatabase.getDatabase(applicationContext)
        val repository = HealthRepository(
            database.vitalRecordDao(),
            database.chatMessageDao(),
            database.medicineReminderDao()
        )

        // Setup ViewModel via Constructor Injection
        val viewModelFactory = HealthViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[HealthViewModel::class.java]

        setContent {
            MyApplicationTheme {
                NidanAppNavigation(viewModel = viewModel)
            }
        }
    }
}
