package com.ikshana.vikiran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ikshana.vikiran.ui.VikiranApp
import com.ikshana.vikiran.ui.theme.VikiranTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VikiranTheme {
                VikiranApp()
            }
        }
    }
}
