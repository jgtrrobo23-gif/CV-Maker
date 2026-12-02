package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ai.configureAppCheck
import com.example.data.FolioContainer
import com.example.navigation.FolioAppNav
import com.example.ui.theme.FolioCraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val container = FolioContainer(applicationContext)

        setContent {
            FolioCraftTheme {
                FolioAppNav(container = container)
            }
        }
    }
}
