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
import androidx.compose.runtime.key
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.bukojo.billing.BillingManager
import com.bukojo.data.BukojoDb
import com.bukojo.widget.TodayWidget
import kotlinx.coroutines.launch
import com.bukojo.ui.CollectionDetailScreen
import com.bukojo.ui.CollectionsScreen
import com.bukojo.ui.DailyLogScreen
import com.bukojo.ui.FutureLogScreen
import com.bukojo.ui.IndexScreen
import com.bukojo.ui.MonthlyLogScreen
import com.bukojo.ui.TipJarScreen
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private lateinit var billing: BillingManager

    override fun onDestroy() {
        billing.end()
        super.onDestroy()
    }

    override fun onStop() {
        super.onStop()
        // refresh the home-screen widget with whatever changed this session
        lifecycleScope.launch { TodayWidget().updateAll(this@MainActivity) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        billing = BillingManager(this, lifecycleScope)
        billing.start()
        // ponytail: no ViewModel/DI — DAO straight into Compose; add a ViewModel when a screen
        // needs state that outlives its composition
        val dao = BukojoDb.get(this).entries()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    // ponytail: string routing — navigation-compose when back-stack or deep links matter
                    var screen by rememberSaveable { mutableStateOf("daily") }
                    var collection by rememberSaveable { mutableStateOf<String?>(null) }
                    var dayJump by rememberSaveable { mutableStateOf<String?>(null) }
                    when {
                        screen == "month" -> MonthlyLogScreen(dao, onBack = { screen = "daily" })
                        screen == "future" -> FutureLogScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpenDay = { dayJump = it.toString(); screen = "daily" },
                        )
                        screen == "tips" -> TipJarScreen(billing, this, onBack = { screen = "daily" })
                        screen == "index" -> IndexScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpenDay = { dayJump = it.toString(); screen = "daily" },
                            onOpenCollection = { collection = it; screen = "collections" },
                        )
                        screen == "collections" && collection != null -> CollectionDetailScreen(
                            collection!!,
                            dao,
                            onBack = { collection = null },
                            onRenamed = { collection = it },
                        )
                        screen == "collections" -> CollectionsScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpen = { collection = it },
                        )
                        else -> key(dayJump) {
                            DailyLogScreen(dao, startDate = dayJump?.let(LocalDate::parse)) { screen = it }
                        }
                    }
                }
            }
        }
    }
}
