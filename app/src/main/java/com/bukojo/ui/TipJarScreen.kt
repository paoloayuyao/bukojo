package com.bukojo.ui

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bukojo.R
import com.bukojo.billing.BillingManager

@Composable
fun TipJarScreen(billing: BillingManager, activity: Activity, onBack: () -> Unit, onNav: (String) -> Unit) {
    val tips by billing.tips.collectAsState()
    val thanks by billing.thanks.collectAsState()

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹ Days") }
            Spacer(Modifier.width(4.dp))
            Text("Tip jar", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            NavMenu(current = "tips", onNav = onNav)
        }
        HorizontalDivider(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline,
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Hand-painted watercolor heart (Grok Imagine), keyed to transparency so it sits on
            // either the light paper or the dark page. Matches the Bloom botanical palette.
            Image(
                painter = painterResource(R.drawable.tip_heart),
                contentDescription = null,
                modifier = Modifier.size(84.dp),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "bukojo is free, and always will be.",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Nothing is locked. Nothing ever will be.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "If it's useful and you'd like to help support future updates — thank you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))

            if (tips.isEmpty()) {
                Text(
                    "Tips are available in the Play Store version of the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            tips.forEach { product ->
                FilledTonalButton(
                    onClick = { billing.tip(activity, product) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                ) {
                    val price = product.oneTimePurchaseOfferDetails?.formattedPrice ?: ""
                    Text(product.name, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.weight(1f))
                    Text(price, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (thanks) {
        AlertDialog(
            onDismissRequest = { billing.clearThanks() },
            title = { Text("Thank you so much! 💛") },
            text = { Text("Your tip supports future updates. Nothing changes in the app — it was already all yours.") },
            confirmButton = { TextButton(onClick = { billing.clearThanks() }) { Text("Close") } },
        )
    }
}
