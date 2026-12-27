package com.naghellymoreno.yarumo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.naghellymoreno.yarumo.navigation.YarumoApp
import com.naghellymoreno.yarumo.ui.theme.YarumoTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            YarumoTheme {
                YarumoApp()
            }
        }
    }
}
