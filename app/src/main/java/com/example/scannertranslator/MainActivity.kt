package com.example.scannertranslator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.scannertranslator.ui.navigation.ScannerAppNavHost
import com.example.scannertranslator.ui.theme.ScannerTranslatorTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScannerTranslatorTheme {
                ScannerAppNavHost()
            }
        }
    }
}
