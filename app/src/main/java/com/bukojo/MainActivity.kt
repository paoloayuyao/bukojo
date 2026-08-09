package com.bukojo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

// ponytail: Phase 0 smoke test — replaced by the daily log in Phase 1
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Hello()
                }
            }
        }
    }
}

@Composable
fun Hello() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("bukojo • lives again", style = MaterialTheme.typography.headlineMedium)
    }
}
