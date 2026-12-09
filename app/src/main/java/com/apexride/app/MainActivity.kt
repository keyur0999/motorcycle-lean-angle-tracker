package com.apexride.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.apexride.app.ui.navigation.ApexNavGraph
import com.apexride.app.ui.theme.ApexRideTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ApexRideTheme {
                ApexNavGraph()
            }
        }
    }
}
