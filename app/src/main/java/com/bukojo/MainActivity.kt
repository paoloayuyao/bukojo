package com.bukojo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import com.bukojo.ui.PageBackdrop
import com.bukojo.ui.theme.BukojoTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.bukojo.ui.theme.AppearancePrefs
import com.bukojo.ui.theme.LocalBukoTheme
import com.bukojo.ui.theme.LocalDarkTheme
import com.bukojo.ui.theme.ThemePrefs
import com.bukojo.ui.theme.bukoThemeOf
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
import com.bukojo.ui.ThemesScreen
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
        // Edge-to-edge: lets Compose see the IME inset so imePadding() resizes the page above
        // the keyboard (with adjustResize in the manifest). Without this the window pans up and
        // pushes the header + top entries off-screen. The screens already inset for the bars.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        billing = BillingManager(this, lifecycleScope)
        billing.start()
        // ponytail: no ViewModel/DI — DAO straight into Compose; add a ViewModel when a screen
        // needs state that outlives its composition
        val dao = BukojoDb.get(this).entries()
        setContent {
            val context = LocalContext.current
            var themeId by rememberSaveable { mutableStateOf(ThemePrefs.get(context)) }
            var dark by rememberSaveable { mutableStateOf(AppearancePrefs.isDark(context)) }
            CompositionLocalProvider(
                LocalBukoTheme provides bukoThemeOf(themeId),
                LocalDarkTheme provides dark,
            ) {
            BukojoTheme(dark = dark) {
                Surface(Modifier.fillMaxSize()) {
                    // ponytail: string routing — navigation-compose when back-stack or deep links matter
                    var screen by rememberSaveable { mutableStateOf("daily") }
                    var collection by rememberSaveable { mutableStateOf<String?>(null) }
                    var dayJump by rememberSaveable { mutableStateOf<String?>(null) }
                    // Jump straight to a section from any screen's nav menu; clear any open
                    // collection so we don't land back on a stale detail later.
                    val navTo: (String) -> Unit = { collection = null; screen = it }
                    // System Back retraces our string routing instead of exiting the app: an open
                    // collection closes to its list first, then any non-daily screen returns to
                    // daily. On daily, this is disabled so Back reaches DailyLogScreen (swiped-day
                    // → today) or, on today, the system default (leave the app).
                    BackHandler(enabled = screen != "daily") {
                        if (collection != null) collection = null else screen = "daily"
                    }
                    Box(Modifier.fillMaxSize()) {
                    // Detail screens sit on the themed page backdrop (lighter than the Daily
                    // page-card, which paints its own inside the card).
                    if (screen != "daily") PageBackdrop(Modifier.fillMaxSize(), alpha = 0.18f)
                    when {
                        screen == "month" -> MonthlyLogScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpenDay = { dayJump = it.toString(); screen = "daily" },
                            onNav = navTo,
                        )
                        screen == "future" -> FutureLogScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpenDay = { dayJump = it.toString(); screen = "daily" },
                            onNav = navTo,
                        )
                        screen == "tips" -> TipJarScreen(billing, this@MainActivity, onBack = { screen = "daily" }, onNav = navTo)
                        screen == "themes" -> ThemesScreen(
                            current = themeId,
                            dark = dark,
                            onBack = { screen = "daily" },
                            onSelect = { themeId = it; ThemePrefs.set(context, it) },
                            onToggleDark = { dark = it; AppearancePrefs.setDark(context, it) },
                            onNav = navTo,
                        )
                        screen == "index" -> IndexScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpenDay = { dayJump = it.toString(); screen = "daily" },
                            onOpenCollection = { collection = it; screen = "collections" },
                            onNav = navTo,
                        )
                        screen == "collections" && collection != null -> CollectionDetailScreen(
                            collection!!,
                            dao,
                            onBack = { collection = null },
                            onRenamed = { collection = it },
                            onNav = navTo,
                        )
                        screen == "collections" -> CollectionsScreen(
                            dao,
                            onBack = { screen = "daily" },
                            onOpen = { collection = it },
                            onNav = navTo,
                        )
                        else -> key(dayJump) {
                            DailyLogScreen(dao, startDate = dayJump?.let(LocalDate::parse), onNav = navTo)
                        }
                    }
                    }
                }
            }
            }
        }
    }
}
