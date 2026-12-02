package com.sooraj.parkpin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sooraj.parkpin.ui.navigation.ParkPinApp
import com.sooraj.parkpin.ui.theme.ParkPinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParkPinTheme {
                ParkPinApp()
            }
        }
    }
}