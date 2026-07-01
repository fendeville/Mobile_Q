package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.QueueRepository
import com.example.ui.MainScreenApp
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.QueueViewModel
import com.example.viewmodel.QueueViewModelFactory

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize SQLite local Room database and repository pattern
        val database = AppDatabase.getDatabase(this)
        val repository = QueueRepository(database.queueDao())

        // Initialize central State Management engine
        val viewModel: QueueViewModel = ViewModelProvider(
            this,
            QueueViewModelFactory(application, repository)
        )[QueueViewModel::class.java]

        setContent {
            val isDark by viewModel.isDarkTheme.collectAsState()
            MyApplicationTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MainScreenApp(viewModel = viewModel)
                }
            }
        }
    }
}
