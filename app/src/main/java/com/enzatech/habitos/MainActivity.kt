package com.enzatech.habitos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.enzatech.habitos.ui.navigation.HabitOSAppScaffold
import com.enzatech.habitos.ui.theme.HabitOSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HabitOSApp).container
        setContent {
            HabitOSTheme {
                HabitOSAppScaffold(container = container)
            }
        }
    }
}