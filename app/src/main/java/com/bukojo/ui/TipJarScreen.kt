package com.bukojo.ui

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bukojo.billing.BillingManager

@Composable
fun TipJarScreen(billing: BillingManager, activity: Activity, onBack: () -> Unit) {
    val tips by billing.tips.collectAsState()
    val thanks by billing.thanks.collectAsState()

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹ Days") }
            Spacer(Modifier.width(8.dp))
            Text("Tip jar", style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                "bukojo is free, and always will be. Nothing is locked, nothing ever will be.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "If it's useful and you'd like to support future updates — thank you 💛",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            if (tips.isEmpty()) {
                Text(
                    "Tips are available in the Play Store version of the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            tips.forEach { product ->
                Button(
                    onClick = { billing.tip(activity, product) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    val price = product.oneTimePurchaseOfferDetails?.formattedPrice ?: ""
                    Text("${product.name}  ·  $price")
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
