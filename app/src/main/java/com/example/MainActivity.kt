package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.local.WorgCartDatabase
import com.example.ui.screens.WooCommerceMainScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WooCommerceViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WooCommerceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = WorgCartDatabase.getInstance(applicationContext)
        viewModel.initLocalDatabase(database)

        setContent {
            MyApplicationTheme {
                WooCommerceMainScreen(viewModel = viewModel)
            }
        }
    }
}
