package com.bukojo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.bukojo.data.BukojoDb
import com.bukojo.ui.DailyLogScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ponytail: no ViewModel/DI — DAO straight into Compose; add a ViewModel when a screen
        // needs state that outlives its composition
        val dao = BukojoDb.get(this).entries()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    DailyLogScreen(dao)
                }
            }
        }
    }
}
