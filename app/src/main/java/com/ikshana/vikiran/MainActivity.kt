package com.ikshana.vikiran

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.ikshana.vikiran.ui.VikiranApp
import com.ikshana.vikiran.ui.theme.VikiranTheme

class MainActivity : AppCompatActivity() {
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
