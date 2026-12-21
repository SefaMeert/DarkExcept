package com.sefameert.darkexcept

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.sefameert.darkexcept.ui.DarkExceptScreen
import com.sefameert.darkexcept.ui.theme.DarkExceptTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DarkExceptViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DarkExceptTheme {
                DarkExceptScreen(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystem()
    }
}
