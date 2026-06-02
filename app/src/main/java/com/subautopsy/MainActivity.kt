package com.subautopsy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.subautopsy.ui.DashboardScreen
import com.subautopsy.ui.theme.SubAutopsyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            SubAutopsyTheme {
                DashboardScreen()
            }
        }
    }
}
