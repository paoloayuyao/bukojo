package com.bukojo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.bukojo.data.BukojoDb
import com.bukojo.ui.DailyLogScreen
import com.bukojo.ui.MonthlyLogScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ponytail: no ViewModel/DI — DAO straight into Compose; add a ViewModel when a screen
        // needs state that outlives its composition
        val dao = BukojoDb.get(this).entries()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    // ponytail: two screens, one boolean — navigation-compose when there's a third
                    var showMonth by rememberSaveable { mutableStateOf(false) }
                    if (showMonth) MonthlyLogScreen(dao, onBack = { showMonth = false })
                    else DailyLogScreen(dao, onMonth = { showMonth = true })
                }
            }
        }
    }
}
