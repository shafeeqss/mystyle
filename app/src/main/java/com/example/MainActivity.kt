package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.PhotoStorageHelper
import com.example.data.ProductRepository
import com.example.ui.MyStyleApp
import com.example.ui.MyStyleViewModel
import com.example.ui.theme.MyStyleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val photoStorageHelper = PhotoStorageHelper(applicationContext)
        val repository = ProductRepository(
            productDao = database.productDao(),
            photoStorageHelper = photoStorageHelper,
        )

        setContent {
            MyStyleTheme {
                val myStyleViewModel: MyStyleViewModel = viewModel(
                    factory = MyStyleViewModel.factory(repository),
                )
                MyStyleApp(viewModel = myStyleViewModel)
            }
        }
    }
}
