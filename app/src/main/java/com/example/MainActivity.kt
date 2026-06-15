package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.repository.GeminiRepository
import com.example.data.repository.KhataRepository
import com.example.ui.screens.MeraKhataApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.KhataViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val database = AppDatabase.getDatabase(applicationContext)
        val khataRepository = KhataRepository(database.khataDao())
        val geminiRepository = GeminiRepository()
        
        val viewModel: KhataViewModel = viewModel(
          factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
              return KhataViewModel(khataRepository, geminiRepository) as T
            }
          }
        )
        
        MeraKhataApp(viewModel = viewModel)
      }
    }
  }
}
